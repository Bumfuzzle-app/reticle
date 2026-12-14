package app.reticle;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 下载工具（file 的 action=download）。
 *
 * 12-11 升级：两种模式 block／stream（auto 已取消）、1~16 片、停滞与过慢监控、
 * <10MiB 不发通知、1.5 秒一刷、无 url 无 id 时列最近任务（认领用）。
 * 旧口径：落盘只认 Reticle 的 dl 目录与 /sdcard/Download；不碰 VPN／网络栈。
 * 单片路径沿用旧实现（UA 回退、416 重下、.part 续传、apk 头校验），分片另走一套。
 */
public class Downloader {

    /** 结构化失败标记：只反映这一趟同步返回的结果；后台任务失败走任务状态。 */
    public static volatile boolean LAST_FAIL = false;
    private static String bad(String msg) { LAST_FAIL = true; return msg; }

    /** 下载进度通知编号基数（与本 App 其它通知分开）。 */
    public static final int DID = 8;

    private static final long HARD_MAX_BYTES = 2L * 1024 * 1024 * 1024L;  // 不显式 force 就先拒
    private static final long EXISTS_SHA_MAX = 64L * 1024 * 1024L;        // 已存在同名文件时算 sha 的上限
    private static final long NOTIFY_MIN_BYTES = 10L * 1024 * 1024L;      // 小于 10MiB 不发通知
    private static final long BLOCK_MAX_MS = 600000L;                     // block 的 Reticle 侧死等上限
    private static final long PIECE_MIN_BYTES = 1L * 1024 * 1024L;        // 每片至少 1MiB，太小不切
    private static final int CONNECT_MS = 15000;
    private static final int READ_MS = 20000;
    private static final int KEEP_TASKS = 60;
    private static final int RETRY = 3;                                   // 每片最多重试 2 次（共 3 次）
    private static final String UA = "curl/8.16.0";
    private static final String UA_BROWSER = "Mozilla/5.0 (Linux; Android 14; V2505A) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36";

    private static final Map<String, Task> TASKS = new ConcurrentHashMap<String, Task>();
    private static final List<String> ORDER = Collections.synchronizedList(new ArrayList<String>());
    private static final ExecutorService POOL = Executors.newCachedThreadPool();
    private static final Object SEQ = new Object();
    private static int seq = 0;

    /** 一片。worker 自己写 done，monitor 只读。 */
    static class Piece {
        int idx;
        long start;          // 含
        long end;            // 含
        volatile long done;
        File file;
        volatile boolean ok = false;
        String err = "";
        Piece(int i, long s, long e, File f) { idx = i; start = s; end = e; file = f; }
    }

    static class Task {
        String id = "";
        String url = "";
        String dir = "";
        String name = "";
        String targetPath = "";
        String partPath = "";
        String headers = "";
        String wantSha = "";
        String err = "";
        String sha = "";
        String result = "";             // 分片完成时的结果文本
        long total = -1;
        volatile long done = 0;
        long startMs = 0;
        long endMs = 0;
        DlNotif.S nt = null;
        String state = "queued";        // queued / running / done / error
        boolean unzip = false;
        boolean force = false;
        boolean range = false;

        // 12-11
        String mode = "block";
        int parts = 1;
        int stallSec = 0;
        int slowSec = 0;
        int slowKbps = 64;
        volatile long speed = 0;
        volatile long etaSec = -1;
        volatile long lastProgressAt = 0;
        volatile long slowSince = 0;
        volatile boolean settled = false;   // 终态（done/error），worker 全停
        volatile boolean blockGo = false;   // block 可以返回了（终态或监控条件）
        volatile boolean abort = false;
        volatile boolean warned = false;
        volatile boolean fallback = false;
        volatile String stopWhy = "";       // stall / slow / cap
        Piece[] ps = null;
        final Object lock = new Object();
    }

    // ══════════ 入口 ══════════

    /** download 工具正文：有 url 就下，没 url 有 id 就查单，都没有就列最近任务。 */
    public static String download(final Context ctx, JSONObject args) {
        LAST_FAIL = false;
        try {
            String urlS = args.optString("url", "").trim();
            if (urlS.length() == 0) return status(ctx, args);   // 12-11：无 url 无 id＝列最近任务
            if (!(urlS.startsWith("http://") || urlS.startsWith("https://"))) return bad(Words.RP_DL_BAD_URL);

            File dir = resolveDir(ctx, args.optString("dir", "").trim());
            if (dir == null) return bad(Words.RP_DL_BAD_DIR);
            try {
                if (!dir.exists() && !dir.mkdirs()) return bad(Words.RP_DL_BAD_DIR);
            } catch (Throwable t) { return bad(Words.RP_DL_BAD_DIR); }
            if (!dir.isDirectory()) return bad(Words.RP_DL_BAD_DIR);
            ensureNomedia(dir);
            if (!writable(dir)) return bad(String.format(Locale.ROOT, Words.RP_DL_NOWRITE_FMT, pretty(dir.getAbsolutePath())));

            int parts = args.optInt("parts", 1);
            if (parts < 1 || parts > 16) return bad(String.format(Locale.ROOT, Words.RP_DL_BAD_PARTS_FMT, parts));
            int slowKbps = args.optInt("slow_kbps", 64);
            if (args.has("slow_kbps") && slowKbps <= 0) return bad(Words.RP_DL_BAD_SLOW);
            int slowSec = Math.max(0, args.optInt("slow_sec", 0));
            int stallSec = Math.max(0, args.optInt("stall_sec", 0));
            String mode = args.optString("mode", "block").trim().toLowerCase(Locale.ROOT);
            if (!mode.equals("stream")) mode = "block";

            String name = args.optString("name", "").trim();
            if (name.length() == 0) name = nameFromUrl(urlS);
            if (name.length() == 0) name = "download.bin";
            name = sanitize(name);
            String wantSha = args.optString("sha256", "").trim().toLowerCase(Locale.ROOT);
            String headers = args.optString("headers", "").trim();
            boolean unzip = args.optInt("unzip", 0) == 1;
            boolean force = args.optInt("force", 0) == 1;

            File target = new File(dir, name);

            Probe p = probe(urlS, headers);
            if (p.code >= 400) return bad(String.format(Locale.ROOT, Words.RP_DL_HTTP_FMT, p.code, urlS));

            if (target.exists() && !force) {
                long len = target.length();
                String sha = len <= EXISTS_SHA_MAX ? sha256Of(target) : "";
                return String.format(Locale.ROOT, Words.RP_DL_EXISTS_FMT, pretty(target.getAbsolutePath()), human(len),
                        sha.length() > 0 ? sha : Words.RP_DL_SHA_UNKNOWN);
            }
            if (p.size > HARD_MAX_BYTES && !force) {
                return String.format(Locale.ROOT, Words.RP_DL_TOO_BIG_FMT, human(p.size));
            }

            Task t = newTask(urlS, dir, name, headers, wantSha, unzip, force, p.size, p.range);
            t.mode = mode;
            t.parts = parts;
            t.stallSec = stallSec;
            t.slowSec = slowSec;
            t.slowKbps = slowKbps;
            t.lastProgressAt = System.currentTimeMillis();

            // 分片前提：总大小已知 + 服务端真给 206；否则回退单片（不静默）
            if (t.parts > 1) {
                if (t.total <= 0 || !probeRange(t)) {
                    t.fallback = true;
                    t.parts = 1;
                } else {
                    long bySize = t.total / PIECE_MIN_BYTES;
                    if (bySize < t.parts) t.parts = (int) Math.max(1L, bySize);
                }
            }

            // 通知门槛：<10MiB 不发；大小未知先发（可能很大）
            boolean show = t.total < 0 || t.total >= NOTIFY_MIN_BYTES;
            if (show) t.nt = DlNotif.begin(ctx, DlNotif.fileId(), t.name, t.total, pretty(t.targetPath));

            if (mode.equals("stream")) {
                startBackground(ctx, t);
                return String.format(Locale.ROOT, Words.RP_DL_STREAM_FMT, t.id,
                        t.total > 0 ? human(t.total) : Words.RP_DL_SIZE_UNKNOWN, t.parts, t.id);
            }

            // block
            if (t.parts > 1) {
                String r = runPieces(ctx, t, true);
                if (r != null) return r;
                return blockStopText(t);
            }
            String r = pump(ctx, t, 0, BLOCK_MAX_MS, false);
            if (r != null) return r;                    // 下完或明确失败
            startBackground(ctx, t);                    // 单片被打断：后台续传
            return blockStopText(t);
        } catch (Throwable ex) {
            return bad(String.format(Locale.ROOT, Words.RP_DL_ERR_FMT, whyText(args.optString("dir", ""), ex)));
        }
    }

    /** 查单：有 id 查这一条，没有就列最近任务（进行中在前）。 */
    public static String status(Context ctx, JSONObject args) {
        LAST_FAIL = false;
        try {
            String id = args.optString("id", "").trim();
            if (id.length() > 0) {
                Task t = TASKS.get(id);
                if (t == null) return String.format(Locale.ROOT, Words.RP_DLS_NOID_FMT, id);
                LAST_FAIL = "error".equals(t.state);
                return oneLine(t, true);
            }
            List<String> ids = new ArrayList<String>(ORDER);
            if (ids.isEmpty()) return Words.RP_DLS_NONE;
            StringBuilder sb = new StringBuilder(Words.RP_DLS_TITLE);
            int n = 0;
            for (int pass = 0; pass < 2 && n < 20; pass++) {   // 0＝进行中，1＝已收尾
                for (int i = ids.size() - 1; i >= 0 && n < 20; i--) {
                    Task t = TASKS.get(ids.get(i));
                    if (t == null) continue;
                    boolean run = "running".equals(t.state) || "queued".equals(t.state);
                    if ((pass == 0) != run) continue;
                    sb.append(oneLine(t, false)).append("\n");
                    n++;
                }
            }
            return sb.toString();
        } catch (Throwable ex) {
            return String.format(Locale.ROOT, Words.RP_DL_ERR_FMT, String.valueOf(ex));
        }
    }

    /** block 被监控条件或上限打断时的回话。 */
    private static String blockStopText(Task t) {
        String why;
        if ("stall".equals(t.stopWhy)) why = String.format(Locale.ROOT, Words.RP_DL_WHY_STALL_FMT, t.stallSec);
        else if ("slow".equals(t.stopWhy)) why = String.format(Locale.ROOT, Words.RP_DL_WHY_SLOW_FMT, t.slowSec, t.slowKbps);
        else why = String.format(Locale.ROOT, Words.RP_DL_WHY_CAP_FMT, BLOCK_MAX_MS / 1000L);
        return String.format(Locale.ROOT, Words.RP_DL_BLOCK_STOP_FMT, why, t.id,
                human(t.done), t.total > 0 ? human(t.total) : Words.RP_DL_SIZE_UNKNOWN, pct(t),
                t.speed > 0 ? human(t.speed) + "/s" : "—", t.id);
    }

    // ══════════ 目录与名字 ══════════

    /** 目录：只认白名单（Reticle 的 dl 目录、用户下载目录）；相对名挂在 Reticle 下。 */
    private static File resolveDir(Context ctx, String dirS) {
        try {
            String home = Home.DIR;
            try { if (Home.get(ctx) != null) home = Home.get(ctx).getAbsolutePath(); } catch (Throwable t) { }
            File d;
            if (dirS.length() == 0) d = new File(home, "dl");
            else if (dirS.startsWith("/")) d = new File(dirS);
            else d = new File(home, dirS);
            String cp = d.getCanonicalPath();
            if (!inWhite(ctx, cp)) return null;
            return new File(cp);
        } catch (Throwable t) { return null; }
    }

    private static boolean inWhite(Context ctx, String cp) {
        List<String> roots = new ArrayList<String>();
        roots.add(Home.DIR + "/dl");
        roots.add("/sdcard/Download");
        try {
            File h = Home.get(ctx);
            if (h != null) roots.add(h.getAbsolutePath() + "/dl");
            if (h != null) roots.add(h.getAbsolutePath() + "/fonts");
        } catch (Throwable t) { }
        for (int i = 0; i < roots.size(); i++) {
            String r = roots.get(i);
            if (isUnder(cp, r)) return true;
        }
        return false;
    }

    /** 前缀判定：两边都按真实路径比（/sdcard 是符号链接，字面比会漏）。 */
    private static boolean isUnder(String cp, String root) {
        try {
            if (cp.equals(root) || cp.startsWith(root + "/")) return true;
            String rc = new File(root).getCanonicalPath();
            return cp.equals(rc) || cp.startsWith(rc + "/");
        } catch (Throwable t) {
            return cp.equals(root) || cp.startsWith(root + "/");
        }
    }

    /** 路径说人话：/storage/emulated/0/… → /sdcard/… */
    static String pretty(String p) {
        if (p == null) return "";
        if (p.startsWith("/storage/emulated/0/")) return "/sdcard/" + p.substring("/storage/emulated/0/".length());
        return p;
    }

    // ══════════ 写不进去要说人话 ══════════

    private static boolean writable(File dir) {
        if (dir.canWrite()) return true;
        File probe = null;
        try {
            probe = new File(dir, ".write-probe-42");
            FileOutputStream o = new FileOutputStream(probe);
            o.write(0);
            o.close();
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            try { if (probe != null) probe.delete(); } catch (Throwable t2) { }
        }
    }

    private static String whyText(String dir, Throwable ex) {
        String s = String.valueOf(ex);
        boolean perm = (ex instanceof java.io.FileNotFoundException)
                || s.indexOf("EACCES") >= 0 || s.indexOf("Permission denied") >= 0
                || s.indexOf("EROFS") >= 0 || s.indexOf("Read-only") >= 0;
        if (perm) return String.format(Locale.ROOT, Words.RP_DL_NOWRITE_FMT, pretty(dir == null ? "" : dir));
        return s;
    }

    private static void ensureNomedia(File dir) {
        try {
            String hp = new File(Home.DIR).getCanonicalPath();
            if (!isUnder(dir.getCanonicalPath(), hp)) return;
            File nm = new File(dir, ".nomedia");
            if (!nm.exists()) {
                FileOutputStream o = new FileOutputStream(nm);
                o.write(0);
                o.close();
            }
        } catch (Throwable t) { }
    }

    /** 从网址末段取文件名（去掉查询串，做 URL 解码）。 */
    private static String nameFromUrl(String u) {
        try {
            String s = u;
            int q = s.indexOf('?');
            if (q >= 0) s = s.substring(0, q);
            int h = s.indexOf('#');
            if (h >= 0) s = s.substring(0, h);
            int sl = s.lastIndexOf('/');
            if (sl >= 0) s = s.substring(sl + 1);
            if (s.length() == 0) return "";
            return URLDecoder.decode(s, "UTF-8");
        } catch (Throwable t) { return ""; }
    }

    /** 文件名清洗：不留路径分隔符、不留前导点（防 .part 串味）、别太长。 */
    private static String sanitize(String s) {
        String r = s == null ? "" : s.replace('/', '_').replace('\\', '_').replace('\u0000', '_').trim();
        while (r.startsWith(".")) r = r.substring(1);
        if (r.length() == 0) r = "download.bin";
        if (r.length() > 120) r = r.substring(0, 120);
        return r;
    }

    private static String baseName(String n) {
        int i = n.lastIndexOf('.');
        return i > 0 ? n.substring(0, i) : n;
    }

    // ══════════ 探测与连接 ══════════

    static class Probe {
        int code = 0;
        long size = -1;
        boolean range = false;
        String ctype = "";
    }

    /** 探测：GET 只看响应头（拿到就断开）→ 大小／是否支持 Range；探测失败＝大小未知，交给真正的下载去判定。 */
    private static Probe probe(String urlS, String headers) {
        Probe p = new Probe();
        HttpURLConnection c = null;
        try {
            c = open(urlS, headers, UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            int code = c.getResponseCode();
            if (code >= 200 && code < 300) {
                long cl = c.getContentLength();
                if (cl > 0) p.size = cl;
            } else {
                code = 0;
            }
            p.code = code;
            String ar = c.getHeaderField("Accept-Ranges");
            p.range = (ar != null && ar.toLowerCase(Locale.ROOT).contains("bytes"));
            String ct = c.getHeaderField("Content-Type");
            if (ct != null) p.ctype = ct;
        } catch (Throwable t) {
            p.code = -1;
        } finally {
            close(c);
        }
        return p;
    }

    /** 分片前真探一刀：Range 0-0 回 206 才算支持；回 200 就是忽略了 Range。 */
    private static boolean probeRange(Task t) {
        HttpURLConnection c = null;
        try {
            c = open(t.url, t.headers, UA);
            c.setRequestProperty("Accept-Encoding", "identity");
            c.setRequestProperty("Range", "bytes=0-0");
            int code = c.getResponseCode();
            return code == 206;
        } catch (Throwable ex) {
            return false;
        } finally {
            close(c);
        }
    }

    private static HttpURLConnection open(String urlS, String headers, String ua) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlS).openConnection();
        c.setInstanceFollowRedirects(true);
        c.setConnectTimeout(CONNECT_MS);
        c.setReadTimeout(READ_MS);
        c.setRequestProperty("User-Agent", (ua == null || ua.length() == 0) ? UA : ua);
        c.setRequestProperty("Accept", "*/*");
        if (headers != null && headers.length() > 0) {
            List<String> kvs = splitHeaders(headers);
            for (int i = 0; i < kvs.size(); i++) {
                String kv = kvs.get(i);
                int p = kv.indexOf(':');
                if (p > 0) c.setRequestProperty(kv.substring(0, p).trim(), kv.substring(p + 1).trim());
            }
        }
        return c;
    }

    /** 请求头参数：接受 {"Referer":"https://…"} 这种 JSON，也接受「Referer: https://…」一行一条。 */
    private static List<String> splitHeaders(String s) {
        List<String> out = new ArrayList<String>();
        try {
            String t = s.trim();
            if (t.startsWith("{")) {
                JSONObject j = new JSONObject(t);
                java.util.Iterator<String> it = j.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    out.add(k + ": " + j.optString(k, ""));
                }
                return out;
            }
            String[] lines = t.split("[;\n\r]+");
            for (int i = 0; i < lines.length; i++) {
                String ln = lines[i].trim();
                if (ln.length() > 0) out.add(ln);
            }
        } catch (Throwable t2) { }
        return out;
    }

    /** "bytes 0-0/51301092" → 总长。 */
    private static long parseContentRange(String cr) {
        try {
            if (cr == null) return -1;
            int p = cr.indexOf('/');
            if (p < 0) return -1;
            String tot = cr.substring(p + 1).trim();
            if (tot.equals("*")) return -1;
            return Long.parseLong(tot);
        } catch (Throwable t) { return -1; }
    }

    private static void close(HttpURLConnection c) {
        try { if (c != null) c.disconnect(); } catch (Throwable t) { }
    }

    // ══════════ 单片下载（沿用旧实现） ══════════

    private static boolean hasApkMagic(File f) {
        java.io.FileInputStream in = null;
        try {
            in = new java.io.FileInputStream(f);
            int a = in.read(), b = in.read();
            return a == 0x50 && b == 0x4B;
        } catch (Throwable t) { return false; }
        finally { try { if (in != null) in.close(); } catch (Throwable t2) { } }
    }

    private static boolean isApkName(String n) { return n != null && n.toLowerCase(Locale.ROOT).endsWith(".apk"); }

    /**
     * 下载循环（同步与后台同一份代码）：返回 null ＝ 被监控条件／上限／限字节打断（可续传，转后台）；
     * 返回非 null ＝ 结果文本（下好了 或 明确失败）。
     */
    private static String pump(Context ctx, Task t, long capBytes, long capMs, boolean bg) {
        long t0 = System.currentTimeMillis();
        File part = new File(t.partPath);
        File target = new File(t.targetPath);
        MessageDigest md;
        long have;
        try {
            md = MessageDigest.getInstance("SHA-256");
            have = part.exists() ? part.length() : 0;
            if (have > 0 && t.range) {
                feedDigest(md, part);
            } else if (have > 0) {
                part.delete();
                have = 0;
            }
            if (have > 0 && t.total > 0 && have == t.total) {
                return finish(ctx, t, md, part, target, have, bg, false);
            }
        } catch (Throwable ex) {
            return fail(ctx, t, whyText(t.dir, ex), bg);
        }

        t.state = "running";
        if (t.startMs == 0) t.startMs = System.currentTimeMillis();
        t.done = have;
        t.lastProgressAt = System.currentTimeMillis();
        notifyProgress(ctx, t, true);

        int attempt = 0;
        long lastTick = 0;
        long lastDone = have;
        long winDone = have;
        long winAt = System.currentTimeMillis();
        while (attempt <= RETRY) {
            HttpURLConnection c = null;
            InputStream in = null;
            OutputStream fo = null;
            try {
                c = open(t.url, t.headers, UA);
                c.setRequestProperty("Accept-Encoding", "identity");
                if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
                int code = c.getResponseCode();
                if (code == 403 || code == 401 || code == 406) {
                    close(c);
                    c = open(t.url, t.headers, UA_BROWSER);
                    c.setRequestProperty("Accept-Encoding", "identity");
                    if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
                    code = c.getResponseCode();
                }
                if ((code == 416 || code == 400) && have > 0) {
                    close(c);
                    c = null;
                    part.delete();
                    have = 0;
                    md = MessageDigest.getInstance("SHA-256");
                    c = open(t.url, t.headers, UA);
                    c.setRequestProperty("Accept-Encoding", "identity");
                    code = c.getResponseCode();
                }
                if (code >= 400) {
                    close(c);
                    return fail(ctx, t, String.format(Locale.ROOT, Words.RP_DL_HTTP_FMT, code, t.url), bg);
                }
                long total = t.total;
                if (code == 206) {
                    long tot = parseContentRange(c.getHeaderField("Content-Range"));
                    if (tot > 0) total = tot;
                    t.range = true;
                } else {
                    if (have > 0) {
                        part.delete();
                        have = 0;
                        md = MessageDigest.getInstance("SHA-256");
                    }
                    long cl = c.getContentLength();
                    if (cl > 0) total = cl;
                }
                t.total = total;
                fo = new FileOutputStream(part, have > 0);
                in = c.getInputStream();
                byte[] buf = new byte[65536];
                int r;
                while ((r = in.read(buf)) > 0) {
                    fo.write(buf, 0, r);
                    md.update(buf, 0, r);
                    have += r;
                    t.done = have;
                    long now = System.currentTimeMillis();
                    t.lastProgressAt = now;
                    if (t.total <= 0 && !t.force && have > HARD_MAX_BYTES) {
                        closeQuietly(fo); closeQuietly(in); close(c);
                        return fail(ctx, t, String.format(Locale.ROOT, Words.RP_DL_TOO_BIG_FMT, human(have)), bg);
                    }
                    if (capBytes > 0 && have > capBytes) {
                        closeQuietly(fo); closeQuietly(in); close(c);
                        t.done = have;
                        return null;
                    }
                    if (capMs > 0 && (now - t0) > capMs) {
                        closeQuietly(fo); closeQuietly(in); close(c);
                        t.done = have;
                        t.stopWhy = "cap";
                        return null;
                    }
                    if ((now - lastTick) >= 1500) {
                        long dt = Math.max(1L, now - lastTick);
                        double v = (have - lastDone) * 1000.0 / dt;
                        t.speed = (long) (t.speed <= 0 ? v : (t.speed * 0.55 + v * 0.45));
                        if (t.total > 0 && t.speed > 0 && have < t.total) {
                            t.etaSec = (long) Math.ceil((t.total - have) / (double) t.speed);
                        }
                        notifyProgress(ctx, t, false);

                        boolean stallHit = t.stallSec > 0 && (now - t.lastProgressAt) >= t.stallSec * 1000L;
                        if (stallHit) {
                            if (t.stopWhy.length() == 0) t.stopWhy = "stall";
                            warnOnce(ctx, t, "stall", t.stallSec);
                        } else if (t.warned && "stall".equals(t.stopWhy)) {
                            t.warned = false;
                            t.stopWhy = "";
                            DlNotif.unwarn(ctx, t.nt);
                        }

                        boolean slowHit = false;
                        if (t.slowSec > 0) {
                            long win = now - winAt;
                            if (win >= 3000) {
                                double avg = (have - winDone) * 1000.0 / win;
                                if (avg < t.slowKbps * 1024.0) {
                                    if (t.slowSince == 0) t.slowSince = now;
                                    slowHit = (now - t.slowSince) >= t.slowSec * 1000L;
                                } else {
                                    t.slowSince = 0;
                                    if (t.warned && "slow".equals(t.stopWhy)) {
                                        t.warned = false;
                                        t.stopWhy = "";
                                        DlNotif.unwarn(ctx, t.nt);
                                    }
                                }
                                if (win > 10000) { winDone = have; winAt = now; }
                            }
                        }
                        if (slowHit) {
                            if (t.stopWhy.length() == 0) t.stopWhy = "slow";
                            warnOnce(ctx, t, "slow", t.slowSec);
                        }

                        if (t.stopWhy.length() > 0 && !bg) {
                            closeQuietly(fo); closeQuietly(in); close(c);
                            t.done = have;
                            return null;
                        }
                        lastTick = now;
                        lastDone = have;
                    }
                }
                closeQuietly(fo);
                fo = null;
                closeQuietly(in);
                in = null;
                close(c);
                c = null;
                if (t.total > 0 && have < t.total) {
                    attempt++;
                    if (attempt > RETRY) return fail(ctx, t, Words.RP_DL_PIECE_GIVEUP, bg);
                    sleep(500L * attempt);
                    continue;                       // 提前断：Range 续传
                }
                return finish(ctx, t, md, part, target, have, bg, true);
            } catch (Throwable ex) {
                closeQuietly(fo);
                closeQuietly(in);
                close(c);
                if (t.abort) return fail(ctx, t, whyText(t.dir, ex), bg);
                attempt++;
                if (attempt > RETRY) return fail(ctx, t, whyText(t.dir, ex), bg);
                sleep(500L * attempt);
            }
        }
        return fail(ctx, t, Words.RP_DL_PIECE_GIVEUP, bg);
    }

    /** 告警只发一次，恢复时由调用方清 warned。 */
    private static void warnOnce(Context ctx, Task t, String kind, int sec) {
        if (t.nt == null || t.warned) return;
        t.warned = true;
        DlNotif.warn(ctx, t.nt, t.id, kind, sec, t.name, t.done, t.total, t.speed);
    }

    // ══════════ 分片下载 ══════════

    /** 起 workers 与 monitor；block=true 时等结果，false 时立刻返回 null。 */
    private static String runPieces(final Context ctx, final Task t, boolean block) {
        try {
            int n = t.parts;
            long total = t.total;
            long base = total / n;
            t.ps = new Piece[n];
            File dir = new File(t.dir);
            for (int i = 0; i < n; i++) {
                long s = (long) i * base;
                long e = (i == n - 1) ? total - 1 : ((long) (i + 1) * base - 1);
                File pf = new File(dir, t.name + ".part." + i);
                if (pf.exists()) pf.delete();          // 分片不做跨进程续传，重下这一片
                t.ps[i] = new Piece(i, s, e, pf);
            }
            t.state = "running";
            if (t.startMs == 0) t.startMs = System.currentTimeMillis();
            t.lastProgressAt = System.currentTimeMillis();

            for (int i = 0; i < n; i++) {
                final Piece p = t.ps[i];
                POOL.submit(new Runnable() {
                    public void run() { fetchPiece(ctx, t, p); }
                });
            }
            POOL.submit(new Runnable() {
                public void run() { monitorPieces(ctx, t); }
            });

            if (!block) return null;
            synchronized (t.lock) {
                long t0 = System.currentTimeMillis();
                while (!t.blockGo) {
                    long left = BLOCK_MAX_MS - (System.currentTimeMillis() - t0);
                    if (left <= 0) {
                        t.stopWhy = "cap";
                        t.blockGo = true;
                        break;
                    }
                    try { t.lock.wait(Math.min(left, 500L)); } catch (Throwable th) { }
                }
            }
            if (t.settled) {
                if ("done".equals(t.state)) return t.result;
                return failText(t);
            }
            return null;
        } catch (Throwable ex) {
            t.state = "error";
            t.err = whyText(t.dir, ex);
            t.settled = true;
            t.blockGo = true;
            synchronized (t.lock) { t.lock.notifyAll(); }
            notifyEnd(ctx, t, false);
            return String.format(Locale.ROOT, Words.RP_DL_ERR_FMT, t.err);
        }
    }

    private static String failText(Task t) {
        return String.format(Locale.ROOT, Words.RP_DL_ERR_FMT, t.err);
    }

    /** 一片：Range 拉到底，断了按剩余续，最多重试 2 次。 */
    private static void fetchPiece(Context ctx, Task t, Piece p) {
        long need = p.end - p.start + 1;
        for (int attempt = 0; attempt <= RETRY && !t.abort; attempt++) {
            if (p.done >= need) { p.ok = true; return; }
            HttpURLConnection c = null;
            InputStream in = null;
            FileOutputStream fo = null;
            try {
                long from = p.start + p.done;
                c = open(t.url, t.headers, UA);
                c.setRequestProperty("Accept-Encoding", "identity");
                c.setRequestProperty("Range", "bytes=" + from + "-" + p.end);
                int code = c.getResponseCode();
                if (code == 403 || code == 401 || code == 406) {
                    close(c);
                    c = open(t.url, t.headers, UA_BROWSER);
                    c.setRequestProperty("Accept-Encoding", "identity");
                    c.setRequestProperty("Range", "bytes=" + from + "-" + p.end);
                    code = c.getResponseCode();
                }
                if (code == 429 || code >= 500) {
                    close(c);
                    sleep(1000L * (attempt + 1));
                    continue;
                }
                if (code != 206) {
                    p.err = String.format(Locale.ROOT, Words.RP_DL_PIECE_HTTP_FMT, p.idx + 1, code);
                    p.ok = false;
                    t.abort = true;
                    return;
                }
                fo = new FileOutputStream(p.file, p.done > 0);
                in = c.getInputStream();
                byte[] buf = new byte[65536];
                int r;
                while ((r = in.read(buf)) > 0 && !t.abort) {
                    fo.write(buf, 0, r);
                    p.done += r;
                    synchronized (t) { t.done += r; }
                    t.lastProgressAt = System.currentTimeMillis();
                }
                closeQuietly(fo);
                fo = null;
                closeQuietly(in);
                in = null;
                close(c);
                c = null;
                if (p.done >= need) { p.ok = true; return; }
                // 连接提前断了：按剩余续
                sleep(300L);
            } catch (Throwable ex) {
                closeQuietly(fo);
                closeQuietly(in);
                close(c);
                if (t.abort) return;
                p.err = whyText(t.dir, ex);
                sleep(1000L * (attempt + 1));
            }
        }
        if (!t.abort) { p.err = p.err.length() > 0 ? p.err : Words.RP_DL_PIECE_GIVEUP; p.ok = false; t.abort = true; }
    }

    /** 看进度、判停滞／过慢、推通知、收尾合并。 */
    private static void monitorPieces(Context ctx, Task t) {
        long lastNotif = 0;
        long lastSpeedAt = System.currentTimeMillis();
        long lastDone = t.done;
        long startAt = System.currentTimeMillis();
        long startDone = t.done;
        try {
            while (!t.settled) {
                sleep(200L);
                long now = System.currentTimeMillis();
                long done = t.done;

                // 速度（1 秒窗口，平滑）
                if (now - lastSpeedAt >= 1000) {
                    long dt = Math.max(1L, now - lastSpeedAt);
                    long dd = done - lastDone;
                    double v = dd * 1000.0 / dt;
                    t.speed = (long) (t.speed <= 0 ? v : (t.speed * 0.55 + v * 0.45));
                    if (t.total > 0 && t.speed > 0 && done < t.total) {
                        t.etaSec = (long) Math.ceil((t.total - done) / (double) t.speed);
                    }
                    lastSpeedAt = now;
                    lastDone = done;
                }

                // 全片完成 → 合并
                boolean all = true;
                boolean anyBad = false;
                String err = "";
                for (int i = 0; i < t.ps.length; i++) {
                    Piece p = t.ps[i];
                    if (!p.ok) all = false;
                    if (!p.ok && p.done < (p.end - p.start + 1) && p.err.length() > 0 && t.abort) { anyBad = true; err = p.err; }
                }
                if (t.abort && anyBad) {
                    t.state = "error";
                    t.err = err;
                    t.settled = true;
                    t.blockGo = true;
                    notifyEnd(ctx, t, false);
                    synchronized (t.lock) { t.lock.notifyAll(); }
                    return;
                }
                if (all) {
                    finishPieces(ctx, t);
                    return;
                }

                // 监控：停滞
                if (t.stallSec > 0 && (now - t.lastProgressAt) >= t.stallSec * 1000L) {
                    if (t.stopWhy.length() == 0) t.stopWhy = "stall";
                    if (!t.blockGo) { t.blockGo = true; synchronized (t.lock) { t.lock.notifyAll(); } }
                    if (!t.warned) { t.warned = true; DlNotif.warn(ctx, t.nt, t.id, "stall", t.stallSec, t.name, t.done, t.total, t.speed); }
                } else if (t.stallSec > 0 && t.warned && "stall".equals(t.stopWhy)) {
                    t.warned = false;
                    DlNotif.unwarn(ctx, t.nt);
                }

                // 监控：过慢（窗口 10 秒）
                if (t.slowSec > 0) {
                    long win = now - startAt;
                    if (win >= 3000) {
                        double avg = (done - startDone) * 1000.0 / win;
                        if (avg < t.slowKbps * 1024.0) {
                            if (t.slowSince == 0) t.slowSince = now;
                            if ((now - t.slowSince) >= t.slowSec * 1000L) {
                                if (t.stopWhy.length() == 0) t.stopWhy = "slow";
                                if (!t.blockGo) { t.blockGo = true; synchronized (t.lock) { t.lock.notifyAll(); } }
                                if (!t.warned) { t.warned = true; DlNotif.warn(ctx, t.nt, t.id, "slow", t.slowSec, t.name, t.done, t.total, t.speed); }
                            }
                        } else {
                            t.slowSince = 0;
                            if (t.warned && "slow".equals(t.stopWhy)) { t.warned = false; DlNotif.unwarn(ctx, t.nt); }
                        }
                        if (win > 10000) { startDone = done; startAt = now; }
                    }
                }

                // 上限
                if ((now - t.startMs) >= BLOCK_MAX_MS) {
                    if (t.stopWhy.length() == 0) t.stopWhy = "cap";
                    if (!t.blockGo) { t.blockGo = true; synchronized (t.lock) { t.lock.notifyAll(); } }
                }

                if (now - lastNotif >= 1500) {
                    lastNotif = now;
                    notifyProgress(ctx, t, false);
                }
            }
        } catch (Throwable ex) {
            t.state = "error";
            t.err = String.valueOf(ex);
            t.settled = true;
            t.blockGo = true;
            notifyEnd(ctx, t, false);
            synchronized (t.lock) { t.lock.notifyAll(); }
        }
    }

    /** 合并、校验、落盘；失败就整单失败。 */
    private static void finishPieces(Context ctx, Task t) {
        File target = new File(t.targetPath);
        File merge = new File(t.targetPath + ".merge");
        MessageDigest md = null;
        FileOutputStream out = null;
        try {
            md = MessageDigest.getInstance("SHA-256");
            if (merge.exists()) merge.delete();
            out = new FileOutputStream(merge);
            byte[] buf = new byte[65536];
            for (int i = 0; i < t.ps.length; i++) {
                FileInputStream fi = new FileInputStream(t.ps[i].file);
                try {
                    int r;
                    while ((r = fi.read(buf)) > 0) {
                        out.write(buf, 0, r);
                        md.update(buf, 0, r);
                    }
                } finally {
                    closeQuietly(fi);
                }
            }
            closeQuietly(out);
            out = null;

            long have = merge.length();
            if (t.total > 0 && have != t.total) {
                merge.delete();
                t.state = "error";
                t.err = String.format(Locale.ROOT, Words.RP_DL_LEN_FMT, human(have), human(t.total));
                t.settled = true;
                t.blockGo = true;
                notifyEnd(ctx, t, false);
                synchronized (t.lock) { t.lock.notifyAll(); }
                return;
            }
            if (isApkName(t.name) && !hasApkMagic(merge)) {
                String p = pretty(merge.getAbsolutePath());
                merge.delete();
                t.state = "error";
                t.err = String.format(Locale.ROOT, Words.RP_DL_NOT_APK_FMT, p);
                t.settled = true;
                t.blockGo = true;
                notifyEnd(ctx, t, false);
                synchronized (t.lock) { t.lock.notifyAll(); }
                return;
            }
            String sha = hexDigest(md);
            if (target.exists()) target.delete();
            if (!merge.renameTo(target)) {
                copyFile(merge, target);
                merge.delete();
            }
            for (int i = 0; i < t.ps.length; i++) { try { t.ps[i].file.delete(); } catch (Throwable th) { } }

            t.sha = sha;
            t.done = have;
            t.endMs = System.currentTimeMillis();
            long secs = Math.max(1L, (t.endMs - (t.startMs > 0 ? t.startMs : t.endMs)) / 1000L);
            if (t.wantSha.length() > 0 && !sha.equalsIgnoreCase(t.wantSha)) {
                t.state = "error";
                t.err = String.format(Locale.ROOT, Words.RP_DL_SHA_BAD_FMT, sha, t.wantSha);
                t.settled = true;
                t.blockGo = true;
                notifyEnd(ctx, t, false);
                synchronized (t.lock) { t.lock.notifyAll(); }
                t.result = String.format(Locale.ROOT, Words.RP_DL_SHA_BAD_LINE_FMT,
                        pretty(target.getAbsolutePath()), human(have), secs, sha, t.wantSha);
                return;
            }
            t.state = "done";
            t.settled = true;
            t.blockGo = true;
            notifyEnd(ctx, t, true);

            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.ROOT, Words.RP_DL_OK_FMT, human(have), new File(t.dir).getName(),
                    pretty(target.getAbsolutePath()), sha, secs));
            if (t.parts > 1) sb.append("\n").append(String.format(Locale.ROOT, Words.RP_DL_PARTS_OK_FMT, t.parts));
            sb.append("\n").append(t.wantSha.length() > 0 ? Words.RP_DL_SHA_OK : Words.RP_DL_SHA_UNCHECKED);
            if (t.unzip) sb.append("\n").append(unzip(target, new File(t.dir, baseName(t.name))));
            t.result = sb.toString();
            synchronized (t.lock) { t.lock.notifyAll(); }
        } catch (Throwable ex) {
            closeQuietly(out);
            t.state = "error";
            t.err = whyText(t.dir, ex);
            t.settled = true;
            t.blockGo = true;
            notifyEnd(ctx, t, false);
            synchronized (t.lock) { t.lock.notifyAll(); }
        }
    }

    // ══════════ 收尾（单片） ══════════

    private static String finish(Context ctx, Task t, MessageDigest md, File part, File target, long have, boolean bg, boolean checkLen) {
        if (!bg) LAST_FAIL = false;
        try {
            if (checkLen && t.total > 0 && have != t.total) {
                return fail(ctx, t, String.format(Locale.ROOT, Words.RP_DL_LEN_FMT, human(have), human(t.total)), bg);
            }
            if (isApkName(t.name) && !hasApkMagic(part)) {
                return fail(ctx, t, String.format(Locale.ROOT, Words.RP_DL_NOT_APK_FMT, pretty(part.getAbsolutePath())), bg);
            }
            String sha = hexDigest(md);
            if (target.exists()) target.delete();
            if (!part.renameTo(target)) {
                copyFile(part, target);
                part.delete();
            }
            t.sha = sha;
            t.done = have;
            t.state = "done";
            t.endMs = System.currentTimeMillis();
            long secs = Math.max(1L, (t.endMs - (t.startMs > 0 ? t.startMs : t.endMs)) / 1000L);
            if (t.wantSha.length() > 0 && !sha.equalsIgnoreCase(t.wantSha)) {
                t.state = "error";
                t.err = String.format(Locale.ROOT, Words.RP_DL_SHA_BAD_FMT, sha, t.wantSha);
                if (!bg) LAST_FAIL = true;
                notifyEnd(ctx, t, false);
                return String.format(Locale.ROOT, Words.RP_DL_SHA_BAD_LINE_FMT,
                        pretty(target.getAbsolutePath()), human(have), secs, sha, t.wantSha);
            }
            notifyEnd(ctx, t, true);
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.ROOT, Words.RP_DL_OK_FMT, human(have), new File(t.dir).getName(), pretty(target.getAbsolutePath()), sha, secs));
            sb.append("\n").append(t.wantSha.length() > 0 ? Words.RP_DL_SHA_OK : Words.RP_DL_SHA_UNCHECKED);
            if (t.unzip) sb.append("\n").append(unzip(target, new File(t.dir, baseName(t.name))));
            return sb.toString();
        } catch (Throwable ex) {
            return fail(ctx, t, whyText(t.dir, ex), bg);
        }
    }

    private static String fail(Context ctx, Task t, String why, boolean bg) {
        t.state = "error";
        t.err = why;
        t.endMs = System.currentTimeMillis();
        t.settled = true;
        notifyEnd(ctx, t, false);
        if (!bg) LAST_FAIL = true;
        return String.format(Locale.ROOT, Words.RP_DL_ERR_FMT, why);
    }

    private static void startBackground(final Context ctx, final Task t) {
        try { t.state = "running"; } catch (Throwable x) { }
        POOL.submit(new Runnable() {
            public void run() {
                try {
                    if (t.parts > 1) {
                        if (t.ps == null) runPieces(ctx, t, false);
                    } else {
                        pump(ctx, t, 0, 0, true);
                    }
                } catch (Throwable ex) {
                    fail(ctx, t, String.valueOf(ex), true);
                }
            }
        });
    }

    // ══════════ 通知栏（实况进度） ══════════

    private static void notifyProgress(Context ctx, Task t, boolean force) {
        DlNotif.tick(ctx, t.nt, t.done, t.total, null);
    }

    private static void notifyEnd(Context ctx, Task t, boolean ok) {
        DlNotif.end(ctx, t.nt, ok, ok ? "" : t.err);
    }

    // ══════════ 顺带解包（只在 unzip=1 时做；防 zip slip） ══════════

    private static String unzip(File zip, File outDir) {
        ZipInputStream zi = null;
        FileInputStream fi = null;
        int n = 0;
        try {
            if (!outDir.exists()) outDir.mkdirs();
            String root = outDir.getCanonicalPath();
            fi = new FileInputStream(zip);
            zi = new ZipInputStream(fi);
            ZipEntry e;
            byte[] buf = new byte[65536];
            while ((e = zi.getNextEntry()) != null) {
                String nm = e.getName();
                if (nm == null || nm.length() == 0) continue;
                File out = new File(outDir, nm);
                String cp = out.getCanonicalPath();
                if (!cp.equals(root) && !cp.startsWith(root + File.separator)) continue;
                if (e.isDirectory()) {
                    out.mkdirs();
                    continue;
                }
                File par = out.getParentFile();
                if (par != null && !par.exists()) par.mkdirs();
                FileOutputStream fo = new FileOutputStream(out);
                int r;
                while ((r = zi.read(buf)) > 0) fo.write(buf, 0, r);
                fo.close();
                n++;
            }
            return String.format(Locale.ROOT, Words.RP_DL_UNZIP_FMT, n, pretty(outDir.getAbsolutePath()));
        } catch (Throwable t) {
            return String.format(Locale.ROOT, Words.RP_DL_UNZIP_ERR_FMT, whyText(outDir.getAbsolutePath(), t));
        } finally {
            closeQuietly(zi);
            closeQuietly(fi);
        }
    }

    // ══════════ 小工具 ══════════

    private static Task newTask(String urlS, File dir, String name, String headers, String wantSha, boolean unzip, boolean force, long total, boolean range) {
        Task t = new Task();
        t.id = nextId();
        t.url = urlS;
        t.dir = dir.getAbsolutePath();
        t.name = name;
        t.targetPath = new File(dir, name).getAbsolutePath();
        t.partPath = new File(dir, name + ".part").getAbsolutePath();
        t.headers = headers == null ? "" : headers;
        t.wantSha = wantSha == null ? "" : wantSha;
        t.unzip = unzip;
        t.force = force;
        t.total = total;
        t.range = range;
        TASKS.put(t.id, t);
        ORDER.add(t.id);
        while (ORDER.size() > KEEP_TASKS) {
            String old = ORDER.remove(0);
            Task ot = TASKS.get(old);
            if (ot == null || !"running".equals(ot.state)) TASKS.remove(old);
        }
        return t;
    }

    private static String nextId() {
        synchronized (SEQ) {
            seq++;
            return "d" + (System.currentTimeMillis() / 1000L) + "-" + seq;
        }
    }

    private static String oneLine(Task t, boolean full) {
        StringBuilder sb = new StringBuilder();
        sb.append(t.id).append("｜");
        if ("done".equals(t.state)) sb.append(Words.RP_DLS_DONE);
        else if ("error".equals(t.state)) sb.append(Words.RP_DLS_ERR);
        else sb.append(Words.RP_DLS_RUN);
        sb.append("｜").append(progressText(t));
        if (t.parts > 1) sb.append("｜").append(String.format(Locale.ROOT, Words.RP_DLS_PARTS_FMT, t.parts));
        sb.append("\n   ").append(pretty(t.targetPath));
        if ("running".equals(t.state)) {
            if (t.speed > 0) sb.append("\n   ").append(String.format(Locale.ROOT, Words.RP_DLS_SPEED_FMT, human(t.speed)));
            if (t.etaSec > 0) sb.append("，").append(String.format(Locale.ROOT, Words.RP_DLS_ETA_FMT, t.etaSec));
            if (t.stopWhy.length() > 0) {
                String w;
                if ("stall".equals(t.stopWhy)) w = String.format(Locale.ROOT, Words.RP_DL_WHY_STALL_FMT, t.stallSec);
                else if ("slow".equals(t.stopWhy)) w = String.format(Locale.ROOT, Words.RP_DL_WHY_SLOW_FMT, t.slowSec, t.slowKbps);
                else w = String.format(Locale.ROOT, Words.RP_DL_WHY_CAP_FMT, BLOCK_MAX_MS / 1000L);
                sb.append("\n   ").append(String.format(Locale.ROOT, Words.RP_DLS_WARN_FMT, w));
            }
        }
        if (full) {
            sb.append("\n   来源 ").append(t.url);
            if (t.wantSha.length() > 0) sb.append("\n   期望 sha256=").append(t.wantSha);
            if (t.sha.length() > 0) sb.append("\n   实际 sha256=").append(t.sha);
            if (t.startMs > 0 && t.endMs > 0) sb.append("\n   用时 ").append((t.endMs - t.startMs) / 1000L).append(" 秒");
            if (t.err.length() > 0) sb.append("\n   错因 ").append(t.err);
        }
        return sb.toString();
    }

    private static String progressText(Task t) {
        StringBuilder sb = new StringBuilder();
        if ("done".equals(t.state)) {
            sb.append(Words.RP_DLS_FIN);
        } else if ("error".equals(t.state)) {
            sb.append(cut(t.err, 60));
        } else if (t.total > 0) {
            sb.append(pct(t)).append("%（").append(human(t.done)).append("/").append(human(t.total)).append("）");
        } else if (t.state.equals("running")) {
            sb.append(Words.RP_DLS_RUN).append("（已下 ").append(human(t.done)).append("）");
        } else {
            sb.append(Words.RP_DLS_QUEUED);
        }
        return sb.toString();
    }

    private static int pct(Task t) {
        if (t.total <= 0) return 0;
        return (int) Math.min(100L, t.done * 100L / t.total);
    }

    /** 12-14：给实况胶囊的进度环用。{百分比, 已用秒, 预计剩余秒（-1 未知）}；没有运行中的任务就 null。 */
    static int[] runningInfo() {
        try {
            for (Task t : TASKS.values()) {
                if (!"running".equals(t.state)) continue;
                long el = t.startMs > 0 ? (System.currentTimeMillis() - t.startMs) / 1000L : 0L;
                return new int[]{ pct(t), (int) el, (int) t.etaSec };
            }
        } catch (Throwable t2) { }
        return null;
    }

    private static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (Throwable t) { }
    }

    private static void feedDigest(MessageDigest md, File f) throws Exception {
        InputStream in = new FileInputStream(f);
        try {
            byte[] buf = new byte[65536];
            int r;
            while ((r = in.read(buf)) > 0) md.update(buf, 0, r);
        } finally {
            closeQuietly(in);
        }
    }

    private static void copyFile(File from, File to) throws Exception {
        InputStream in = new FileInputStream(from);
        try {
            OutputStream o = new FileOutputStream(to);
            try {
                byte[] buf = new byte[65536];
                int r;
                while ((r = in.read(buf)) > 0) o.write(buf, 0, r);
            } finally {
                closeQuietly(o);
            }
        } finally {
            closeQuietly(in);
        }
    }

    private static String sha256Of(File f) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            feedDigest(md, f);
            return hexDigest(md);
        } catch (Throwable t) {
            return "";
        }
    }

    private static String hexDigest(MessageDigest md) {
        byte[] d = md.digest();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < d.length; i++) sb.append(String.format(Locale.ROOT, "%02x", d[i] & 0xff));
        return sb.toString();
    }

    /** 字节数说人话。 */
    static String human(long b) {
        if (b < 0) return Words.RP_DL_SIZE_UNKNOWN;
        if (b < 1024) return b + " B";
        double k = b / 1024.0;
        if (k < 1024.0) return String.format(Locale.ROOT, "%.1f KB", k);
        double m = k / 1024.0;
        if (m < 1024.0) return String.format(Locale.ROOT, "%.1f MB", m);
        return String.format(Locale.ROOT, "%.2f GB", m / 1024.0);
    }

    private static String cut(String s, int n) {
        if (s == null) return "";
        return s.length() <= n ? s : s.substring(0, n);
    }

    private static void closeQuietly(Object o) {
        try {
            if (o == null) return;
            if (o instanceof InputStream) ((InputStream) o).close();
            else if (o instanceof OutputStream) ((OutputStream) o).close();
            else if (o instanceof ZipInputStream) ((ZipInputStream) o).close();
        } catch (Throwable t) { }
    }
}

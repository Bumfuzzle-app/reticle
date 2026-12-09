package app.reticle;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * film 工具后端：写一页网页 → 逐帧拍成 mp4，可顺手抽几帧回图。
 * 渲染跑在 FilmActivity 的虚拟屏上，后台与息屏都能出片（见 文档/代码生成视频-流程与边界.md）。
 *
 * 12-08 第三轮：返回 ToolRes，成败由类型判，不再靠文案前缀猜；
 * 契约失败由 FilmActivity 逐种写 sErr（超尺寸／奇数／fps／时长／缺 renderAt 各说各的）。
 * 12-08 第八轮：加 id／recent 查单与 stop 停单。这三样不出片，走只读并发——
 * 不然写锁被正在出片那一单占着，停单请求根本进不来。单号就是 out 的基名，
 * 索引与断点状态在 FilmJob（<out>.state 每 30 帧覆盖写一次）。
 */
public class Film {

    /** 抽帧 PNG 的相对路径（相对 Home）或绝对路径，给 MCP 回传缩略图用；没抽帧就是 null。 */
    public static volatile String lastRel = null;

    /** 本单源码一行（路径／大小／改时间）与同名覆盖提示，各分支的返回共用；下一单入口重置。 */
    static volatile String lastSrcLine = null;
    static volatile String lastOver = null;

    /** 源码文件上限 4 MB：页面几百 KB 常见，再大就该拆文件了。 */
    static final long SRC_MAX = 4L * 1024 * 1024;

    /** 回图上限：stills 最多 15 个时间节点，缩略图最多带回 15 张。 */
    static final int IMG_CAP = 15;
    /** 时间节点上限：自查两三个就够，一次要 15 张会塞掉一两 MB 上下文。 */
    static final int STILL_MAX = 15;
    /** recent 一次最多列 20 单，与索引保留行数同一个数。 */
    static final int RECENT_MAX = 20;

    /** 源码路径：绝对路径照用；相对路径先运行目录的 src/，再 Home.DIR 的 src/（Home 掉私有回退时仍读得到公有那份）。 */
    static File srcFile(Context ctx, String src) {
        File f = new File(src);
        if (f.isAbsolute()) return f;
        File a = new File(new File(Home.get(ctx), "src"), src);
        if (a.exists()) return a;
        return new File(new File(Home.DIR, "src"), src);
    }

    /** 读源码；读不到时把原因写进 why[0]，返回 null。 */
    static String readSrc(File f, String[] why) {
        try {
            if (!f.exists()) { why[0] = "文件不存在"; return null; }
            if (!f.isFile()) { why[0] = "这不是文件"; return null; }
            long len = f.length();
            if (len == 0) { why[0] = "文件是空的"; return null; }
            if (len > SRC_MAX) { why[0] = "文件 " + kb(len) + "，超过上限 " + kb(SRC_MAX); return null; }
            byte[] b = new byte[(int) len];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            in.close();
            if (n == 0) { why[0] = "文件是空的"; return null; }
            return new String(b, 0, n, "UTF-8");
        } catch (Throwable t) { why[0] = "读失败：" + t; return null; }
    }

    /** 字节数说成人话。 */
    static String kb(long n) {
        if (n < 1024) return n + " B";
        if (n < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", n / 1024.0);
        return String.format(Locale.ROOT, "%.1f MB", n / 1048576.0);
    }

    /** 本单源码一行：路径、大小、改时间。AI 靠它确认读出的是刚写的那版。 */
    static String srcLine(File f, String html) {
        String when = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT).format(new Date(f.lastModified()));
        return String.format(Locale.ROOT, Words.RP_FILM_SRC_READ, f.getAbsolutePath(), kb(f.length()), when);
    }

    /** 抽帧全同检测：几张字节一模一样＝页面逐帧内容没变（canvas 没开，或 renderAt 没按 t 改）。 */
    static boolean sameStills(String csv) {
        if (csv == null || csv.length() == 0) return false;
        String[] pp = csv.split(",");
        if (pp.length < 2) return false;
        byte[] first = bytesOf(pp[0]);
        if (first == null) return false;
        for (int k = 1; k < pp.length; k++) {
            byte[] b = bytesOf(pp[k]);
            if (b == null || b.length != first.length || !java.util.Arrays.equals(first, b)) return false;
        }
        return true;
    }

    static byte[] bytesOf(String p) {
        try {
            File f = new File(p);
            if (!f.exists() || f.length() > 8L * 1024 * 1024) return null;
            byte[] b = new byte[(int) f.length()];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = 0, r;
            while (n < b.length && (r = in.read(b, n, b.length - n)) > 0) n += r;
            in.close();
            return n == b.length ? b : null;
        } catch (Throwable t) { return null; }
    }

    /** 读文件最后 n 行；从中间切进来的半个字与残行丢掉。 */
    static String tailOf(java.io.File f, int n) {
        try {
            if (f == null || !f.isFile()) return "";
            long len = f.length();
            if (len <= 0) return "";
            int cap = (int) Math.min(len, 8192);
            java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f, "r");
            byte[] b = new byte[cap];
            raf.seek(len - cap);
            raf.readFully(b);
            raf.close();
            String s = new String(b, "UTF-8");
            if (len > cap) {                       // 从中间进的，第一行可能被切半个字
                int nl = s.indexOf('\n');
                if (nl >= 0) s = s.substring(nl + 1);
            }
            String[] ls = s.split("\n");
            java.util.List<String> keep = new java.util.ArrayList<String>();
            for (int i = ls.length - 1; i >= 0 && keep.size() < n; i--) {
                String q = ls[i].trim();
                if (q.length() == 0) continue;
                if (q.length() > 220) q = q.substring(0, 220) + "…";
                keep.add(0, q);
            }
            StringBuilder sb = new StringBuilder();
            for (String q : keep) sb.append("  ").append(q).append("\n");
            return sb.toString();
        } catch (Throwable t) { return ""; }
    }

    /** 失败时把 <out>.log 与 <out>.diag 的末十行贴上：AI 不用再自己去读一遍。 */
    static String tails(String abs) {
        if (abs == null || abs.length() == 0) return "";
        StringBuilder sb = new StringBuilder();
        String[] exts = new String[]{".log", ".diag"};
        for (String e : exts) {
            java.io.File f = new java.io.File(abs + e);
            String t = tailOf(f, 10);
            if (t.length() == 0) continue;
            sb.append("\n").append(String.format(Locale.ROOT, Words.RP_FILM_TAIL, f.getName(), 10)).append("\n");
            sb.append(t);
        }
        return sb.toString();
    }

    /** 返回尾巴：源码一行 ＋ 同名覆盖一行。各分支共用。 */
    static void appendTail(StringBuilder sb) {
        if (lastSrcLine != null) sb.append(lastSrcLine).append("\n");
        if (lastOver != null) sb.append(lastOver).append("\n");
    }

    static String baseOf(String name) {
        String b = name == null ? "" : name.trim();
        if (b.length() == 0)
            b = "film-" + new SimpleDateFormat("MMdd-HHmmss", Locale.ROOT).format(new Date());
        b = b.replace("/", "_").replace("\\", "_");
        if (b.toLowerCase(Locale.ROOT).endsWith(".mp4")) b = b.substring(0, b.length() - 4);
        return b;
    }

    /** 布尔参数三种写法都认。别用 optBoolean：JSON.toBoolean 对 Number 回 null，会静默落回默认值。 */
    static boolean flag(JSONObject a, String k, boolean def) {
        Object v = a.opt(k);
        if (v instanceof Boolean) return ((Boolean) v).booleanValue();
        if (v instanceof Number) return ((Number) v).intValue() != 0;
        if (v instanceof String) {
            String s = ((String) v).trim();
            if (s.length() == 0) return def;
            return !"0".equals(s) && !"false".equalsIgnoreCase(s);
        }
        return def;
    }

    /** 估时门：超过四小时直接拒；唤醒锁上限也是四小时。force=1 可跳过。 */
    static final long DOOR_MS = 4L * 3600 * 1000;
    /** 90 秒分界：估时到这里以上改走后台，立刻回单号，调用方用 id 查。 */
    static final long ASYNC_MS = 90L * 1000;
    /** 每像素每帧的毫秒数：1280×720（921600 像素）一帧 66 ms，1080p 折 148 ms，与实测吻合。 */
    static final double MS_PER_PX = 66.0 / 921600.0;

    /** 粗抽出来的 DEMO 四样。抽不全就回 null，估时跳过，交给 FilmActivity 的契约校验。 */
    static final class Demo {
        double w, h, fps, dur;
    }

    static Demo demo(String html) {
        int di = html.indexOf("DEMO");
        if (di < 0) return null;
        String seg = html.substring(di, Math.min(html.length(), di + 400));
        Demo d = new Demo();
        d.w = numOf(seg, "width");
        d.h = numOf(seg, "height");
        d.fps = numOf(seg, "fps");
        d.dur = numOf(seg, "duration");
        if (d.w <= 0 || d.h <= 0 || d.fps <= 0 || d.dur <= 0) return null;
        return d;
    }

    /** 从一段源码里抽「键: 数值」或「键 = 数值」。用正则，不解析 JS——估时只是门，抽歪了不影响出片。 */
    static double numOf(String s, String k) {
        try {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\\b" + k + "\\s*[:=]\\s*([0-9]+(?:\\.[0-9]+)?)").matcher(s);
            return m.find() ? Double.parseDouble(m.group(1)) : -1;
        } catch (Throwable t) { return -1; }
    }

    /** 估时毫秒；抽不到回 -1。range 时只算那一段，motion 与音轨各按实测系数加。 */
    static long estimate(Demo d, boolean audio, int motion, double rangeA, double rangeB) {
        if (d == null) return -1;
        double dur = segDur(d, rangeA, rangeB);
        if (dur <= 0) return -1;
        double frames = Math.round(dur * d.fps);
        double ms = frames * (MS_PER_PX * d.w * d.h) + 2000;
        if (motion >= 2) ms *= motion;
        if (audio) ms += dur * 50;
        return (long) ms;
    }

    /** 这单真正要渲的秒数：给了 range 就按段算。 */
    static double segDur(Demo d, double rangeA, double rangeB) {
        if (rangeA >= 0 && rangeB > rangeA) return Math.min(d.dur, rangeB) - rangeA;
        return d.dur;
    }

    /** 毫秒说成人话，给受理与拒单文案用。 */
    static String human(long ms) {
        long s = (ms + 500) / 1000;
        if (s < 60) return s + " 秒";
        long m = s / 60, r = s % 60;
        if (m < 60) return r == 0 ? m + " 分钟" : m + " 分 " + r + " 秒";
        long h = m / 60, mm = m % 60;
        return mm == 0 ? h + " 小时" : h + " 小时 " + mm + " 分";
    }

    public static ToolRes run(Context ctx, JSONObject a) {
        long t0 = System.currentTimeMillis();
        lastRel = null;

        // ---- 分流：停单与查询不出片，也不碰渲染的静态量（除了自己那一份）
        String id = a.optString("id", "").trim();
        boolean stop = flag(a, "stop", false);
        int recent = a.optInt("recent", 0);
        if (stop) return stopJob(id, flag(a, "keep", false));
        if (recent > 0) return recentRes(ctx, recent);
        if (id.length() > 0) return query(ctx, id);

        // 12-09 第十轮：源码改从文件读。整页塞进参数时，改一处就得重发整页，全是输出 token；
        // 写成文件之后改一行用 shell 改，AI 也能分段看自己写过什么。
        lastSrcLine = null;
        lastOver = null;
        String src = a.optString("src", "").trim();
        if (src.length() == 0 && a.optString("html", "").trim().length() > 0)
            return ToolRes.err(Words.RP_FILM_HTML_GONE);
        if (src.length() == 0)
            return ToolRes.err(Words.RP_FILM_NO_SRC);
        File sf = srcFile(ctx, src);
        String[] why = new String[1];
        String html = readSrc(sf, why);
        if (html == null)
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILM_SRC_BAD,
                    sf.getAbsolutePath(), why[0] == null ? "?" : why[0]));
        lastSrcLine = srcLine(sf, html);
        if (!html.contains("renderAt"))
            return ToolRes.err(Words.RP_FILM_NO_RENDERAT);
        if (!html.contains("DEMO"))
            return ToolRes.err(Words.RP_FILM_NO_DEMO);

        String out = a.optString("out", "");
        boolean audio = flag(a, "audio", true);
        boolean preview = flag(a, "preview", false);
        String stills = a.optString("stills", "").trim();
        int nStill = 0;
        if (stills.length() > 0)
            for (String q : stills.split(",")) if (q.trim().length() > 0) nStill++;
        if (preview && nStill == 0) return ToolRes.err(Words.RP_FILM_PREVIEW_NO_STILLS);
        if (nStill > STILL_MAX)
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILM_STILL_MAX, nStill, STILL_MAX));
        double rangeA = -1, rangeB = -1;
        String rng = a.optString("range", "").trim();
        if (rng.length() > 0 && !preview) {
            String[] rp = rng.split(",");
            double x = -1, y = -1;
            if (rp.length == 2) {
                try { x = Double.parseDouble(rp[0].trim()); y = Double.parseDouble(rp[1].trim()); }
                catch (Throwable t) { }
            }
            if (x < 0 || y <= x)
                return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILM_RANGE_BAD, rng));
            rangeA = x; rangeB = y;
        }
        boolean canvas = flag(a, "canvas", false);
        int motion = a.optInt("motion", 0);
        if (motion < 0) motion = 0;
        if (motion > 4) motion = 4;
        boolean force = flag(a, "force", false);

        // 12-08 第九轮：估时门。preview 只抽几帧，不估也不挡。
        Demo dm = preview ? null : demo(html);
        long est = preview ? -1 : estimate(dm, audio, motion, rangeA, rangeB);
        if (est > DOOR_MS && !force) {
            long cap = (long) (segDur(dm, rangeA, rangeB) * (double) DOOR_MS / est);
            if (cap < 1) cap = 1;
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILM_TOO_LONG,
                    human(est), String.valueOf(cap)));
        }

        // 12-09：out 只收文件名。统计与清理按「一个目录、按单号成组」做，绝对路径会把两头都拆散；
        // 模型要把成品搬到别处，用 shell 或 file 的 save，不走 out。
        if (out.indexOf('/') >= 0 || out.indexOf('\\') >= 0)
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_OUT_NO_PATH,
                    out, Out.filmDir(ctx).getAbsolutePath()));
        File dir = Home.get(ctx);
        File outDir = Out.filmDir(ctx);
        String jobId = baseOf(out);
        File mp4 = new File(outDir, jobId + ".mp4");
        // 12-09：同名覆盖不再静默。AI 常以为改了源码就是新版，其实 out 没换、读着的还是旧文件。
        String overPath = null;
        if (mp4.exists()) overPath = mp4.getAbsolutePath();
        else if (mp4.getParentFile() != null) {
            File p0 = new File(mp4.getParentFile(), jobId + "-0.png");   // preview 单没有 mp4，看第一张 PNG
            if (p0.exists()) overPath = p0.getAbsolutePath();
        }
        if (overPath != null) lastOver = String.format(Locale.ROOT, Words.RP_FILM_OVERWRITE, overPath);
        // 12-08 第九轮：busy 门必须写在单号之前。长片在后台跑的时候，下一单要是先把 sJobId 改了，
        // 正在跑那单每 30 帧写的状态文件就会挂错单号，查单跟着串。
        String busyWhy = FilmActivity.busyReason();
        if (busyWhy != null) return ToolRes.err(busyWhy);

        FilmActivity.sJobId = jobId;
        FilmActivity.sJobT0 = t0;
        FilmActivity.sEstMs = est > 0 ? est : 0;
        FilmJob.remember(ctx, jobId, mp4.getAbsolutePath(), t0,
                sf.getAbsolutePath(), sf.length(), sf.lastModified(), preview);

        String abs = mp4.getAbsolutePath();
        // 90 秒分界：到线以上立刻回单号，渲染在后台继续；短单照旧阻塞，一次拿到成品。
        if (est >= ASYNC_MS) {
            String ae = FilmActivity.renderAsync(ctx, html, abs, audio, stills, canvas, motion, preview, rangeA, rangeB);
            if (ae != null) return ToolRes.err(ae + tails(abs));
            return acceptRes(jobId, est, dm, motion, rangeA, rangeB);
        }
        String err = FilmActivity.renderHot(ctx, html, abs, audio, stills, canvas, motion, preview, rangeA, rangeB);
        long ms = System.currentTimeMillis() - t0;
        if (err != null) return ToolRes.err(err + tails(abs));
        // 12-09：同步最多等 50 秒，没出完就把单号交回去，渲染在后台继续。
        // 估时再准也有跑偏的时候（36 秒估时实际 200 秒），客户端先断就什么也拿不到。
        if (FilmActivity.sSoftBack) return softRes(ctx, jobId, mp4, ms);
        if (FilmActivity.sStopped) return stopRes(mp4, ms);
        if (preview) return previewRes(dir, mp4, ms);
        if (!mp4.exists())
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILM_C_FAIL, mp4.getAbsolutePath() + ".log")
                    + tails(abs));

        StringBuilder sb = new StringBuilder();
        sb.append(Words.RP_FILM_DONE).append("\n");
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, mp4.getAbsolutePath())).append("\n");
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_DUR, FilmActivity.sDurMs, FilmActivity.sFrames)).append("\n");
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_SIZE, mp4.length() / 1024)).append("\n");
        sb.append(encLine()).append("\n");
        // 音轨按实际报：页面没给 window.PCM 时，光看参数会说谎
        String ha = FilmActivity.sHasAudio;
        if (!audio) sb.append(Words.RP_FILM_AUDIO_OFF);
        else if ("0".equals(ha)) sb.append(Words.RP_FILM_AUDIO_NONE);
        else if ("1".equals(ha)) sb.append(Words.RP_FILM_AUDIO_ON);
        else sb.append(audio ? Words.RP_FILM_AUDIO_ON : Words.RP_FILM_AUDIO_OFF);
        sb.append("\n");
        if (rangeA >= 0)
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_RANGE_LINE,
                    FilmActivity.trimSec(rangeA), FilmActivity.trimSec(rangeB))).append("\n");
        String sp = FilmActivity.sStillPaths;
        if (sameStills(sp))
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STILL_SAME, sp.split(",").length)).append("\n");
        if (sp != null && sp.length() > 0) {
            String[] pp = sp.split(",");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STILL_PATH, pp.length, Math.min(IMG_CAP, pp.length))).append("\n");
            StringBuilder rel = new StringBuilder();
            for (String q : pp) {
                sb.append("  ").append(q).append("\n");
                if (rel.length() > 0) rel.append(',');
                rel.append(relOf(dir, q));
            }
            lastRel = rel.toString();
        }
        String sk = FilmActivity.sStillSkip;
        if (sk != null && sk.length() > 0)
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STILL_SKIP, sk, FilmActivity.sDurSec)).append("\n");
        appendTail(sb);
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_MS, ms));
        return ToolRes.ok(sb.toString());
    }

    /** 同步等满 50 秒还没出锅：交单号与进度，让调用方自己去查，别把请求吊着。 */
    static ToolRes softRes(Context ctx, String id, File mp4, long ms) {
        JSONObject st = FilmJob.readState(mp4.getAbsolutePath());
        int fp = st == null ? 0 : st.optInt("fp", 0);
        int tf = st == null ? 0 : st.optInt("tf", 0);
        double sec = st == null ? 0 : st.optDouble("sec", 0);
        double dur = st == null ? 0 : st.optDouble("dur", 0);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_SOFT,
                ms / 1000, id, fp, tf, FilmActivity.trimSec(sec), FilmActivity.trimSec(dur), id)).append("\n");
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, mp4.getAbsolutePath())).append("\n");
        appendTail(sb);
        return ToolRes.ok(sb.toString());
    }

    /** 异步受理的返回：单号、预计多久、怎么接着看。渲染这时候才刚开始。 */
    static ToolRes acceptRes(String id, long est, Demo dm, int motion, double rangeA, double rangeB) {
        double dur = segDur(dm, rangeA, rangeB);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_ACCEPT, id, human(est),
                (int) Math.round(dm.w), (int) Math.round(dm.h), (int) Math.round(dm.fps),
                FilmActivity.trimSec(dur), motion, id));
        if (est >= 300000L) sb.append("\n").append(Words.RP_FILM_ACCEPT_TIP);
        sb.append("\n");
        appendTail(sb);
        return ToolRes.ok(sb.toString().trim());
    }

    /** Home 里的给相对路径（addImage 认），Home 外的给绝对路径。 */
    static String relOf(File dir, String abs) {
        String d = dir.getAbsolutePath() + "/";
        return abs.startsWith(d) ? abs.substring(d.length()) : abs;
    }

    // ═══════════ 停单 ═══════════

    /** stop=1：让正在跑的那单照常收尾（endVideo 写 moov），不是硬杀。 */
    static ToolRes stopJob(String id, boolean keep) {
        String why = FilmActivity.requestStop(id, keep);
        if (why != null) return ToolRes.err(why);
        String out = FilmActivity.sOutAbs;
        if (keep)
            return ToolRes.ok(String.format(Locale.ROOT, Words.RP_FILM_STOP_KEEP, out == null ? "?" : out));
        return ToolRes.ok(String.format(Locale.ROOT, Words.RP_FILM_STOP_TAKEN, out == null ? "?" : out));
    }

    /** 停完之后，出片那一路回来拼「停在第几秒」。 */
    static ToolRes stopRes(File mp4, long ms) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_STOPPED_HEAD,
                FilmActivity.trimSec(FilmActivity.sStopSec), FilmActivity.sFrames,
                FilmActivity.sTotalFrames)).append("\n");
        if (FilmActivity.sKeep == 1) {
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STOPPED_DEL, mp4.getAbsolutePath())).append("\n");
        } else {
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STOPPED_PATH, mp4.getAbsolutePath())).append("\n");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STOPPED_SIZE, mp4.length() / 1024)).append("\n");
        }
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_STOPPED_MS, ms));
        return ToolRes.ok(sb.toString());
    }

    // ═══════════ 查单 ═══════════

    /** id=<单号>：状态一律从 <out>.state 读，不读渲染的静态量（那可能已经是下一单的了）。 */
    static ToolRes query(Context ctx, String id) {
        String out = FilmJob.find(ctx, id);
        if (out == null || out.length() == 0) {
            // 索引被清过也能按固定落点认出单号
            File guess = new File(Out.filmDir(ctx), id + ".mp4");
            if (guess.exists() || new File(guess.getAbsolutePath() + ".state").exists())
                out = guess.getAbsolutePath();
        }
        JSONObject st = out == null ? null : FilmJob.readState(out);
        if (st == null && out != null && out.length() > 0) {
            // 中间件被清过：运行状态没了，但索引与成品还在，别报「没有这单」
            StringBuilder sb = new StringBuilder();
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_CLEANED, id)).append("\n");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, out)).append("\n");
            File f = new File(out);
            if (f.exists())
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_SIZE, f.length() / 1024)).append("\n");
            String si = srcPair(ctx, id);
            if (si.length() > 0) sb.append(si).append("\n");
            return ToolRes.ok(sb.toString().trim());
        }
        if (st == null) return ToolRes.err(noSuch(ctx, id));

        String state = st.optString("state", "");
        int fp = st.optInt("fp", 0), tf = st.optInt("tf", 0);
        double sec = st.optDouble("sec", 0), dur = st.optDouble("dur", 0);
        long t00 = st.optLong("t0", 0);
        String why = st.optString("err", "");
        String still = st.optString("still", "");
        boolean live = FilmActivity.inst != null && FilmActivity.inst.busy && id.equals(FilmActivity.sJobId);

        StringBuilder sb = new StringBuilder();
        if ("ok".equals(state)) {
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_DONE, id)).append("\n");
            if (st.optInt("preview", 0) == 1) {
                // 预览单没有 mp4，路径、片长、大小三样都会说谎，只报一句
                sb.append(Words.RP_FILM_JOB_PREVIEW).append("\n");
            } else {
                File f = new File(out);
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, out)).append("\n");
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_DUR, (long) (dur * 1000), tf)).append("\n");
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_SIZE, f.length() / 1024)).append("\n");
            }
        } else if ("stop".equals(state)) {
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_STOP, id,
                    FilmActivity.trimSec(sec), fp, tf)).append("\n");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, out)).append("\n");
            if (!new File(out).exists()) sb.append(Words.RP_FILM_JOB_STOP_GONE).append("\n");
        } else if ("fail".equals(state)) {
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_FAIL, id)).append("\n");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_FAIL_WHY,
                    why.length() == 0 ? "?" : why)).append("\n");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_LOG, out + ".log")).append("\n");
            sb.append(tails(out));
        } else if (live) {
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_RUN, id)).append("\n");
            int pct = tf > 0 ? (int) (fp * 100L / tf) : 0;
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_RUN_LINE,
                    fp, tf, pct, FilmActivity.trimSec(sec), FilmActivity.trimSec(dur))).append("\n");
            long el = t00 > 0 ? (System.currentTimeMillis() - t00) / 1000 : 0;
            if (fp > 0 && el > 0 && tf > fp) {
                long eta = (long) ((el / (double) fp) * (tf - fp));
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_ETA, el, eta)).append("\n");
            } else {
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_ETA_NONE, el)).append("\n");
            }
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, out)).append("\n");
        } else {
            // 状态留在 run 但进程已经不在了：断点数据，片子不可播
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_DEAD, id,
                    FilmActivity.trimSec(sec), FilmActivity.trimSec(dur))).append("\n");
            sb.append(Words.RP_FILM_JOB_DEAD_WHY).append("\n");
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_PATH, out)).append("\n");
        }

        if (still.length() > 0) {
            String[] pp = still.split(",");
            int n = 0;
            StringBuilder rel = new StringBuilder();
            StringBuilder lines = new StringBuilder();
            String tts = st.optString("times", "");
            String[] tt = tts.length() == 0 ? new String[0] : tts.split(",");
            for (int k = 0; k < pp.length; k++) {
                if (pp[k].length() == 0 || !new File(pp[k]).exists()) continue;
                n++;
                String ts = k < tt.length ? tt[k] : "?";
                lines.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_STILL_LINE, ts, pp[k])).append("\n");
                if (rel.length() > 0) rel.append(',');
                rel.append(relOf(Home.get(ctx), pp[k]));
            }
            if (n > 0) {
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_JOB_STILL, n)).append("\n");
                sb.append(lines);
                lastRel = rel.toString();
            }
        }
        String srcInfo = srcPair(ctx, id);
        if (srcInfo.length() > 0) sb.append(srcInfo).append("\n");
        return ToolRes.ok(sb.toString().trim());
    }

    static String noSuch(Context ctx, String id) {
        StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, Words.RP_FILM_NOJOB, id));
        List<String[]> rs = FilmJob.recent(ctx, 5);
        if (rs.isEmpty()) {
            sb.append(Words.RP_FILM_NOJOB_EMPTY);
        } else {
            sb.append(Words.RP_FILM_NOJOB_LIST);
            for (String[] r : rs) sb.append(" ").append(r[0]);
        }
        return sb.toString();
    }

    // ═══════════ 最近 N 单 ═══════════

    static ToolRes recentRes(Context ctx, int n) {
        int lim = n > RECENT_MAX ? RECENT_MAX : n;
        List<String[]> rs = FilmJob.recent(ctx, lim);
        if (rs.isEmpty()) return ToolRes.ok(Words.RP_FILM_RECENT_EMPTY);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_HEAD, rs.size())).append("\n");
        SimpleDateFormat df = new SimpleDateFormat("MM-dd HH:mm", Locale.ROOT);
        for (String[] r : rs) {
            long t0 = 0;
            try { t0 = Long.parseLong(r[2]); } catch (Throwable t) { }
            String when = t0 > 0 ? df.format(new Date(t0)) : "?";
            JSONObject st = FilmJob.readState(r[1]);
            if (st == null) {
                // 中间件被清过的单：状态没了但成品还在，别让人以为坏了
                sb.append(String.format(Locale.ROOT,
                        new File(r[1]).exists() ? Words.RP_FILM_RECENT_CLEANED : Words.RP_FILM_RECENT_NOSTATE,
                        r[0], when)).append("\n");
                continue;
            }
            String state = st.optString("state", "");
            int fp = st.optInt("fp", 0), tf = st.optInt("tf", 0);
            double sec = st.optDouble("sec", 0);
            boolean live = FilmActivity.inst != null && FilmActivity.inst.busy && r[0].equals(FilmActivity.sJobId);
            if ("ok".equals(state)) {
                if (st.optInt("preview", 0) == 1) {
                    String ps = st.optString("still", "");
                    int pn = ps.length() == 0 ? 0 : ps.split(",").length;
                    sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_PREVIEW, r[0], pn, when));
                } else {
                    sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_DONE,
                            r[0], FilmActivity.trimSec(sec), when));
                }
            } else if ("fail".equals(state)) {
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_FAIL, r[0], when));
            } else if ("stop".equals(state)) {
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_STOP,
                        r[0], FilmActivity.trimSec(sec), when));
            } else if (live) {
                int pct = tf > 0 ? (int) (fp * 100L / tf) : 0;
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_RUN, r[0], pct, when));
            } else {
                sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_DEAD,
                        r[0], FilmActivity.trimSec(sec), when));
            }
            sb.append("\n");
        }
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_RECENT_SUM, OutStat.line(ctx, true))).append("\n");
        return ToolRes.ok(sb.toString().trim());
    }

    /** 查单的源码两行：出片时用的是哪份源码，现在还是不是那一版。 */
    static String srcPair(Context ctx, String id) {
        String[] r = FilmJob.row(ctx, id);
        if (r == null || r[3] == null || r[3].length() == 0) return "";
        File f = new File(r[3]);
        long sz = 0, mt = 0;
        try { sz = Long.parseLong(r[4]); } catch (Throwable t) { }
        try { mt = Long.parseLong(r[5]); } catch (Throwable t) { }
        SimpleDateFormat df = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.ROOT);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_SRC_READ,
                r[3], kb(sz), mt > 0 ? df.format(new Date(mt)) : "?"));
        if (!f.exists()) sb.append("\n").append(Words.RP_FILM_SRC_GONE);
        else if (f.length() != sz || f.lastModified() != mt)
            sb.append("\n").append(String.format(Locale.ROOT, Words.RP_FILM_SRC_STALE,
                    kb(f.length()), df.format(new Date(f.lastModified()))));
        return sb.toString();
    }

    // ═══════════ 出片返回 ═══════════

    /** preview=1 的返回：只列 PNG 与时间点，不报片长、音轨、编码器——这一单没编码。 */
    static ToolRes previewRes(File dir, File mp4, long ms) {
        String sp = FilmActivity.sStillPaths;
        if (sp == null || sp.length() == 0)
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILM_PREVIEW_NONE, mp4.getAbsolutePath() + ".log")
                    + tails(mp4.getAbsolutePath()));
        String[] pp = sp.split(",");
        String[] tt = (FilmActivity.sStillTimes == null ? "" : FilmActivity.sStillTimes).split(",");
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_PREVIEW_HEAD, pp.length)).append("\n");
        StringBuilder rel = new StringBuilder();
        for (int k = 0; k < pp.length; k++) {
            String sec = k < tt.length ? tt[k] : "?";
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_PREVIEW_LINE, sec, pp[k])).append("\n");
            if (rel.length() > 0) rel.append(',');
            rel.append(relOf(dir, pp[k]));
        }
        lastRel = rel.toString();
        if (sameStills(sp))
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_STILL_SAME, pp.length)).append("\n");
        String sk = FilmActivity.sStillSkip;
        if (sk != null && sk.length() > 0)
            sb.append(String.format(Locale.ROOT, Words.RP_FILM_PREVIEW_SKIP, sk, FilmActivity.sDurSec)).append("\n");
        appendTail(sb);
        sb.append(String.format(Locale.ROOT, Words.RP_FILM_PREVIEW_MS, ms));
        return ToolRes.ok(sb.toString());
    }

    /** 编码实况：用了哪个编码器、实际编码尺寸、有没有退档。AI 靠这行判断画质被降了没。 */
    static String encLine() {
        String n = FilmActivity.sEncName;
        if (n == null || n.length() == 0) return "编码：未知";
        int w = FilmActivity.sEncW, h = FilmActivity.sEncH;
        int fw = FilmActivity.sFw, fh = FilmActivity.sFh;
        if (fw > 0 && fh > 0 && (w != fw || h != fh))
            return String.format(Locale.ROOT, Words.RP_FILM_ENC_SCALED,
                    n, w, h, fw, fh, FilmActivity.sTierK, FilmActivity.sTierN);
        return String.format(Locale.ROOT, Words.RP_FILM_ENC,
                n, w, h, FilmActivity.sFps, FilmActivity.sTierK, FilmActivity.sTierN);
    }
}

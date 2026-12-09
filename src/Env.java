package app.reticle;

import android.content.Context;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * gradle 工具的全部后端（2026-12-03 立，工具面收口第一件）。
 *
 * 【一句话】确保「构建机器」在设备上就位；就位了给位置和说明书，没就位给缺件单，要装就装。
 *
 * 【为什么并进一个工具】原来拆成 build（手工链）、chain（装环境）、gradle（编工程）三件，
 *   AI 得背调用顺序，而 new／adopt／import／rename 四个动作属于工具箱，不是转接口。
 *   现在只留一件事：机器在不在。编译由 bin/run 这个脚本干，用户与 AI 都能读能改。
 *
 * 【三态】READY／MISSING／DOWNLOADING。没有别的动作，没有 action 参数。
 *
 * 【就位判据】七条，见 check7()。少一条就重铺启动器与三个脚本，再判一次。
 *
 * 【部署】料仓（/sdcard/Reticle/chain）→ 运行时（/data/local/tmp/reticle）：
 *   解压、软链、写启动器、补 platform 的 package.xml、铺 run／run.worker／st／README.md。
 *   料仓是壳，可以整个换掉；运行时能跑就算数，不问版本从哪来。
 */
public class Env {

    static final String T = Chain.TMP;

    /** 12-09：构建环境要落在公有目录。缺「所有文件访问」时 Home 会退到 App 私有目录，
     *  用户用文件管理器碰不到，料仓与工程都成黑盒——这种状态直接拒，别让 AI 白忙一场。 */
    static boolean filesOk(Context c) {
        try { return android.os.Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager(); }
        catch (Throwable t) { return false; }
    }

    /** 一次调用的总入口。 */
    public static String run(Context c, JSONObject a) {
        try {
            File root = Chain.root(c, a);
            boolean dl = a.optInt("download", 0) == 1;

            // 12-03：doc=1 只出手册，不碰环境、不看 Shizuku、不管忙不忙——装没装都得读得到
            if (a.optInt("doc", 0) == 1) return EnvDoc.brief(root.getAbsolutePath(), Chain.CACHE);

            // 手册能读，活不让干：没这个权限，环境全落在私有目录里，装好也没人摸得到。
            if (!filesOk(c)) return Words.RC_MARK_BAD + Words.RP_GRADLE_NOFILES;

            if (Chain.BUSY) return tail(downloading(c, root));

            Map<String, Integer> has = Chain.probeFlags(root);
            List<Chain.It> miss = new ArrayList<Chain.It>();
            long total = 0L;
            for (int i = 0; i < Chain.ALL.length; i++) {
                Chain.It it = Chain.ALL[i];
                if (Chain.state(it, has) == 2) continue;
                // 没有内置源的件（platform-tools）装不上也不该拦路：
                // 漏这一句的后果是 miss 永远非空，deploy() 永远跑不到，bin/run 与 README 永不铺。
                if (!Chain.required(it)) continue;
                miss.add(it);
                total += it.bytes;
            }

            // 12-03：报缺件之前先重建一次可执行层。软链断了会被 probeFlags 当成缺料，
            // 而缺件单只会让人把料重下一遍，修不好那根链——判据挡在修复路径前面，自己锁自己。
            if (miss.size() > 0 && stock(root)) {
                Chain.binSteps(c, root);
                has = Chain.probeFlags(root);
                miss.clear();
                total = 0L;
                for (int i = 0; i < Chain.ALL.length; i++) {
                    Chain.It it = Chain.ALL[i];
                    if (Chain.state(it, has) == 2) continue;
                    if (!Chain.required(it)) continue;
                    miss.add(it);
                    total += it.bytes;
                }
            }

            if (miss.size() > 0) {
                if (!dl) return tail(missing(miss, total, root));
                if (!rikka.shizuku.Shizuku.pingBinder()) return Words.ENV_NOSHX;
                String r = Chain.install(c, a, root);
                if (r.startsWith(Words.RC_MARK_BAD)) return r;
                return tail(firstFrame(miss, total, root));
            }

            String lack = deploy(c, root);
            if (lack.length() == 0) return ready(root);
            return tail(partial(lack, root));
        } catch (Throwable t) {
            return String.format(Locale.ROOT, Words.ENV_ERR, String.valueOf(t));
        }
    }

    /** 料仓里有东西才值得重建可执行层；全空的机器重建只会写出一堆指空的启动器。 */
    static boolean stock(File root) {
        return new File(root, "gradle/lib").isDirectory()
            || new File(root, "jvm").isDirectory()
            || new File(root, "sdk").isDirectory();
    }

    /** 启动器里的料仓路径是不是当前这个。换过 dir、料仓搬过家，这里就 false。 */
    static boolean cOk(File root) {
        try {
            String pat = Chain.q(root.getAbsolutePath()) + "/gradle/lib";
            String sc = "grep -qF \"" + pat + "\" " + Chain.q(T + "/bin/gradle") + " 2>/dev/null && echo Y || echo N";
            Chain.Res r = Chain.sh(sc, 8000L);
            return r.out != null && r.out.indexOf("Y") >= 0;
        } catch (Throwable t) { return true; }
    }

    /** 非 READY 的返回都缀一句手册指路：缺件、下载中、件齐未落位，都不能只有清单。 */
    static String tail(String s) {
        if (s == null) return Words.ENV_DOC_HINT;
        return s.endsWith("\n") ? s + Words.ENV_DOC_HINT : s + "\n" + Words.ENV_DOC_HINT;
    }

    // ═══════════════════════ 三态 ═══════════════════════

    /** 就位：位置、两档版本、说明书、料仓。 */
    static String ready(File root) {
        StringBuilder sb = new StringBuilder();
        sb.append(Words.ENV_READY_HEAD).append("\n");
        sb.append("  ").append(Words.ENV_READY_RUN).append(" ").append(T).append("\n");
        sb.append("  ").append(verLine()).append("\n");
        sb.append("  ").append(String.format(Locale.ROOT, Words.ENV_READY_DOC, T + "/README.md")).append("\n");
        sb.append("  ").append(String.format(Locale.ROOT, Words.ENV_READY_CACHE,
            root.getAbsolutePath(), Long.valueOf(szKb(root) / 1024L))).append("\n");
        sb.append(Words.ENV_READY_NEXT);
        return sb.toString();
    }

    /** 缺件：缺什么、多大、怎么补、自己搞的路子。 */
    static String missing(List<Chain.It> miss, long total, File root) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.ENV_MISS_HEAD,
            Integer.valueOf(miss.size()), Long.valueOf(total / 1048576L))).append("\n");
        for (int i = 0; i < miss.size(); i++) {
            Chain.It it = miss.get(i);
            sb.append(String.format(Locale.ROOT, "  %-9s %-18s %5d MB\n",
                it.key, it.label, Long.valueOf(it.bytes / 1048576L)));
        }
        sb.append(String.format(Locale.ROOT, Words.ENV_MISS_GO)).append("\n");
        sb.append(String.format(Locale.ROOT, Words.ENV_MISS_INBOX,
            new File(root.getAbsolutePath(), ".inbox").getAbsolutePath())).append("\n");
        sb.append(Words.ENV_MISS_SRC);
        return sb.toString();
    }

    /** 已开始：第一帧，带计划与源。 */
    static String firstFrame(List<Chain.It> miss, long total, File root) {
        StringBuilder sb = new StringBuilder();
        sb.append(Words.ENV_DL_HEAD).append("\n");
        sb.append(String.format(Locale.ROOT, Words.ENV_DL_PLAN,
            Integer.valueOf(miss.size()), Long.valueOf(total / 1048576L))).append("\n");
        sb.append(Words.ENV_DL_SRC).append("\n");
        sb.append(String.format(Locale.ROOT, Words.ENV_DL_OWN,
            new File(root.getAbsolutePath(), ".inbox").getAbsolutePath())).append("\n");
        sb.append(Words.ENV_DL_WATCH);
        return sb.toString();
    }

    /** 装的过程中再调一次：读进度文件。 */
    static String downloading(Context c, File root) {
        long el = (System.currentTimeMillis() - Chain.BUSY_AT) / 1000L;
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.ENV_DL_HEAD)).append("\n");
        String[] p = prog(c);
        if (p != null) {
            long pct = 0, kb = 0, done = 0, tot = 0;
            try { pct = Long.parseLong(p[1]); } catch (Throwable t) { }
            try { kb = Long.parseLong(p[2]); } catch (Throwable t) { }
            try { done = Long.parseLong(p[3]); } catch (Throwable t) { }
            try { tot = Long.parseLong(p[4]); } catch (Throwable t) { }
            sb.append(String.format(Locale.ROOT, "  %s %d%%　%d KB/s　已下 %d/%d MB\n",
                p[0], Long.valueOf(pct), Long.valueOf(kb), Long.valueOf(done), Long.valueOf(tot)));
            if (tot > done && kb > 0) {
                long left = (tot - done) * 1024L / kb;
                sb.append(String.format(Locale.ROOT, "  估计还要 %d 分 %d 秒\n",
                    Long.valueOf(left / 60L), Long.valueOf(left % 60L)));
            }
        } else {
            sb.append(Words.ENV_DL_WARM).append("\n");
        }
        sb.append(String.format(Locale.ROOT, "  已跑 %d 秒\n", Long.valueOf(el)));
        sb.append(Words.ENV_DL_WARM_WAIT);
        return sb.toString();
    }

    /** 件齐了但运行时不全：重铺一遍，还不成就把缺的列出来。 */
    static String partial(String lack, File root) {
        StringBuilder sb = new StringBuilder();
        sb.append(Words.ENV_PART_HEAD).append("\n");
        sb.append("  ").append(lack.trim()).append("\n");
        sb.append(String.format(Locale.ROOT, Words.ENV_PART_DOC, T + "/README.md")).append("\n");
        sb.append(Words.ENV_PART_NEXT);
        return sb.toString();
    }

    // ═══════════════════════ 部署 ═══════════════════════

    /** 空串＝就位；否则返回缺项。缺就重铺启动器、脚本、说明书，再判一次。 */
    static String deploy(Context c, File root) {
        String lack = check7();
        if (lack.length() == 0 && cOk(root)) return "";
        String bin = Chain.binSteps(c, root);
        if (bin.startsWith(Words.RC_MARK_BAD)) return bin;
        write(T + "/bin/run", EnvDoc.runSh(), true);
        write(T + "/bin/run.worker", EnvDoc.workerSh(T + "/home/.gradle"), true);
        write(T + "/bin/st", EnvDoc.stSh(), true);
        write(T + "/README.md", EnvDoc.readme(root.getAbsolutePath(), T + "/home/.gradle"), false);
        return check7();
    }

    /** 七条就位判据。只看文件在不在、能不能执行，不跑 --version（省时间，跑起来由 binSteps 保证）。 */
    static String check7() {
        String sc = "T=" + Chain.q(T) + "; R=; "
            + "[ -x $T/bin/gradle ] || R=\"$R gradle\"; "
            + "[ -x $T/bin/gradle8 ] || R=\"$R gradle8\"; "
            + "( LD_LIBRARY_PATH=$T/jvm/lib:$T/jvm/lib/server:$T/lib $T/jvm/bin/java -version >/dev/null 2>&1 ) || R=\"$R java\"; "
            + "[ -x $T/bin/aapt2 ] || R=\"$R aapt2\"; "
            + "[ -s $T/sdk/platforms/android-37.0/android.jar ] || R=\"$R platform37\"; "
            + "[ -s $T/sdk/platforms/android-36/android.jar ] || R=\"$R platform36\"; "
            + "[ -x $T/sdk/build-tools/36.0.0/aapt2 ] || R=\"$R build-tools\"; "
            + "[ -x $T/bin/run ] && [ -x $T/bin/st ] || R=\"$R scripts\"; "+ "grep -q v20261203c $T/bin/run 2>/dev/null && grep -q v20261203c $T/README.md 2>/dev/null || R=\"$R scripts\"; "
            + "[ -f $T/README.md ] || R=\"$R readme\"; "
            + "echo \"MISS:$R\"";
        Chain.Res r = Chain.sh(sc, 20000L);
        String o = r.out == null ? "" : r.out.trim();
        int i = o.indexOf("MISS:");
        if (i < 0) return Words.ENV_CHECK_FAIL.replace("$e", (r.err == null ? "" : r.err));
        return o.substring(i + 5).trim();
    }

    /** 版本一行：两档 gradle 与 JDK 各报一个主版本，编不过时第一眼看这个。 */
    static String verLine() {
        String sc = "T=" + Chain.q(T) + "; "
            + "echo G1=$($T/bin/gradle --version 2>/dev/null | grep -m1 '^Gradle ' | cut -d' ' -f2); "
            + "echo G2=$($T/bin/gradle8 --version 2>/dev/null | grep -m1 '^Gradle ' | cut -d' ' -f2); "
            + "echo JV=$(awk -F= '/^JAVA_VERSION=/{gsub(/\"/,\"\");print $2}' $T/jvm/release 2>/dev/null)";
        Chain.Res r = Chain.sh(sc, 40000L);
        String g1 = "", g2 = "", jv = "";
        String[] ls = (r.out == null ? "" : r.out).split("\n");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.startsWith("G1=")) g1 = s.substring(3).trim();
            else if (s.startsWith("G2=")) g2 = s.substring(3).trim();
            else if (s.startsWith("JV=")) jv = s.substring(3).trim();
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Gradle ").append(g1.length() > 0 ? g1 : "?").append("／");
        sb.append("Gradle ").append(g2.length() > 0 ? g2 : "?").append("（二档）／");
        sb.append("JDK ").append(jv.length() > 0 ? jv : "?").append("／");
        sb.append("platform 37＋36／build-tools 36");
        return sb.toString();
    }

    // ═══════════════════════ 进度 ═══════════════════════

    // 12-03：构建环境八件串行，整批一把尺子；进度走独立通知（1700），不再挤岛。
    static DlNotif.S envS = null;
    static long sEnvTotal = 0L, sEnvBase = 0L;

    static void envStart(Context c, long total) {
        sEnvBase = 0L;
        sLastAt = 0L; sLastDone = 0L; sSpeed = 0;
        sEnvTotal = Math.max(0L, total);
        envS = DlNotif.begin(c, DlNotif.ID_ENV, Words.NT_ENV_T, sEnvTotal, Chain.TMP);
    }

    /** 一件收尾（成没成都算），把字节数计进已完成。 */
    static void envItem(long bytes) { sEnvBase += Math.max(0L, bytes); }

    static void envEnd(Context c, boolean ok, String line) {
        DlNotif.S s = envS;
        envS = null;
        if (s != null) DlNotif.end(c, s, ok, line);
    }

    static void prog(Context c, String label, long done, long total, long t0) {
        try {
            long ms = Math.max(1L, System.currentTimeMillis() - t0);
            long kb = done * 1000L / ms / 1024L;
            int pct = total > 0 ? (int) (done * 100L / total) : 0;
            String s = label + "|" + pct + "|" + kb + "|" + (done / 1048576L) + "|" + (total / 1048576L);
            File f = new File(Home.get(c), "env.progress");
            FileOutputStream o = new FileOutputStream(f);
            o.write(s.getBytes("UTF-8"));
            o.close();
            sampleSpeed(sEnvBase + done);
            state(c, "downloading", sIdx, sN, label, sEnvBase + done, sEnvTotal > 0 ? sEnvTotal : total);
            try { DlNotif.tick(c, envS, sEnvBase + done, sEnvTotal, label); } catch (Throwable t2) { }
        } catch (Throwable t) { }
    }

    static String[] prog(Context c) {
        try {
            File f = new File(Home.get(c), "env.progress");
            if (!f.isFile()) return null;
            if (System.currentTimeMillis() - f.lastModified() > 30000L) return null;
            byte[] b = new byte[(int) f.length()];
            FileInputStream fi = new FileInputStream(f);
            int off = 0, n;
            while (off < b.length && (n = fi.read(b, off, b.length - off)) > 0) off += n;
            fi.close();
            String s = new String(b, 0, off, "UTF-8").trim();
            String[] p = s.split("\\|");
            return p.length >= 5 ? p : null;
        } catch (Throwable t) { return null; }
    }

    // ═══════════════════════ 界面用：状态文件（高级页 0.9 秒拉一次） ═══════════════════════
    // 工具面读 env.progress，界面读 env.state；两个文件写同一件事，谁也不动谁的格式。

    static volatile int sIdx = 0, sN = 0;
    static volatile String sLabel = "";
    static long sLastAt = 0L, sLastDone = 0L;
    static double sSpeed = 0;

    static File stateFile(Context c) { return new File(Home.get(c), "env.state"); }

    static void item(int idx, int n, String label) {
        sIdx = idx; sN = n; sLabel = label == null ? "" : label;
        sLastAt = 0L; sLastDone = 0L; sSpeed = 0;   // 换件了，速度重新量
    }

    /** 只有真拿到网络字节的地方调（prog）；本地拷进来的件不进速度。 */
    static void sampleSpeed(long done) {
        long now = System.currentTimeMillis();
        if (sLastAt <= 0L) { sLastAt = now; sLastDone = done; return; }
        long dt = now - sLastAt;
        if (dt < 400L) return;            // 快网下 prog 每 1 MB 就调一次，攒够 400 毫秒再量
        long dd = done - sLastDone;
        if (dd > 0) {
            double v = dd * 1000.0 / dt;
            sSpeed = sSpeed <= 0 ? v : sSpeed * 0.6 + v * 0.4;
        }
        sLastAt = now;
        sLastDone = done;
    }

    static long baseBytes() { return sEnvBase; }
    static long totalBytes() { return sEnvTotal; }

    /** 采样一次速度，再把整批状态摊到文件上；界面只读文件，不碰静态量。 */
    static void state(Context c, String phase, int idx, int n, String label, long done, long total) {
        if (!"downloading".equals(phase)) { sSpeed = 0; sLastAt = 0L; sLastDone = 0L; }
        writeState(c, phase, idx, n, label, done, total, (long) sSpeed);
    }

    static void writeState(Context c, String phase, int idx, int n, String label, long done, long total, long speed) {
        StringBuilder sb = new StringBuilder();
        sb.append("phase=").append(phase).append('\n');
        sb.append("i=").append(idx).append('\n');
        sb.append("n=").append(n).append('\n');
        sb.append("label=").append(label == null ? "" : label.replace('\n', ' ')).append('\n');
        sb.append("done=").append(done).append('\n');
        sb.append("total=").append(total).append('\n');
        sb.append("speed=").append(speed).append('\n');
        sb.append("at=").append(System.currentTimeMillis()).append('\n');
        try {
            File f = stateFile(c);
            File t = new File(f.getAbsolutePath() + ".t");
            FileOutputStream o = new FileOutputStream(t);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            t.renameTo(f);
        } catch (Throwable x) { }
    }

    /** 读回上面那一份；没有就回空表。 */
    static Map<String, String> stateOf(Context c) {
        java.util.HashMap<String, String> m = new java.util.HashMap<String, String>();
        try {
            File f = stateFile(c);
            if (!f.isFile()) return m;
            byte[] b = new byte[(int) Math.min(4096L, f.length())];
            FileInputStream in = new FileInputStream(f);
            int off = 0, n;
            while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
            in.close();
            String[] ls = new String(b, 0, off, "UTF-8").split("\n");
            for (int i = 0; i < ls.length; i++) {
                int p = ls[i].indexOf('=');
                if (p > 0) m.put(ls[i].substring(0, p), ls[i].substring(p + 1));
            }
        } catch (Throwable t) { }
        return m;
    }

    /** 便宜的就位判据：只看文件在不在，不跑 --version（那是 verLine 的事）。 */
    static boolean deployed(File root) {
        try {
            Map<String, Integer> h = Chain.probeFlags(root);
            return Chain.g(h, "L1") == 1 && Chain.g(h, "L2") == 1 && Chain.g(h, "T1") == 1
                && Chain.g(h, "B1") == 1 && Chain.g(h, "P2") == 1 && Chain.g(h, "P3T") == 1
                && Chain.g(h, "R1") == 1 && Chain.g(h, "R2") == 1;
        } catch (Throwable t) { return false; }
    }

    // 界面那两颗键：跑在界面起的线程里，全程同步；口径与 gradle 工具一致（下＝只取料，装＝落位＋部署）。

    public static String downloadNow(Context c, JSONObject a) {
        File root = Chain.root(c, a);
        if (Chain.BUSY) return String.format(Locale.ROOT, Words.ENV_BUSY_FMT,
            Long.valueOf((System.currentTimeMillis() - Chain.BUSY_AT) / 1000L));
        try {
            Chain.downloadSync(c, a, root);
            return "";
        } catch (Throwable t) {
            return String.valueOf(t);
        }
    }

    public static String installNow(Context c, JSONObject a) {
        File root = Chain.root(c, a);
        if (Chain.BUSY) return String.format(Locale.ROOT, Words.ENV_BUSY_FMT,
            Long.valueOf((System.currentTimeMillis() - Chain.BUSY_AT) / 1000L));
        String r = Chain.installSync(c, a, root);
        if (r.length() > 0) return r;
        state(c, "deploying", 1, 1, Words.ENV_DEPLOY_LABEL, 1L, 1L);
        String lack = deploy(c, root);
        if (lack.length() == 0) { writeState(c, "ready", 1, 1, "", 1L, 1L, 0L); return ""; }
        writeState(c, "partial", 0, 0, lack.trim(), 0L, 0L, 0L);
        return lack;
    }

    // ═══════════════════════ 小工具 ═══════════════════════

    static String write(String path, String body, boolean exec) {
        String b = Chain.b64(body);
        String cmd = "printf '%s' '" + b + "' | base64 -d > " + Chain.q(path)
            + (exec ? " && chmod 755 " + Chain.q(path) : "");
        Chain.Res r = Chain.sh(cmd, 15000L);
        return r.ok ? "" : (r.err == null ? "" : r.err);
    }

    static long szKb(File f) {
        String sc = "du -sk " + Chain.q(f.getAbsolutePath()) + " 2>/dev/null | cut -f1";
        Chain.Res r = Chain.sh(sc, 15000L);
        try { return Long.parseLong(r.out.trim()); } catch (Throwable t) { return 0L; }
    }
}

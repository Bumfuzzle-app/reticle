package app.reticle;

import android.content.Context;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * chain 工具后端，2026-11-13 立，二期第 2 步「装得上」。
 *
 * 【是什么】把工具链的「料仓」与「运行时」做成产品里的一条命令。
 *   料仓  /sdcard/Reticle/chain    纯数据，大件都在这儿，可备份可迁移，616 MB 只存一份
 *   运行时 /data/local/tmp/reticle  能执行的二进制，/sdcard 连 dlopen 都拒，带机器码的必须落这儿
 *   软链  把运行时里的几个大件指回料仓，两边不合计
 *
 * 【边界】只管工具链六件的源与 sha256；工程 dependencies 里的 jar 与 aar 是无限集合，不归这里。
 *         没有登记 sha256 的件一律不装，认 sha 不认来源（本地下载好传过来也算数）。
 *
 * 【身份】写 /data/local/tmp、建软链、chmod 一律走 shxRun（uid 2000）。
 *         App 自己拷，属主是 u0_aXXX、权限 0600，shell 读不了，所以不降级、不兜底。
 *
 * 【动作】info 只读盘点，install 装料，verify 自检，backup 打 chain.tar。
 */
public class Chain {

    /** 运行时根，产品位写死，GradleProbe 也认这一个。 */
    public static final String TMP = "/data/local/tmp/reticle";
    /** 持久缓存。三包各用自己运行目录下这一份（副包 sed 会改写路径），重启不丢。 */
    public static final String CACHE = "/sdcard/Reticle/gradle-home";

    /** 缓存一行：路径、大小、能不能写。只读，不建目录。 */
    static String cacheLine() {
        String H = CACHE;
        String cmd = "if [ -d " + q(H) + " ]; then echo D1; echo K$(du -sk " + q(H)
            + " 2>/dev/null | cut -f1); [ -w " + q(H) + " ] && echo W1 || echo W0; else echo D0; fi";
        Res r = sh(cmd, 15000L);
        boolean has = false;
        boolean w = false;
        long kb = 0L;
        String[] ls = r.out.split("\\n");
        for (int i = 0; i < ls.length; i++) {
            String s = ls[i].trim();
            if (s.equals("D1")) has = true;
            else if (s.equals("W1")) w = true;
            else if (s.startsWith("K")) {
                try { kb = Long.parseLong(s.substring(1).trim()); } catch (Throwable t) { }
            }
        }
        String size = kb > 0 ? String.format(Locale.ROOT, Words.RC_CACHE_SIZE, Long.valueOf(kb / 1024L)) : Words.RC_CACHE_UNKNOWN;
        String st = !has ? Words.RC_CACHE_NEW : (w ? Words.RC_CACHE_OK : Words.RC_CACHE_RO);
        return String.format(Locale.ROOT, Words.RC_CACHE_ROW, H, size, st);
    }

    /** 装料是长活，同一时刻只放一条，另起一条只排队不满意。 */
    static volatile boolean BUSY = false;
    static long BUSY_AT = 0L;
    /** 12-03：界面那颗停止键。取料每读一块看一次，停了留着 .part 下次续。 */
    static volatile boolean STOP = false;

    /** 一件料。urls 按序试，空数组表示没有内置源；sha 为空按规矩不装。 */
    static final class It {
        final String key, label, name, sha;
        final String[] urls, local;
        final long bytes;
        It(String k, String l, long b, String s, String n, String[] u, String[] lo) {
            key = k; label = l; bytes = b; sha = s; name = n; urls = u; local = lo;
        }
    }

    /** 自托管件挂在本仓 release chain-v1。代理放前面，实测直连 37 KB/s，走代理 390 KB/s。 */
    static final String GH_REL = "https://github.com/Bumfuzzle-app/reticle/releases/download/chain-v1/";
    static final String GH_PROXY = "https://gh-proxy.com/";
    static final String JDK_UP = GH_REL + "jdk21.tgz";
    static final String SYS_UP = GH_REL + "syslib.tar";

    /** 八件。sha256 是本机实测值，Google 那几件另与官方清单的 sha1 对过。urls 按序试，不成换下一个。 */
    static final It[] ALL = {
        new It("jdk",    "JDK 21.0.12",    147326777L,
            "8f58bb43331a0f0f87d11041fc502a48369d86e898be9759253ae79257fabaf0",
            "jdk21.tgz", new String[]{GH_PROXY + JDK_UP, JDK_UP},
            new String[]{"/sdcard/wk/jvm/jdk21.tgz"}),
        new It("syslib", "JVM 胶水 4 件",  803416L,
            "e6eed44f37879442d0b4a61a54e000b66385fc6ae4fc15f46132a4dd7cb2d05c",
            "syslib.tar", new String[]{GH_PROXY + SYS_UP, SYS_UP},
            new String[]{"/sdcard/wk/jvm/syslib"}),
        new It("gradle", "Gradle 9.9.1",   134921139L,
            "d8a18a7a841dd5df825d35a685fad6f2d7f12ac0c280e57b67c27b4a520ba228",
            "gradle-9.9.1-bin.zip",
            new String[]{"https://mirrors.cloud.tencent.com/gradle/gradle-9.9.1-bin.zip",
                         "https://mirrors.huaweicloud.com/gradle/gradle-9.9.1-bin.zip"},
            new String[]{"/sdcard/wk/gradle/dl/gradle-9.9.1-bin.zip"}),
        new It("plat",   "platform 37",     68094624L,
            "17af98ec1427a1fed9ea278184aba71e53b87eca103655602f9fc64ef11ea4d3",
            "platform-37.2_r02.zip",
            new String[]{"https://dl.google.com/android/repository/platform-37.2_r02.zip"},
            new String[]{"/sdcard/wk/gradle/dl/plat37.zip"}),
        new It("bt",     "build-tools 36",  63737259L,
            "5d9ac77fb6ff43d9da518a337b4fcf8f9097113df531d99ccefe80ef7ce8250b",
            "build-tools_r36_linux.zip",
            new String[]{"https://dl.google.com/android/repository/build-tools_r36_linux.zip"},
            new String[]{"/sdcard/wk/gradle/dl/bt.zip"}),
        new It("ptools", "platform-tools",   8782050L,
            "c2db48c373aa7e2c1a21d99ab2ba382c93a5747ee7c572061228b5a361991dbc",
            "platform-tools.tgz", new String[]{},
            new String[]{"/sdcard/wk/gradle/dl/platform-tools.tgz"}),
        new It("gradle8", "Gradle 8.14",  137391539L,
            "61ad310d3c7d3e5da131b76bbf22b5a4c0786e9d892dae8c1658d4b484de3caa",
            "gradle-8.14-bin.zip",
            new String[]{"https://mirrors.cloud.tencent.com/gradle/gradle-8.14-bin.zip",
                         "https://mirrors.huaweicloud.com/gradle/gradle-8.14-bin.zip"},
            new String[]{"/sdcard/wk/gradle/dl/gradle-8.14-bin.zip"}),
        new It("plat36", "platform 36",    65878410L,
            "37607369a28c5b640b3a7998868d45898ebcb777565a0e85f9acf36f29631d2e",
            "platform-36_r02.zip",
            new String[]{"https://dl.google.com/android/repository/platform-36_r02.zip"},
            new String[]{"/sdcard/wk/gradle/dl/plat36.zip"}),
    };

    /** syslib 四件，文件名与 sha256 一对一钉死（1.2 MB，出自 Termux 库，无公开源）。 */
    static final String[][] SYSLIB = {
        {"libandroid-shmem.so", "84475798e07c8174dbbfaec70a827fdb02f19ffa69a589380c13e7507fd0e731"},
        {"libandroid-spawn.so", "a119e73710fd6dc3bb85dc58df48a9262fa5cb3318c153b9b75c1c3b23fc0e10"},
        {"libiconv.so",         "aa51a75a69449e02f7712635148b280167dcbda9433f1d16de5c931432b05b01"},
        {"libz.so.1",           "c47748ed4b6ca6a2ecd664bab04795f3493956ab1f5cddc4ba0efa737ef3b711"},
    };

    /**
     * 平台的 package.xml。官方 platform zip 里压根没有这个文件，是 sdkmanager 装的时候才生成的。
     * 少了它 AGP 不认「已装」，会自己再下一份 167 MB 装成 android-37.0-2（2026-11-13 18:40 实测；
     * 上一轮 13:36 的「出包回归绿」底下其实也在偷偷下）。这条 844 字节只写 path／api-level／revision，
     * AGP 就认。验证：补上后三次全量重编全绿，一次 Installing 都没有，完整原件见 tmp/package.xml.bak。
     */
    static final String PKG_XML_B64 = "PD94bWwgdmVyc2lvbj0iMS4wIiBlbmNvZGluZz0iVVRGLTgiIHN0YW5kYWxvbmU9InllcyI/Pgo8bnMyOnJlcG9zaXRvcnkgeG1sbnM6bnMyPSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9yZXBvc2l0b3J5L2FuZHJvaWQvY29tbW9uLzAyIgogeG1sbnM6bnM2PSJodHRwOi8vc2NoZW1hcy5hbmRyb2lkLmNvbS9zZGsvYW5kcm9pZC9yZXBvL3JlcG9zaXRvcnkyLzA0Ij4KICA8bGljZW5zZSBpZD0iYW5kcm9pZC1zZGstbGljZW5zZSIgdHlwZT0idGV4dCI+YW5kcm9pZC1zZGstbGljZW5zZTwvbGljZW5zZT4KICA8bG9jYWxQYWNrYWdlIHBhdGg9InBsYXRmb3JtczthbmRyb2lkLTM3LjAiIG9ic29sZXRlPSJmYWxzZSI+CiAgICA8dHlwZS1kZXRhaWxzIHhtbG5zOnhzaT0iaHR0cDovL3d3dy53My5vcmcvMjAwMS9YTUxTY2hlbWEtaW5zdGFuY2UiIHhzaTp0eXBlPSJuczY6cGxhdGZvcm1EZXRhaWxzVHlwZSI+CiAgICAgIDxhcGktbGV2ZWw+MzcuMDwvYXBpLWxldmVsPgogICAgICA8Y29kZW5hbWU+PC9jb2RlbmFtZT4KICAgICAgPGV4dGVuc2lvbi1sZXZlbD4yMjwvZXh0ZW5zaW9uLWxldmVsPgogICAgICA8YmFzZS1leHRlbnNpb24+dHJ1ZTwvYmFzZS1leHRlbnNpb24+CiAgICAgIDxsYXlvdXRsaWIgYXBpPSIxNSIvPgogICAgPC90eXBlLWRldGFpbHM+CiAgICA8cmV2aXNpb24+PG1ham9yPjI8L21ham9yPjwvcmV2aXNpb24+CiAgICA8ZGlzcGxheS1uYW1lPkFuZHJvaWQgU0RLIFBsYXRmb3JtIDM3LjA8L2Rpc3BsYXktbmFtZT4KICAgIDx1c2VzLWxpY2Vuc2UgcmVmPSJhbmRyb2lkLXNkay1saWNlbnNlIi8+CiAgPC9sb2NhbFBhY2thZ2U+CjwvbnMyOnJlcG9zaXRvcnk+Cg==";
    /** 一次装齐两个套餐：一档 Gradle 9.9.1＋platform 37，二档 Gradle 8.14＋platform 36。
     *  2026-12-03 起 basic 就是全集，arch2 那个单独口子撤了。 */
    static final String[] BASIC = {"jdk", "syslib", "gradle", "plat", "bt", "ptools", "gradle8", "plat36"};

    /** 第二档（AGP 8.x 线）：Gradle 8.14 加 platform 36。单列，不进 basic，一档用户不受影响。 */
    static final String[] ARCH2 = {"gradle8", "plat36"};

    // ═══════════════════════ 入口 ═══════════════════════

    public static String run(Context c, JSONObject a) {
        String act = a.optString("action", "status").trim().toLowerCase(Locale.ROOT);
        if (act.length() == 0) act = "status";
        File root = root(c, a);
        try {
            if (act.equals("install") || act.equals("装")) return install(c, a, root);
            if (act.equals("status") || act.equals("状态") || act.equals("info") || act.equals("查")) return status(c, root);
            return String.format(Locale.ROOT, Words.RC_ACT_GONE, act);
        } catch (Throwable t) {
            return String.format(Locale.ROOT, Words.RC_ERR_STEP, "chain " + act, -1, String.valueOf(t));
        }
    }

    /**
     * 料仓是全机一份的设备级资源（616 MB），不按包名分裂；运行期数据才各包各的。
     * 主包自己的就是 /sdcard/Reticle/chain；副包与岛包没自己的料仓时认这一份。
     * 判存在一律走 shell：App 身份 stat 不到属主 u0_a0、770 的目录，会假阴性（见交接 §9.9）。
     */
    static File root(Context c, JSONObject a) {
        String d = a.optString("dir", "").trim();
        if (d.length() > 0) return new File(d);
        String cfg = "";
        try { cfg = BuildRunner.conf(c, "CHAIN_DIR"); } catch (Throwable t) { }
        if (cfg != null && cfg.trim().length() > 0) return new File(cfg.trim());
        File home = Home.get(c);
        File own = new File(home, "chain");
        File parent = home.getParentFile();
        File shared = new File(new File(parent == null ? new File("/sdcard") : parent, "Reticle"), "chain");
        if (own.getAbsolutePath().equals(shared.getAbsolutePath())) return own;
        Res r = sh("h(){ [ -d $1/jvm ] || [ -d $1/gradle ] || [ -d $1/sdk ]; }; "
                 + "if h " + q(own.getAbsolutePath()) + "; then echo own; "
                 + "elif h " + q(shared.getAbsolutePath()) + "; then echo shared; else echo own; fi", 8000L);
        return r.out.indexOf("shared") >= 0 ? shared : own;
    }
    // ═══════════════════════ 查 ═══════════════════════

    /** 只读盘点：料仓、运行时、各件齐不齐、占多少。 */
    static String info(File root) { return info(root, null); }

    static String info(File root, int[] missOut) {
        String C = root.getAbsolutePath();
        String T = TMP;
        StringBuilder sc = new StringBuilder();
        sc.append("C=").append(q(C)).append("; T=").append(q(T)).append("; ");
        sc.append("p(){ if [ -e $1 ]; then echo P\\|$2\\|1\\|$(du -sk $1 2>/dev/null | cut -f1); else echo P\\|$2\\|0\\|0; fi; }; ");
        sc.append("p $C/jvm/lib/modules M1; p $C/jvm/lib/ct.sym M2; p $C/jvm/jmods M3; p $T/jvm/bin/java T1; ");
        sc.append("p $T/lib/libiconv.so S1; p $T/lib/libz.so.1 S2; ");
        sc.append("p $C/gradle/lib G1; p $C/sdk/platforms/android-37.0 P1; p $T/sdk/platforms/android-37.0 P2; ");
        sc.append("p $T/sdk/build-tools/36.0.0/aapt2 B1; p $T/sdk/platform-tools/adb X1; p $T/bin/gradle L1; p $T/bin/aapt2 L2; ");
        sc.append("p $C/gradle8/lib G2; p $C/sdk/platforms/android-36 P36; p $T/sdk/platforms/android-36 P3T; ");
        sc.append("echo S\\|CHAIN\\|$([ -d $C ] && du -sk $C | cut -f1 || echo 0); ");
        sc.append("echo S\\|TMP\\|$([ -d $T ] && du -sk $T | cut -f1 || echo 0); ");
        sc.append("echo S\\|FREE\\|$(df -k /storage/emulated/0 | tail -1 | tr -s ' ' ' ' | cut -d' ' -f4)");

        Res r = sh(sc.toString(), 25000L);
        Map<String, Long> kb = new LinkedHashMap<String, Long>();
        Map<String, Integer> has = new LinkedHashMap<String, Integer>();
        if (r.out.length() > 0) {
            String[] lines = r.out.split("\n");
            for (int i = 0; i < lines.length; i++) {
                String ln = lines[i].trim();
                if (ln.length() == 0) continue;
                String[] f = ln.split("\\|");
                if (f.length < 3) continue;
                if ("P".equals(f[0])) {
                    has.put(f[1], Integer.valueOf((int) atoi(f[2])));
                    kb.put(f[1], Long.valueOf(f.length > 3 ? atoi(f[3]) : 0L));
                } else if ("S".equals(f[0])) {
                    kb.put(f[1], Long.valueOf(atoi(f[2])));
                }
            }
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.RC_HEAD, C, T));
        long free = kb.containsKey("FREE") ? kb.get("FREE").longValue() : 0L;
        if (free > 0) sb.append(String.format(Locale.ROOT, Words.RC_FREE, Long.valueOf(free / 1024)));

        int missing = 0;
        StringBuilder missNames = new StringBuilder();
        for (int i = 0; i < ALL.length; i++) {
            It it = ALL[i];
            int st = state(it, has);
            if (st != 2) {
                missing++;
                if (missNames.length() > 0) missNames.append("、");
                missNames.append(it.key);
            }
            sb.append(String.format(Locale.ROOT, Words.RC_TABLE,
                st == 2 ? Words.RC_OK : (st == 1 ? Words.RC_HALF : Words.RC_NO),
                it.key, it.label, detail(it, has, kb)));
        }

        int lb = g(has, "L1") + g(has, "L2");
        sb.append(String.format(Locale.ROOT, Words.RC_TABLE,
            lb == 2 ? Words.RC_OK : (lb == 1 ? Words.RC_HALF : Words.RC_NO),
            "bin", Words.RC_LAB_BIN, lb == 2 ? Words.RC_D_BIN_OK : Words.RC_D_BIN_NO));
        if (lb < 2) { missing++; if (missNames.length() > 0) missNames.append("、"); missNames.append("bin"); }
        sb.append(String.format(Locale.ROOT, Words.RC_SUM,
            Long.valueOf(kb.containsKey("CHAIN") ? kb.get("CHAIN").longValue() / 1024 : 0),
            Long.valueOf(kb.containsKey("TMP") ? kb.get("TMP").longValue() / 1024 : 0)));
        sb.append(cacheLine());
        if (missing == 0) sb.append(Words.RC_JUDGE_OK);
        else sb.append(String.format(Locale.ROOT, Words.RC_JUDGE_MISS, Integer.valueOf(missing), missNames.toString()));
        if (missing > 0) sb.append(Words.RC_INFO_NEED);
        if (missOut != null && missOut.length > 0) missOut[0] = missing;
        return sb.toString();
    }


    /**
     * 进度与体检合一处（2026-11-16 起 info／need／log／verify 并进来）。
     * 只读：盘点 ＋ 后台装的进度 ＋ 缺件时的下一步与镜像建议。
     */
    static String status(Context c, File root) {
        int[] miss = new int[1];
        StringBuilder sb = new StringBuilder(info(root, miss));
        if (BUSY) {
            sb.append(String.format(Locale.ROOT, Words.RC_ST_RUNNING,
                Long.valueOf((System.currentTimeMillis() - BUSY_AT) / 1000)));
        } else {
            sb.append(Words.RC_ST_IDLE);
        }
        sb.append(String.format(Locale.ROOT, Words.RC_ST_INBOX, new File(root.getAbsolutePath(), ".inbox").getAbsolutePath()));
        if (miss[0] > 0) sb.append(Words.RC_ST_NEXT);
        String tail = logTail(c);
        if (tail != null && tail.indexOf(Words.RC_LOG_NONE) < 0) {
            String[] l = tail.split("\n");
            int from = Math.max(0, l.length - 4);
            sb.append(Words.RC_ST_LOG);
            for (int i = from; i < l.length; i++) {
                if (l[i].trim().length() == 0) continue;
                sb.append("  ").append(l[i]).append("\n");
            }
        }
        return sb.toString();
    }
    // ═══════════════════════ 缺料单 ═══════════════════════

    /** 只读：缺什么、多大、什么指纹、去哪拿、怎么换源。装之前先看这张单子。 */
    static String need(File root) {
        String C = root.getAbsolutePath();
        Map<String, Integer> has = probeFlags(root);
        List<It> miss = new ArrayList<It>();
        long total = 0L;
        for (int i = 0; i < ALL.length; i++) {
            It it = ALL[i];
            if (state(it, has) == 2) continue;
            miss.add(it);
            total += it.bytes;
        }
        if (miss.size() == 0) return Words.RC_NEED_OK;
        StringBuilder sb = new StringBuilder();
        if (miss.size() > 0) sb.append(String.format(Locale.ROOT, Words.RC_NEED_HEAD,
            Integer.valueOf(miss.size()), Long.valueOf(total / 1048576L)));
        for (int i = 0; i < miss.size(); i++) {
            It it = miss.get(i);
            String size = it.bytes > 0 ? (it.bytes + " B") : Words.RC_NEED_MULTI;
            String sha = it.sha.length() >= 16 ? it.sha.substring(0, 16) : Words.RC_NEED_MULTI;
            String url = it.urls.length == 0 ? Words.RC_NEED_NOSRC
                : (it.urls.length == 1 ? it.urls[0]
                   : String.format(Locale.ROOT, Words.RC_NEED_NSRC, Integer.valueOf(it.urls.length)));
            sb.append(String.format(Locale.ROOT, Words.RC_NEED_ROW, it.label, it.key, size, sha, url));
            if (it.key.equals("syslib")) sb.append(Words.RC_NEED_SYS);
            for (int j = 0; j < it.local.length; j++) {
                if (new File(it.local[j]).exists()) {
                    sb.append(String.format(Locale.ROOT, Words.RC_NEED_LOCAL, it.local[j]));
                    break;
                }
            }
        }
        sb.append(String.format(Locale.ROOT, Words.RC_NEED_HINT, new File(C, ".inbox").getAbsolutePath()));
        return sb.toString();
    }

    static int state(It it, Map<String, Integer> has) {
        if (it.key.equals("gradle8")) return g(has, "G2") == 1 ? 2 : 0;
        if (it.key.equals("plat36")) { int a = g(has, "P36"), b = g(has, "P3T"); return (a == 1 && b == 1) ? 2 : ((a + b) == 0 ? 0 : 1); }
        if (it.key.equals("jdk")) {
            int a = g(has, "M1") + g(has, "M2") + g(has, "M3");
            int b = g(has, "T1");
            if (a == 3 && b == 1) return 2;
            return (a + b) == 0 ? 0 : 1;
        }
        if (it.key.equals("syslib")) {
            int a = g(has, "S1") + g(has, "S2");
            return a == 2 ? 2 : (a == 0 ? 0 : 1);
        }
        if (it.key.equals("gradle")) return g(has, "G1") == 1 ? 2 : 0;
        if (it.key.equals("plat")) { int a = g(has, "P1"), b = g(has, "P2"); return (a == 1 && b == 1) ? 2 : ((a + b) == 0 ? 0 : 1); }
        if (it.key.equals("bt")) return g(has, "B1") == 1 ? 2 : 0;
        if (it.key.equals("ptools")) return g(has, "X1") == 1 ? 2 : 0;
        return 0;
    }

    static String detail(It it, Map<String, Integer> has, Map<String, Long> kb) {
        if (it.key.equals("gradle8")) return "料仓 " + mb(kb, "G2") + " MB";
        if (it.key.equals("plat36")) return "料仓 " + mb(kb, "P36") + " MB，运行时走软链";
        StringBuilder sb = new StringBuilder();
        if (it.key.equals("jdk")) {
            sb.append("料仓 ").append(mb(kb, "M1") + mb(kb, "M2") + mb(kb, "M3")).append(" MB")
              .append(Words.RC_SEP2).append("运行时 ").append(g(has, "T1") == 1 ? "有" : "无");
        } else if (it.key.equals("syslib")) {
            sb.append(g(has, "S1") == 1 ? "已在运行时" : "缺，JDK 跑不起来");
        } else if (it.key.equals("gradle")) {
            sb.append("料仓 ").append(mb(kb, "G1")).append(" MB");
        } else if (it.key.equals("plat")) {
            sb.append("料仓 ").append(mb(kb, "P1")).append(" MB，运行时走软链");
        } else if (it.key.equals("bt")) {
            sb.append("运行时 ").append(mb(kb, "B1") > 0 ? "有" : "无").append("，可执行必须落 tmp");
        } else if (it.key.equals("ptools")) {
            sb.append(g(has, "X1") == 1 ? "在" : "缺，联网构建时 AGP 会自己补装");
        }
        return sb.toString();
    }

    // ═══════════════════════ 装 ═══════════════════════

    /** 装：只做校验与排队，真活在后台线程，因为单条请求有 60 秒硬上限。 */
    static String install(Context c, JSONObject a, File root) {
        String name = a.optString("name", "basic").trim().toLowerCase(Locale.ROOT);
        if (name.length() == 0) name = "basic";
        boolean dry = a.optInt("dry", 0) == 1;

        List<It> todo = new ArrayList<It>();
        boolean all = name.equals("basic") || name.equals("all") || name.equals("全部");
        if (all) {
            for (int i = 0; i < BASIC.length; i++) {
                It it = find(BASIC[i]);
                if (it != null) todo.add(it);
            }
        } else {
            It one = find(name);
            if (one == null) return String.format(Locale.ROOT, Words.RC_BAD_NAME, name);
            todo.add(one);
        }
        if (!rikka.shizuku.Shizuku.pingBinder()) return Words.RC_ERR_SHX;

        if (dry) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < todo.size(); i++) sb.append(String.format(Locale.ROOT, Words.RC_INST_DRY, todo.get(i).label));
            return sb.toString();
        }
        if (BUSY) {
            return String.format(Locale.ROOT, Words.RC_BUSY,
                Long.valueOf((System.currentTimeMillis() - BUSY_AT) / 1000));
        }

        StringBuilder plan = new StringBuilder();
        for (int i = 0; i < todo.size(); i++) {
            if (plan.length() > 0) plan.append("、");
            plan.append(todo.get(i).label);
        }
        BUSY = true;
        BUSY_AT = System.currentTimeMillis();
        // 12-03：只把「真缺的」算进分母，已就位的别再挂 600 MB 上去
        long envBytes = 0L;
        Map<String, Integer> has0 = probeFlags(root);
        for (int i = 0; i < todo.size(); i++) {
            It it = todo.get(i);
            if (all && state(it, has0) == 2) continue;
            envBytes += Math.max(0L, it.bytes);
        }
        Env.envStart(c, envBytes);
        final Context ac = c.getApplicationContext();
        final JSONObject fa = a;
        final File fr = root;
        final List<It> fj = todo;
        final boolean fskip = all;
        try {
            new Thread(new Runnable() {
                public void run() {
                    try { runInstall(ac, fa, fr, fj, fskip); }
                    catch (Throwable t) { logf(ac, "！炸了：" + t); Env.envEnd(ac, false, String.valueOf(t)); }
                    finally { BUSY = false; }
                }
            }).start();
        } catch (Throwable t) {
            BUSY = false;
            Env.envEnd(c, false, String.valueOf(t));
            return String.format(Locale.ROOT, Words.RC_ERR_STEP, "起线程", Integer.valueOf(-1), String.valueOf(t));
        }
        return String.format(Locale.ROOT, Words.RC_INST_START, plan.toString());
    }

    /** 后台真干活：逐件取料、校验、解压落位，全程写日志；一件失败就停，不硬来。 */
    static void runInstall(Context c, JSONObject a, File root, List<It> todo, boolean skipReady) {
        String C = root.getAbsolutePath();
        logf(c, "── 开始，料仓 " + C);
        Map<String, Integer> has = probeFlags(root);
        int failed = 0;
        StringBuilder why = new StringBuilder();
        for (int i = 0; i < todo.size(); i++) {
            It it = todo.get(i);
            Env.item(i + 1, todo.size(), it.label);
            Env.state(c, "installing", i + 1, todo.size(), it.label, Env.baseBytes(), Env.totalBytes());
            if (skipReady && state(it, has) == 2) { logf(c, "· " + it.label + " 已就位，跳过"); Env.envItem(it.bytes); continue; }
            String src = resolve(c, it, a, root);
            if (src.length() == 0) {
                if (it.urls.length == 0) { logf(c, "· " + it.label + " 没有内置源，先跳过，不影响构建"); Env.envItem(it.bytes); continue; }
                StringBuilder nb = new StringBuilder(String.format(Locale.ROOT, Words.RC_ERR_NOSRC, it.label));
                nb.append(inboxNote(it, root));
                nb.append(String.format(Locale.ROOT, Words.RC_ERR_SRC_HINT, new File(root, ".inbox").getAbsolutePath()));
                logf(c, nb.toString());
                logf(c, "· 这件先跳过，继续装后面的");
                failed++;
                if (why.length() > 0) why.append("、");
                why.append(it.label).append("（没料）");
                Env.envItem(it.bytes);
                continue;
            }
            if (src.indexOf("/.inbox/") >= 0) logf(c, String.format(Locale.ROOT, Words.RC_INBOX_HIT, it.label));
            String bad = checkSrc(c, it, src, root);
            if (bad.length() > 0) {
                logf(c, bad.replace("\n", " ").trim());
                logf(c, "· 这件先跳过，继续装后面的");
                failed++;
                if (why.length() > 0) why.append("、");
                why.append(it.label).append("（指纹不对）");
                Env.envItem(it.bytes);
                continue;
            }
            logf(c, "取料好 " + it.label + " ← " + src);
            long t0 = System.currentTimeMillis();
            Res r = sh(script(it.key, C, src), timeout(it.key));
            long sec = (System.currentTimeMillis() - t0) / 1000;
            if (!r.ok || r.exit != 0) {
                logf(c, "！" + it.label + " 失败 exit=" + r.exit + "：" + last(r.out + "\n" + r.err));
                logf(c, "· 这件先跳过，继续装后面的");
                failed++;
                if (why.length() > 0) why.append("、");
                why.append(it.label).append("（装失败）");
                Env.envItem(it.bytes);
                continue;
            }
            logf(c, "✓ " + it.label + " 好了，" + sec + " 秒");
            Env.envItem(it.bytes);
            has = probeFlags(root);
        }
        logf(c, binSteps(c, root));
        if (failed > 0) logf(c, String.format(Locale.ROOT, Words.RC_INST_PART, Integer.valueOf(failed), why.toString()));
        else logf(c, Words.RC_INST_END.replace("\n", ""));
        logf(c, verify(root));
        Env.envEnd(c, failed == 0, failed == 0 ? Words.NT_ENV_DONE_T
                : String.format(Locale.ROOT, Words.NT_ENV_PART_FMT, why.toString()));
    }

    /** 取料：显式 src 优先，其次本机候选，最后内置源。返回本地文件或目录路径。 */
    static String resolve(Context c, It it, JSONObject a, File root) {
        String s = a.optString("src", "").trim();
        if (s.length() > 0 && !(s.startsWith("http://") || s.startsWith("https://"))) return s;
        if (s.length() == 0) {
            for (int i = 0; i < it.local.length; i++) if (new File(it.local[i]).exists()) return it.local[i];
            String st = staged(c, it);          // 12-03 先下后装：下好的件在 Home/dl，别再下一遍
            if (st.length() > 0) return st;
            String in = claim(c, it, root);
            if (in.length() > 0) return in;
        }
        String rr = (s.length() > 0) ? dl(c, it, new String[]{s}, root) : dl(c, it, it.urls, root);
        logf(c, "· 取到 [" + rr + "] src=[" + s + "]");
        return rr;
    }

    /**
     * 收件箱认领，§9.13 定的那一手：AI 把件下到 <料仓>/.inbox，这里按字节数筛，
     * 再用 sha256 确认，名字随便改都行。对不上返回空，交给内置源。
     */
    static String claim(Context c, It it, File root) {
        File in = new File(root, ".inbox");
        if (!in.isDirectory()) return "";
        if (it.key.equals("syslib") && new File(in, "syslib").isDirectory()) {
            File d = new File(in, "syslib");
            for (int i = 0; i < SYSLIB.length; i++) if (!new File(d, SYSLIB[i][0]).isFile()) return "";
            return d.getAbsolutePath();
        }
        if (it.bytes <= 0) return "";
        List<File> cand = new ArrayList<File>();
        walk(in, cand, 0);
        for (int i = 0; i < cand.size(); i++) {
            File f = cand.get(i);
            if (f.length() != it.bytes) continue;
            if (checkSrc(c, it, f.getAbsolutePath(), root).length() == 0) return f.getAbsolutePath();
        }
        return "";
    }

    /** 收件箱里最接近的一件，纯提示，不算 sha，别在这儿等大文件。 */
    static String inboxNote(It it, File root) {
        File in = new File(root, ".inbox");
        if (!in.isDirectory() || it.bytes <= 0) return "";
        List<File> cand = new ArrayList<File>();
        walk(in, cand, 0);
        if (cand.size() == 0) return "";
        File near = null;
        long nd = Long.MAX_VALUE;
        for (int i = 0; i < cand.size(); i++) {
            File f = cand.get(i);
            if (f.length() == 0) continue;
            long d = Math.abs(f.length() - it.bytes);
            if (d < nd) { nd = d; near = f; }
        }
        if (near == null) return "";
        return String.format(Locale.ROOT, Words.RC_INBOX_NOTE,
            Integer.valueOf(cand.size()), near.getName(), Long.valueOf(near.length()));
    }

    /** 收件箱里翻两层，够用；不跟进软链，免得绕圈。 */
    static void walk(File d, List<File> out, int depth) {
        if (depth > 2) return;
        File[] fs = d.listFiles();
        if (fs == null) return;
        for (int i = 0; i < fs.length; i++) {
            if (fs[i].isDirectory()) walk(fs[i], out, depth + 1);
            else out.add(fs[i]);
        }
    }


    /**
     * 取料：按 urls 顺序试，成一个就算。
     * 不走 Downloader，是因为它给「一次工具调用」定的同步上限是 8 MB，JDK 147 MB 必转后台；
     * 装料本来就在自己的后台线程里，直接流式落盘最省事，断了还能续。
     */
    static String dl(Context c, It it, String[] urls, File root) {
        if (urls == null || urls.length == 0) return "";
        File dir = new File(Home.get(c), "dl");
        for (int i = 0; i < urls.length; i++) {
            if (STOP) { logf(c, "· 已停止，" + it.label + " 不再换源"); return ""; }
            String u = urls[i] == null ? "" : urls[i].trim();
            if (u.length() == 0) continue;
            if (urls.length > 1) logf(c, "取 " + it.label + " 第 " + (i + 1) + "/" + urls.length + " 源");
            String p = fetch(c, it, u, dir);
            if (p.length() > 0) return p;
            if (i + 1 < urls.length) logf(c, "· 这一源不成，换下一个");
        }
        return "";
    }

    /** 流式落到 Home/dl，断了续传，下完核 sha256，不对就删残件。返回本地路径，失败回空。 */
    static String fetch(Context c, It it, String url, File dir) {
        try {
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, it.name);
            File part = new File(dir, it.name + ".part");
            if (f.exists() && (it.bytes <= 0 || f.length() == it.bytes)) {
                if (it.sha.length() == 0 || it.sha.equalsIgnoreCase(sha256(f.getAbsolutePath()))) return f.getAbsolutePath();
                f.delete();
            }
            for (int round = 0; round < 3; round++) {
                if (STOP) { logf(c, "· 已停止，" + it.name + " 残件留着下次续"); return ""; }
                long have = part.exists() ? part.length() : 0L;
                if (it.bytes > 0 && have > it.bytes) { part.delete(); have = 0L; }
                if (it.bytes > 0 && have == it.bytes) break;
                java.net.HttpURLConnection h = (java.net.HttpURLConnection) new java.net.URL(url).openConnection();
                h.setConnectTimeout(20000);
                h.setReadTimeout(60000);
                h.setInstanceFollowRedirects(true);
                h.setRequestProperty("User-Agent", "Reticle-chain");
                if (have > 0) h.setRequestProperty("Range", "bytes=" + have + "-");
                int code = h.getResponseCode();
                if (code == 416) { part.delete(); continue; }
                if (code < 200 || code >= 300) { logf(c, "· 源回 " + code + "，换下一个"); return ""; }
                if (have > 0 && code != 206) have = 0L;
                java.io.InputStream in = h.getInputStream();
                java.io.FileOutputStream o = new java.io.FileOutputStream(part, have > 0);
                byte[] buf = new byte[65536];
                long done = have, mark = done, tp = System.currentTimeMillis(), lastP = 0L;
                int n;
                while ((n = in.read(buf)) > 0) {
                    if (STOP) break;
                    o.write(buf, 0, n);
                    done += n;
                    long nowP = System.currentTimeMillis();
                    // 12-03：原来 10 MB 才报一次，慢网下几分钟不动；改成 1 MB 或 900 毫秒先到先算
                    if (done - mark >= 1048576L || (nowP - lastP) >= 900L) {
                        boolean mile = (done - mark) >= 1048576L;
                        if (mile) mark = done;
                        lastP = nowP;
                        if (mile) logf(c, "· " + it.name + " 已下 " + (done / 1048576L) + " MB"
                            + (it.bytes > 0 ? ("/" + (it.bytes / 1048576L) + " MB") : ""));
                        try { Env.prog(c, it.label, done, it.bytes, tp); } catch (Throwable t9) { }
                    }
                }
                o.close(); in.close();
                if (STOP) { logf(c, "· 已停止，" + it.name + " 残件留着下次续"); return ""; }
                if (it.bytes <= 0 || done == it.bytes) break;
            }
            if (!part.exists() || part.length() == 0) return "";
            if (it.bytes > 0 && part.length() != it.bytes) { logf(c, "· 大小对不上，先留着 .part 下次续"); return ""; }
            String got = sha256(part.getAbsolutePath());
            if (it.sha.length() > 0 && !it.sha.equalsIgnoreCase(got)) {
                logf(c, "！指纹不对，删残件 " + shortSha(got));
                part.delete();
                return "";
            }
            f.delete();
            return part.renameTo(f) ? f.getAbsolutePath() : part.getAbsolutePath();
        } catch (Throwable t) {
            logf(c, "！取料炸了 " + t);
            return "";
        }
    }

    /** 整文件 sha256，小写十六进制；出错回空。 */
    static String sha256(String path) {
        try {
            java.io.InputStream in = new java.io.FileInputStream(path);
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
            in.close();
            byte[] d = md.digest();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < d.length; i++) sb.append(String.format(Locale.ROOT, "%02x", Integer.valueOf(d[i] & 0xFF)));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    /** sha256 必须对得上，对不上删残件。syslib 逐件核。 */
    /** sha256 必须对得上；对不上就说清「要多少、这个多少、差多少」。syslib 逐件核。 */
    static String checkSrc(Context c, It it, String src, File root) {
        File f = new File(src);
        if (!f.exists()) return String.format(Locale.ROOT, Words.RC_ERR_NOSRC, it.label);
        logf(c, "· 校验 [" + src + "] dir=" + f.isDirectory() + " len=" + f.length() + " want=" + it.bytes);
        String inbox = new File(root, ".inbox").getAbsolutePath();
        if (it.key.equals("syslib") && f.isDirectory()) {
            StringBuilder sc = new StringBuilder();
            for (int i = 0; i < SYSLIB.length; i++) sc.append("sha256sum ").append(q(new File(f, SYSLIB[i][0]).getAbsolutePath())).append("; ");
            Res r = sh(sc.toString(), 20000L);
            List<String> got = new ArrayList<String>();
            String[] ls = r.out.split("\n");
            for (int i = 0; i < ls.length; i++) {
                String ln = ls[i].trim();
                if (ln.length() >= 64) got.add(ln.substring(0, 64));
            }
            for (int i = 0; i < SYSLIB.length; i++) {
                if (i >= got.size() || !SYSLIB[i][1].equalsIgnoreCase(got.get(i))) {
                    return String.format(Locale.ROOT, Words.RC_ERR_SYS,
                        String.valueOf(SYSLIB[i][0]), SYSLIB[i][1].substring(0, 16),
                        i < got.size() ? shortSha(got.get(i)) : Words.RC_NONE);
                }
            }
            return "";
        }
        if (it.sha.length() == 0) return Words.RC_ERR_NOSHA;
        if (f.length() != it.bytes) {
            long d = it.bytes - f.length();
            String df = String.format(Locale.ROOT, d > 0 ? Words.RC_DIFF_LESS : Words.RC_DIFF_MORE,
                Long.valueOf(Math.abs(d)));
            return String.format(Locale.ROOT, Words.RC_ERR_BYTES,
                Long.valueOf(it.bytes), Long.valueOf(f.length()), df, inbox);
        }
        Res r = sh("sha256sum " + q(f.getAbsolutePath()), 40000L);
        String got = r.out.trim();
        int sp = got.indexOf(' ');
        if (sp > 0) got = got.substring(0, sp);
        if (!it.sha.equalsIgnoreCase(got.trim())) {
            return String.format(Locale.ROOT, Words.RC_ERR_SHA, it.sha.substring(0, 16), shortSha(got.trim()));
        }
        return "";
    }

    /** sha256 截前 16 位，报错给人看，不刷屏。 */
    static String shortSha(String s) {
        s = s == null ? "" : s.trim();
        if (s.length() == 0) return Words.RC_NONE;
        return s.length() > 16 ? s.substring(0, 16) : s;
    }


    static long timeout(String key) {
        if (key.equals("jdk")) return 300000L;
        if (key.equals("plat")) return 240000L;
        if (key.equals("gradle")) return 180000L;
        return 180000L;
    }

    // ═══════════════════════ 装料脚本 ═══════════════════════

    /** 一件一套 shell。规矩：纯数据进料仓，可执行的进 tmp，大件用软链，一遍 chmod。 */
    static String script(String key, String C, String src) {
        if (key.equals("gradle8") || key.equals("plat36")) return Tier2.script(key, C, src);
        StringBuilder b = new StringBuilder();
        b.append("set -u; C=").append(q(C)).append("; T=").append(q(TMP))
         .append("; SRC=").append(q(src))
         .append("; SC=").append(q(C + "/.stage/" + key))
         .append("; ST=").append(q(TMP + "/.stage/" + key))
         .append("; rm -rf $SC $ST; mkdir -p $SC $ST || exit 2; ");

        // tar 里有硬链接，/sdcard 不支持硬链接，所以 tar 一律解到 tmp；zip 解在料仓侧，落位是同盘 rename
        if (key.equals("jdk")) {
            b.append("tar xzf $SRC -C $ST || exit 21; ");
            b.append("D=$ST/java-21-openjdk; [ -x $D/bin/java ] || exit 22; ");
            b.append("mkdir -p $C/jvm/lib || exit 23; ");
            b.append("[ -f $C/jvm/lib/modules ] || mv -f $D/lib/modules $C/jvm/lib/modules || exit 24; ");
            b.append("[ -f $C/jvm/lib/ct.sym ] || mv -f $D/lib/ct.sym $C/jvm/lib/ct.sym || exit 24; ");
            b.append("[ -d $C/jvm/jmods ] || mv -f $D/jmods $C/jvm/jmods || exit 24; ");
            b.append("rm -rf $D/demo $D/man $D/include $D/legal; rm -f $D/lib/modules $D/lib/ct.sym; rm -rf $D/jmods; ");
            b.append("rm -rf $T/jvm; mv $D $T/jvm || exit 25; ");
            b.append("ln -sfn $C/jvm/lib/modules $T/jvm/lib/modules; ");
            b.append("ln -sfn $C/jvm/lib/ct.sym $T/jvm/lib/ct.sym; ");
            b.append("ln -sfn $C/jvm/jmods $T/jvm/jmods; ");
            b.append("chmod -R 755 $T/jvm || exit 26; ");
        } else if (key.equals("syslib")) {
            b.append("mkdir -p $T/lib || exit 27; ");
            b.append("if [ -d $SRC ]; then D=$SRC; else tar xzf $SRC -C $ST || exit 29; D=$ST/syslib; [ -d $D ] || exit 29; fi; ");
            for (int i = 0; i < SYSLIB.length; i++) {
                b.append("cp -f $D/").append(SYSLIB[i][0]).append(" $T/lib/").append(SYSLIB[i][0]).append(" || exit 28; ");
            }
            b.append("chmod 755 $T/lib/libiconv.so $T/lib/libz.so.1 || true; ");
        } else if (key.equals("gradle")) {
            b.append("unzip -o -q $SRC -d $SC || exit 31; ");
            b.append("D=$SC/gradle-9.9.1; [ -d $D/lib ] || D=$(ls -d $SC/gradle-* 2>/dev/null | head -1); [ -d $D/lib ] || exit 32; ");
            b.append("mkdir -p $C/gradle; rm -rf $C/gradle/lib.old; [ -d $C/gradle/lib ] && mv $C/gradle/lib $C/gradle/lib.old; ");
            b.append("mv $D/lib $C/gradle/lib || exit 33; rm -rf $C/gradle/lib.old; ");
        } else if (key.equals("plat")) {
            b.append("unzip -o -q $SRC -d $SC || exit 41; ");
            b.append("D=$(ls -d $SC/android-* 2>/dev/null | head -1); [ -f $D/android.jar ] || exit 42; ");
            b.append("mkdir -p $C/sdk/platforms $T/sdk/platforms $T/sdk/licenses; ");
            b.append("rm -rf $C/sdk/platforms/android-37.0; mv $D $C/sdk/platforms/android-37.0 || exit 43; ");
            b.append("printf '%s' '").append(PKG_XML_B64).append("' | base64 -d > $C/sdk/platforms/android-37.0/package.xml || exit 44; ");
            b.append("ln -sfn $C/sdk/platforms/android-37.0 $T/sdk/platforms/android-37.0; ");
            b.append("ln -sfn android-37.0 $T/sdk/platforms/android-37; ");
            b.append("printf '24333f8a63b6825ea9c5514f83c2829b004d1fee\\n84831b9409646a918e30573bab4c9c91346d8abd\\n' > $T/sdk/licenses/android-sdk-license; ");
        } else if (key.equals("bt")) {
            b.append("unzip -o -q $SRC -d $SC || exit 51; ");
            b.append("D=$(ls -d $SC/android-* 2>/dev/null | head -1); [ -f $D/aapt2 ] || exit 52; ");
            b.append("mkdir -p $T/sdk/build-tools; rm -rf $T/sdk/build-tools/36.0.0; ");
            b.append("mv $D $T/sdk/build-tools/36.0.0 || exit 53; B=$T/sdk/build-tools/36.0.0; ");
            b.append("rm -rf $B/lld-bin $B/renderscript $B/lib64 $B/lib; chmod -R 755 $B || exit 54; ");
        } else if (key.equals("ptools")) {
            b.append("tar xzf $SRC -C $ST || exit 61; ");
            b.append("D=$ST/platform-tools; [ -f $D/adb ] || exit 62; ");
            b.append("mkdir -p $T/sdk; rm -rf $T/sdk/platform-tools; mv $D $T/sdk/platform-tools || exit 63; ");
            b.append("chmod -R 755 $T/sdk/platform-tools || exit 64; ");
        }
        b.append("rm -rf $SC $ST; rmdir $C/.stage 2>/dev/null; rmdir $T/.stage 2>/dev/null; echo done");
        return b.toString();
    }

    // ═══════════════════════ 自检 ═══════════════════════

    static String verify(File root) {
        String C = root.getAbsolutePath();
        StringBuilder sc = new StringBuilder();
        sc.append("C=").append(q(C)).append("; T=").append(q(TMP)).append("; J=$T/jvm; ");
        sc.append("export LD_LIBRARY_PATH=$J/lib:$J/lib/server:$T/lib; ");
        sc.append("echo V\\|java\\|$($J/bin/java -version 2>&1 | head -1); ");
        sc.append("echo V\\|javac\\|$($J/bin/javac -version 2>&1 | head -1); ");
        sc.append("echo V\\|link1\\|$(readlink $J/lib/modules); ");
        sc.append("echo V\\|link2\\|$(readlink $T/sdk/platforms/android-37.0); ");
        sc.append("echo V\\|gbin\\|$([ -x $T/bin/gradle ] && $T/bin/gradle --version 2>&1 | grep -m1 'Gradle ' || true); ");
        sc.append("echo V\\|abin\\|$([ -x $T/bin/aapt2 ] && $T/bin/aapt2 version 2>&1 | head -1 || true); ");
        sc.append("echo V\\|plat\\|$([ -f $C/sdk/platforms/android-37.0/android.jar ] && echo ok); ");
        sc.append("echo V\\|bt\\|$([ -f $T/sdk/build-tools/36.0.0/aapt2 ] && echo ok); ");
        sc.append("echo V\\|gbin8\\|$([ -x $T/bin/gradle8 ] && $T/bin/gradle8 --version 2>&1 | grep -m1 'Gradle ' || true); ");
        sc.append("echo V\\|plat36\\|$([ -f $C/sdk/platforms/android-36/android.jar ] && echo ok); ");
        sc.append("echo V\\|ptools\\|$([ -f $T/sdk/platform-tools/adb ] && echo ok); ");
        sc.append("echo V\\|platdu\\|$(du -sk $T/sdk/platforms 2>/dev/null | cut -f1)");

        Res r = sh(sc.toString(), 60000L);
        StringBuilder sb = new StringBuilder();
        sb.append(Words.RC_VER_HEAD);
        int pass = 0, total = 0;
        StringBuilder bad = new StringBuilder();
        String[] lines = r.out.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String ln = lines[i].trim();
            if (!ln.startsWith("V|")) continue;
            String[] f = ln.split("\\|", 3);
            if (f.length < 3) continue;
            total++;
            boolean good;
            String val = f[2].trim();
            if (f[1].equals("java")) good = val.indexOf("21.0.12") >= 0;
            else if (f[1].equals("javac")) good = val.indexOf("21.0.12") >= 0;
            else if (f[1].equals("link1")) good = val.indexOf("chain") >= 0;
            else if (f[1].equals("link2")) good = val.indexOf("chain") >= 0;
            else if (f[1].equals("platdu")) good = atoi(val) > 0 && atoi(val) < 1024;
            else if (f[1].equals("gbin")) good = val.startsWith("Gradle ");
            else if (f[1].equals("gbin8")) good = val.startsWith("Gradle 8.14");
            else if (f[1].equals("abin")) good = val.startsWith("Android Asset Packaging");
            else if (f[1].equals("abin")) good = val.indexOf("aapt") >= 0;
            else good = val.length() > 0;
            if (good) pass++;
            else { if (bad.length() > 0) bad.append(Words.RC_VER_SEP); bad.append(f[1]); }
            sb.append(String.format(Locale.ROOT, Words.RC_VER_ROW, good ? Words.RC_OK : Words.RC_NO,
                f[1] + " " + (val.length() == 0 ? Words.RC_NONE : val)));
        }
        String badTxt = bad.length() == 0 ? "" : String.format(Locale.ROOT, Words.RC_VER_BAD, bad);
        sb.append(String.format(Locale.ROOT, Words.RC_VER_SUM, Integer.valueOf(pass), Integer.valueOf(total), badTxt));
        return sb.toString();
    }

    // ═══════════════════════ 备份 ═══════════════════════

    /** 备份程序层（tmp 里能执行的那 65 MB，软链原样存），同样走后台。 */
    static String backup(Context c, File root) {
        if (!root.isDirectory()) return Words.RC_BAK_NO;
        if (BUSY) {
            return String.format(Locale.ROOT, Words.RC_BUSY,
                Long.valueOf((System.currentTimeMillis() - BUSY_AT) / 1000));
        }
        BUSY = true;
        BUSY_AT = System.currentTimeMillis();
        final Context ac = c.getApplicationContext();
        final File fr = root;
        try {
            new Thread(new Runnable() {
                public void run() {
                    try { runBackup(ac, fr); }
                    catch (Throwable t) { logf(ac, "！备份炸了：" + t); }
                    finally { BUSY = false; }
                }
            }).start();
        } catch (Throwable t) {
            BUSY = false;
            return String.format(Locale.ROOT, Words.RC_ERR_STEP, "backup", Integer.valueOf(-1), String.valueOf(t));
        }
        return Words.RC_BAK_START;
    }

    static void runBackup(Context c, File root) {
        String out = new File(root, "chain.tar").getAbsolutePath();
        String tmp = new File(root.getParentFile(), ".chain.tar").getAbsolutePath();
        logf(c, "── 打备份包（只存程序层，软链与 aapt2 由启动器步补回）");
        long t0 = System.currentTimeMillis();
        // aapt2 那 37 MB 每次 install 都会从 APK 重新取，不进备份，备份包维持 26 MB 量级
        // 软链与 aapt2 都可由下面那步还原出来，备份里不存（tar 不肯把指向 TMP 外的链铺回来）
        Res r = sh("tar czf " + q(tmp) + " --exclude='./aapt2'"
                 + " --exclude='./jvm/jmods' --exclude='./jvm/lib/modules' --exclude='./jvm/lib/ct.sym'"
                 + " --exclude='./sdk/platforms/android-37.0' --exclude='./sdk/platforms/android-37'"
                 + " -C " + q(TMP) + " ."
                 + " && mv -f " + q(tmp) + " " + q(out)
                 + " && du -sk " + q(out) + " | cut -f1", 900000L);
        if (!r.ok || r.exit != 0) {
            logf(c, "！备份失败 exit=" + r.exit + "：" + last(r.err));
            return;
        }
        long n = r.out.trim().length() > 0 ? atoi(r.out.trim()) : 0L;
        logf(c, "✓ 备份好了 " + out + "（" + (n / 1024) + " MB，"
             + ((System.currentTimeMillis() - t0) / 1000) + " 秒）");
    }

    /** 还原：从 chain.tar 把程序层铺回去，再 chmod、再自检。 */
    static String repair(Context c, File root) {
        File tar = new File(root, "chain.tar");
        if (!tar.isFile()) return Words.RC_REP_NO;
        if (BUSY) {
            return String.format(Locale.ROOT, Words.RC_BUSY,
                Long.valueOf((System.currentTimeMillis() - BUSY_AT) / 1000));
        }
        BUSY = true;
        BUSY_AT = System.currentTimeMillis();
        final Context ac = c.getApplicationContext();
        final File fr = root;
        try {
            new Thread(new Runnable() {
                public void run() {
                    try { runRepair(ac, fr); }
                    catch (Throwable t) { logf(ac, "！还原炸了：" + t); }
                    finally { BUSY = false; }
                }
            }).start();
        } catch (Throwable t) {
            BUSY = false;
            return String.format(Locale.ROOT, Words.RC_ERR_STEP, "repair", Integer.valueOf(-1), String.valueOf(t));
        }
        return Words.RC_REP_START;
    }

    static void runRepair(Context c, File root) {
        String out = new File(root, "chain.tar").getAbsolutePath();
        logf(c, "── 从备份还原运行时 " + TMP);
        long t0 = System.currentTimeMillis();
        Res r = sh("mkdir -p " + q(TMP) + " && tar xzf " + q(out) + " -C " + q(TMP)
                 + " && chmod -R 755 " + q(TMP), 300000L);
        if (!r.ok || r.exit != 0) {
            logf(c, "！还原失败 exit=" + r.exit + "：" + last(r.err));
            return;
        }
        logf(c, "✓ 还原好了，" + ((System.currentTimeMillis() - t0) / 1000) + " 秒");
        logf(c, binSteps(c, root));
        logf(c, verify(root));
    }
    // ═══════════════════════ 启动器 ═══════════════════════
    // 装料装完必须留两个能按的按钮，否则「装得上」接不上「编得动」：
    //   $T/bin/gradle  官方 bin/gradle 在 Android sh 下把 "-Xmx64m" 当主类名（日志 ★199），只能自写
    //   $T/bin/aapt2   AGP 自带的 aapt2 是 glibc 版，手机上 exec 不了；用 APK 里那份 bionic 的
    // 两个都由这里生成，install 与 repair 各调一次，手改会被覆盖。

    /** gradle 启动器。jar 名按 glob 找，换 Gradle 版本不用改代码。 */
    static String gradleLauncher(String C) {
        return "#!/system/bin/sh\n"
             + "# Reticle chain 生成，install/repair 会覆盖，别手改\n"
             + "T=" + TMP + "\n"
             + "export JAVA_HOME=$T/jvm\n"
             + "export PATH=$T/bin:$JAVA_HOME/bin:/system/bin\n"
             + "export HOME=$T/home\n"
             + "export ANDROID_HOME=$T/sdk\n"
             + "export ANDROID_SDK_ROOT=$T/sdk\n"
             + "export LD_LIBRARY_PATH=$JAVA_HOME/lib:$JAVA_HOME/lib/server:$T/lib\n"
             + "export GRADLE_USER_HOME=${GUH:-$T/home/.gradle}\n"
             + "JAR=$(ls " + q(C) + "/gradle/lib/gradle-gradle-cli-main-*.jar 2>/dev/null | head -1)\n"
             + "if [ -z \"$JAR\" ]; then echo \"Reticle：料仓里没有 Gradle，先跑 chain install basic\" >&2; exit 3; fi\n"
             + "case \" $* \" in\n"
             + "  *aapt2FromMavenOverride*) ;;\n"
             + "  *--version*|*-v*) ;;\n"
             + "  *) [ -x $T/bin/aapt2 ] && set -- \"$@\" \"-Pandroid.aapt2FromMavenOverride=$T/bin/aapt2\" ;;\n"
             + "esac\n"
             + "exec $JAVA_HOME/bin/java -Xmx64m -Xms64m -Djava.io.tmpdir=$T/tmp -Dorg.gradle.appname=gradle -jar \"$JAR\" \"$@\"\n";
    }

    /** aapt2 包装，自己带一套 so。 */
    static String aapt2Launcher() {
        return "#!/system/bin/sh\n"
             + "# Reticle chain 生成，install/repair 会覆盖，别手改\n"
             + "T=" + TMP + "\n"
             + "export LD_LIBRARY_PATH=$T/aapt2:$T/lib\n"
             + "exec $T/aapt2/aapt2 \"$@\"\n";
    }

    static String b64(String s) {
        try {
            return android.util.Base64.encodeToString(s.getBytes("UTF-8"), android.util.Base64.NO_WRAP);
        } catch (Throwable t) {
            return "";
        }
    }

    /**
     * 生成两个启动器，走 shell 身份（属主必须 uid 2000，App 自己写出来 shell 读不了）。
     * aapt2 从已装 APK 的原生库目录拷，退回从 APK 里解；拷出来先真跑一次 version，跑不动就不留包装，
     * 免得 gradle 启动器把坏路径塞给 AGP。
     */
    static String binSteps(Context c, File root) {
        String C = root.getAbsolutePath();
        String N = "";
        String apk = "";
        try {
            android.content.pm.ApplicationInfo ai = c.getApplicationInfo();
            if (ai.nativeLibraryDir != null) N = ai.nativeLibraryDir;
            if (ai.sourceDir != null) apk = ai.sourceDir;
        } catch (Throwable t) { }

        StringBuilder b = new StringBuilder();
        b.append("set -u; T=").append(q(TMP)).append("; C=").append(q(C)).append("; N=").append(q(N))
         .append("; APK=").append(q(apk)).append("; ");
        b.append("mkdir -p $T/bin $T/tmp $T/home/.gradle || exit 71; ");
        b.append("L(){ [ -L $2 ] && return 0; [ -e $2 ] && return 0; ln -sfn $1 $2; }; ");
        b.append("mkdir -p $T/jvm/lib $T/sdk/platforms $T/sdk/licenses; ");
        b.append("L $C/jvm/lib/modules $T/jvm/lib/modules; L $C/jvm/lib/ct.sym $T/jvm/lib/ct.sym; L $C/jvm/jmods $T/jvm/jmods; ");
        b.append("L $C/sdk/platforms/android-37.0 $T/sdk/platforms/android-37.0; L android-37.0 $T/sdk/platforms/android-37; ");
        b.append("rm -rf $T/aapt2; mkdir -p $T/aapt2 || exit 72; ");
        b.append("[ -d $C/sdk/platforms/android-36 ] && ln -sfn $C/sdk/platforms/android-36 $T/sdk/platforms/android-36; ");
        b.append("if [ -n \"$N\" ] && [ -f $N/libaapt2.so ]; then cp -f $N/*.so $T/aapt2/ 2>/dev/null; ");
        b.append("elif [ -f $APK ]; then S=$T/.stage/a2; rm -rf $S; mkdir -p $S; ");
        b.append("unzip -o -q $APK 'lib/arm64-v8a/*' -d $S >/dev/null 2>&1; ");
        b.append("cp -f $S/lib/arm64-v8a/*.so $T/aapt2/ 2>/dev/null; rm -rf $S; fi; ");
        b.append("mv -f $T/aapt2/libaapt2.so $T/aapt2/aapt2 2>/dev/null; ");
        b.append("[ -f $T/aapt2/libexpat.so.1.so ] && mv -f $T/aapt2/libexpat.so.1.so $T/aapt2/libexpat.so.1; ");
        b.append("[ -f $T/aapt2/libz.so.1.so ] && mv -f $T/aapt2/libz.so.1.so $T/aapt2/libz.so.1; ");
        b.append("chmod -R 755 $T/aapt2 2>/dev/null; ");
        b.append("A=0; [ -x $T/aapt2/aapt2 ] && LD_LIBRARY_PATH=$T/aapt2:$T/lib $T/aapt2/aapt2 version >/dev/null 2>&1 && A=1; ");
        b.append("if [ $A -eq 1 ]; then printf '%s' '").append(b64(aapt2Launcher()))
         .append("' | base64 -d > $T/bin/aapt2 && chmod 755 $T/bin/aapt2; else rm -f $T/bin/aapt2; fi; ");
        b.append("printf '%s' '").append(b64(gradleLauncher(C)))
         .append("' | base64 -d > $T/bin/gradle && chmod 755 $T/bin/gradle || exit 73; ");
        b.append("if [ -d $C/gradle8/lib ]; then printf '%s' '").append(b64(Tier2.launcher(C)))
         .append("' | base64 -d > $T/bin/gradle8 && chmod 755 $T/bin/gradle8; else rm -f $T/bin/gradle8; fi; ");
        b.append("G=0; $T/bin/gradle --version 2>&1 | grep -q 'Gradle ' && G=1; ");
        b.append("echo BIN\\|$A\\|$G");
        Res r = sh(b.toString(), 120000L);
        if (!r.ok || r.exit != 0) {
            return String.format(Locale.ROOT, Words.RC_ERR_STEP, "bin", Integer.valueOf(r.exit), last(r.err));
        }
        return r.out.indexOf("BIN|1|1") >= 0 ? Words.RC_BIN_OK : Words.RC_BIN_HALF;
    }

    // ═══════════════════════ 小工具 ═══════════════════════

    static Map<String, Integer> probeFlags(File root) {
        String C = root.getAbsolutePath();
        String T = TMP;
        StringBuilder sc = new StringBuilder();
        sc.append("C=").append(q(C)).append("; T=").append(q(T)).append("; ");
        sc.append("p(){ if [ -e $1 ]; then echo P\\|$2\\|1; else echo P\\|$2\\|0; fi; }; ");
        sc.append("p $C/jvm/lib/modules M1; p $C/jvm/lib/ct.sym M2; p $C/jvm/jmods M3; p $T/jvm/bin/java T1; ");
        sc.append("p $T/lib/libiconv.so S1; p $T/lib/libz.so.1 S2; ");
        sc.append("p $C/gradle/lib G1; p $C/sdk/platforms/android-37.0 P1; p $T/sdk/platforms/android-37.0 P2; ");
        sc.append("p $T/sdk/build-tools/36.0.0/aapt2 B1; p $T/sdk/platform-tools/adb X1; p $T/bin/run R1; p $T/README.md R2");
        sc.append("; p $T/bin/gradle L1; p $T/bin/aapt2 L2");
        sc.append("; p $C/gradle8/lib G2; p $C/sdk/platforms/android-36 P36; p $T/sdk/platforms/android-36 P3T");
        Res r = sh(sc.toString(), 20000L);
        Map<String, Integer> m = new LinkedHashMap<String, Integer>();
        String[] lines = r.out.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String[] f = lines[i].trim().split("\\|");
            if (f.length == 3 && "P".equals(f[0])) m.put(f[1], Integer.valueOf((int) atoi(f[2])));
        }
        return m;
    }

    static It find(String key) {
        for (int i = 0; i < ALL.length; i++) if (ALL[i].key.equals(key)) return ALL[i];
        return null;
    }

    static int g(Map<String, Integer> m, String k) {
        Integer v = m.get(k);
        return v == null ? 0 : v.intValue();
    }

    static long mb(Map<String, Long> m, String k) {
        Long v = m.get(k);
        return v == null ? 0L : v.longValue() / 1024;
    }

    static long atoi(String s) {
        try { return Long.parseLong(s.trim()); } catch (Throwable t) { return 0L; }
    }

    /** 单引号安全包。路径里有单引号也不炸。 */
    static String q(String s) {
        return "'" + (s == null ? "" : s.replace("'", "'\\''")) + "'";
    }

    static String last(String s) {
        if (s == null) return "";
        String[] l = s.split("\n");
        StringBuilder b = new StringBuilder();
        int from = Math.max(0, l.length - 8);
        for (int i = from; i < l.length; i++) {
            String t = l[i].trim();
            if (t.length() == 0) continue;
            if (t.length() > 240) t = "…" + t.substring(t.length() - 240);
            b.append(t).append("\n");
        }
        String out = b.toString();
        return out.length() > 900 ? "…" + out.substring(out.length() - 900) : out;
    }

    // ═══════════════════════ 日志（后台装料用） ═══════════════════════

    /** 装料日志落在 App 私有目录：App 自己写得进、读得出，不靠 shell 权限。 */
    static File logFile(Context c) { return new File(c.getFilesDir(), "chain-install.log"); }

    static void logf(Context c, String line) {
        try {
            File f = logFile(c);
            if (f.length() > 120000L) trimLog(f, 1000);   // 12-03：只留近 1000 条，别再整篇删掉
            java.io.FileOutputStream o = new java.io.FileOutputStream(f, true);
            String ts = new java.text.SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new java.util.Date());
            o.write((ts + " " + line + "\n").getBytes("UTF-8"));
            o.close();
        } catch (Throwable t) { }
    }

    /** 12-03：只留最后 keep 行，超了就整篇重写一次（界面上「近 1000 条」就是这条撑着）。 */
    static void trimLog(File f, int keep) {
        try {
            int len = (int) f.length();
            byte[] b = new byte[len];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int off = 0, n;
            while (off < len && (n = in.read(b, off, len - off)) > 0) off += n;
            in.close();
            String[] ls = new String(b, 0, off, "UTF-8").split("\n");
            int from = Math.max(0, ls.length - keep);
            StringBuilder sb = new StringBuilder();
            for (int i = from; i < ls.length; i++) sb.append(ls[i]).append('\n');
            File tmp = new File(f.getAbsolutePath() + ".tmp");
            java.io.FileOutputStream o = new java.io.FileOutputStream(tmp);
            o.write(sb.toString().getBytes("UTF-8"));
            o.close();
            tmp.renameTo(f);
        } catch (Throwable t) { }
    }

    /** 末尾 n 行，界面每 0.9 秒拉一次；只读尾 12 KB，别整篇搬。 */
    static String[] logLines(Context c, int n) {
        File f = logFile(c);
        if (!f.isFile()) return new String[0];
        try {
            long len = f.length();
            long from = Math.max(0L, len - 12288L);
            java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r");
            r.seek(from);
            byte[] b = new byte[(int) (len - from)];
            r.readFully(b);
            r.close();
            String[] ls = new String(b, "UTF-8").split("\n");
            List<String> out = new ArrayList<String>();
            for (int i = 0; i < ls.length; i++) {
                if (ls[i].trim().length() == 0) continue;
                if (i == 0 && from > 0) continue;   // 截断处的半行不要
                out.add(ls[i]);
            }
            int st = Math.max(0, out.size() - n);
            String[] res = new String[out.size() - st];
            for (int i = st; i < out.size(); i++) res[i - st] = out.get(i);
            return res;
        } catch (Throwable t) { return new String[0]; }
    }

    static String logTail(Context c) {
        File f = logFile(c);
        if (!f.exists()) return Words.RC_LOG_NONE;
        try {
            java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r");
            long len = r.length();
            long from = Math.max(0L, len - 8000L);
            r.seek(from);
            byte[] b = new byte[(int) (len - from)];
            r.readFully(b);
            r.close();
            String[] l = new String(b, "UTF-8").split("\n");
            int start = Math.max(0, l.length - 40);
            StringBuilder sb = new StringBuilder(Words.RC_LOG_HEAD);
            for (int i = start; i < l.length; i++) sb.append(l[i]).append("\n");
            return sb.toString();
        } catch (Throwable t) {
            return String.valueOf(t);
        }
    }

    static final class Res {
        boolean ok; int exit; String out = "", err = ""; boolean timeout;
    }

    // ═══════════════════════ 12-03：先下后装（高级页那两颗键） ═══════════════════════

    /** 只下不装的落脚处：Home/dl；机器里那套料仓另算，两边不合计。 */
    static File stageDir(Context c) { return new File(Home.get(c), "dl"); }

    /** 已经下好、大小对得上的件（sha 由 checkSrc 再核一遍）。 */
    static String staged(Context c, It it) {
        File f = new File(stageDir(c), it.name);
        if (!f.isFile()) return "";
        if (it.bytes > 0 && f.length() != it.bytes) return "";
        return f.getAbsolutePath();
    }

    /** 有内置源的才算必需件；platform-tools 没有源，缺着也能编，不计入分母。 */
    static boolean required(It it) { return it.urls != null && it.urls.length > 0; }

    /** 本机现成的那一份（/sdcard/wk 那套）：也算「有」，不然界面会一直说它缺。 */
    static boolean localCandidate(It it) {
        if (it.local == null) return false;
        for (int i = 0; i < it.local.length; i++) if (new File(it.local[i]).exists()) return true;
        return false;
    }

    /** 一件摊成几个文件：只有 syslib 是四件，其余一整包。 */
    static int fileCount(It it) { return it.key.equals("syslib") ? SYSLIB.length : 1; }

    /** 现在还得取的件（料仓里没有、Home/dl 里也没有）。 */
    static List<It> missingNow(Context c, File root) {
        Map<String, Integer> has = probeFlags(root);
        List<It> out = new ArrayList<It>();
        for (int i = 0; i < ALL.length; i++) {
            It it = ALL[i];
            if (state(it, has) == 2) continue;
            if (staged(c, it).length() > 0) continue;
            out.add(it);
        }
        return out;
    }

    /**
     * 只取料并校验，不解包、不落运行时。跑在调用方起的线程里（界面那颗「下载」）。
     * 停在半路不删残件，下次同一件接着续（fetch 里有 Range）。
     */
    static void downloadSync(Context c, JSONObject a, File root) {
        STOP = false;
        BUSY = true;
        BUSY_AT = System.currentTimeMillis();
        List<It> todo = missingNow(c, root);
        long total = 0L;
        for (int i = 0; i < todo.size(); i++) total += Math.max(0L, todo.get(i).bytes);
        Env.envStart(c, total);
        int ok = 0, bad = 0;
        StringBuilder why = new StringBuilder();
        try {
            logf(c, "── 开始下载 " + todo.size() + " 件，共 " + (total / 1048576L) + " MB");
            for (int i = 0; i < todo.size(); i++) {
                It it = todo.get(i);
                if (STOP) break;
                Env.item(i + 1, todo.size(), it.label);
                Env.state(c, "downloading", i + 1, todo.size(), it.label, Env.baseBytes(), total);
                String src = resolve(c, it, a, root);
                String bd = src.length() == 0 ? "" : checkSrc(c, it, src, root);
                if (src.length() == 0 || bd.length() > 0) {
                    if (bd.length() > 0) logf(c, bd.replace("\n", " ").trim());
                    if (!required(it)) logf(c, "· " + it.label + " 没有内置源，跳过；缺它也能编");
                    else {
                        bad++;
                        if (why.length() > 0) why.append("、");
                        why.append(it.label);
                    }
                } else {
                    ok++;
                    logf(c, "✓ " + it.label + " 下好并校验通过（" + (it.bytes / 1048576L) + " MB）");
                }
                Env.envItem(it.bytes);
                Env.state(c, "downloading", i + 1, todo.size(), it.label, Env.baseBytes(), total);
            }
            String end = STOP ? "stopped" : (bad == 0 ? "verified" : "partial");
            if (STOP) logf(c, "── 停了：成 " + ok + " 件，残件留着下次续");
            else if (bad == 0) logf(c, "── 下完：" + ok + " 件全部校验通过，点安装落进机器");
            else logf(c, String.format(Locale.ROOT, Words.RC_DL_PART, Integer.valueOf(bad), why.toString()));
            Env.state(c, end, ok + bad, todo.size(), "", Env.baseBytes(), total);
            Env.envEnd(c, bad == 0 && !STOP, STOP ? Words.NT_ENV_STOP_T
                    : (bad == 0 ? Words.NT_ENV_READY_T
                       : String.format(Locale.ROOT, Words.NT_ENV_PART_FMT, why.toString())));
        } catch (Throwable t) {
            logf(c, "！下载炸了 " + t);
            Env.state(c, "error", 0, todo.size(), String.valueOf(t), Env.baseBytes(), total);
            Env.envEnd(c, false, String.valueOf(t));
        } finally {
            STOP = false;
            BUSY = false;
        }
    }

    /**
     * 同步装料（解包落位），再交给 Env.deploy 铺运行时。跑在调用方起的线程里（界面那颗「安装」）。
     * 已经就位的件跳过；下好的件从 Home/dl 取，不再联网。
     */
    static String installSync(Context c, JSONObject a, File root) {
        STOP = false;
        BUSY = true;
        BUSY_AT = System.currentTimeMillis();
        List<It> todo = new ArrayList<It>();
        long total = 0L;
        for (int i = 0; i < ALL.length; i++) { todo.add(ALL[i]); total += Math.max(0L, ALL[i].bytes); }
        Env.envStart(c, total);
        try {
            runInstall(c, a, root, todo, true);
        } catch (Throwable t) {
            logf(c, "！装料炸了 " + t);
            return String.valueOf(t);
        } finally {
            BUSY = false;
        }
        return "";
    }

    /** 走 shell 身份跑一段，回结构化的结果。 */
    static Res sh(String cmd, long ms) {
        Res r = new Res();
        try {
            String j = VeriService.shxRun(cmd, ms);
            JSONObject o = new JSONObject(j);
            r.ok = o.optInt("ok", 0) == 1;
            r.exit = o.optInt("exit", -888);
            r.timeout = o.optInt("timeout", 0) == 1;
            r.out = o.optString("out", "");
            r.err = o.optString("err", "");
        } catch (Throwable t) {
            r.ok = false;
            r.err = String.valueOf(t);
        }
        return r;
    }
}

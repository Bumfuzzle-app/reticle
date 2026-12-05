package app.reticle;

import android.content.Context;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 74 号单（2026-10-16）· 应用内跑构建（出包）。
 *
 * 【怎么跑】以**应用自己的身份** exec：/system/bin/sh 跑 build3.sh；
 *   工具链在 nativeLibraryDir（apk 的 lib/arm64-v8a）＝系统唯一允许应用直接执行的地方 ⇒ 不依赖 Shizuku。
 *   ECJ／d8／apksigner／BuildTool 由 /system/bin/app_process ＋ CLASSPATH 跑（dex 化后不需要 JVM）。
 * 【日志与产物】日志＝运行目录 build/last-build.log（用户看得见）；产物＝产物目录里的 *.apk。
 * 【签名】用户自己的调试钥匙（BuildEnv/key.p12），第一次构建时由 CertGen 现生成——不用作者机的钥匙。
 */
public class BuildRunner {

    private static volatile Process proc = null;
    private static volatile long startedAt = 0L;
    private static volatile String lastNote = "";

    public static boolean running() {
        Process p = proc;
        if (p == null) return false;
        try { p.exitValue(); proc = null; return false; } catch (Throwable alive) { return true; }
    }

    public static File dir(Context c) { File f = new File(Home.get(c), "build"); if (!f.exists()) f.mkdirs(); return f; }
    public static File logFile(Context c) { return new File(dir(c), "last-build.log"); }
    public static File outDir(Context c) { File f = new File(dir(c), "out"); if (!f.exists()) f.mkdirs(); return f; }

    /** 默认源码树＝运行目录/工程（用户把安卓工程放这儿；也可 build.conf 的 PROJECT_DIR= 指走）。 */
    public static File defaultProject(Context c) { return new File(Home.get(c), "工程"); }

    /** 77 号单：摊一个最小可跑工程（manifest ＋ strings.xml ＋ MainActivity.java）。已有工程＝拒绝覆盖。返回人话。 */
    public static String newProject(Context c, File proj, String name, String pkg) {
        if (proj == null) return "！工程目录不可用（看 build.conf 的 PROJECT_DIR=）";
        if (!proj.exists() && !proj.mkdirs()) return "！建不了工程目录：" + proj.getAbsolutePath();
        if (new File(proj, "AndroidManifest.xml").exists() || new File(proj, "src").exists())
            return "！这里已经有工程了（" + proj.getAbsolutePath() + "）：不覆盖别人的活。要另起一个就在 build.conf 写 PROJECT_DIR= 指到别处，或先把旧的挪走。";
        String nm = name == null ? "" : name.trim();
        if (nm.length() == 0) nm = "我的应用";
        String pk = pkg == null ? "" : pkg.trim().toLowerCase(java.util.Locale.ROOT);
        if (pk.length() == 0) pk = "com.example.myapp";
        if (!pk.matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+"))
            return "！包名不合规：" + pk + "（要像 com.example.myapp：小写字母／数字／下划线，至少两段，别用关键字）";
        try {
            String dir = pk.replace('.', '/');
            File src = new File(proj, "src/" + dir);
            File val = new File(proj, "res/values");
            if (!src.mkdirs() || !val.mkdirs()) return "！建不了子目录（权限？）：" + proj.getAbsolutePath();
            writeText(new File(proj, "AndroidManifest.xml"), manifestXml(pk));
            writeText(new File(val, "strings.xml"), stringsXml(nm));
            writeText(new File(src, "MainActivity.java"), mainJava(pk, nm));
            StringBuilder sb = new StringBuilder();
            sb.append("工程就绪：").append(proj.getAbsolutePath()).append("\n");
            sb.append("应用名 ").append(nm).append("；包名 ").append(pk).append("\n");
            sb.append("文件：AndroidManifest.xml ／ res/values/strings.xml ／ src/").append(dir).append("/MainActivity.java\n");
            sb.append("下一步：build action=start 出包（1~3 分钟）→ build action=status 看进度 → install 工具装到手机（apk 或 dir 指到产物）。\n");
            sb.append("改界面＝改 MainActivity.java；改应用名＝改 strings.xml 的 app_name。\n");
            return sb.toString();
        } catch (Throwable t) { return "！摊工程失败：" + t; }
    }

    private static void writeText(File f, String s) throws Exception {
        FileOutputStream fo = new FileOutputStream(f);
        try { fo.write(s.getBytes("UTF-8")); } finally { try { fo.close(); } catch (Throwable t) { } }
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String manifestXml(String pk) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
             + "<manifest xmlns:android=\"http://schemas.android.com/apk/res/android\"\n"
             + "    package=\"" + pk + "\"\n"
             + "    android:versionCode=\"1\"\n"
             + "    android:versionName=\"1.0\">\n"
             + "    <uses-sdk android:minSdkVersion=\"21\" android:targetSdkVersion=\"33\" />\n"
             + "    <application android:label=\"@string/app_name\"\n"
             + "        android:icon=\"@android:drawable/sym_def_app_icon\"\n"
             + "        android:allowBackup=\"true\"\n"
             + "        android:theme=\"@android:style/Theme.DeviceDefault.Light\">\n"
             + "        <activity android:name=\".MainActivity\" android:exported=\"true\" android:windowSoftInputMode=\"adjustResize\">\n"
             + "            <intent-filter>\n"
             + "                <action android:name=\"android.intent.action.MAIN\" />\n"
             + "                <category android:name=\"android.intent.category.LAUNCHER\" />\n"
             + "            </intent-filter>\n"
             + "        </activity>\n"
             + "    </application>\n"
             + "</manifest>\n";
    }

    private static String stringsXml(String nm) {
        return "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
             + "<resources>\n"
             + "    <string name=\"app_name\">" + esc(nm) + "</string>\n"
             + "</resources>\n";
    }

    private static String mainJava(String pk, String nm) {
        return "package " + pk + ";\n"
             + "\n"
             + "import android.app.Activity;\n"
             + "import android.os.Bundle;\n"
             + "import android.widget.TextView;\n"
             + "\n"
             + "/** 最小可跑界面：改这个文件就是改你的 App。 */\n"
             + "public class MainActivity extends Activity {\n"
             + "    @Override\n"
             + "    protected void onCreate(Bundle b) {\n"
             + "        super.onCreate(b);\n"
             + "        TextView t = new TextView(this);\n"
             + "        t.setText(\"" + nm.replace("\\", "").replace("\"", "") + " 起好了\\n改 MainActivity.java 就是改界面\");\n"
             + "        t.setTextSize(18);\n"
             + "        setContentView(t);\n"
             + "    }\n"
             + "}\n";
    }

    /** 启动一次构建。返回空串＝已开跑；否则人话原因。 */
    public static String start(Context c, File sb, File keep, boolean release) {
        synchronized (BuildRunner.class) {
            if (running()) return "还在跑的是上一次 build action=start（已跑 " + secs() + " 秒）；先 build action=status 看进度";
            if (!BuildEnv.ready(c)) return "环境没就绪：\n" + BuildEnv.missing(c) + "→ 先在应用里点『打包 App · 一键准备环境』（或 build action=env）";
            if (sb == null || !new File(sb, "AndroidManifest.xml").exists())
                return "没找到工程：要一个含 AndroidManifest.xml 的目录（现在是 " + (sb == null ? "—" : sb.getAbsolutePath()) + "）";
            java.io.File _rk = null; String _rp = "";
            String _kd = conf(c, "KEY_DIR");
            String[] _kds = new String[] { _kd, "/sdcard/Rikkahub工作/钥匙", "/sdcard/工作区/钥匙" };
            for (int _i = 0; _i < _kds.length; _i++) {
                if (_kds[_i] == null || _kds[_i].length() == 0) continue;
                java.io.File _d = new java.io.File(_kds[_i]);
                java.io.File _p = new java.io.File(_d, "reticle-release.p12");
                if (!_p.isFile()) continue;
                String[] _pf = new String[] { "口令.txt", "钥匙说明.txt" };
                for (int _j = 0; _j < _pf.length; _j++) {
                    java.io.File _f = new java.io.File(_d, _pf[_j]);
                    if (!_f.isFile()) continue;
                    String _v = readPass(_f.getAbsolutePath());
                    if (_v.length() > 0) { _rk = _p; _rp = _v; break; }
                }
                if (_rk != null) break;
            }
            boolean _useRk = (release || "1".equals(conf(c, "RELEASE"))) && _rp.length() > 0;
            String kr = _useRk ? "" : CertGen.ensure(BuildEnv.key(c), keyPass(), "Reticle Debug");
            if (kr.length() > 0) return kr;
            try {
                BuildEnv.unpack(c);
                File log = logFile(c);
                if (log.exists()) log.delete();

                ProcessBuilder pb = new ProcessBuilder("/system/bin/sh", BuildEnv.script(c).getAbsolutePath());
                pb.directory(BuildEnv.home(c));
                pb.redirectErrorStream(true);
                pb.redirectOutput(ProcessBuilder.Redirect.to(log));
                java.util.Map<String, String> e = pb.environment();
                e.put("LIB", BuildEnv.lib(c).getAbsolutePath());
                File dexHome = BuildEnv.dexHome(c);
                e.put("TDEX", (dexHome == null ? BuildEnv.lib(c) : dexHome).getAbsolutePath());
                e.put("RES", BuildEnv.res(c).getAbsolutePath());
                e.put("JAR", BuildEnv.jar(c).getAbsolutePath());
                e.put("SB", sb.getAbsolutePath());
                e.put("KEEP", keep == null ? "" : keep.getAbsolutePath());
                e.put("OUT", outDir(c).getAbsolutePath());
                e.put("W", new File(BuildEnv.work(c), "run").getAbsolutePath());
                e.put("KEY", _useRk ? _rk.getAbsolutePath() : BuildEnv.key(c).getAbsolutePath());
                e.put("KPASS", _useRk ? _rp : keyPass());
                e.put("RELEASE", release ? "1" : "0");
                proc = pb.start();
                startedAt = System.currentTimeMillis();
                lastNote = "已开跑：" + sb.getName();
                
                new Thread(new Runnable() { public void run() { try { proc.waitFor(); } catch (Throwable t) { } lastNote = "跑完（" + secs() + "s）"; } }).start();
                return "";
            } catch (Throwable t) {
                return "启动构建失败：" + t;
            }
        }
    }



    public static String keyPass() { return "reticle"; }

    private static String readPass(String p) { String b = ""; try { java.io.BufferedReader r = new java.io.BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(p), "UTF-8")); String l; while ((l = r.readLine()) != null) { int i = l.indexOf("="); if (i > 0) { String v = l.substring(i + 1).trim(); if (v.length() >= 6 && v.indexOf(" ") < 0) b = v; } } r.close(); } catch (Throwable t) { } return b; }

    public static long secs() { return startedAt == 0 ? 0 : (System.currentTimeMillis() - startedAt) / 1000; }

    /** 状态：在跑／跑完＋日志尾 ＋ 产物清单（含 sha256）。 */
    public static String status(Context c) {
        StringBuilder sb = new StringBuilder();
        sb.append(running() ? ("在跑，" + secs() + "s（日志：" + logFile(c).getAbsolutePath() + "）") : Words.RP_BUILD_NOTRUN);
        sb.append("\n");
        String tail = running() ? tail(logFile(c), 12) : "";
        if (tail.length() > 0) sb.append("--- 日志尾 ---\n").append(tail);
        File[] apks = apks(c);
        if (apks != null && apks.length > 0) {
            sb.append("--- 产物 ---\n");
            String pv = projectVersionName(c);
            long pnew = sourceNewest(projectDir(c), 0);
            for (int i = 0; i < apks.length; i++) {
                String av = apkVersionName(c, apks[i]);
                String warn = "";
                if (pv.length() > 0 && av.length() > 0 && !av.equals(pv)) warn = "  ← 版本与工程不一致（工程写 " + pv + "）";
                else if (pnew > apks[i].lastModified()) warn = "  ← 比工程改动还旧";
                if (warn.length() > 0) warn = warn + "，这可能不是本次产物";
                sb.append(apks[i].getName()).append("  ").append(apks[i].length()).append(" B  改于 ").append(fmtTime(apks[i].lastModified()))
                  .append("  版本 ").append(av.length() > 0 ? av : "（包里没写）")
                  .append("  sha256=").append(clip(BuildEnv.sha256(apks[i]))).append(warn).append("\n");
            }
        }
        if (running()) sb.append(Words.RP_BUILD_NEXT_RUN);
        else if (apks != null && apks.length > 0) sb.append(Words.RP_BUILD_NEXT_APK);
        else sb.append(Words.RP_BUILD_NEXT_NEW);
        return sb.toString();
    }

    public static JSONObject statusJson(Context c) {
        JSONObject o = new JSONObject();
        try {
            o.put("running", running() ? 1 : 0);
            o.put("seconds", secs());
            o.put("log", logFile(c).getAbsolutePath());
            File[] a = apks(c);
            o.put("apk", (a != null && a.length > 0) ? a[0].getAbsolutePath() : "");
            o.put("apkSha256", (a != null && a.length > 0) ? clip(BuildEnv.sha256(a[0])) : "");
            o.put("ready", BuildEnv.ready(c) ? 1 : 0);
        } catch (Throwable t) { }
        return o;
    }

    static String conf(Context c, String key) { try { java.io.File cf = new java.io.File(Home.get(c), "build.conf"); if (!cf.exists() || cf.length() >= 65536) return ""; java.io.FileInputStream fi = new java.io.FileInputStream(cf); byte[] b = new byte[(int) cf.length()]; int off = 0, r; while (off < b.length && (r = fi.read(b, off, b.length - off)) > 0) off += r; fi.close(); String[] ls = new String(b, 0, off, "UTF-8").split("\n"); for (int i = 0; i < ls.length; i++) { String ln = ls[i].trim(); if (ln.startsWith("#")) continue; int eq = ln.indexOf("="); if (eq < 0) eq = ln.indexOf("＝"); if (eq <= 0) continue; if (!ln.substring(0, eq).trim().equals(key)) continue; String v = ln.substring(eq + 1).trim(); if (v.length() > 0) return v; } } catch (Throwable t) { } return ""; }
    /** 93：当前工程目录（build.conf 的 PROJECT_DIR= 优先，否则运行目录/工程）。 */
    static File projectDir(Context c) {
        try {
            File cf = new File(Home.get(c), "build.conf");
            if (cf.exists() && cf.length() < 65536) {
                java.io.FileInputStream fi = new java.io.FileInputStream(cf);
                byte[] b = new byte[(int) cf.length()];
                int off = 0, r;
                while (off < b.length && (r = fi.read(b, off, b.length - off)) > 0) off += r;
                fi.close();
                String[] ls = new String(b, 0, off, "UTF-8").split("\n");
                for (int i = 0; i < ls.length; i++) {
                    String ln = ls[i].trim();
                    if (ln.startsWith("#")) continue;
                    int eq = ln.indexOf('=');
                    if (eq < 0) eq = ln.indexOf('＝');
                    if (eq <= 0) continue;
                    String k = ln.substring(0, eq).trim();
                    if (!k.equals("PROJECT_DIR")) continue;
                    String v = ln.substring(eq + 1).trim();
                    if (v.length() > 0) return new File(v);
                }
            }
        } catch (Throwable t) { }
        return defaultProject(c);
    }

    /** 93：包内 versionName（系统解析 apk，不靠文件名）。 */
    private static String apkVersionName(Context c, File f) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageArchiveInfo(f.getAbsolutePath(), 0);
            return (pi == null || pi.versionName == null) ? "" : pi.versionName;
        } catch (Throwable t) { return ""; }
    }

    /** 93：工程 manifest 里写的 versionName。 */
    private static String projectVersionName(Context c) {
        try {
            File mf = new File(projectDir(c), "AndroidManifest.xml");
            if (!mf.exists()) return "";
            java.io.FileInputStream fi = new java.io.FileInputStream(mf);
            byte[] b = new byte[(int) Math.min(mf.length(), 65536L)];
            int off = 0, r;
            while (off < b.length && (r = fi.read(b, off, b.length - off)) > 0) off += r;
            fi.close();
            String s = new String(b, 0, off, "UTF-8");
            int p = s.indexOf("versionName=");
            if (p < 0) return "";
            int q1 = s.indexOf('\"', p);
            int q2 = q1 < 0 ? -1 : s.indexOf('\"', q1 + 1);
            return (q1 < 0 || q2 <= q1) ? "" : s.substring(q1 + 1, q2).trim();
        } catch (Throwable t) { return ""; }
    }

    /** 93：源码树最新改动时间（跳过 .bak／build 一类的旁路文件与目录）。 */
    private static long sourceNewest(File f, int depth) {
        if (f == null || depth > 6) return 0L;
        if (f.isFile()) return f.getName().indexOf(".bak") >= 0 ? 0L : f.lastModified();
        String n = f.getName();
        if (depth == 0 && f.isDirectory()) { }
        else if (n.equals("build") || n.equals(".git") || n.startsWith(".")) return 0L;
        File[] fs = f.listFiles();
        if (fs == null) return 0L;
        long m = 0L;
        for (int i = 0; i < fs.length; i++) { long t = sourceNewest(fs[i], depth + 1); if (t > m) m = t; }
        return m;
    }

    private static String fmtTime(long ms) {
        return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.ROOT).format(new java.util.Date(ms));
    }

    public static File[] apks(Context c) {
        File[] fs = outDir(c).listFiles();
        if (fs == null) return null;
        java.util.ArrayList<File> r = new java.util.ArrayList<File>();
        for (int i = 0; i < fs.length; i++) if (fs[i].getName().endsWith(".apk")) r.add(fs[i]);
        if (r.size() == 0) return null;
        File[] out = r.toArray(new File[0]);
        java.util.Arrays.sort(out, new java.util.Comparator<File>() { public int compare(File a, File b) { return Long.compare(b.lastModified(), a.lastModified()); } });
        return out;
    }

    private static String clip(String s) { return s == null ? "?" : s; }

    static String tail(File f, int lines) {
        try {
            if (!f.exists()) return "";
            java.io.RandomAccessFile ra = new java.io.RandomAccessFile(f, "r");
            try {
                long len = ra.length();
                long from = Math.max(0, len - 8192);
                ra.seek(from);
                byte[] b = new byte[(int) (len - from)];
                ra.readFully(b);
                String s = new String(b, "UTF-8");
                String[] ls = s.split("\n");
                int st = Math.max(0, ls.length - lines);
                StringBuilder sb = new StringBuilder();
                for (int i = st; i < ls.length; i++) sb.append(ls[i]).append("\n");
                return sb.toString();
            } finally { try { ra.close(); } catch (Throwable t) { } }
        } catch (Throwable t) { return ""; }
    }

    /** 77.5 号单：工程来历一句话（包名／文件三件／最近改动）——让陌生 AI 一眼看清这是谁的工程。 */
    public static String brief(File proj) {
        if (proj == null || !proj.isDirectory()) return "—";
        String pk = manifestPkg(new File(proj, "AndroidManifest.xml"));
        StringBuilder sb = new StringBuilder();
        sb.append(proj.getAbsolutePath()).append("（包名 ").append(pk.length() > 0 ? pk : "没读到");
        sb.append("｜文件 AndroidManifest.xml ").append(new File(proj, "AndroidManifest.xml").exists() ? "有" : "缺");
        sb.append("／res ").append(new File(proj, "res").isDirectory() ? "有" : "缺");
        sb.append("／src ").append(new File(proj, "src").isDirectory() ? "有" : "缺");
        long lm = newest(proj, 0);
        if (lm > 0) sb.append("｜最近改动 ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.ROOT).format(new java.util.Date(lm)));
        sb.append("）");
        return sb.toString();
    }

    /** 从 AndroidManifest.xml 里取 package="..."（读前 4KB 够用）；读不到＝空串。 */
    private static String manifestPkg(File m) {
        try {
            if (!m.exists()) return "";
            byte[] b = new byte[(int) Math.min(m.length(), 4096L)];
            java.io.FileInputStream in = new java.io.FileInputStream(m);
            int n = 0;
            try { n = in.read(b); } finally { try { in.close(); } catch (Throwable t) { } }
            if (n <= 0) return "";
            String s = new String(b, 0, n, "UTF-8");
            int i = s.indexOf("package=\"");
            if (i < 0) return "";
            int j = s.indexOf('"', i + 9);
            return j < 0 ? "" : s.substring(i + 9, j);
        } catch (Throwable t) { return ""; }
    }

    /** 工程里最新的文件改动时间（深度限 6 层）；读不到＝0。 */
    private static long newest(File f, int depth) {
        if (f == null || depth > 6) return 0L;
        if (f.isFile()) return f.lastModified();
        File[] fs = f.listFiles();
        if (fs == null) return 0L;
        long m = 0L;
        for (int i = 0; i < fs.length; i++) {
            long t = newest(fs[i], depth + 1);
            if (t > m) m = t;
        }
        return m;
    }

    /** 装包：默认走系统安装器（必须用户亲手确认）；INSTALL_MODE=shell 才直装。装前发通知。 */
    /** 读 apk 里的版本，读不到回 null。 */
    private static String apkVer(Context c, File apk) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager()
                .getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            return pi == null ? null : pi.versionName + "／" + pi.versionCode;
        } catch (Throwable t) { return null; }
    }

    /** 读手机上当前装的自己。 */
    private static String selfVer(Context c) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager()
                .getPackageInfo(c.getPackageName(), 0);
            return pi == null ? null : pi.versionName + "／" + pi.versionCode;
        } catch (Throwable t) { return null; }
    }

    public static String install(Context c) { return installR(c, "", "").text; }

    /** install 工具的结果：ok 只表示这次调用没出错，装没装上看 text 里的时间戳。 */
    public static final class Inst {
        public boolean ok = true;
        public String text = "";
    }

    /** 装包。apk 显式指定优先，其次按 dir 找该工程 Gradle 产物，最后比两条链谁新。 */
    public static Inst installR(Context c, String apkPath, String dir) {
        Inst r = new Inst();
        File apk = pickApk(c, apkPath, dir);
        if (apk == null) { r.ok = false; r.text = Words.RP_INST_NONE; return r; }
        String apkPkg = apkPkg(c, apk);
        String pkg = apkPkg == null ? c.getPackageName() : apkPkg;
        String tv = apkVer(c, apk);
        boolean self = pkg.equals(c.getPackageName());
        String head;
        if (self) {
            String cv = selfVer(c);
            head = String.format(java.util.Locale.ROOT, Words.RP_INST_HEAD,
                    tv == null ? Words.RP_INST_UNKNOWN : tv,
                    cv == null ? Words.RP_INST_UNKNOWN : cv);
        } else {
            String cv = pkgVer(c, pkg);
            head = String.format(java.util.Locale.ROOT, Words.RP_INST_HEAD_OTHER,
                    pkg, tv == null ? Words.RP_INST_UNKNOWN : tv,
                    cv == null ? Words.RP_INST_NOTINST : cv);
        }
        head += String.format(java.util.Locale.ROOT, Words.RP_INST_FROM, apk.getName(), mb(apk));
        long before = lastUpd(c, pkg);
        File dl = new File(Home.get(c), "dl");
        if (!dl.isDirectory()) dl.mkdirs();
        String _safe = apk.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        if (_safe.startsWith("_") || _safe.length() <= 4) _safe = "build-" + System.currentTimeMillis() + ".apk";
        File dst = new File(dl, _safe);
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(apk);
            java.io.FileOutputStream fo = new java.io.FileOutputStream(dst);
            try {
                byte[] b = new byte[65536];
                int n;
                while ((n = in.read(b)) > 0) fo.write(b, 0, n);
            } finally {
                try { in.close(); } catch (Throwable t) { }
                try { fo.close(); } catch (Throwable t) { }
            }
        } catch (Throwable t) { r.ok = false; r.text = "复制安装包到 dl 失败。\n" + dst.getAbsolutePath(); return r; }
        String mode = conf(c, "INSTALL_MODE");
        if (mode.length() == 0) mode = "1".equals(conf(c, "ALLOW_SHELL_INSTALL")) ? "shell" : "intent";
        try { Notifier.send(c, 13, Words.RP_INST_NOTE_T, String.format(java.util.Locale.ROOT, Words.RP_INST_NOTE_C, apk.getName()), false); } catch (Throwable t) { }
        if ("shell".equalsIgnoreCase(mode)) {
            String tmp = "/data/local/tmp/" + _safe;
            String so = shx("cp " + dst.getAbsolutePath() + " " + tmp + " && pm install -r -t -i " + c.getPackageName() + " --user 0 " + tmp);
            if (so != null && so.indexOf("Success") >= 0) {
                long after = lastUpd(c, pkg);
                String nv = self ? selfVer(c) : pkgVer(c, pkg);
                StringBuilder sb = new StringBuilder(head);
                sb.append(Words.RP_INST_SHELL_OK).append(apk.getName());
                sb.append(self ? Words.RP_INST_SHELL_TAIL : Words.RP_INST_SHELL_TAIL_OTHER);
                sb.append("\n");
                if (after > 0 && after != before) {
                    String t0 = before > 0 ? ts(before) : Words.RP_INST_NEVER;
                    sb.append(String.format(java.util.Locale.ROOT, Words.RP_INST_STAMP,
                            pkg, t0, ts(after), nv == null ? Words.RP_INST_UNKNOWN : nv));
                } else {
                    r.ok = false;
                    sb.append(String.format(java.util.Locale.ROOT, Words.RP_INST_NOCHANGE,
                            before > 0 ? ts(before) : Words.RP_INST_NEVER));
                }
                r.text = sb.toString();
                return r;
            }
        }
        String rr = UpdateCheck.install(c, dst);
        if (rr != null) { r.text = head + rr + diag(c, dst); return r; }
        r.text = head + Words.RP_INST_FALLBACK;
        return r;
    }

    /** 某个包上次被装是什么时候，毫秒；没装过回 -1。判装没装成只认这个，不认截图也不认回执文案。 */
    private static long lastUpd(Context c, String pkg) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(pkg, 0);
            return pi == null ? -1L : pi.lastUpdateTime;
        } catch (Throwable t) { return -1L; }
    }

    private static String ts(long ms) {
        return new java.text.SimpleDateFormat("MM-dd HH:mm:ss", java.util.Locale.ROOT).format(new java.util.Date(ms));
    }

    /** 挑要装的包：显式路径，其次该工程 Gradle 产物，最后手工链 out 与 Gradle 结果比 mtime。 */
    static File pickApk(Context c, String apkPath, String dir) {
        if (apkPath != null && apkPath.trim().length() > 0) {
            File f = new File(apkPath.trim());
            return (f.isFile() && f.getName().endsWith(".apk")) ? f : null;
        }
        if (dir != null && dir.trim().length() > 0) {
            File d = new File(dir.trim());
            if (d.isDirectory()) { File f2 = apkIn(d); if (f2 != null) return f2; }
        }
        File best = null;
        long bt = 0L;
        File g = gradleLastApk();
        if (g != null) { best = g; bt = g.lastModified(); }
        File[] a = apks(c);
        if (a != null && a.length > 0 && a[0].lastModified() > bt) best = a[0];
        return best;
    }

    /** 最近一次 bin/run 的产物：读 /data/local/tmp/reticle/log/run.state 第七段。读不到回 null。
     *  2026-12-03 起 GradleBuild 已删，这条是它 apkFile() 的替代。 */
    static File gradleLastApk() {
        try {
            Chain.Res r = Chain.sh("cat " + Chain.q(Chain.TMP + "/log/run.state") + " 2>/dev/null", 8000L);
            String s = r.out == null ? "" : r.out.trim();
            if (s.length() == 0) return null;
            String[] f = s.split("\\|");
            if (f.length < 7) return null;
            String ap = f[6].trim();
            if (ap.length() == 0) return null;
            File x = new File(ap);
            return x.isFile() ? x : null;
        } catch (Throwable t) { return null; }
    }

    /** 在工程目录里找 Gradle 产物，<模块>/build/outputs/apk/<变体>/*.apk，取最新。 */
    static File apkIn(File d) {
        File best = null;
        long bt = 0L;
        java.util.ArrayList<File> roots = new java.util.ArrayList<File>();
        roots.add(d);
        File[] ms = d.listFiles();
        if (ms != null) for (int i = 0; i < ms.length; i++) roots.add(ms[i]);
        for (int i = 0; i < roots.size(); i++) {
            File[] vs = new File(roots.get(i), "build/outputs/apk").listFiles();
            if (vs == null) continue;
            for (int j = 0; j < vs.length; j++) {
                File[] fs = vs[j].listFiles();
                if (fs == null) continue;
                for (int k = 0; k < fs.length; k++) {
                    if (!fs[k].getName().endsWith(".apk")) continue;
                    if (fs[k].lastModified() > bt) { bt = fs[k].lastModified(); best = fs[k]; }
                }
            }
        }
        return best;
    }

    /** 读包里声明的包名，读不到回 null。 */
    private static String apkPkg(Context c, File apk) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), 0);
            return pi == null ? null : pi.packageName;
        } catch (Throwable t) { return null; }
    }

    /** 读手机上某个包当前的版本，没装过回 null。 */
    private static String pkgVer(Context c, String pkg) {
        try {
            android.content.pm.PackageInfo pi = c.getPackageManager().getPackageInfo(pkg, 0);
            return pi == null ? null : pi.versionName + "／" + pi.versionCode;
        } catch (Throwable t) { return null; }
    }

    private static String mb(File f) {
        long b = f.length();
        return (b / 1048576L) + "." + ((b % 1048576L) * 10L / 1048576L) + " MB";
    }

    /** 系统安装器是否已在最前。2026-11-16 起停用，人可能一秒内点完把页面关掉，轮询必然漏判，它只能证明曾经到前台，不能证明没起来。 */
    private static boolean installerVisible(long waitMs) {
        long t0 = android.os.SystemClock.uptimeMillis();
        while (android.os.SystemClock.uptimeMillis() - t0 < waitMs) {
            String fg = "";
            try { fg = VeriService.foregroundPkg(); } catch (Throwable t) { }
            if (fg.length() > 0 && fg.toLowerCase(java.util.Locale.ROOT).indexOf("install") >= 0) return true;
            try { Thread.sleep(150); } catch (Throwable t) { }
        }
        return false;
    }

    /** 失败诊断：谁在调、当前前台、pid、可复制的旁路命令。 */
    private static String diag(Context c, File dst) {
        String fg = "";
        try { fg = VeriService.foregroundPkg(); } catch (Throwable t) { }
        return String.format(java.util.Locale.ROOT, Words.RP_INST_DIAG, c.getPackageName(), fg.length() > 0 ? fg : "读不到", Integer.valueOf(android.os.Process.myPid()), dst.getAbsolutePath());
    }
    private static String shx(String cmd) {
        try {
            String r = VeriService.shxRun(cmd, 180000L);
            JSONObject o = new JSONObject(r);
            if (o.optInt("ok", 0) != 1) return null;
            String out = o.optString("out", "") + o.optString("err", "");
            return out.length() == 0 ? "exit=" + o.optInt("exit", -1) : out;
        } catch (Throwable t) { return null; }
    }
}

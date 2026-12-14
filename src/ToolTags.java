package app.reticle;

import org.json.JSONObject;

/**
 * 65 号单 · D 线：工具显示规范（17 个工具一个不许漏）。
 *
 * · 一处维护：工具名 → 图标符号 ＋ 中文短标签 ＋ 有区分度的摘要；气泡第一行＝「图标 标签 · 摘要」。
 * · 未识别工具走兜底（原名当标签、无图标符号），**不留空白**。
 * · ★敏感不上屏：input／paste 的正文一律不显（只报字数）；像令牌／口令的参数值一律打码。
 * · 图标用单色 Unicode 符号（矢量图标 res/ 里不足 21 个；符号在任何主题下都可辨、不占资源）。
 */
public class ToolTags {

    /** 17 个工具：{名字, 图标}——顺序与 McpServer.tools/list 对齐；文字在 Words.TT_L_*。 */
    static final String[][] T = {
        {"shell",           "⌘"},
        {"see",             "◎"},
        {"act",             "✛"},
        {"input",           "⌨"},
        {"gradle",          "⚙"},
        {"install",         "⇪"},
        {"file",            "⊞"},
        {"status",          "ℹ"},
        {"help",            "?"},
        {"tap_text",        "⌖"},
        {"wait_text",       "◷"},
        {"scroll",          "↕"},
        {"paste",           "⧉"},
        {"scroll_to_text",  "⇅"},
        {"do_chain",        "⛓"},
        {"render",          "▦"},
        {"film",            "▶"},
    };

    /** 工具个数（与 T 的行数一致；验收 grep 对表用）。 */
    public static int count() { return T.length; }

    static String[] row(String name) {
        if (name == null) return null;
        for (int i = 0; i < T.length; i++) if (T[i][0].equals(name)) return T[i];
        return null;
    }

    /** 图标符号（未识别工具＝空，不留白）。 */
    public static String icon(String name) {
        String[] r = row(name);
        return r == null ? "" : r[1];
    }

    /** 短标签（未识别工具＝原名兜底，绝不空白）；文字走 Words，切语言即生效。 */
    public static String label(String name) {
        if (name == null) return "?";
        switch (name) {
            case "shell": return Words.TT_L_SHELL;
            case "see": return Words.TT_L_SEE;
            case "act": return Words.TT_L_ACT;
            case "input": return Words.TT_L_INPUT;
            case "gradle": return Words.TT_L_GRADLE;
            case "install": return Words.TT_L_INSTALL;
            case "file": return Words.TT_L_FILE;
            case "status": return Words.TT_L_STATUS;
            case "help": return Words.TT_L_HELP;
            case "tap_text": return Words.TT_L_TAPTEXT;
            case "wait_text": return Words.TT_L_WAITTEXT;
            case "scroll": return Words.TT_L_SCROLL;
            case "paste": return Words.TT_L_PASTE;
            case "scroll_to_text": return Words.TT_L_SCROLLTO;
            case "do_chain": return Words.TT_L_CHAIN;
            case "render": return Words.TT_L_RENDER;
            case "film": return Words.TT_L_FILM;
        }
        return name;
    }

    /** 本次调用的显示名（像 shell—读取文件那样按动作说人话）；认不出就退回工具短标签。 */
    static String verb(String name, JSONObject a) {
        if (name == null) return "?";
        String act = Csv.lower(a == null ? "" : a.optString("action", "")).trim();
        try {
            if (name.equals("see")) {
                if (act.length() == 0) act = "shot";
                if (act.equals("shot")) return Words.TT_V_SHOT;
                if (act.equals("ocr")) return Words.TT_V_OCR;
                if (act.equals("ui")) return Words.TT_V_UI;
                if (act.equals("texts")) return Words.TT_V_TEXTS;
                if (act.equals("windows")) return Words.TT_V_WINDOWS;
                return label(name);
            }
            if (name.equals("act")) {
                if (act.length() == 0) act = "tap";
                if (act.equals("tap")) return Words.TT_V_TAP;
                if (act.equals("longpress")) return Words.TT_V_LONG;
                if (act.equals("swipe")) return Words.TT_V_SWIPE;
                if (act.equals("key")) return Words.TT_V_KEY;
                return label(name);
            }
            if (name.equals("file")) {
                if (act.length() == 0) act = "info";
                if (act.equals("info")) return Words.TT_V_SHEET_INFO;
                if (act.equals("read")) return Words.TT_V_SHEET_READ;
                if (act.equals("query")) return Words.TT_V_SHEET_QUERY;
                if (act.equals("export")) return Words.TT_V_SHEET_EXPORT;
                if (act.equals("preview")) return Words.TT_V_SHEET_PREVIEW;
                if (act.equals("find")) return Words.TT_V_FILE_FIND;
                if (act.equals("download")) return Words.TT_V_FILE_DL;
                return label(name);
            }
            if (name.equals("gradle")) {
                String d = a == null ? "" : a.optString("download", "0");
                return ("1".equals(d) || "true".equals(d)) ? Words.TT_V_GRADLE_ENV : Words.TT_V_GRADLE_CHECK;
            }
            if (name.equals("film")) return Words.TT_V_FILM;
            if (name.equals("render")) {
                String fm = Csv.lower(a == null ? "" : a.optString("format", "png")).trim();
                if (fm.length() == 0) fm = "png";
                if (fm.equals("pdf")) return Words.TT_V_RENDER_PDF;
                if (fm.equals("html")) return Words.TT_V_RENDER_HTML;
                if (fm.equals("png")) return Words.TT_V_RENDER_PNG;
                return label(name);
            }
            if (name.equals("install")) return Words.TT_V_INSTALL;
        } catch (Throwable t) { }
        return label(name);
    }

    /** 不带图标、给通知标题用的显示名；shell 用命令功能词。 */
    public static String display(String name, JSONObject a) {
        if ("shell".equals(name)) {
            String w = shellWord(a == null ? "" : a.optString("command", ""));
            return w.length() == 0 ? label(name) : shellName(w);
        }
        return verb(name, a);
    }

    /** 气泡第一行：图标 显示名 · 摘要。 */
    public static String line(String name, JSONObject a) {
        if ("shell".equals(name)) return shellAction(a == null ? "" : a.optString("command", ""));   // ★89.9 用户口径：命令只说功能、参数不上屏
        String ic = icon(name);
        String s = summary(name, a);
        String head = (ic.length() == 0 ? "" : ic + " ") + verb(name, a);
        return s.length() == 0 ? head : head + " · " + s;
    }

    /** 胶囊用：与 line 同一句话，只去掉前面的图案（12-14 用户口径：胶囊上不显示图标）。 */
    public static String linePlain(String name, JSONObject a) {
        String s = line(name, a);
        String ic = icon(name);
        if (ic != null && ic.length() > 0 && s.startsWith(ic)) s = s.substring(ic.length()).trim();
        return s;
    }

    /** 有区分度的摘要（敏感一律不上屏）。 */
    /** see 的摘要：动作名已经由 verb() 说了，这里只补细节（整屏／指定区域／最多几个）。 */
    private static String seeSummary(JSONObject a) {
        String act = Csv.lower(a == null ? "" : a.optString("action", "shot")).trim();
        if (act.length() == 0) act = "shot";
        if (act.equals("ocr")) return (a.optString("region", "").length() > 0) ? Words.TT_S_REGION : Words.TT_S_FULL;
        if (act.equals("ui")) return (a.optString("max", "").length() > 0) ? String.format(Words.TT_S_UPTO, a.optString("max")) : "";
        return "";
    }

    public static String summary(String name, JSONObject a) {
        if (name == null) return "";
        if (name.equals("install")) {
            String ap = a.optString("apk", "").trim();
            return ap.length() == 0 ? Words.TT_S_LATEST : clip(ap.substring(ap.lastIndexOf('/') + 1), 24);
        }
        try {
            if (name.equals("see")) return seeSummary(a);
            if (name.equals("shell")) return "";   // ★89.9：命令由 line() 直出中文功能（shell—读取文件）
            if (name.equals("input")) return String.format(Words.TT_S_HIDE, a.optString("text", "").length());
            if (name.equals("paste")) return String.format(Words.TT_S_HIDE, a.optString("text", "").length());
            if (name.equals("file")) {
                String act = Csv.lower(a.optString("action", "info")).trim();
                if (act.length() == 0) act = "info";
                if (act.equals("download")) return hostOnly(clean(a.optString("url", "")));
                String fn = fileTail(a.optString("path", ""));
                String tail = fn.length() == 0 ? "" : " " + fn;
                if (act.equals("find")) {
                    String n = clean(a.optString("name", ""));
                    return n.length() == 0 ? Words.TT_S_FIND_SHEET : String.format(Words.TT_S_FIND, clip(n, 14));
                }
                if (act.equals("info")) return tail.trim();
                if (act.equals("read")) {
                    String rg = clean(a.optString("range", ""));
                    return (rg.length() == 0 ? Words.TT_S_PART : clip(rg, 12)) + tail;
                }
                if (act.equals("query")) {
                    String sql = Csv.lower(a.optString("sql", ""));
                    String k = sql.indexOf("count(") >= 0 ? Words.TT_S_COUNT : (sql.indexOf("sum(") >= 0 ? Words.TT_S_SUM : Words.TT_S_QUERY);
                    return k + tail;
                }
                if (act.equals("export")) {
                    String fm = Csv.lower(a.optString("format", "xlsx")).trim();
                    return (fm.length() == 0 ? "xlsx" : fm) + tail;
                }
                if (act.equals("preview")) return tail.trim();
                return tail.length() == 0 ? "" : tail.trim();
            }
            if (name.equals("act")) {
                String aa = Csv.lower(a.optString("action", "tap")).trim();
                if (aa.length() == 0) aa = "tap";
                if (aa.equals("tap") || aa.equals("longpress")) return "(" + a.optString("x", "?") + ", " + a.optString("y", "?") + ")";
                if (aa.equals("swipe")) return "(" + a.optString("x1", "?") + ", " + a.optString("y1", "?") + ")→(" + a.optString("x2", "?") + ", " + a.optString("y2", "?") + ")";
                if (aa.equals("key")) return a.optString("key", "");
                return "";
            }
            if (name.equals("tap_text") || name.equals("wait_text") || name.equals("scroll_to_text")) {
                String t = a.optString("text", "");
                String d = a.optString("desc", "");
                if (t.length() == 0) t = d;
                if (t.length() == 0) t = a.optString("id", "");
                return t.length() == 0 ? "" : String.format(Words.TT_S_QUOTE, clip(clean(t), 18));
            }
            if (name.equals("scroll")) return a.optString("direction", "down");
            if (name.equals("gradle")) {
                String d = a.optString("download", "0");
                return ("1".equals(d) || "true".equals(d)) ? Words.TT_S_DOWNLOAD : "";
            }
            if (name.equals("render")) return fileTail(a.optString("out", ""));
            if (name.equals("film")) {
                String fi = a.optString("id", "").trim();
                if (fi.length() > 0) return String.format(java.util.Locale.ROOT, Words.TT_S_FILM_ID, clip(clean(fi), 12));
                String fs = a.optString("stop", "0");
                if ("1".equals(fs) || "true".equals(fs)) return Words.TT_S_FILM_STOP;
                String fo = fileTail(a.optString("out", ""));
                if (fo.length() > 0) return fo;
                String fr = a.optString("recent", "0");
                if (fr.length() > 0 && !"0".equals(fr)) return String.format(java.util.Locale.ROOT, Words.TT_S_FILM_RECENT, fr);
                return "";
            }
            if (name.equals("do_chain")) return String.format(Words.TT_S_STEPS, steps(a.optString("steps", "")));
            if (name.equals("help")) return a.optString("tool", "").length() > 0 ? a.optString("tool") : Words.TT_S_ALL;
            if (name.equals("scroll_to_text")) return "";
            return "";
        } catch (Throwable t) { return ""; }
    }

    /** sheet 摘要用：只留文件名末段（去路径去扩展名），截 18 字。 */
    static String fileTail(String p) {
        String s = p == null ? "" : p.trim();
        if (s.length() == 0) return "";
        int k = s.lastIndexOf('/');
        if (k >= 0) s = s.substring(k + 1);
        int d = s.lastIndexOf('.');
        if (d > 0) s = s.substring(0, d);
        return clip(clean(s), 18);
    }

    /** 目录末段：气泡里只说工程名，不铺整条路径。 */
    static String dirTail(String p) {
        String s = p == null ? "" : p.trim();
        if (s.length() == 0) return "";
        while (s.length() > 1 && s.endsWith("/")) s = s.substring(0, s.length() - 1);
        int k = s.lastIndexOf('/');
        if (k >= 0) s = s.substring(k + 1);
        return clip(clean(s), 18);
    }

    /** shell：不显命令开头（都一样），取「关键子命令 ＋ 对象」。
     *  ★66：①看**最后一段**（`cd /x && sh a.sh` ⇒ `sh a.sh`，不被前面的定义／切换段带偏）
     *        ②跳过以 { 或 ( 结尾的 token（日志里出过 `⌘ 执行命令 · F() {`）。 */
    static String shellBrief(String cmd) {
        if (cmd == null) return "";
        String c = cmd.trim();
        for (int guard = 0; guard < 6; guard++) {
            int sp = c.indexOf(' ');
            if (sp <= 0) break;
            String head = c.substring(0, sp);
            int eq = head.indexOf('=');
            if (eq > 0 && !head.startsWith("=")) c = c.substring(sp + 1).trim(); else break;
        }
        if (c.startsWith("nohup ")) c = c.substring(6).trim();
        String best = c;
        String[] seg = c.split("&&|\\|\\||;|\\||\n");
        for (int i = seg.length - 1; i >= 0; i--) {
            String s = seg[i].trim();
            if (s.length() == 0 || isScriptToken(s)) continue;
            best = s;
            break;
        }
        String[] tk = best.split("\\s+");
        String first = "", second = "";
        for (int i = 0; i < tk.length; i++) {
            String t = tk[i];
            if (t.length() == 0 || isScriptToken(t)) continue;
            if (first.length() == 0) { first = t; continue; }
            if (t.length() > 24) {
                int sl = t.lastIndexOf('/');
                t = (sl >= 0 && sl + 1 < t.length()) ? t.substring(sl + 1) : t;
                if (t.length() > 20) t = t.substring(0, 20);
            }
            second = t;
            break;
        }
        if (first.length() == 0) first = Words.TT_S_SCRIPT;
        return clean(second.length() == 0 ? first : first + " " + second);
    }

    /** 是不是"脚本结构"token（`F() {`、`{`、`(subshell` 之类）：66 起一律不当摘要。 */
    private static boolean isScriptToken(String t) {
        if (t == null || t.length() == 0) return true;
        char c0 = t.charAt(0), c1 = t.charAt(t.length() - 1);
        if (c0 == '{' || c0 == '(' || c1 == '{' || c1 == '(') return true;
        if (t.indexOf('(') >= 0 || t.indexOf(')') >= 0 || t.indexOf('{') >= 0 || t.indexOf('}') >= 0) return true;
        return false;
    }

    static int steps(String json) {
        if (json == null) return 0;
        int n = 0, i = -1;
        while ((i = json.indexOf("\"act\"", i + 1)) >= 0) n++;
        return n;
    }

    /** 胶囊用：下载只报主机名，不带路径末段（12-14 用户口径：副行别被挤烂）。 */
    static String hostOnly(String url) {
        if (url == null || url.length() == 0) return "";
        try {
            int i = url.indexOf("://");
            String rest = i >= 0 ? url.substring(i + 3) : url;
            int sl = rest.indexOf('/');
            String host = sl >= 0 ? rest.substring(0, sl) : rest;
            return clip(host, 26);
        } catch (Throwable t) { return clip(url, 26); }
    }

    static String hostOf(String url) {
        if (url == null || url.length() == 0) return "";
        try {
            int i = url.indexOf("://");
            String rest = i >= 0 ? url.substring(i + 3) : url;
            int sl = rest.indexOf('/');
            String host = sl >= 0 ? rest.substring(0, sl) : rest;
            if (host.length() == 0) return clip(url, 30);
            String tail = "";
            if (sl >= 0) {
                String p = rest.substring(sl);
                int q = p.indexOf('?');
                if (q >= 0) p = p.substring(0, q);
                int ls = p.lastIndexOf('/');
                if (ls >= 0 && ls + 1 < p.length()) tail = " " + p.substring(ls + 1);
            }
            return clip(host + tail, 42);
        } catch (Throwable t) { return clip(url, 30); }
    }

    /** ★敏感打码：token=／口令／password／secret 之类的值一律 ****。 */
    static String clean(String s) {
        if (s == null) return "";
        String r = s.replace('\n', ' ');
        try {
            r = r.replaceAll("(?i)(token|passwd|password|pass|secret|apikey|api_key|key|口令|密码)([\\s]*[=:：][\\s]*)([^\\s&,\"'）)]{1,120})", "$1$2****");
        } catch (Throwable t) { }
        return r;
    }

    static String clip(String s, int max) {
        if (s == null) return "";
        s = s.replace('\n', ' ').trim();
        return s.length() > max ? s.substring(0, max) + "…" : s;
    }

    // ═════════ 74 号单（2026-10-16）· 工具按「定位」分簇（界面列表用；簇顺序＝界面顺序） ═════════
    /** {工具名（逗号分隔）}——19 个工具一个不漏、一个不重；簇名在 Words.TT_C_*。 */
    static final String[][] CLUSTERS = {
        {"see"},
        {"act,input,paste,tap_text,wait_text,scroll,scroll_to_text,do_chain"},
        {"status,help"},
        {"file"},
        {"install,shell"},
        {"gradle"},
        {"render,film"},
    };

    /** 簇数（与 CLUSTERS 行数一致；验收 grep 对表用）。 */
    public static int clusterCount() { return CLUSTERS.length; }
    public static String clusterName(int i) {
        switch (i) {
            case 0: return Words.TT_C_SEE;
            case 1: return Words.TT_C_ACT;
            case 2: return Words.TT_C_MSG;
            case 3: return Words.TT_C_FILE;
            case 4: return Words.TT_C_PKG;
            case 5: return Words.TT_C_GRADLE;
            case 6: return Words.TT_C_RENDER;
        }
        return "";
    }
    /** 第 i 簇的工具名数组。 */
    public static String[] clusterTools(int i) {
        if (i < 0 || i >= CLUSTERS.length) return new String[0];
        String[] a = CLUSTERS[i][0].split(",");
        for (int k = 0; k < a.length; k++) a[k] = a[k].trim();
        return a;
    }

    /** 簇里工具总数（＝T 的行数时说明不漏；验收 grep 对表用）。 */
    public static int clusterToolCount() {
        int n = 0;
        for (int i = 0; i < CLUSTERS.length; i++) n += clusterTools(i).length;
        return n;
    }

    /** 未就绪的整簇变灰：返回空串＝可用；否则＝"为什么不可用／需要什么"（人话，界面直接显示）。 */
    public static String clusterWhy(int i, boolean a11yOk, boolean envOk, boolean shxOk, boolean filesOk) {
        if (i == 0 || i == 1) return a11yOk ? "" : Words.TT_W_A11Y;
        if (i == 4) {
            if (!envOk) return Words.TT_W_ENV;
            if (!shxOk) return Words.TT_W_SHX;
            return "";
        }
        // 12-09：构建环境必须落在公有目录。缺「所有文件访问」时 Home 退到 App 私有目录，
        // 文件管理器碰不到，装好了也用不上——整簇灰掉，别让人以为能干活。
        if (i == 5 && !filesOk) return Words.TT_W_FILES;
        return "";
    }

    // ═════════ 89.9 号单（2026-10-18）· shell 说人话：命令第一个词 → 中文功能 ═════════
    /** 命令开头 → 中文功能；气泡写成 `shell—读取文件`（长破折号连接），参数一律不进气泡。 */
    // 第二列是中文功能词，同时是通知图标的逻辑键（Notifier.iconFor 按它比）；显示时经 shellName() 换语言。
    static final String[][] SH = {
        {"ls", "读取文件"}, {"find", "读取文件"}, {"stat", "读取文件"}, {"cat", "读取文件"},
        {"head", "读取文件"}, {"tail", "读取文件"}, {"wc", "读取文件"}, {"less", "读取文件"},
        {"more", "读取文件"}, {"sed", "读取文件"}, {"awk", "读取文件"}, {"sort", "读取文件"},
        {"uniq", "读取文件"}, {"cut", "读取文件"}, {"tr", "读取文件"},
        {"grep", "查找内容"},
        {"du", "查看空间"}, {"df", "查看空间"},
        {"cp", "修改文件"}, {"mv", "修改文件"}, {"rm", "修改文件"}, {"mkdir", "修改文件"},
        {"touch", "修改文件"}, {"chmod", "修改文件"}, {"ln", "修改文件"},
        {"am", "操作应用"},
        {"pm", "管理应用"},
        {"cmd", "调用系统"},
        {"settings", "修改设置"}, {"content", "修改设置"},
        {"dumpsys", "读取系统状态"},
        {"logcat", "读取日志"},
        {"getprop", "读取系统属性"}, {"setprop", "读取系统属性"},
        {"ps", "查看进程"}, {"top", "查看进程"},
        {"kill", "结束进程"},
        {"curl", "网络请求"}, {"wget", "网络请求"}, {"ping", "网络请求"}, {"nc", "网络请求"},
        {"sh", "运行脚本"}, {"bash", "运行脚本"},
        {"sleep", "等待"},
        {"date", "读取时间"},
        {"unzip", "解包"}, {"tar", "解包"},
        {"sha256sum", "计算校验"}, {"md5sum", "计算校验"}, {"base64", "计算校验"},
    };

    /** 气泡第一行：`shell—中文功能`；认不出的一律 `shell—执行命令`（回退，不报错）。 */
    public static String shellAction(String cmd) {
        String f = shellWord(cmd);
        return "shell—" + (f.length() == 0 ? Words.TT_SH_EXEC : shellName(f));
    }

    /** shell 功能词（中文是逻辑键，通知图标也按它判）→ 当前语言的说法；认不出就原样。 */
    static String shellName(String zh) {
        if (zh == null) return "";
        switch (zh) {
            case "读取文件": return Words.TT_SH_READ;
            case "查找内容": return Words.TT_SH_GREP;
            case "查看空间": return Words.TT_SH_SPACE;
            case "修改文件": return Words.TT_SH_WRITE;
            case "操作应用": return Words.TT_SH_APP;
            case "管理应用": return Words.TT_SH_PKG;
            case "调用系统": return Words.TT_SH_SYS;
            case "修改设置": return Words.TT_SH_SET;
            case "读取系统状态": return Words.TT_SH_STAT;
            case "读取日志": return Words.TT_SH_LOG;
            case "读取系统属性": return Words.TT_SH_PROP;
            case "查看进程": return Words.TT_SH_PS;
            case "结束进程": return Words.TT_SH_KILL;
            case "网络请求": return Words.TT_SH_NET;
            case "运行脚本": return Words.TT_SH_RUN;
            case "等待": return Words.TT_SH_WAIT;
            case "读取时间": return Words.TT_SH_TIME;
            case "解包": return Words.TT_SH_UNZIP;
            case "计算校验": return Words.TT_SH_HASH;
            case "执行命令": return Words.TT_SH_EXEC;
        }
        return zh;
    }


    /** 第一个能映射的词：跳过 cd／export／env／true／set／sudo／su／nohup 与变量赋值、选项、路径前缀。 */
    static String shellWord(String cmd) {
        if (cmd == null) return "";
        String[] tk = cmd.replace('\n', ' ').split("[\\s;|&()`<>]+");
        for (int i = 0; i < tk.length; i++) {
            String t = tk[i].trim();
            while (t.length() > 0 && (t.charAt(0) == '\'' || t.charAt(0) == '"')) t = t.substring(1);
            while (t.length() > 0 && (t.charAt(t.length() - 1) == '\'' || t.charAt(t.length() - 1) == '"')) t = t.substring(0, t.length() - 1);
            if (t.length() == 0 || t.startsWith("-") || t.startsWith("#")) continue;
            int sl = t.lastIndexOf('/');
            if (sl >= 0) { if (sl + 1 >= t.length()) continue; t = t.substring(sl + 1); }
            if (t.indexOf('=') >= 0) continue;   // A=1 变量赋值
            if (t.equals("cd") || t.equals("export") || t.equals("env") || t.equals("true")
                || t.equals("set") || t.equals("sudo") || t.equals("su") || t.equals("nohup")) continue;
            for (int k = 0; k < SH.length; k++) if (SH[k][0].equals(t)) return SH[k][1];
        }
        return "";
    }
}

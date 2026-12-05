package app.reticle;

import android.content.Context;
import android.net.Uri;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

/**
 * PDF 字体管理：常规体与粗体都在 运行目录/fonts/ 下，一律不随包。
 *
 * 只收静态 TrueType（glyf 轮廓）：OTF(CFF) / TTC 集合 / 可变字体在 PDF 里都会退成 Type3 路径，
 * 看着一样但选不中、搜不到，理由见 PdfMake 头部注释。
 *
 * 文件名固定两个：pdf.ttf 常规体，pdf-bold.ttf 粗体。
 * 下载走 Downloader（续传、sha256、后台任务与通知都是现成的），目标目录由 Downloader 白名单放行。
 */
public class Fonts {

    public static final String REG_NAME = "pdf.ttf";
    public static final String BOLD_NAME = "pdf-bold.ttf";

    /** 霞鹜文楷轻便版 v1.530（SIL OFL 1.1）。CDN 取仓库内文件，比 Release 资产快得多。 */
    private static final String BASE = "https://cdn.jsdelivr.net/gh/lxgw/LxgwWenKai-Lite@v1.530/fonts/TTF/";
    public static final String URL_REG = BASE + "LXGWWenKaiLite-Regular.ttf";
    public static final String SHA_REG = "f799a538a3355877e597a0ae04050e897932c9ae7689eb9227c2953c5dd549ea";
    public static final String URL_BOLD = BASE + "LXGWWenKaiLite-Medium.ttf";
    public static final String SHA_BOLD = "9282063131640c9558a102560cf6d6f8ecc4bb441e74f2bcff032ce4786238d0";
    public static final long SZ_REG = 13949472L, SZ_BOLD = 13801408L;

    public static File dir(Context c) {
        File d = new File(Home.get(c), "fonts");
        try { if (!d.exists()) d.mkdirs(); } catch (Throwable t) { }
        return d;
    }

    public static File reg(Context c) { return new File(dir(c), REG_NAME); }

    public static File bold(Context c) { return new File(dir(c), BOLD_NAME); }

    public static File of(Context c, boolean boldFile) { return boldFile ? bold(c) : reg(c); }

    /** 静态 TrueType：0x00010000 或 'true'；OTTO 是 CFF，ttcf 是集合，都算不认 */
    public static boolean staticTtf(File f) {
        try {
            java.io.RandomAccessFile r = new java.io.RandomAccessFile(f, "r");
            byte[] b = new byte[4];
            int n = r.read(b);
            r.close();
            if (n < 4) return false;
            int tag = ((b[0] & 0xFF) << 24) | ((b[1] & 0xFF) << 16) | ((b[2] & 0xFF) << 8) | (b[3] & 0xFF);
            return tag == 0x00010000 || tag == 0x74727565;
        } catch (Throwable t) { return false; }
    }

    public static boolean usable(File f) {
        return f != null && f.isFile() && f.length() > 100000 && staticTtf(f);
    }

    public static String human(long b) {
        if (b >= 1024L * 1024L) return String.format(Locale.ROOT, "%.1f MB", b / 1048576.0);
        return String.format(Locale.ROOT, "%d KB", Math.max(1L, (b + 1023) / 1024));
    }


    /** 从系统文件选择器装一个字体；失败就把临时文件删干净 */
    public static String install(Context c, Uri u, boolean boldFile) {
        File target = of(c, boldFile);
        File tmp = new File(dir(c), target.getName() + ".import");
        InputStream in = null;
        FileOutputStream fo = null;
        try {
            in = c.getContentResolver().openInputStream(u);
            if (in == null) return Words.CF_FONT_FAIL_READ;
            fo = new FileOutputStream(tmp);
            byte[] buf = new byte[65536];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > 80L * 1024L * 1024L) {
                    try { fo.close(); } catch (Throwable t) { }
                    try { in.close(); } catch (Throwable t) { }
                    tmp.delete();
                    return Words.CF_FONT_FAIL_BIG;
                }
                fo.write(buf, 0, n);
            }
            fo.close();
            fo = null;
            in.close();
            in = null;
        } catch (Throwable t) {
            try { if (fo != null) fo.close(); } catch (Throwable t2) { }
            try { if (in != null) in.close(); } catch (Throwable t2) { }
            tmp.delete();
            return Words.CF_FONT_FAIL_READ;
        }
        if (tmp.length() < 100000) { tmp.delete(); return Words.CF_FONT_FAIL_SMALL; }
        if (!staticTtf(tmp)) { tmp.delete(); return Words.CF_FONT_FAIL_TTF; }
        if (target.exists()) target.delete();
        if (!tmp.renameTo(target)) {
            tmp.delete();
            return Words.CF_FONT_FAIL_MOVE;
        }
        return String.format(Locale.ROOT, Words.CF_FONT_OK_FMT,
                boldFile ? Words.CF_FONT_TAG_BOLD : Words.CF_FONT_TAG_REG, target.getName(), human(target.length()));
    }

    /** 删掉两个字体文件，回到系统字体 */
    public static String clear(Context c) {
        File a = reg(c), b = bold(c);
        boolean had = a.exists() || b.exists();
        try { if (a.exists()) a.delete(); } catch (Throwable t) { }
        try { if (b.exists()) b.delete(); } catch (Throwable t) { }
        return had ? Words.CF_FONT_CLEARED : Words.CF_FONT_CLEAR_NONE;
    }

    /** 起一个下载任务；Downloader 会自己决定当场下完还是转后台并挂通知 */
    public static String download(Context c, boolean boldFile) {
        try {
            File d = dir(c);
            JSONObject a = new JSONObject();
            a.put("url", boldFile ? URL_BOLD : URL_REG);
            a.put("dir", d.getAbsolutePath());
            a.put("name", boldFile ? BOLD_NAME : REG_NAME);
            a.put("sha256", boldFile ? SHA_BOLD : SHA_REG);
            a.put("force", 1);
            return Downloader.download(c, a);
        } catch (Throwable t) {
            return String.format(Locale.ROOT, Words.CF_FONT_DL_FAIL_FMT, t.toString());
        }
    }

    /** 系统里那颗同族粗体的路径，PdfMake 找不到用户粗体时用它 */
    public static final String[] SYS_BOLD = {
        "/system/fonts/DroidSansBoldBBK.ttf",
        "/system/fonts/DroidSansBold.ttf",
    };

    // ═════════ 预置字体库，1.1.51 ═════════
    // 布局：每套独占 fonts/lib/<key>/，常规体 reg.ttf 与粗体 bold.ttf 成套；
    //       fonts/default.txt 记当前默认那套的 key（"custom" 表示老的自定义槽 pdf.ttf）。
    // 为什么这样：用户下载的字体是给助手选用的备选，不是把应用锁死成一种。助手不指定时用默认那套，
    //       需要别的风格时按 key 点名（style.font=song），三套可以同时躺在盘上。
    // 只收静态 TrueType 且成对：可变 TTF 与 OTF 在 PdfDocument 里都退 Type3，假粗体那一行同样退，
    //       2026-11-10 实测见 render-技术文档 §十三。
    // 链接只走 jsDelivr：GitHub raw 实测 14 KB/s、Release 资产 38 KB/s，13 MB 要下半小时。

    public static final class Preset {
        public final String key, name, desc, license;
        public final String urlReg, shaReg, urlBold, shaBold;
        public final long szReg, szBold;

        Preset(String key, String name, String desc, String license,
               String urlReg, String shaReg, long szReg,
               String urlBold, String shaBold, long szBold) {
            this.key = key; this.name = name; this.desc = desc; this.license = license;
            this.urlReg = urlReg; this.shaReg = shaReg; this.szReg = szReg;
            this.urlBold = urlBold; this.shaBold = shaBold; this.szBold = szBold;
        }
    }

    private static final String JD = "https://cdn.jsdelivr.net/gh/";

    /** 楷体。作者把 Bold 改名 Medium，所以粗体那格是 Medium，比系统粗体轻 */
    public static final Preset WENKAI = new Preset("wenkai", "霞鹜文楷轻便版", "楷书风格，横细竖粗，带手写笔意", "SIL OFL 1.1",
            URL_REG, SHA_REG, SZ_REG, URL_BOLD, SHA_BOLD, SZ_BOLD);

    /** 宋体。Adobe 子集 CN 的社区静态 TTF 转换件 */
    public static final Preset SONG = new Preset("song", "思源宋体", "宋体风格，横细竖粗，末笔有衬线，适合正式文书", "SIL OFL 1.1",
            JD + "junmer/source-han-serif-ttf@master/SubsetTTF/CN/SourceHanSerifCN-Regular.ttf",
            "1e60cc2eedfa25bf5e4ecaa794402f581ad770d4c8be46d338bf52064b307ec7", 13013172L,
            JD + "junmer/source-han-serif-ttf@master/SubsetTTF/CN/SourceHanSerifCN-Bold.ttf",
            "84c24723a47537fcf5057b788a51c41978ee6173931f19b8a9f5a4595b677dc9", 12865080L);

    /** 黑体。静态 TTF，体积比其他两款大 */
    public static final Preset HEI = new Preset("hei", "思源黑体", "黑体风格，笔画粗细均匀，小字号清晰", "SIL OFL 1.1",
            JD + "minghuli/source-han-sans-sc-ttf@master/dist/SourceHanSansSC-Regular.ttf",
            "3d96a8cd4416450a64e643e9871649fa6a40dcc8569ada7ae1f4ec0f7017c809", 16570464L,
            JD + "minghuli/source-han-sans-sc-ttf@master/dist/SourceHanSansSC-Bold.ttf",
            "c09a17116ddef92d6b6e993eef28e2ca26478e7c3e1ca4600fcdee5adad1cc2e", 16423528L);

    public static final Preset[] PRESETS = { WENKAI, SONG, HEI };

    /** 默认指针文件，内容是一行 key，空文件表示没有默认 */
    public static final String DEFAULT_NAME = "default.txt";
    public static final String CUSTOM = "custom";

    public static Preset byKey(String k) {
        if (k == null) return null;
        String s = k.trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i].key.equals(s)) return PRESETS[i];
        return null;
    }

    public static File lib(Context c, String key) { return new File(dir(c), "lib/" + key); }

    public static File libReg(Context c, String key) { return new File(lib(c, key), "reg.ttf"); }

    public static File libBold(Context c, String key) { return new File(lib(c, key), "bold.ttf"); }

    public static File defaultFile(Context c) { return new File(dir(c), DEFAULT_NAME); }

    /** 当前默认的 key，没有就是空串 */
    public static String currentKey(Context c) {
        try {
            File f = defaultFile(c);
            if (!f.isFile()) return "";
            byte[] b = new byte[(int) Math.min(64L, f.length())];
            java.io.FileInputStream in = new java.io.FileInputStream(f);
            int n = in.read(b);
            in.close();
            if (n <= 0) return "";
            return new String(b, 0, n, "UTF-8").trim().toLowerCase(Locale.ROOT);
        } catch (Throwable t) { return ""; }
    }

    public static void setDefault(Context c, String key) {
        try {
            java.io.FileOutputStream o = new java.io.FileOutputStream(defaultFile(c));
            o.write((key == null ? "" : key).getBytes("UTF-8"));
            o.close();
        } catch (Throwable t) { }
    }

    private static boolean ok(File f) { return f != null && f.isFile() && f.length() > 100000; }

    /** 这一套是否已完整下载在库里 */
    public static boolean have(Context c, Preset p) {
        return ok(libReg(c, p.key)) && ok(libBold(c, p.key));
    }

    public static boolean isDefault(Context c, Preset p) {
        return p != null && p.key.equals(currentKey(c));
    }

    /** 有任何可用字体（默认、库里任意一套、或者老的自定义槽） */
    public static boolean anyInstalled(Context c) {
        if (ok(defaultReg(c)) || ok(defaultBold(c))) return true;
        for (int i = 0; i < PRESETS.length; i++) if (have(c, PRESETS[i])) return true;
        return false;
    }

    /** 助手不指定字体时用哪一份；null＝回系统字体 */
    public static File defaultReg(Context c) {
        String k = currentKey(c);
        if (CUSTOM.equals(k)) return ok(reg(c)) ? reg(c) : null;
        Preset p = byKey(k);
        if (p != null) return ok(libReg(c, p.key)) ? libReg(c, p.key) : fallbackLegacy(c);
        return fallbackLegacy(c);
    }

    public static File defaultBold(Context c) {
        String k = currentKey(c);
        if (CUSTOM.equals(k)) return ok(bold(c)) ? bold(c) : null;
        Preset p = byKey(k);
        if (p != null) return ok(libBold(c, p.key)) ? libBold(c, p.key) : fallbackLegacy(c, true);
        return fallbackLegacy(c, true);
    }

    /** 指定 key 对应的粗体；预设取库里的，其余取自定义槽 */
    public static File boldFor(Context c, String key) {
        Preset p = byKey(key);
        if (p != null) { File f = libBold(c, p.key); return ok(f) ? f : null; }
        return ok(bold(c)) ? bold(c) : null;
    }

    /** 没写 default.txt 的老装法：仍认 fonts/pdf.ttf 与 pdf-bold.ttf */
    private static File fallbackLegacy(Context c) { return ok(reg(c)) ? reg(c) : null; }

    private static File fallbackLegacy(Context c, boolean boldFile) {
        return boldFile ? (ok(bold(c)) ? bold(c) : null) : fallbackLegacy(c);
    }

    /**
     * style.font / style.fontBold 的取值解析，认三种写法：
     *   预设 key，如 song      → fonts/lib/song/reg.ttf（boldFile 时取 bold.ttf）
     *   相对运行目录的路径      → 运行目录/xxx.ttf
     *   绝对路径               → 原样
     * 返回 null 表示这个写法不认识或文件不存在，由调用方报错，不猜。
     */
    public static File resolve(Context c, String name, boolean boldFile) {
        if (name == null) return null;
        String s = name.trim();
        if (s.length() == 0) return null;
        Preset p = byKey(s);
        if (p != null) {
            File f = boldFile ? libBold(c, p.key) : libReg(c, p.key);
            return f.isFile() ? f : null;
        }
        if (looksLikeName(s)) return null;
        File f = new File(s);
        if (!f.isAbsolute()) f = new File(Home.get(c), s);
        return f;
    }

    /** 既没有斜杠也没有扩展名，当作「字体名」而不是路径 */
    public static boolean looksLikeName(String s) {
        return s.indexOf('/') < 0 && s.indexOf('.') < 0;
    }

    public static String keysLine() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PRESETS.length; i++) {
            if (i > 0) sb.append(' ');
            sb.append(PRESETS[i].key);
        }
        return sb.toString();
    }

    /** 回执里那行「字体库」，只列已经在盘上的 */
    public static String installedLine(Context c) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < PRESETS.length; i++) {
            if (!have(c, PRESETS[i])) continue;
            if (sb.length() > 0) sb.append('、');
            sb.append(PRESETS[i].name).append('(').append(PRESETS[i].key).append(')');
        }
        if (sb.length() == 0) return Words.RP_FONTLIB_NONE;
        return String.format(Locale.ROOT, Words.RP_FONTLIB_FMT, sb.toString());
    }

    /** 状态卡三行：默认是谁、常规体、粗体 */
    public static String status(Context c) {
        String k = currentKey(c);
        String who;
        Preset p = byKey(k);
        if (p != null) who = p.name;
        else if (CUSTOM.equals(k)) who = Words.CF_LIB_STATE_CUSTOM;
        else who = Words.CF_FONT_NONE;
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.CF_LIB_DEFAULT_FMT, who));
        sb.append('\n').append(slot(Words.CF_FONT_TAG_REG, defaultReg(c)));
        sb.append('\n').append(slot(Words.CF_FONT_TAG_BOLD, defaultBold(c)));
        return sb.toString();
    }

    private static String slot(String tag, File f) {
        if (f == null) return String.format(Locale.ROOT, Words.CF_FONT_LINE_NONE_FMT, tag, Words.CF_FONT_NONE);
        String extra = staticTtf(f) ? Words.CF_FONT_KIND_OK : Words.CF_FONT_KIND_BAD;
        return String.format(Locale.ROOT, Words.CF_FONT_LINE_FMT, tag, f.getName(), human(f.length()), extra);
    }

    /** 下一套：下载到 fonts/lib/<key>/，两个文件都齐了就把默认指向它 */
    public static String applyPreset(Context c, Preset p) {
        String m = queue(c, p.urlReg, libReg(c, p.key), p.shaReg);
        if (m != null) return m;
        m = queue(c, p.urlBold, libBold(c, p.key), p.shaBold);
        if (m != null) return m;
        setDefault(c, p.key);
        return Words.CF_LIB_QUEUED;
    }

    /** 把已装好的一套设为默认，不复制文件，只改一行指针 */
    public static String usePreset(Context c, Preset p) {
        if (!have(c, p)) return String.format(Locale.ROOT, Words.CF_LIB_NOT_READY_FMT, p.name);
        setDefault(c, p.key);
        return String.format(Locale.ROOT, Words.CF_LIB_SET_DEFAULT_FMT, p.name);
    }

    public static String deletePreset(Context c, Preset p) {
        boolean had = false;
        try { File a = libReg(c, p.key); if (a.exists()) { had = a.delete() || had; } } catch (Throwable t) { }
        try { File b = libBold(c, p.key); if (b.exists()) { had = b.delete() || had; } } catch (Throwable t) { }
        try { lib(c, p.key).delete(); } catch (Throwable t) { }
        if (isDefault(c, p)) setDefault(c, "");
        return String.format(Locale.ROOT, had ? Words.CF_LIB_DELETED_FMT : Words.CF_LIB_DELETE_NONE_FMT, p.name);
    }

    /** 1.1.51 之前只有 fonts/pdf.ttf 一套老装法：对得上某套预置就搬进库里并入默认，只做一次 */
    public static void migrate(Context c) {
        try {
            if (currentKey(c).length() > 0) return;
            if (!ok(reg(c)) || !ok(bold(c))) return;
            for (int i = 0; i < PRESETS.length; i++) {
                Preset p = PRESETS[i];
                if (reg(c).length() != p.szReg || bold(c).length() != p.szBold) continue;
                File d = lib(c, p.key);
                if (!d.exists() && !d.mkdirs()) return;
                File r = libReg(c, p.key), b = libBold(c, p.key);
                if (r.exists()) r.delete();
                if (b.exists()) b.delete();
                if (!reg(c).renameTo(r)) return;
                if (!bold(c).renameTo(b)) return;
                setDefault(c, p.key);
                return;
            }
        } catch (Throwable t) { }
    }

    /** 排一个任务到指定文件；Downloader 自己决定当场下完还是转后台，失败时把它的话原样带回来 */
    private static String queue(Context c, String url, File target, String sha) {
        try {
            target.getParentFile().mkdirs();
            JSONObject a = new JSONObject();
            a.put("url", url);
            a.put("dir", target.getParentFile().getAbsolutePath());
            a.put("name", target.getName());
            a.put("sha256", sha);
            a.put("force", 1);
            Downloader.LAST_FAIL = false;
            String r = Downloader.download(c, a);
            if (Downloader.LAST_FAIL) return r;
            return null;
        } catch (Throwable t) {
            return String.format(Locale.ROOT, Words.CF_FONT_DL_FAIL_FMT, t.toString());
        }
    }
}

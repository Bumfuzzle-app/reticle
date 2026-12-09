package app.reticle;

import android.content.Context;

import java.io.File;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 产物目录的统计与清理（12-09 加）。只认 Out.filmDir 与 Out.renderDir 两个目录，不碰别处。
 *
 * 分三类：
 *   成品   film 的 .mp4、render 的 .png/.pdf/.html/.xlsx/.csv、preview 单的抽帧 PNG
 *   中间件 .log／.diag／.state、出片单的抽帧 PNG
 *   孤儿   不属于任何单的文件（别的工具误落进来的、手工拷进来的）
 *
 * 清理只删中间件，成品一个不动。抽帧 PNG 留着等用户点清理键（12-09 拍板）。
 */
public class OutStat {

    public static final class S {
        public int files;
        public long bytes;
        public int prodFiles;
        public long prodBytes;
        public int midFiles;
        public long midBytes;
        public int orphanFiles;
        public long orphanBytes;
    }

    /** 扫一个目录。film=true 时按单号区分成品与抽帧，preview 单的 PNG 算成品。 */
    public static S scan(Context c, boolean film) {
        S s = new S();
        File d = film ? Out.filmDir(c) : Out.renderDir(c);
        Set<String> pv = film ? FilmJob.previewIds(c) : new HashSet<String>();
        File[] fs = d.listFiles();
        if (fs == null) return s;
        for (File f : fs) {
            if (!f.isFile() || f.getName().startsWith(".")) continue;
            long n = f.length();
            s.files++;
            s.bytes += n;
            int k = kind(f.getName(), film, pv);
            if (k == 1) { s.prodFiles++; s.prodBytes += n; }
            else if (k == 2) { s.midFiles++; s.midBytes += n; }
            else { s.orphanFiles++; s.orphanBytes += n; }
        }
        return s;
    }

    /** 1 成品／2 中间件／0 孤儿。 */
    static int kind(String name, boolean film, Set<String> pv) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".log") || n.endsWith(".diag") || n.endsWith(".state")) return 2;
        if (!film) {
            if (n.endsWith(".png") || n.endsWith(".pdf") || n.endsWith(".html")
                    || n.endsWith(".xlsx") || n.endsWith(".csv")) return 1;
            return 0;
        }
        if (n.endsWith(".mp4")) return 1;
        if (n.endsWith(".png")) {
            // <基名>-<序号>.png：preview 单是成品，出片单的抽帧是中间件
            String body = name.substring(0, name.length() - 4);
            int dash = body.lastIndexOf('-');
            if (dash > 0) {
                boolean num = dash + 1 < body.length();
                for (int i = dash + 1; i < body.length(); i++) {
                    char ch = body.charAt(i);
                    if (ch < '0' || ch > '9') { num = false; break; }
                }
                if (num) return pv.contains(body.substring(0, dash)) ? 1 : 2;
            }
            return 1;   // 不带序号的 PNG：当成品，别乱删
        }
        return 0;
    }

    /** 一句话：几个文件、多大、成品与中间件各多少，有孤儿就点一句。 */
    public static String line(Context c, boolean film) {
        return line(scan(c, film));
    }

    /** 已经扫过的结果拼一句话：高级页一次扫、签名与卡片共用一份，别扫两遍。 */
    public static String line(S s) {
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ROOT, Words.MA_PROD_LINE,
                s.files, Film.kb(s.bytes),
                s.prodFiles, Film.kb(s.prodBytes),
                s.midFiles, Film.kb(s.midBytes)));
        if (s.orphanFiles > 0)
            sb.append(String.format(Locale.ROOT, Words.MA_PROD_ORPHAN,
                    s.orphanFiles, Film.kb(s.orphanBytes)));
        return sb.toString();
    }

    /** 清中间件：删 .log／.diag／.state 与出片单的抽帧 PNG。返回「删了几个、多少字节」。 */
    public static String clean(Context c) {
        int n = 0;
        long b = 0;
        for (int t = 0; t < 2; t++) {
            boolean film = t == 0;
            File d = film ? Out.filmDir(c) : Out.renderDir(c);
            Set<String> pv = film ? FilmJob.previewIds(c) : new HashSet<String>();
            // 正在出片那一单不许动：.log 是它的时间线，.state 是进度，删了查询就瞎
            String live = film && FilmActivity.inst != null && FilmActivity.inst.busy
                    ? FilmActivity.sJobId : null;
            File[] fs = d.listFiles();
            if (fs == null) continue;
            for (File f : fs) {
                if (!f.isFile()) continue;
                if (live != null && f.getName().startsWith(live)) continue;
                if (kind(f.getName(), film, pv) != 2) continue;
                long len = f.length();
                if (f.delete()) { n++; b += len; }
            }
        }
        return String.format(Locale.ROOT, Words.MA_PROD_CLEANED, n, Film.kb(b));
    }
}

package app.reticle;

import android.content.Context;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * film 的单号索引与断点状态文件。
 *
 * 索引 film/.index（12-09 起固定，砍掉两态开关）：一行七列
 *   单号 \t 成品绝对路径 \t 开始毫秒 \t 源码路径 \t 源码字节 \t 源码改时间 \t preview
 * 只负责「单号 → 成品与源码」这层对应，状态真相仍是 <out>.state。
 * 最多留 20 行；同名单号先删旧行。进程重启之后 id 与 recent 还能查。
 *
 * 状态 <out>.state：一行 JSON，每 30 帧覆盖写一次（临时文件加 rename，别留半截）。
 * 不做分片、不做续渲：MediaMuxer 只在 stop() 时写 moov，被杀留下的裸 h264 播放器打不开，
 * 状态只用来「说清停在哪」，不用来接。
 */
public class FilmJob {

    /** 索引只留最近 20 单，够查、不涨。与 Film.RECENT_MAX 同一个数。 */
    static final int KEEP_ROWS = 20;

    /** 索引固定放 film 目录，与成品同一个桶：统计与清理按「一个目录」做，别再分家。 */
    static File indexFile(Context ctx) {
        return new File(Out.filmDir(ctx), ".index");
    }

    static List<String> readLines(File f) {
        List<String> out = new ArrayList<String>();
        try {
            if (!f.exists()) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String s;
            while ((s = r.readLine()) != null) if (s.trim().length() > 0) out.add(s);
            r.close();
        } catch (Throwable t) { }
        return out;
    }

    static void writeAll(File f, StringBuilder sb) {
        try {
            File t = new File(f.getAbsolutePath() + ".tmp");
            FileOutputStream fo = new FileOutputStream(t);
            fo.write(sb.toString().getBytes("UTF-8"));
            fo.close();
            if (t.renameTo(f)) return;
            FileOutputStream f2 = new FileOutputStream(f);   // rename 失败就直写，别把这份记录丢了
            f2.write(sb.toString().getBytes("UTF-8"));
            f2.close();
            t.delete();
        } catch (Throwable t2) { }
    }

    /** 记一单进索引。同名单号先删旧行：重名 out 会覆盖文件，索引也别留两条。
     *  src 为空（读源码文件之前就失败的单不会走到这里）时三列写空，pv 记 preview。 */
    public static synchronized void remember(Context ctx, String id, String out, long t0,
                                             String src, long srcSize, long srcMtime, boolean pv) {
        if (id == null || id.length() == 0) return;
        if (out == null || out.length() == 0) return;
        File f = indexFile(ctx);
        List<String> ls = readLines(f);
        List<String> keep = new ArrayList<String>();
        for (String s : ls) {
            int i = s.indexOf('\t');
            String one = i > 0 ? s.substring(0, i) : s;
            if (!one.equals(id)) keep.add(s);
        }
        keep.add(id + "\t" + out + "\t" + t0 + "\t"
                + (src == null ? "" : src) + "\t" + srcSize + "\t" + srcMtime + "\t" + (pv ? 1 : 0));
        while (keep.size() > KEEP_ROWS) keep.remove(0);
        StringBuilder sb = new StringBuilder();
        for (String s : keep) sb.append(s).append('\n');
        writeAll(f, sb);
    }

    /** 按单号找 out 绝对路径，找不到回 null。重名的取最新那条。 */
    public static synchronized String find(Context ctx, String id) {
        String[] r = row(ctx, id);
        return r == null ? null : r[1];
    }

    /** 单号对应的整行；按列取：0 单号／1 成品／2 开始／3 源码／4 源码字节／5 源码改时间／6 preview。 */
    public static synchronized String[] row(Context ctx, String id) {
        if (id == null || id.length() == 0) return null;
        List<String> ls = readLines(indexFile(ctx));
        for (int i = ls.size() - 1; i >= 0; i--) {
            String[] p = ls.get(i).split("\t");
            if (p.length >= 2 && p[0].equals(id)) {
                String[] r = new String[7];
                for (int k = 0; k < 7; k++) r[k] = k < p.length ? p[k] : "";
                return r;
            }
        }
        return null;
    }

    /** preview 单的单号集合：清理时这几单的 PNG 算成品，不删。 */
    public static synchronized Set<String> previewIds(Context ctx) {
        Set<String> s = new HashSet<String>();
        for (String line : readLines(indexFile(ctx))) {
            String[] p = line.split("\t");
            if (p.length >= 7 && "1".equals(p[6])) s.add(p[0]);
        }
        return s;
    }

    /** 最近 N 单，新的在前；每项 {单号, out 绝对路径, 开始毫秒}。 */
    public static synchronized List<String[]> recent(Context ctx, int n) {
        List<String[]> out = new ArrayList<String[]>();
        List<String> ls = readLines(indexFile(ctx));
        for (int i = ls.size() - 1; i >= 0 && out.size() < n; i--) {
            String[] p = ls.get(i).split("\t");
            if (p.length >= 2) out.add(new String[]{p[0], p[1], p.length >= 3 ? p[2] : "0"});
        }
        return out;
    }

    /** 覆盖写 <out>.state 一行 JSON。 */
    public static void writeState(String out, JSONObject j) {
        if (out == null || out.length() == 0) return;
        try {
            StringBuilder sb = new StringBuilder(j.toString());
            writeAll(new File(out + ".state"), sb);
        } catch (Throwable t) { }
    }

    /** 读 <out>.state，读不到或半截回 null。 */
    public static JSONObject readState(String out) {
        if (out == null || out.length() == 0) return null;
        try {
            File f = new File(out + ".state");
            if (!f.exists() || f.length() <= 0) return null;
            FileInputStream fi = new FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = fi.read(b);
            fi.close();
            if (n <= 0) return null;
            return new JSONObject(new String(b, 0, n, "UTF-8"));
        } catch (Throwable t) { return null; }
    }
}

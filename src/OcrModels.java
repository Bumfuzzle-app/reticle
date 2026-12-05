package app.reticle;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * 识图模型（RapidOCR / PP-OCRv5 mobile 三件 ONNX）的下载与存放。
 *
 * 为什么模型不进包：三件 21.5 MB，进包等于给所有用户塞一份用不上就可能不用的东西；
 * 下载落 运行目录/ocr-model/，与构建环境的料仓一个思路——包只管代码，料按需取。
 * 字典不进下载（74 KB 固定不动，随包放 assets），少一个能坏的环节。
 *
 * 校验：按字节数＋sha256 认，缺一件就算没装好（凑不齐比不装更糟）。
 * 停止：stop 置位后当前件换 .part 留着，下次续传（Range 从已有字节开始）。
 */
public final class OcrModels {

    private static final String TAG = "OcrModels";

    public static final String[] NAMES = {"det.onnx", "rec.onnx", "cls.onnx", "rec_en.onnx"};
    public static final long[] BYTES = {4819576L, 16631306L, 1018508L, 7872351L};
    public static final String[] SHA = {
            "4d97c44a20d30a81aad087d6a396b08f786c4635742afc391f6621f5c6ae78ae",
            "5825fc7ebf84ae7a412be049820b4d86d77620f204a041697b0494669b1742c5",
            "54379ae5174d026780215fc748a7f31910dee36818e63d49e17dc598ecc82df7",
            "c3461add59bb4323ecba96a492ab75e06dda42467c9e3d0c18db5d1d21924be8"
    };
    private static final String BASE = "https://modelscope.cn/models/RapidAI/RapidOCR/resolve/master/onnx/PP-OCRv5/";
    public static final String[] URLS = {
            BASE + "det/ch_PP-OCRv5_det_mobile.onnx",
            BASE + "rec/ch_PP-OCRv5_rec_mobile.onnx",
            BASE + "cls/ch_PP-LCNet_x0_25_textline_ori_cls_mobile.onnx",
            BASE + "rec/en_PP-OCRv5_rec_mobile.onnx"
    };
    /** 三件合计，界面上的「约 xx MB」直接用它。 */
    public static final long TOTAL = BYTES[0] + BYTES[1] + BYTES[2] + BYTES[3];

    // 跑动中的一帧，界面 0.9 秒读一次
    public static volatile int idx = -1;        // 正在下第几件（0 起），-1 不在跑
    public static volatile long done = 0L;
    public static volatile long total = 0L;
    public static volatile long bps = 0L;
    public static volatile boolean stop = false;
    public static volatile String err = "";

    private OcrModels() { }

    public static File dir(Context c) {
        File d = new File(Home.DIR, "ocr-model");
        return d;
    }

    public static boolean running() { return idx >= 0; }

    /** 已经落好几件（0~3）。 */
    public static int have(Context c) {
        int n = 0;
        File d = dir(c);
        for (int i = 0; i < NAMES.length; i++) {
            File f = new File(d, NAMES[i]);
            if (f.isFile() && f.length() == BYTES[i]) n++;
        }
        return n;
    }

    /** 三件都在（只比字节数，sha 在下载与加载时兜）。 */
    public static boolean ready(Context c) { return have(c) == NAMES.length; }

    /** 已占用字节数（含半截 .part）。 */
    public static long used(Context c) {
        long n = 0L;
        File d = dir(c);
        for (int i = 0; i < NAMES.length; i++) {
            n += len(new File(d, NAMES[i]));
            n += len(new File(d, NAMES[i] + ".part"));
        }
        return n;
    }

    public static void clear(Context c) {
        File d = dir(c);
        for (int i = 0; i < NAMES.length; i++) {
            try { new File(d, NAMES[i]).delete(); } catch (Throwable t) { }
            try { new File(d, NAMES[i] + ".part").delete(); } catch (Throwable t) { }
        }
    }

    /** 逐件下，返回空串＝三件齐，否则是原因。调用方在后台线程。 */
    public static String download(Context c) {
        File d = dir(c);
        if (!d.isDirectory() && !d.mkdirs()) return "mkdir failed: " + d.getAbsolutePath();
        stop = false;
        err = "";
        bps = 0L;
        for (int i = 0; i < NAMES.length; i++) {
            if (stop) { err = ""; idx = -1; return "stopped"; }
            File f = new File(d, NAMES[i]);
            if (f.isFile() && f.length() == BYTES[i]) {
                String sh = sha256(f);
                if (SHA[i].equalsIgnoreCase(sh)) continue;   // 这件已经好了
            }
            idx = i;
            total = BYTES[i];
            done = len(new File(d, NAMES[i] + ".part"));
            String r = one(URLS[i], f, BYTES[i], SHA[i], c);
            if (r.length() > 0) { err = r; idx = -1; return r; }
        }
        idx = -1;
        done = 0L; total = 0L;
        return "";
    }

    private static String one(String url, File out, long wantLen, String wantSha, Context c) {
        File part = new File(out.getPath() + ".part");
        HttpURLConnection conn = null;
        try {
            long have = len(part);
            conn = open(url);
            int code = conn.getResponseCode();
            if (code == 416) {           // 残件已经是完整长度了
                have = 0L;
                try { part.delete(); } catch (Throwable t) { }
                conn.disconnect();
                conn = open(url);
                code = conn.getResponseCode();
            }
            if (code != 200 && code != 206) return "http " + code;
            if (code == 200) { have = 0L; }   // 服务端不认 Range，从头来
            long len = conn.getContentLengthLong();
            if (code == 206 && len > 0) total = have + len;
            InputStream in = conn.getInputStream();
            FileOutputStream fo = new FileOutputStream(part, have > 0);
            byte[] buf = new byte[64 * 1024];
            long lastT = System.currentTimeMillis();
            long lastB = have;
            long got = have;
            done = got;
            int r;
            while ((r = in.read(buf)) > 0) {
                if (stop) { try { fo.flush(); fo.close(); } catch (Throwable t) { } try { in.close(); } catch (Throwable t) { } return "stopped"; }
                fo.write(buf, 0, r);
                got += r;
                done = got;
                long now = System.currentTimeMillis();
                if (now - lastT >= 800) {
                    bps = (long) ((got - lastB) * 1000.0 / (now - lastT));
                    lastT = now; lastB = got;
                }
            }
            try { fo.flush(); } catch (Throwable t) { }
            try { fo.close(); } catch (Throwable t) { }
            try { in.close(); } catch (Throwable t) { }
            conn.disconnect();
            conn = null;

            long gotLen = len(part);
            if (wantLen > 0 && gotLen != wantLen) {
                try { part.delete(); } catch (Throwable t) { }
                return String.format(Locale.ROOT, "size %d != %d", gotLen, wantLen);
            }
            String sh = sha256(part);
            if (!wantSha.equalsIgnoreCase(sh)) {
                try { part.delete(); } catch (Throwable t) { }
                return "sha mismatch";
            }
            if (out.exists()) { try { out.delete(); } catch (Throwable t) { } }
            if (!part.renameTo(out)) {
                try { part.delete(); } catch (Throwable t) { }
                return "rename failed";
            }
            return "";
        } catch (Throwable t) {
            Log.w(TAG, "one", t);
            return String.valueOf(t);
        } finally {
            try { if (conn != null) conn.disconnect(); } catch (Throwable t) { }
        }
    }

    /** 跟 3 跳（modelscope 常 302 到对象存储）。 */
    private static HttpURLConnection open(String url) throws Exception {
        String u = url;
        for (int i = 0; i < 4; i++) {
            HttpURLConnection cc = (HttpURLConnection) new URL(u).openConnection();
            cc.setConnectTimeout(15000);
            cc.setReadTimeout(30000);
            cc.setInstanceFollowRedirects(false);
            cc.setRequestProperty("User-Agent", "Reticle/1.0");
            cc.setRequestProperty("Accept", "*/*");
            int code = cc.getResponseCode();
            if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                String loc = cc.getHeaderField("Location");
                cc.disconnect();
                if (loc == null || loc.length() == 0) throw new java.io.IOException("redirect without location");
                u = loc.startsWith("http") ? loc : new URL(new URL(u), loc).toString();
                continue;
            }
            return cc;
        }
        throw new java.io.IOException("too many redirects");
    }

    static long len(File f) {
        try { return f.isFile() ? f.length() : 0L; } catch (Throwable t) { return 0L; }
    }

    static String sha256(File f) {
        try (InputStream in = new FileInputStream(f)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = new byte[64 * 1024];
            int r;
            while ((r = in.read(b)) > 0) md.update(b, 0, r);
            StringBuilder sb = new StringBuilder();
            byte[] d = md.digest();
            for (int i = 0; i < d.length; i++) sb.append(String.format(Locale.ROOT, "%02x", d[i]));
            return sb.toString();
        } catch (Throwable t) {
            return "";
        }
    }
}

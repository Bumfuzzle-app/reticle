package app.reticle;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.util.Log;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RapidOCR 第二档认字引擎：PP-OCRv5 mobile（ONNX）＋ onnxruntime-android。
 *
 * 为什么有这一档：ML Kit 中文对屏幕小字与密集排版一般，PP-OCRv5 中文强一档，
 * 而且带方向分类（cls），倒着的字也能掰回来。模型不进包，首次在高级页点一下下载，
 * 落 /sdcard/<运行目录>/ocr-model/（三件 onnx），字典随包放 assets（74 KB，固定不动）。
 *
 * 链路：det（DB 检框）→ cls（180° 判定）→ rec（CRNN + CTC 贪心）→ 按行排序。
 * 不依赖 OpenCV：连通域用 8 邻域 BFS，外接矩形代替旋转框（屏幕上的字基本水平）。
 *
 * 线程：所有推理都进 LOCK 串行，调用方保证不在主线程。内存：三件 session 常驻，
 * MemGuard 二级「收」时 drop() 放掉。
 */
public final class RapidOcr {

    private static final String TAG = "RapidOcr";

    // det：长边上限与 32 对齐；归一化用 ImageNet 均方差（PaddleOCR 的 RGB 口径）
    private static final int DET_MAX = 1600;   // 屏幕截图长边 3168，缩到 960 小字只剩六七个像素，认不准
    private static final float[] DET_MEAN = {0.485f, 0.456f, 0.406f};
    private static final float[] DET_STD = {0.229f, 0.224f, 0.225f};
    private static final float DET_TH = 0.30f;      // 概率图二值化
    private static final float UNCLIP = 1.6f;       // 框外扩系数
    private static final float TEXT_SCORE = 0.45f;  // 整行平均置信度门槛

    // rec / cls
    private static final int REC_H = 48;
    private static final int REC_MAX_W = 1280;
    private static final int CLS_W = 192;

    private static final Object LOCK = new Object();

    private static OrtEnvironment env;
    private static OrtSession sDet, sRec, sCls, sRecEn;
    private static String inDet = "", inRec = "", inCls = "", inRecEn = "";
    private static String[] dict, dictEn;
    /** 英文增强：开着且第二档 rec 在，才对「多数是 ASCII」的行补认一次 */
    public static volatile boolean wantEn = false;
    private static volatile boolean loading;
    private static volatile boolean failed;
    private static volatile int dbgC = -1;

    private RapidOcr() { }

    public static boolean loaded() { return sDet != null && sRec != null; }

    /** 三件模型文件都在（不保证能加载）。 */
    public static boolean filesReady(Context c) {
        File d = OcrModels.dir(c);
        for (int i = 0; i < OcrModels.NAMES.length; i++) {
            File f = new File(d, OcrModels.NAMES[i]);
            if (!f.isFile() || f.length() < 1024) return false;
        }
        return true;
    }

    /** 加载三件 session ＋ 字典；失败返回原因，成功回空串。 */
    public static String load(Context c) {
        if (loaded()) return "";
        synchronized (LOCK) {
            if (loaded()) return "";
            if (loading) return "";
            loading = true;
            try {
                File d = OcrModels.dir(c);
                File fd = new File(d, "det.onnx");
                File fr = new File(d, "rec.onnx");
                File fc = new File(d, "cls.onnx");
                if (!fd.isFile() || !fr.isFile()) { failed = true; return "model missing"; }
                if (dict == null) dict = readDict(c, "ocr/ppocrv5_dict.txt");
                if (dict == null || dict.length < 100) { failed = true; return "dict missing"; }
                env = OrtEnvironment.getEnvironment();
                OrtSession.SessionOptions o = new OrtSession.SessionOptions();
                o.setIntraOpNumThreads(4);
                o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
                try {
                    sDet = env.createSession(fd.getAbsolutePath(), o);
                    sRec = env.createSession(fr.getAbsolutePath(), o);
                    try { if (fc.isFile()) sCls = env.createSession(fc.getAbsolutePath(), o); } catch (Throwable t) { sCls = null; }
                } finally {
                    try { o.close(); } catch (Throwable t) { }
                }
                inDet = sDet.getInputNames().iterator().next();
                inRec = sRec.getInputNames().iterator().next();
                if (sCls != null) inCls = sCls.getInputNames().iterator().next();
                failed = false;
                return "";
            } catch (Throwable t) {
                failed = true;
                close();
                Log.w(TAG, "load failed", t);
                return String.valueOf(t);
            } finally {
                loading = false;
            }
        }
    }

    public static synchronized void close() {
        try { if (sDet != null) sDet.close(); } catch (Throwable t) { }
        try { if (sRec != null) sRec.close(); } catch (Throwable t) { }
        try { if (sCls != null) sCls.close(); } catch (Throwable t) { }
        try { if (sRecEn != null) sRecEn.close(); } catch (Throwable t) { }
        sDet = null; sRec = null; sCls = null; sRecEn = null;
    }

    /** 英文增强那件按需单独加载，关掉开关就放掉，主链路不受影响。 */
    public static synchronized String loadEn(Context c) {
        if (sRecEn != null || !wantEn || c == null) return "";
        File f = new File(OcrModels.dir(c), "rec_en.onnx");
        if (!f.isFile()) return "en model missing";
        String r = load(c);
        if (r.length() > 0) return r;
        try {
            OrtSession.SessionOptions o = new OrtSession.SessionOptions();
            o.setIntraOpNumThreads(2);
            o.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
            try {
                sRecEn = env.createSession(f.getAbsolutePath(), o);
                inRecEn = sRecEn.getInputNames().iterator().next();
                dictEn = readDict(c, "ocr/en_dict.txt");
            } finally {
                try { o.close(); } catch (Throwable t) { }
            }
            return "";
        } catch (Throwable t) {
            Log.w(TAG, "loadEn", t);
            sRecEn = null;
            return String.valueOf(t);
        }
    }

    public static synchronized void dropEn() {
        try { if (sRecEn != null) sRecEn.close(); } catch (Throwable t) { }
        sRecEn = null;
    }

    private static String[] readDict(Context c, String path) {
        try (java.io.InputStream in = c.getAssets().open(path);
             BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            List<String> ls = new ArrayList<String>();
            String ln;
            while ((ln = br.readLine()) != null) ls.add("\u3000".equals(ln) ? " " : ln);
            return ls.toArray(new String[0]);
        } catch (Throwable t) {
            Log.w(TAG, "dict", t);
            return null;
        }
    }

    // ═══════════════ 对外 ═══════════════

    /** 纯文本：每行一句，按阅读顺序。 */
    public static String text(Bitmap bmp) {
        List<Box> bs = detect(bmp);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bs.size(); i++) {
            if (bs.get(i).t.length() > 0) sb.append(bs.get(i).t).append('\n');
        }
        return sb.toString();
    }

    /** 带框 JSON，格式与 ML Kit 那条完全一致：整帧像素坐标 ＋ 归一化中心。 */
    public static String linesJson(Bitmap bmp, int offX, int offY, int W, int H) {
        List<Box> bs = detect(bmp);
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (int i = 0; i < bs.size(); i++) {
            Box b = bs.get(i);
            if (b.t.length() == 0 || b.w <= 0 || b.h <= 0) continue;
            int x = b.x + offX, y = b.y + offY;
            if (!first) sb.append(',');
            first = false;
            sb.append("{\"t\":\"").append(esc(b.t)).append("\",\"box\":[").append(x).append(',').append(y)
              .append(',').append(b.w).append(',').append(b.h).append("],\"cx\":")
              .append(r3((x + b.w / 2.0) / W)).append(",\"cy\":")
              .append(r3((y + b.h / 2.0) / H)).append(",\"s\":").append(r3(b.score)).append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    // ═══════════════ 检框 ═══════════════

    static class Box {
        int x, y, w, h;
        String t = "";
        float score;
    }

    private static List<Box> detect(Bitmap src) {
        List<Box> out = new ArrayList<Box>();
        if (sDet == null) return out;
        int sw = src.getWidth(), sh = src.getHeight();
        if (sw <= 0 || sh <= 0) return out;

        // 缩放到长边 DET_MAX 以内，再对齐 32
        float sc = Math.min(1f, DET_MAX / (float) Math.max(sw, sh));
        int dw = Math.max(32, Math.round(sw * sc / 32f) * 32);
        int dh = Math.max(32, Math.round(sh * sc / 32f) * 32);

        Bitmap detBmp = Bitmap.createScaledBitmap(src, dw, dh, true);
        float[] buf = new float[3 * dw * dh];
        fillChw(detBmp, dw, dh, buf, DET_MEAN, DET_STD);
        if (detBmp != src) detBmp.recycle();

        float[][] prob;
        int ow, oh;
        try (OnnxTensor in = OnnxTensor.createTensor(env, FloatBuffer.wrap(buf), new long[]{1, 3, dh, dw});
             OrtSession.Result rs = sDet.run(Collections.singletonMap(inDet, in))) {
            Object v = rs.get(0).getValue();
            if (v instanceof float[][][][]) {
                prob = ((float[][][][]) v)[0][0];
            } else if (v instanceof float[][][]) {
                prob = ((float[][][]) v)[0];
            } else {
                return out;
            }
            oh = prob.length;
            ow = oh > 0 ? prob[0].length : 0;
        } catch (Throwable t) {
            Log.w(TAG, "det run", t);
            return out;
        }
        if (ow <= 0 || oh <= 0) return out;

        boolean[] mask = new boolean[ow * oh];
        for (int y = 0; y < oh; y++) {
            float[] row = prob[y];
            int off = y * ow;
            for (int x = 0; x < ow; x++) if (row[x] > DET_TH) mask[off + x] = true;
        }

        // 8 邻域连通域
        int n = ow * oh;
        int[] lab = new int[n];
        int[] q = new int[n];
        float kx = sw / (float) ow, ky = sh / (float) oh;

        for (int i = 0; i < n; i++) {
            if (!mask[i] || lab[i] != 0) continue;
            int head = 0, tail = 0;
            q[tail++] = i; lab[i] = i + 1;
            int minX = ow, maxX = -1, minY = oh, maxY = -1, area = 0;
            while (head < tail) {
                int p = q[head++];
                int px = p % ow, py = p / ow;
                area++;
                if (px < minX) minX = px;
                if (px > maxX) maxX = px;
                if (py < minY) minY = py;
                if (py > maxY) maxY = py;
                for (int dy = -1; dy <= 1; dy++) {
                    int ny = py + dy;
                    if (ny < 0 || ny >= oh) continue;
                    for (int dx = -1; dx <= 1; dx++) {
                        if (dx == 0 && dy == 0) continue;
                        int nx = px + dx;
                        if (nx < 0 || nx >= ow) continue;
                        int np = ny * ow + nx;
                        if (!mask[np] || lab[np] != 0) continue;
                        lab[np] = i + 1;
                        q[tail++] = np;
                    }
                }
            }
            if (area < 8) continue;
            int bw = maxX - minX + 1, bh = maxY - minY + 1;
            if (bw < 3 || bh < 3) continue;
            if (bh < 4 && bw > bh * 12) continue;          // 分隔线
            if (area < bw * bh * 0.06f) continue;          // 散点

            // 外扩：unclip 的等面积近似
            float dlt = area * UNCLIP / (2f * (bw + bh));
            int x0 = Math.round((minX - dlt) * kx), x1 = Math.round((maxX + 1 + dlt) * kx);
            int y0 = Math.round((minY - dlt) * ky), y1 = Math.round((maxY + 1 + dlt) * ky);
            x0 = Math.max(0, x0); y0 = Math.max(0, y0);
            x1 = Math.min(sw, x1); y1 = Math.min(sh, y1);
            int cw = x1 - x0, ch = y1 - y0;
            if (cw < 8 || ch < 6) continue;

            Box b = new Box();
            b.x = x0; b.y = y0; b.w = cw; b.h = ch;
            out.add(b);
        }

        // 排序：按行聚类，行内从左到右
        sortLines(out);

        // 逐框识别
        for (int i = 0; i < out.size(); i++) {
            Box b = out.get(i);
            recognize(src, b);
        }
        // 识别不出字的框丢掉
        List<Box> keep = new ArrayList<Box>();
        for (int i = 0; i < out.size(); i++) {
            Box b = out.get(i);
            if (b.t.length() > 0 && b.score >= TEXT_SCORE) keep.add(b);
        }
        return keep;
    }

    /** 行聚类：先按 cy 排，再按高度容差分桶，桶内按 x。 */
    private static void sortLines(List<Box> bs) {
        if (bs.size() < 2) return;
        Collections.sort(bs, (a, b) -> Integer.compare(a.y + a.h / 2, b.y + b.h / 2));
        int n = bs.size();
        int[] hs = new int[n];
        for (int i = 0; i < n; i++) hs[i] = bs.get(i).h;
        java.util.Arrays.sort(hs);
        int medH = Math.max(6, hs[n / 2]);

        List<Box> res = new ArrayList<Box>();
        int i = 0;
        while (i < n) {
            int j = i + 1;
            int cy0 = bs.get(i).y + bs.get(i).h / 2;
            while (j < n && Math.abs((bs.get(j).y + bs.get(j).h / 2) - cy0) <= medH * 0.6f) j++;
            List<Box> row = new ArrayList<Box>(bs.subList(i, j));
            Collections.sort(row, (a, b) -> Integer.compare(a.x, b.x));
            res.addAll(row);
            i = j;
        }
        bs.clear();
        bs.addAll(res);
    }

    // ═══════════════ 识别 ═══════════════

    static class Rec { String t = ""; float s = 0f; }

    /** 一次 CRNN ＋ CTC 贪心，模型与字典都由调用方给，中文／英文两条路共用。 */
    private static Rec runRec(Bitmap crop, OrtSession sess, String inName, String[] dic) {
        Rec out = new Rec();
        if (sess == null || dic == null) return out;
        int cw = crop.getWidth(), ch = crop.getHeight();
        int tw = Math.min(REC_MAX_W, Math.max(16, (int) Math.ceil(REC_H * cw / (double) ch)));
        Bitmap rs = Bitmap.createScaledBitmap(crop, tw, REC_H, true);
        float[] buf = new float[3 * REC_H * tw];
        fillChw(rs, tw, REC_H, buf, null, null);
        try (OnnxTensor in = OnnxTensor.createTensor(env, FloatBuffer.wrap(buf), new long[]{1, 3, REC_H, tw});
             OrtSession.Result r = sess.run(Collections.singletonMap(inName, in))) {
            float[][][] o = (float[][][]) r.get(0).getValue();
            float[][] seq = o[0];
            if (dbgC < 0) { dbgC = seq.length > 0 ? seq[0].length : 0;
                Log.i(TAG, "rec C=" + dbgC + " dict=" + dict.length); }
            StringBuilder sb = new StringBuilder();
            float sum = 0f;
            int cnt = 0, prev = -1;
            for (int t = 0; t < seq.length; t++) {
                float[] p = seq[t];
                int bi = 0;
                float bv = p[0];
                for (int c = 1; c < p.length; c++) if (p[c] > bv) { bv = p[c]; bi = c; }
                sum += bv; cnt++;
                if (bi > 0 && bi != prev) {
                    if (bi - 1 < dic.length) sb.append(dic[bi - 1]);
                    else sb.append(' ');
                }
                prev = bi;
            }
            out.t = sb.toString().replace("\r", "").replace("\n", "").replaceAll(" {2,}", " ").trim();
            out.s = cnt > 0 ? sum / cnt : 0f;
        } catch (Throwable t) {
            Log.w(TAG, "rec run", t);
        }
        if (rs != crop) { try { rs.recycle(); } catch (Throwable t) { } }
        return out;
    }

    /** 这行基本都是 ASCII 才值得用英文模型再认一遍。 */
    private static boolean mostlyAscii(String s) {
        if (s == null || s.length() < 4) return false;
        int n = 0, asc = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ' ') continue;
            n++;
            if (c < 128) asc++;
        }
        return n > 0 && asc * 1.0 / n > 0.75;
    }

    private static void recognize(Bitmap src, Box b) {
        if (sRec == null) return;
        // 方向分类：高瘦的框才做，横排字不必掰
        int rot = 0;
        if (sCls != null && b.h > 24 && b.w > 12) {
            try { rot = clsAngle(src, b); } catch (Throwable t) { rot = 0; }
        }
        Bitmap crop = cropSafe(src, b.x, b.y, b.w, b.h);
        if (crop == null) return;
        if (rot == 180) crop = flip180(crop);

        Rec r = runRec(crop, sRec, inRec, dict);
        // 英文增强：同一条裁图再走一遍英文 rec，谁的分高用谁
        if (wantEn && sRecEn != null && mostlyAscii(r.t)) {
            try {
                Rec e = runRec(crop, sRecEn, inRecEn, dictEn);
                if (e.s > r.s && e.t.length() > 0) r = e;
            } catch (Throwable t) { }
        }
        try { crop.recycle(); } catch (Throwable t) { }
        b.t = r.t;
        b.score = r.s;
    }

    private static int clsAngle(Bitmap src, Box b) {
        Bitmap crop = cropSafe(src, b.x, b.y, b.w, b.h);
        if (crop == null) return 0;
        Bitmap rs = Bitmap.createScaledBitmap(crop, CLS_W, REC_H, true);
        float[] buf = new float[3 * REC_H * CLS_W];
        fillChw(rs, CLS_W, REC_H, buf, null, null);
        int idx = 0;
        try (OnnxTensor in = OnnxTensor.createTensor(env, FloatBuffer.wrap(buf), new long[]{1, 3, REC_H, CLS_W});
             OrtSession.Result r = sCls.run(Collections.singletonMap(inCls, in))) {
            Object v = r.get(0).getValue();
            float[] p;
            if (v instanceof float[][]) {
                float[][] o = (float[][]) v;
                p = o.length > 0 ? o[0] : null;
            } else if (v instanceof float[][][]) {
                float[][][] o = (float[][][]) v;
                p = o.length > 0 && o[0].length > 0 ? o[0][0] : null;
            } else {
                p = null;
            }
            if (p != null && p.length >= 2 && p[1] > 0.7f) idx = 180;
        } catch (Throwable t) {
            idx = 0;
        }
        try { rs.recycle(); } catch (Throwable t) { }
        try { crop.recycle(); } catch (Throwable t) { }
        return idx;
    }

    private static Bitmap flip180(Bitmap b) {
        try {
            Matrix m = new Matrix();
            m.postRotate(180f);
            Bitmap o = Bitmap.createBitmap(b, 0, 0, b.getWidth(), b.getHeight(), m, true);
            if (o != b) b.recycle();
            return o;
        } catch (Throwable t) {
            return b;
        }
    }

    private static Bitmap cropSafe(Bitmap s, int x, int y, int w, int h) {
        try {
            x = Math.max(0, Math.min(x, s.getWidth() - 1));
            y = Math.max(0, Math.min(y, s.getHeight() - 1));
            w = Math.max(1, Math.min(w, s.getWidth() - x));
            h = Math.max(1, Math.min(h, s.getHeight() - y));
            return Bitmap.createBitmap(s, x, y, w, h);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Bitmap → CHW float；mean/std 为 null 时按 rec 口径 (v/255-0.5)/0.5。 */
    private static void fillChw(Bitmap b, int w, int h, float[] out, float[] mean, float[] std) {
        int n = w * h;
        int[] px = new int[n];
        b.getPixels(px, 0, w, 0, 0, w, h);
        for (int i = 0; i < n; i++) {
            int c = px[i];
            float r = ((c >> 16) & 0xFF) / 255f;
            float g = ((c >> 8) & 0xFF) / 255f;
            float bl = (c & 0xFF) / 255f;
            if (mean != null) {
                out[i] = (r - mean[0]) / std[0];
                out[n + i] = (g - mean[1]) / std[1];
                out[2 * n + i] = (bl - mean[2]) / std[2];
            } else {
                out[i] = (r - 0.5f) / 0.5f;
                out[n + i] = (g - 0.5f) / 0.5f;
                out[2 * n + i] = (bl - 0.5f) / 0.5f;
            }
        }
    }

    // ═══════════════ 小工具 ═══════════════

    private static String esc(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') b.append("\\\\");
            else if (c == '"') b.append("\\\"");
            else if (c == '\n') b.append("\\n");
            else if (c == '\r') b.append("\\r");
            else if (c == '\t') b.append("\\t");
            else b.append(c);
        }
        return b.toString();
    }

    private static double r3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}

package app.reticle;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;

import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.chinese.ChineseTextRecognizerOptions;

/**
 * 认字门面：两档引擎同一条接口。
 *
 * 一档 ML Kit 中文（bundled 离线版 16.0.1），随包、总在、保底；
 * 二档 RapidOCR（PP-OCRv5 mobile ＋ onnxruntime），模型按需下载，中文强一档。
 * 选哪档记在 preferences（settings / ocr_eng），高级页「识图」卡是唯一入口。
 * 选了二档但模型不齐或加载失败 → 静默回一档，界面那边另说原因。
 *
 * 外面只用四个静态方法（ocr / linesJson / AVAILABLE / drop），签名与拆分前一致，
 * VeriService 那几处调用一行不用改。
 */
public class OcrEng {

    public static final String ML = "mlkit";
    public static final String RAPID = "rapid";
    private static final String PREFS = "settings";
    private static final String K_ENG = "ocr_eng";
    private static final String K_EN = "ocr_en";

    /** 一档总在：随包的 ML Kit 中文模型，没有任何下载或权限前提。 */
    public static final boolean AVAILABLE = true;

    private static Context app;

    public static void init(Context c) {
        if (c != null) app = c.getApplicationContext();
    }

    // ═════════════ 两档 ═════════════

    public interface Backend {
        String id();
        boolean ready();
        String text(Bitmap b);
        String lines(Bitmap b, int offX, int offY, int W, int H);
        void drop();
    }

    /** 一档：ML Kit 中文（bundled 离线版 16.0.1）真实现。 */
    public static final Backend ML_BACKEND = new Backend() {
        private TextRecognizer recognizer;

        private synchronized TextRecognizer rec() {
            if (recognizer == null) {
                recognizer = TextRecognition.getClient(new ChineseTextRecognizerOptions.Builder().build());
            }
            return recognizer;
        }

        public String id() { return ML; }

        public boolean ready() { return true; }

        public String text(Bitmap bmp) {
            try {
                InputImage img = InputImage.fromBitmap(bmp, 0);
                Text t = Tasks.await(rec().process(img));
                StringBuilder sb = new StringBuilder();
                for (Text.TextBlock b : t.getTextBlocks()) {
                    if (b.getText() != null) sb.append(b.getText()).append("\n");
                }
                return sb.toString();
            } catch (Throwable t) {
                return "ocr error: " + t;
            }
        }

        public String lines(Bitmap bmp, int offX, int offY, int W, int H) {
            StringBuilder sb = new StringBuilder("[");
            try {
                InputImage img = InputImage.fromBitmap(bmp, 0);
                Text t = Tasks.await(rec().process(img));
                boolean first = true;
                for (Text.TextBlock b : t.getTextBlocks()) {
                    for (Text.Line ln : b.getLines()) {
                        android.graphics.Rect r = ln.getBoundingBox();
                        String s = ln.getText();
                        if (r == null || s == null || s.length() == 0) continue;
                        int x = r.left + offX, y = r.top + offY;
                        if (!first) sb.append(",");
                        first = false;
                        sb.append("{\"t\":\"").append(esc(s)).append("\",\"box\":[").append(x).append(",").append(y)
                          .append(",").append(r.width()).append(",").append(r.height()).append("],\"cx\":")
                          .append(r3((x + r.width() / 2.0) / W)).append(",\"cy\":")
                          .append(r3((y + r.height() / 2.0) / H)).append("}");
                    }
                }
            } catch (Throwable t) { }
            sb.append("]");
            return sb.toString();
        }

        public synchronized void drop() {
            try { if (recognizer != null) recognizer.close(); } catch (Throwable t) { }
            recognizer = null;
        }
    };

    /** 二档：RapidOCR（PP-OCRv5 mobile，ONNX）。模型不在时 ready() 为假。 */
    public static final Backend RAPID_BACKEND = new Backend() {
        public String id() { return RAPID; }

        public boolean ready() { return RapidOcr.loaded(); }

        public String text(Bitmap b) { return RapidOcr.text(b); }

        public String lines(Bitmap b, int offX, int offY, int W, int H) {
            return RapidOcr.linesJson(b, offX, offY, W, H);
        }

        public void drop() { RapidOcr.close(); }
    };

    // ═════════════ 选择 ═════════════

    public static String sel() {
        try {
            if (app == null) return ML;
            SharedPreferences sp = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            String s = sp.getString(K_ENG, ML);
            return RAPID.equals(s) ? RAPID : ML;
        } catch (Throwable t) {
            return ML;
        }
    }

    public static void setSel(String id) {
        try {
            if (app == null) return;
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putString(K_ENG, RAPID.equals(id) ? RAPID : ML).apply();
        } catch (Throwable t) { }
    }

    /** 二档最近一次起不来的原因（起来过就清空），界面拿去说人话。 */
    public static volatile String lastErr = "";

    /** 英文增强开关（只对 RapidOCR 那档有意义）。 */
    public static boolean enOn() {
        try {
            if (app == null) return false;
            return app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_EN, false);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 只落设置与标志；真正的加载由调用方在后台做，别在主线程等 session。 */
    public static void setEn(boolean b) {
        try {
            if (app != null) app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putBoolean(K_EN, b).apply();
        } catch (Throwable t) { }
        RapidOcr.wantEn = b;
        if (!b) RapidOcr.dropEn();
    }

    /** 当前真正在用的那档：选了二档但没装好就回一档。 */
    public static Backend cur() {
        if (RAPID.equals(sel()) && app != null && OcrModels.ready(app)) {
            RapidOcr.wantEn = enOn();
            String r = RapidOcr.load(app);
            if (r.length() == 0) {
                if (RapidOcr.wantEn) RapidOcr.loadEn(app);
                lastErr = "";
                return RAPID_BACKEND;
            }
            lastErr = r;
        }
        return ML_BACKEND;
    }

    public static String curId() {
        try { return cur().id(); } catch (Throwable t) { return ML; }
    }

    /** 二档现在能不能起来（模型齐且能加载）。 */
    public static boolean rapidReady() {
        try {
            RapidOcr.wantEn = enOn();
            return app != null && OcrModels.ready(app) && RapidOcr.load(app).length() == 0;
        } catch (Throwable t) {
            return false;
        }
    }

    // ═════════════ 外面用的四个入口 ═════════════

    public static String ocr(Bitmap bmp) {
        try { return cur().text(bmp); } catch (Throwable t) { return "ocr error: " + t; }
    }

    public static String linesJson(Bitmap bmp, int offX, int offY, int W, int H) {
        try { return cur().lines(bmp, offX, offY, W, H); } catch (Throwable t) { return "[]"; }
    }

    /** 52 号单 · 内存二级「收」：两档都放掉（下次用自动重建）。 */
    public static synchronized void drop() {
        try { ML_BACKEND.drop(); } catch (Throwable t) { }
        try { RAPID_BACKEND.drop(); } catch (Throwable t) { }
    }

    // ═════════════ 小工具（JSON 转义与三位小数） ═════════════

    static String esc(String s) {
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

    static double r3(double v) { return Math.round(v * 1000.0) / 1000.0; }
}

package app.reticle;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecInfo.VideoCapabilities;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.media.MediaMetadataRetriever;
import android.media.MediaMuxer;
import android.net.Uri;
import android.app.Presentation;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.Display;
import android.view.View;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebChromeClient;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONObject;

import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 渲染器探路 v2：契约校验 + 页面外置（base64 intent）+ 音轨 + 混流。
 * 契约见 README。参数不明时回落到内置示范页。
 */
public class FilmActivity extends Activity {

    static volatile String sHtml, sOutAbs, sStills, sErr;
    static volatile boolean sAudio;
    static volatile boolean sCanvas;
    static volatile int sMotion;
    static volatile CountDownLatch sLatch;
    static volatile int sFrames, sDurMs;
    static volatile String sStillPaths = "";
    static volatile String sStillTimes = "";
    static volatile double sRangeA = -1, sRangeB = -1;   // range：只渲这一段，-1 = 整片
    static volatile String sHasAudio = "";              // 回读的 HAS_AUDIO，出片返回按实际报
    static volatile double sDurSec;                     // DEMO 的整片时长（range 时 sDurMs 只是小片长）   // preview 用：与 sStillPaths 一一对应的时间点，film 拿它写「几秒 → 哪张」
    static volatile boolean sPreview;
    static volatile boolean sStarted;
    static volatile FilmActivity inst;
    static volatile boolean sPreheat;
    /** 12-15：预热小单不写通知（进度、预览、终态都不写）；真单一律 false。 */
    static volatile boolean sQuiet;
    /** 12-08 第三轮：编码实况与抽帧跳过，film 工具靠这几项写返回。 */
    static volatile String sEncName = "";
    static volatile int sEncW, sEncH, sTierK, sTierN;
    static volatile int sFw, sFh, sFps;
    static volatile String sStillSkip = "";

    /** 12-08 第八轮：单号与断点状态。索引与 <out>.state 的读写见 FilmJob。 */
    static volatile String sJobId = "";
    static volatile long sJobT0;                  // 开始时刻，wall clock，索引与状态文件共用一个
    static volatile int sKeep;                    // 停单时 1＝连成品一起删
    /** 12-08 第九轮：估时毫秒（Film 按 DEMO 粗算），0＝不知道；唤醒锁按时长申请。 */
    static volatile long sEstMs;
    /** 已受理但 begin() 还没跑起来的窗口期。busy 门要把它算进去，否则这几十毫秒里下一单会串进来。 */
    static volatile boolean sPending;
    /** 12-09：同步等满 50 秒还没出锅，把单号交回去，渲染在后台继续。 */
    static volatile boolean sSoftBack;
    static volatile boolean sStopReq;             // 别的请求置的停机旗，主循环每帧看一眼
    static volatile boolean sStopped;             // 这单确实是被停下来的
    static volatile double sStopSec;              // 停在第几秒
    static volatile int sTotalFrames;             // 这单总共要喂几帧（range 时是小片的帧数）
    // ── 12-09 第十一轮：功能页胶囊与通知看的实时进度。Kotlin 在 app.kt，包外读不到包内字段，这一组单独 public。
    public static volatile boolean LIVE_ON = false;
    public static volatile String LIVE_ID = "";
    public static volatile String LIVE_PHASE = "idle";   // prep ／ frames ／ preview ／ done ／ fail ／ stop
    public static volatile int LIVE_DONE = 0, LIVE_TOTAL = 0;
    public static volatile double LIVE_SEC = 0;
    public static volatile long LIVE_ETA = -1L;          // 预计还剩多少毫秒，-1＝算不出
    public static volatile long LIVE_EST = 0L;
    public static volatile long LIVE_AT = 0L;
    int nFed;                                     // 真喂进编码器的帧数：停单、EOS 时间戳、状态文件都用它
    volatile boolean busy;

    static void note2(String m) {
        try {
            java.io.FileOutputStream fo = new java.io.FileOutputStream(sOutAbs + ".diag", true);
            fo.write(("---- " + m + "\n").getBytes("UTF-8"));
            fo.close();
        } catch (Throwable t) {}
    }

    /** 预热：App 启动时先把窗口立起来待命，之后调用就不用再起界面。 */
    public static void preheat(Context ctx) {
        if (inst != null) return;
        sPreheat = true;
        sHtml = "";
        try {
            File od = Out.filmDir(ctx);
            sOutAbs = new File(od, "preheat.mp4").getAbsolutePath();
        } catch (Throwable t) {
            sOutAbs = new File(Home.get(ctx), "preheat.mp4").getAbsolutePath();
        }
        note2("preheat begin -> " + sOutAbs);
        try {
            Intent i = new Intent(ctx, FilmActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ctx.startActivity(i);
            note2("preheat startActivity returned");
        } catch (Throwable t) { sPreheat = false; note2("preheat FAIL " + t); }
    }

    /** 给工具调用用：只复用活着的实例，没有就明说，绝不自己起窗口。 */
    public static String renderHot(Context ctx, String html, String outAbs, boolean audio, String stills, boolean canvas, int motion, boolean preview, double rangeA, double rangeB) {
        FilmActivity f = inst;
        if (f != null && f.isDestroyed()) { inst = null; f = null; }
        if (f == null) return Words.RP_FILM_NOHOT;
        if (f.busy) return Words.RP_FILM_BUSY;
        return render(ctx, html, outAbs, audio, stills, canvas, motion, preview, rangeA, rangeB);
    }

    /** 一单的入参统一落静态量。阻塞与异步两条入口共用，别各写一份——漏一个字段就是串单。 */
    static void params(String html, String outAbs, boolean audio, String stills, boolean canvas, int motion, boolean preview, double rangeA, double rangeB) {
        params(html, outAbs, audio, stills, canvas, motion, preview, rangeA, rangeB, false);
    }

    /** 12-15：quiet＝预热小单，不写任何通知；真单一律 false。 */
    static void params(String html, String outAbs, boolean audio, String stills, boolean canvas, int motion, boolean preview, double rangeA, double rangeB, boolean quiet) {
        sQuiet = quiet;
        sHtml = html;
        sCanvas = canvas;
        sMotion = motion;
        sOutAbs = outAbs;
        sAudio = audio;
        sPreview = preview;
        sRangeA = rangeA; sRangeB = rangeB;
        sStills = stills == null ? "" : stills;
        sErr = null; sFrames = 0; sDurMs = 0; sStillPaths = ""; sStillTimes = "";
        sStarted = false;
        sSoftBack = false;
        sStopReq = false; sStopped = false; sStopSec = 0; sKeep = 0; sTotalFrames = 0;
    }

    /** 有单在跑就回拒绝话（带单号），没有回 null。Film.run 在写单号之前调。 */
    public static String busyReason() {
        FilmActivity f = inst;
        boolean on = sPending || (f != null && !f.isDestroyed() && f.busy);
        if (!on) return null;
        String cur = sJobId == null ? "" : sJobId.trim();
        if (cur.length() == 0) return Words.RP_FILM_BUSY;
        return String.format(Locale.ROOT, Words.RP_FILM_BUSY_JOB, cur, cur);
    }

    static void sleepQ(long ms) {
        try { Thread.sleep(ms); } catch (Throwable t) { }
    }

    /** 非阻塞入口：把单交出去就回，不等出完。返回 null ＝ 已开工。 */
    public static String renderAsync(Context ctx, String html, String outAbs, boolean audio, String stills, boolean canvas, int motion, boolean preview, double rangeA, double rangeB) {
        params(html, outAbs, audio, stills, canvas, motion, preview, rangeA, rangeB);
        sLatch = null;
        sPending = true;
        FilmActivity f = inst;
        if (f != null && f.isDestroyed()) { inst = null; f = null; }
        final FilmActivity hot = f;            // 匿名内部类只能抓 final，别直接抓 f
        if (hot != null) {
            if (hot.busy) { sPending = false; return Words.RP_FILM_BUSY; }
            hot.busy = true;
            note2("reuse hot instance (async)");
            hot.runOnUiThread(new Runnable() { public void run() { hot.begin(); } });
            return null;
        }
        try {
            Intent i = new Intent(ctx, FilmActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            ctx.startActivity(i);
            note2("async plain startActivity");
        } catch (Throwable t) { note2("async start FAIL " + t); }
        // 等窗口立起来：2.5 秒内算自起成功，超时改走 shell（App 在后台时系统会拦自起）
        for (int k = 0; k < 25 && !sStarted; k++) sleepQ(100);
        if (!sStarted) {
            String comp = ctx.getPackageName() + "/" + ctx.getPackageName() + ".FilmActivity";
            String r = McpServer.execShell(ctx, "am start -n " + comp + " -f 0x18000000", 8000);
            note2("async shell start -> " + r);
            for (int k = 0; k < 15 && !sStarted; k++) sleepQ(100);
            if (!sStarted) {
                sPending = false;
                return "出片窗口没起来：App 在后台，shell 与自起都没成功（" + (r == null ? "?" : r.trim()) + "）。把 Reticle 拉到前台再调 film。";
            }
        }
        return null;
    }

    /** 阻塞式入口：起窗口、等出完片（或失败）。返回成功＝null。 */
    public static String render(Context ctx, String html, String outAbs, boolean audio, String stills, boolean canvas, int motion, boolean preview, double rangeA, double rangeB) {
        return render(ctx, html, outAbs, audio, stills, canvas, motion, preview, rangeA, rangeB, false);
    }

    /** 12-15：quiet＝预热小单，不写通知。 */
    public static String render(Context ctx, String html, String outAbs, boolean audio, String stills, boolean canvas, int motion, boolean preview, double rangeA, double rangeB, boolean quiet) {
        params(html, outAbs, audio, stills, canvas, motion, preview, rangeA, rangeB, quiet);
        // sJobId／sJobT0／sEstMs 由 Film.run 在这之前设好，这里别清
        final CountDownLatch latch = new CountDownLatch(1);
        sLatch = latch;
        final FilmActivity reuse = (inst != null && !inst.busy) ? inst : null;
        if (reuse != null) {
            reuse.busy = true;
            note2("reuse hot instance");
            reuse.runOnUiThread(new Runnable() { public void run() { reuse.begin(); } });
            try {
                if (!latch.await(SOFT_WAIT_MS, TimeUnit.MILLISECONDS)) { sSoftBack = true; return null; }
            } catch (InterruptedException e) { return "出片被中断"; }
            return sErr;
        }
        try {
            Intent i = new Intent(ctx, FilmActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION
                    | Intent.FLAG_ACTIVITY_MULTIPLE_TASK);
            boolean launched = false;
            try {
                android.app.ActivityOptions bo = android.app.ActivityOptions.makeBasic();
                android.app.ActivityOptions.class.getMethod("setAvoidMoveToFront").invoke(bo);
                ctx.startActivity(i, bo.toBundle());
                launched = true;
                note2("avoidMoveToFront calls ok");
            } catch (Throwable t) { note2("avoidMoveToFront FAIL " + t); }
            if (!launched) { ctx.startActivity(i); note2("fallback plain startActivity"); }
        } catch (Throwable t) { }
        try {
            if (!latch.await(2500, TimeUnit.MILLISECONDS) && !sStarted) {
                // App 在后台，系统拦了自起界面：改走 shell（Shizuku），shell 有启动豁免
                String comp = ctx.getPackageName() + "/" + ctx.getPackageName() + ".FilmActivity";
                String r = McpServer.execShell(ctx, "am start -n " + comp + " -f 0x18000000", 8000);
                if (r != null && (r.indexOf("Error") >= 0 || r.indexOf("Exception") >= 0))
                    return "出片窗口没起来：App 在后台，shell 也起不动（" + r.trim() + "）";
            }
            if (!latch.await(SOFT_WAIT_MS, TimeUnit.MILLISECONDS)) {
                if (sStarted) { sSoftBack = true; return null; }
                return "出片窗口没起来：App 在后台，shell 与自起都没成功。把 Reticle 拉到前台再调 film。";
            }
        } catch (InterruptedException e) {
            return "出片被中断";
        }
        return sErr;
    }


    static final String CH = "render";
    static final int NID = 1001;
    /** 同步路径最多等 50 秒：客户端在 60 秒上下断，留 10 秒余量；到点没出完就交单号。 */
    static final long SOFT_WAIT_MS = 50L * 1000;
    PowerManager.WakeLock wl;
    Stage stage;
    NotificationManager nm;

    static final String BUILTIN =
        "<!DOCTYPE html><html><head><meta charset=\"utf-8\">"
        + "<style>html,body{margin:0;padding:0;overflow:hidden;background:#151433}</style></head><body>"
        + "<svg id=\"s\" width=\"100%\" height=\"100%\" viewBox=\"0 0 1280 720\" preserveAspectRatio=\"none\">"
        + "<rect id=\"bg\" width=\"1280\" height=\"720\" fill=\"#151433\"/>"
        + "<circle id=\"dot\" cx=\"640\" cy=\"360\" r=\"120\" fill=\"#FF5A4E\"/>"
        + "<text id=\"tt\" x=\"40\" y=\"120\" fill=\"#FFF6E9\" font-size=\"56\" font-family=\"sans-serif\">t</text>"
        + "</svg><script>"
        + "window.DEMO={width:1280,height:720,fps:30,duration:4};"
        + "var b=document.getElementById('bg'),l=document.getElementById('tt'),d=document.getElementById('dot');"
        + "function renderAt(t){var k=Math.round(t*200)%256;"
        + "b.setAttribute('fill','rgb('+k+',40,40)');d.setAttribute('cx',''+(200+t*240));"
        + "l.textContent='t='+t.toFixed(3);return k;}"
        + "renderAt(0);window.__ready=true;</script></body></html>";

    WebView wv;
    Bitmap bmp;
    Canvas canvas;
    Bitmap encBmp;      // 编码器退档时用的缩放图；不退档就是 null
    Canvas encCanvas;
    Bitmap subBmp;      // 运动模糊的子帧缓冲
    Canvas subCanvas;
    android.graphics.Paint subPaint;
    int[] argb;

    File outFile;
    File logFile;
    double[] stillSecs;
    boolean[] stillDone;
    String outName = "film.mp4";
    int fw = 1280, fh = 720, fps = 30;
    int motion = 1;
    double dur = 4;
    int totalFrames = 0, frameIdx = 0;
    int firstFrame = 0, lastFrame = 0;   // range 的实际区间；整片时是 0 .. totalFrames
    double rangeA = -1, rangeB = -1;

    boolean wantAudio = true;
    boolean audioDone = false;
    byte[] pcm = new byte[0];
    int pcmLen = 0, pcmRate = 44100, pcmCh = 2;

    MediaCodec venc;
    MediaMuxer mux;
    int vtrack = -1, atrack = -1;
    boolean muxStarted = false;
    MediaFormat afmt, vfmt;
    ArrayList<byte[]> aData = new ArrayList<>();
    ArrayList<long[]> aMeta = new ArrayList<>();
    int nVideo = 0;

    StringBuilder sb = new StringBuilder();
    int logN = 0;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        inst = this;
        busy = true;
        note2("onCreate preheat=" + sPreheat);
        // 空壳会被系统当"没有内容"回收，垫一层空容器让它活着
        try { setContentView(new android.widget.FrameLayout(this)); } catch (Throwable t) {}
        sStarted = true;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        try {
            nm = getSystemService(NotificationManager.class);
            NotificationChannel ch = new NotificationChannel(CH, "出片", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        } catch (Throwable t) {}
        begin();
    }

    /** 一次出片的老本行。复用时常驻的 Activity 直接再调它一次。 */
    synchronized void begin() {
        sPending = false;
        try {
            if (wl == null)
                wl = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "reticle:film");
            // 12-08 第九轮：每次出片都重新申请。原先只在创建时 acquire 一次，而 releaseAll 每次收尾都会放掉，
            // 复用实例的第二单起其实一直没锁——长片一熄屏就掉速。时长按估时 ×3 留余量，上限四小时。
            long ms = sEstMs > 0 ? sEstMs * 3L + 300000L : 30L * 60 * 1000L;
            if (ms > 4L * 3600 * 1000L) ms = 4L * 3600 * 1000L;
            if (ms < 60L * 1000L) ms = 60L * 1000L;
            if (!wl.isHeld()) wl.acquire(ms);
        } catch (Throwable t) {}
        venc = null; mux = null; vtrack = -1; atrack = -1; muxStarted = false;
        afmt = null; vfmt = null;
        totalFrames = 0; frameIdx = 0;
        pcm = new byte[0]; pcmLen = 0; audioDone = false;
        aData.clear(); aMeta.clear();
        bmp = null; canvas = null; encBmp = null; encCanvas = null; argb = null;
        subBmp = null; subCanvas = null; subPaint = null;
        // 舞台与 WebView 不在这里丢：待命时留着下一单复用，丢了就成空壳（12-08 四版都死在 onDestroy）
        sStillPaths = ""; sStillTimes = ""; sFrames = 0; sDurMs = 0; sErr = null;
        sEncName = ""; sEncW = 0; sEncH = 0; sTierK = 0; sTierN = 0;
        sFw = 0; sFh = 0; sFps = 0; sStillSkip = ""; sHasAudio = ""; sDurSec = 0;
        sTotalFrames = 0; nFed = 0;
        sStopReq = false; sStopped = false; sStopSec = 0;
        rangeA = sRangeA; rangeB = sRangeB; firstFrame = 0; lastFrame = 0;
        sStarted = true;
        if (sPreheat && (sHtml == null || sHtml.length() == 0)) {
            sPreheat = false;
            busy = false;
            log("film: preheat standby");
            try { moveTaskToBack(true); } catch (Throwable t) {}
            return;
        }
        sPreheat = false;
        outFile = new File(sOutAbs);
        outName = outFile.getName();
        logFile = new File(sOutAbs + ".log");
        try { logFile.delete(); } catch (Throwable t) {}
        jsN = 0;
        wantAudio = sAudio;
        motion = sMotion < 2 ? 1 : (sMotion > 4 ? 4 : sMotion);
        // 12-08 第三轮补：不传 stills 时别继承上一单的抽帧计划（会重复抽帧、还会报假的「跳过」）
        stillSecs = null;
        stillDone = null;
        if (sStills != null && sStills.length() > 0) {
            String[] pp = sStills.split(",");
            stillSecs = new double[pp.length];
            int n = 0;
            for (String q : pp) {
                try { stillSecs[n++] = Double.parseDouble(q.trim()); }
                catch (Throwable t) { log("film: still 参数跳过 " + q); }
            }
            if (n < stillSecs.length) {
                double[] z = new double[n];
                System.arraycopy(stillSecs, 0, z, 0, n);
                stillSecs = z;
            }
            stillDone = new boolean[stillSecs.length];
        }
        final String H = sHtml == null ? "" : sHtml;
        log("film: start out=" + outName + " audio=" + wantAudio + " stills=" + (stillSecs == null ? 0 : stillSecs.length));
        live("prep", 0, 0, 0);
        note(0, 0);
        new Thread(new Runnable() { public void run() {
            runOnUiThread(new Runnable() { public void run() { setupWeb(H); } });
        }}).start();
    }
    // ---------- 一，装页面，等契约 ----------

    void setupWeb(String html) {
        boolean okVd = false;
        if (true) {
            try { setupVirtual(); okVd = true; }
            catch (Throwable t) { log("render: vd FAIL " + trace(t)); }
        }
        if (!okVd) {
            FrameLayout root = new FrameLayout(this);
            wv = makeWv(this);
            root.addView(wv, new FrameLayout.LayoutParams(fw, fh));
            setContentView(root);
        }
        // canvas 2D 只有软件绘制才被 wv.draw 抓到：canvas=1 时整页上软件层（12-08 实测，逐帧内容正确）
        if (sCanvas) {
            try { wv.setLayerType(View.LAYER_TYPE_SOFTWARE, null); log("render: software layer on"); }
            catch (Throwable t) { log("render: software layer FAIL " + t); }
        }
        wv.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
    }

    WebView makeWv(android.content.Context c) {
        WebView v = new WebView(c);
        try { v.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false); } catch (Throwable t) {}
        WebSettings st = v.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        st.setTextZoom(100);
        st.setAllowFileAccess(true);
        v.setBackgroundColor(Color.BLACK);
        v.setWebViewClient(new WebViewClient() {
            @Override public void onPageFinished(WebView vv, String url) {
                log("render: onPageFinished");
                vv.postDelayed(new Runnable() { public void run() { readyPoll(0); } }, 300);
            }
        });
        // 12-09：页面脚本出错时，.log 里原先一个字都没有，只能靠「抽帧字节数一样」旁证。未捕获异常
        // 在 WebView 里也走 console（level=ERROR），这里一并收到 <out>.log，行首 js:。
        v.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(android.webkit.ConsoleMessage cm) {
                try {
                    android.webkit.ConsoleMessage.MessageLevel lv = cm.messageLevel();
                    if (lv == android.webkit.ConsoleMessage.MessageLevel.ERROR)
                        jsLog("js: ERROR " + cm.message() + " @" + cm.sourceId() + ":" + cm.lineNumber());
                    else if (lv == android.webkit.ConsoleMessage.MessageLevel.WARNING)
                        jsLog("js: warn " + cm.message() + " @" + cm.sourceId() + ":" + cm.lineNumber());
                } catch (Throwable t) { }
                return true;
            }
        });
        return v;
    }

    void setupVirtual() {
        if (stage == null) stage = new Stage(this, "film", new Stage.Log() {
            public void log(String m) { FilmActivity.this.log(m); }
        });
        if (!stage.alive()) wv = null;   // 底板没了，挂在它上面的 WebView 也废了
        stage.open();
        if (wv == null) {
            wv = makeWv(stage.pres.getContext());
            stage.attach(wv, fw, fh);
            stage.sneakAway();
        } else {
            log("render: reuse webview");   // 上一单的页面还在，setupWeb 会重新 loadData
        }
    }

    void readyPoll(final int tries) {
        if (tries > 50) { sErr = Words.RP_FILM_C_READY; log("render: CONTRACT FAIL, __ready never true"); finishAll(); return; }
        wv.evaluateJavascript("(window.__ready===true)?JSON.stringify(window.DEMO):''", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                String s = unq(v);
                if (s.length() == 0 || s.equals("null") || s.equals("undefined")) {
                    wv.postDelayed(new Runnable() { public void run() { readyPoll(tries + 1); } }, 200);
                    return;
                }
                log("render: DEMO=" + s);
                int w = intOf(s, "width"), h = intOf(s, "height"), f = intOf(s, "fps");
                int dms = intOf(s, "durationMs");
                double d = numOf(s, "duration");
                int rate = intOf(s, "rate"), ch = intOf(s, "channels");
                if (rate > 0) pcmRate = rate;
                if (ch > 0) pcmCh = ch;
                if (w > 0) fw = w;
                if (h > 0) fh = h;
                if (f > 0) fps = f;
                if (dms > 0) dur = dms / 1000.0;
                else if (d > 0) dur = d;
                if (fw <= 0 || fh <= 0 || fps <= 0 || dur <= 0) {
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_C_DEMO, "" + fw, "" + fh, "" + fps, "" + dur);
                    log("render: CONTRACT FAIL, bad DEMO w=" + fw + " h=" + fh + " fps=" + fps + " dur=" + dur);
                    finishAll(); return;
                }
                if (fw > 3840 || fh > 3840) {
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_C_SIZE, fw, fh);
                    log("render: CONTRACT FAIL, size " + fw + "x" + fh);
                    finishAll(); return;
                }
                if (fps > 60) {
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_C_FPS, fps);
                    log("render: CONTRACT FAIL, fps " + fps);
                    finishAll(); return;
                }
                if (dur > 120) {
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_C_DUR, dur);
                    log("render: CONTRACT FAIL, duration " + dur);
                    finishAll(); return;
                }
                if ((fw & 1) == 1 || (fh & 1) == 1) {
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_C_ODD, fw, fh);
                    log("render: CONTRACT FAIL, odd size " + fw + "x" + fh);
                    finishAll(); return;
                }
                sFw = fw; sFh = fh; sFps = fps;
                totalFrames = (int) Math.round(dur * fps);
                if (totalFrames < 1) totalFrames = 1;
                sDurSec = dur;
                // range：只渲这一段。PTS 从 0 起，出的是独立小片，不是原片那一刻
                if (rangeA >= 0) {
                    if (rangeB <= rangeA || rangeB > dur + 1e-6) {
                        sErr = String.format(Locale.ROOT, Words.RP_FILM_RANGE_OOB,
                                trimSec(rangeA) + "," + trimSec(rangeB), dur);
                        log("render: CONTRACT FAIL, range " + rangeA + "~" + rangeB + " dur=" + dur);
                        finishAll(); return;
                    }
                    firstFrame = (int) Math.round(rangeA * fps);
                    lastFrame = Math.min(totalFrames, (int) Math.round(rangeB * fps));
                    if (firstFrame < 0) firstFrame = 0;
                    if (lastFrame <= firstFrame) {
                        sErr = String.format(Locale.ROOT, Words.RP_FILM_RANGE_OOB,
                                trimSec(rangeA) + "," + trimSec(rangeB), dur);
                        log("render: CONTRACT FAIL, range empty after frame calc " + firstFrame + "~" + lastFrame);
                        finishAll(); return;
                    }
                    log("render: range " + rangeA + "~" + rangeB + " => frames " + firstFrame + ".." + lastFrame);
                } else {
                    firstFrame = 0;
                    lastFrame = totalFrames;
                }
                sTotalFrames = lastFrame - firstFrame;
                live("frames", 0, sTotalFrames, 0);
                note(0, sTotalFrames);
                state("run", 0, 0);
                log("render: target " + fw + "x" + fh + " @" + fps + "fps " + dur + "s => " + totalFrames + " frames");
                wv.setLayoutParams(new FrameLayout.LayoutParams(fw, fh));
                wv.measure(android.view.View.MeasureSpec.makeMeasureSpec(fw, android.view.View.MeasureSpec.EXACTLY),
                           android.view.View.MeasureSpec.makeMeasureSpec(fh, android.view.View.MeasureSpec.EXACTLY));
                wv.layout(0, 0, fw, fh);
                wv.evaluateJavascript("(typeof renderAt==='function')?1:0", new ValueCallback<String>() {
                    public void onReceiveValue(String v2) {
                        if (!"1".equals(unq(v2))) { sErr = Words.RP_FILM_C_RENDERAT; log("render: CONTRACT FAIL, no renderAt()"); finishAll(); return; }
                        wv.postDelayed(new Runnable() { public void run() { if (sPreview) previewStart(); else collectBegin(); } }, 400);
                    }
                });
            }
        });
    }

    // ---------- 二·五，preview：只抽帧不编码 ----------

    /** preview=1：建画布，逐点 renderAt → draw → 存 PNG，不碰编码器与 Muxer，所以几秒就回。 */
    void previewStart() {
        try {
            bmp = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888);
            canvas = new Canvas(bmp);
        } catch (Throwable t) {
            log("preview: bitmap FAIL " + t);
            finishAll();
            return;
        }
        sFw = fw; sFh = fh; sFps = fps;
        sDurMs = (int) Math.round(dur * 1000);   // 不出文件，片长按 DEMO 记，超时长文案要用
        videoT0 = SystemClock.uptimeMillis();
        int npv = stillSecs == null ? 0 : stillSecs.length;
        log("preview: start points=" + npv + " dur=" + dur);
        live("preview", 0, npv, 0);
        notePreview(0, npv);
        previewAt(0);
    }

    void previewAt(final int k) {
        if (stillSecs == null || k >= stillSecs.length) { previewEnd(); return; }
        double sec = stillSecs[k];
        if (sec > dur + 1e-9) { log("preview: skip " + sec + " > " + dur); previewAt(k + 1); return; }
        final double tt = sec;
        wv.evaluateJavascript("renderAt(" + tt + ")", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                final boolean[] fired = { false };
                final Runnable settle = new Runnable() {
                    public void run() {
                        if (fired[0]) return;
                        fired[0] = true;
                        canvas.drawColor(Color.BLACK);
                        wv.draw(canvas);
                        previewPng(k, tt);
                        int np = stillSecs == null ? 0 : stillSecs.length;
                        live("preview", k + 1, np, 0);
                        notePreview(k + 1, np);
                        previewAt(k + 1);
                    }
                };
                try {
                    wv.postVisualStateCallback(900000 + k, new WebView.VisualStateCallback() {
                        public void onComplete(long id) { settle.run(); }
                    });
                } catch (Throwable t) { log("preview: vsc unsupported " + t); }
                wv.postDelayed(settle, 400);
            }
        });
    }

    void previewPng(int k, double sec) {
        try {
            String base = outName.endsWith(".mp4") ? outName.substring(0, outName.length() - 4) : outName;
            File f = new File(outFile.getParentFile(), base + "-" + k + ".png");
            FileOutputStream fo = new FileOutputStream(f);
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            sStillPaths += (sStillPaths.length() > 0 ? "," : "") + f.getAbsolutePath();
            sStillTimes += (sStillTimes.length() > 0 ? "," : "") + trimSec(sec);
            if (stillDone != null && k < stillDone.length) stillDone[k] = true;
            log("preview: " + f.getName() + " " + f.length() + "B t=" + trimSec(sec));
        } catch (Throwable t) { log("preview: FAIL at " + k + " " + t); }
    }

    void previewEnd() {
        log("preview: done " + (SystemClock.uptimeMillis() - videoT0) + "ms png=" + sStillPaths.length());
        finishAll();
    }

    // ---------- 二，音轨收集 ----------

    void collectBegin() {
        wv.evaluateJavascript("(function(){if(window.__b64)return 3;"
            + "window.__b64=function(a,o,l){var u=new Uint8Array(a.buffer,o*2,l*2);"
            + "var s='',i;for(i=0;i<u.length;i++)s+=String.fromCharCode(u[i]);return btoa(s);};"
            + "return 2;})()", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                if (!wantAudio) { log("render: audio skipped"); audioDone = true; startVideo(); return; }
                wv.evaluateJavascript("(window.PCM?(''+window.PCM.length):'-1')", new ValueCallback<String>() {
                    public void onReceiveValue(String v2) {
                        int n = -1;
                        try { n = Integer.parseInt(unq(v2)); } catch (Throwable t) {}
                        if (n <= 0) { log("render: no window.PCM, audio skipped"); audioDone = true; startVideo(); return; }
                        pcmLen = n;
                        log("render: PCM samples=" + n + " rate=" + pcmRate + " ch=" + pcmCh);
                        collectPcm(0);
                    }
                });
            }
        });
    }

    void collectPcm(final int off) {
        int len = Math.min(8192, pcmLen - off);
        wv.evaluateJavascript("__b64(window.PCM," + off + "," + len + ")", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                try {
                    byte[] b = Base64.decode(unq(v), Base64.NO_WRAP);
                    pcm = concat(pcm, b);
                } catch (Throwable t) { log("render: pcm chunk FAIL @" + off + " " + t); }
                if (off + 8192 >= pcmLen) encodeAudio();
                else collectPcm(off + 8192);
            }
        });
    }

    // ---------- 三，AAC ----------

    void encodeAudio() {
        if (rangeA >= 0) cutPcm();
        MediaCodec enc = null;
        try {
            int frameSamples = 1024;
            int frameBytes = frameSamples * pcmCh * 2;
            MediaFormat af = MediaFormat.createAudioFormat("audio/mp4a-latm", pcmRate, pcmCh);
            af.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
            af.setInteger(MediaFormat.KEY_BIT_RATE, 128000);
            af.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, frameBytes);
            enc = MediaCodec.createEncoderByType("audio/mp4a-latm");
            enc.configure(af, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            enc.start();
            log("audio: encoder=" + enc.getName() + " pcm=" + pcm.length + "B rate=" + pcmRate + " ch=" + pcmCh);
            MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
            long pts = 0;
            int off = 0;
            long t0 = SystemClock.uptimeMillis();
            while (off < pcm.length) {
                int n = Math.min(frameBytes, pcm.length - off);
                int ii = enc.dequeueInputBuffer(20000);
                if (ii < 0) { log("audio: input timeout @" + off); break; }
                ByteBuffer ib = enc.getInputBuffer(ii);
                ib.clear(); ib.put(pcm, off, n);
                enc.queueInputBuffer(ii, 0, n, pts, 0);
                pts += (long) (n / (pcmCh * 2)) * 1000000L / pcmRate;
                off += n;
                drainAudio(enc, bi, false);
            }
            int ii = enc.dequeueInputBuffer(20000);
            if (ii >= 0) enc.queueInputBuffer(ii, 0, 0, pts, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            drainAudio(enc, bi, true);
            log("audio: packets=" + aData.size() + " encode=" + (SystemClock.uptimeMillis() - t0) + "ms fmt=" + afmt);
        } catch (Throwable t) {
            log("audio: FAIL " + trace(t));
            afmt = null; aData.clear(); aMeta.clear();
        } finally {
            try { if (enc != null) { enc.stop(); enc.release(); } } catch (Throwable t) {}
        }
        audioDone = true;
        startVideo();
    }

    /** range 时只编这一段：按采样点切 PCM，一帧采样的字节 = 声道数 × 2。 */
    void cutPcm() {
        try {
            int bpf = pcmCh * 2;
            long total = pcm.length / bpf;
            long a = Math.round(rangeA * pcmRate);
            long b = Math.round(rangeB * pcmRate);
            if (a < 0) a = 0;
            if (b > total) b = total;
            if (b <= a) {
                log("audio: cut empty a=" + a + " b=" + b + " total=" + total);
                pcm = new byte[0];
                return;
            }
            int off = (int) (a * bpf);
            int len = (int) ((b - a) * bpf);
            byte[] z = new byte[len];
            System.arraycopy(pcm, off, z, 0, len);
            pcm = z;
            log("audio: cut " + a + "~" + b + " of " + total + " samples");
        } catch (Throwable t) { log("audio: cut FAIL " + t); }
    }

    void drainAudio(MediaCodec enc, MediaCodec.BufferInfo bi, boolean untilEos) {
        long deadline = SystemClock.uptimeMillis() + 3000;
        while (true) {
            int oi = enc.dequeueOutputBuffer(bi, 0);
            if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                afmt = enc.getOutputFormat();
            } else if (oi >= 0) {
                ByteBuffer bb = enc.getOutputBuffer(oi);
                if ((bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) bi.size = 0;
                if (bi.size > 0) {
                    byte[] d = new byte[bi.size];
                    bb.position(bi.offset); bb.limit(bi.offset + bi.size);
                    bb.get(d);
                    aData.add(d);
                    aMeta.add(new long[]{bi.presentationTimeUs, bi.flags});
                }
                boolean e = (bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                enc.releaseOutputBuffer(oi, false);
                if (e) return;
            } else {
                if (!untilEos) return;
                if (SystemClock.uptimeMillis() > deadline) { log("audio: drain timeout"); return; }
            }
        }
    }

    // ---------- 四，视频 ----------

    int encW, encH;

    void startVideo() {
        // 页面与画布始终按 DEMO 尺寸；编码器退档只缩「编码图」，页面不跟着缩，画面才不变形
        try {
            bmp = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888);
            canvas = new Canvas(bmp);
        } catch (Throwable t) {
            log("video: bitmap FAIL " + t);
            finishAll();
            return;
        }
        encW = fw; encH = fh;
        String err = "";
        int[][] tries = tiers(fw, fh, fps);
        for (int k = 0; k < tries.length; k++) {
            int w = tries[k][0], h = tries[k][1];
            try {
                MediaFormat fmt = MediaFormat.createVideoFormat("video/avc", w, h);
                fmt.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible);
                fmt.setInteger(MediaFormat.KEY_BIT_RATE, bitrateFor(w, h, fps));
                fmt.setInteger(MediaFormat.KEY_FRAME_RATE, fps);
                fmt.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1);
                MediaCodec e = MediaCodec.createEncoderByType("video/avc");
                e.configure(fmt, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
                e.start();
                venc = e; encW = w; encH = h;
                sEncName = e.getName(); sEncW = w; sEncH = h; sTierK = k + 1; sTierN = tries.length;
                log("video: encoder=" + e.getName() + " " + w + "x" + h + "@" + fps
                        + " bitrate=" + bitrateFor(w, h, fps) + " tier=" + k
                        + (w == fw && h == fh ? " native" : " scaled"));
                break;
            } catch (Throwable t) {
                err = trace(t);
                log("video: tier " + k + " " + w + "x" + h + " FAIL " + t);
                try { if (venc != null) { venc.release(); venc = null; } } catch (Throwable t2) {}
            }
        }
        if (venc == null) {
            // 12-09：短边太窄是本机编码器的硬墙（高度 121~128 以下全挂）。别只说「全挂」，给条能走的路。
            int shortSide = Math.min(fw, fh);
            sErr = shortSide < 128
                    ? String.format(Locale.ROOT, Words.RP_FILM_C_ASPECT, fw, fh, shortSide)
                    : String.format(Locale.ROOT, Words.RP_FILM_C_CODEC, fw, fh, fps, tries.length);
            log("video: ALL TIERS FAIL " + err); finishAll(); return;
        }
        if (encW != fw || encH != fh) {
            try {
                encBmp = Bitmap.createBitmap(encW, encH, Bitmap.Config.ARGB_8888);
                encCanvas = new Canvas(encBmp);
            } catch (Throwable t) { log("video: scaled bitmap FAIL " + t); }
            log("video: page stays " + fw + "x" + fh + ", encode at " + encW + "x" + encH + " (letterbox scale)");
        }
        frameIdx = firstFrame;
        videoT0 = SystemClock.uptimeMillis();
        frameAt(firstFrame);
    }

    /** 候选编码规格：目标 → 1080p → 720p → 480p，不比目标大，去重；每档先问一次编码器能力。 */
    int[][] tiers(int w, int h, int fps) {
        int[][] all = { {w, h}, {1920, 1080}, {1280, 720}, {854, 480} };
        ArrayList<int[]> out = new ArrayList<int[]>();
        for (int[] c : all) {
            if (c[0] > w || c[1] > h) continue;
            boolean dup = false;
            for (int[] o : out) if (o[0] == c[0] && o[1] == c[1]) dup = true;
            if (!dup) out.add(c);
        }
        if (out.isEmpty()) out.add(new int[]{w, h});
        // 12-08 第三轮：探测结果真的用上——ok 的排前面，no 的挪到最后。
        // 探测不等于保票，configure 仍逐档试，只是别先撞一个已知不支持的档。
        ArrayList<int[]> good = new ArrayList<int[]>(), bad = new ArrayList<int[]>();
        for (int[] c : out) {
            boolean sp = encSupports(c[0], c[1], fps);
            log("video: probe " + c[0] + "x" + c[1] + "@" + fps + " " + (sp ? "ok" : "no"));
            if (sp) good.add(c); else bad.add(c);
        }
        good.addAll(bad);
        return good.toArray(new int[good.size()][]);
    }

    /** 探测不等于保票，只是把明显不支持的档先记一笔；configure 仍逐档试。 */
    static boolean encSupports(int w, int h, int fps) {
        try {
            MediaCodecList l = new MediaCodecList(MediaCodecList.REGULAR_CODECS);
            MediaCodecInfo[] infos = l.getCodecInfos();
            for (MediaCodecInfo ci : infos) {
                if (!ci.isEncoder()) continue;
                String[] types = ci.getSupportedTypes();
                for (String t : types) {
                    if (!t.equalsIgnoreCase("video/avc")) continue;
                    try {
                        VideoCapabilities vc = ci.getCapabilitiesForType(t).getVideoCapabilities();
                        if (vc.areSizeAndRateSupported(w, h, fps)) return true;
                    } catch (Throwable x) { }
                }
            }
        } catch (Throwable t) { }
        return false;
    }

    static int bitrateFor(int w, int h, int fps) {
        int b = w * h * fps / 6;
        if (b < 2000000) b = 2000000;
        if (b > 20000000) b = 20000000;
        return b;
    }

    long videoT0;

    void frameAt(final int i) {
        if (sStopReq) {
            // 停单不作硬杀：照常吐 EOS、drain、mux.stop() 写 moov，文件才可播
            sStopped = true;
            sStopSec = (i - firstFrame) / (double) fps;
            log("stop: requested at frame " + i + " t=" + sStopSec);
            endVideo();
            return;
        }
        if (i >= lastFrame) { endVideo(); return; }
        if (motion > 1) {
            if (subBmp == null) {
                try {
                    subBmp = Bitmap.createBitmap(fw, fh, Bitmap.Config.ARGB_8888);
                    subCanvas = new Canvas(subBmp);
                    subPaint = new android.graphics.Paint();
                    subPaint.setAlpha(Math.max(1, 255 / motion));
                } catch (Throwable t) { log("render: blur bitmap FAIL " + t); subBmp = null; }
            }
            // 每帧从黑底重新叠，别把上一帧带进来
            if (subBmp != null) canvas.drawColor(Color.BLACK);
        }
        shotSub(i, 0);
    }

    /** 一帧拆成 motion 个子帧：按半帧快门把 t 前后摊开，再以 1/motion 叠回画布。 */
    void shotSub(final int i, final int k) {
        double t = i / (double) fps;
        boolean blur = motion > 1 && subBmp != null;
        if (blur) t += ((k - (motion - 1) / 2.0) / (double) fps) * 0.5;
        if (t < 0) t = 0;
        final double tt = t;
        wv.evaluateJavascript("renderAt(" + tt + ")", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                final boolean[] fired = { false };
                final Runnable settle = new Runnable() {
                    public void run() {
                        if (fired[0]) return;
                        fired[0] = true;
                        if (blur) {
                            subCanvas.drawColor(Color.BLACK);
                            wv.draw(subCanvas);
                            // 递推平均：第一张全量画出，之后按 1/(k+1) 叠，背景色才不会越叠越暗
                            subPaint.setAlpha(k == 0 ? 255 : Math.max(1, 255 / (k + 1)));
                            canvas.drawBitmap(subBmp, 0, 0, subPaint);
                            if (k + 1 < motion) { shotSub(i, k + 1); return; }
                        } else {
                            canvas.drawColor(Color.BLACK);
                            wv.draw(canvas);
                        }
                        if (encBmp != null) {
                            encCanvas.drawColor(Color.BLACK);
                            encCanvas.drawBitmap(bmp, null, new Rect(0, 0, encW, encH), null);
                        }
                        saveStill(i);
                        feedFrame(i);
                        if (i % 10 == 0)
                            live("frames", i - firstFrame + 1, lastFrame - firstFrame,
                                    (i - firstFrame) / (double) fps);
                        if (i == firstFrame || i % (fps > 0 ? fps : 30) == 0)
                            note(i - firstFrame + 1, lastFrame - firstFrame);
                        if ((i - firstFrame) % 30 == 0) state("run", i - firstFrame + 1, (i - firstFrame) / (double) fps);
                        if (i % 30 == 0 || i == totalFrames - 1) {
                            log("render f" + i + "/" + (lastFrame - 1)
                                    + " t=" + String.format("%.3f", tt)
                                    + " elapsed=" + (SystemClock.uptimeMillis() - videoT0) + "ms");
                        }
                        frameAt(i + 1);
                    }
                };
                try {
                    wv.postVisualStateCallback(20000 + i * 8 + k, new WebView.VisualStateCallback() {
                        public void onComplete(long id) { settle.run(); }
                    });
                } catch (Throwable t2) { log("render: vsc unsupported " + t2); }
                wv.postDelayed(settle, 400);
            }
        });
    }

    void saveStill(int i) {
        if (stillSecs == null) return;
        for (int k = 0; k < stillSecs.length; k++) {
            if (stillDone[k]) continue;
            if (i != (int) Math.round(stillSecs[k] * fps)) continue;
            stillDone[k] = true;
            try {
                String base = outName.endsWith(".mp4")
                        ? outName.substring(0, outName.length() - 4) : outName;
                File f = new File(outFile.getParentFile(), base + "-" + k + ".png");
                FileOutputStream fo = new FileOutputStream(f);
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
                fo.close();
                sStillPaths += (sStillPaths.length() > 0 ? "," : "") + f.getAbsolutePath();
                sStillTimes += (sStillTimes.length() > 0 ? "," : "") + trimSec(stillSecs[k]);
                log("still: " + f.getName() + " " + f.length() + "B t=" + trimSec(stillSecs[k]));
            } catch (Throwable t) { log("still: FAIL at " + i + " " + t); }
        }
    }

    void feedFrame(int i) {
        try {
            int ii = venc.dequeueInputBuffer(20000);
            if (ii < 0) { log("render: input timeout @" + i); return; }
            Image img = venc.getInputImage(ii);
            if (img == null) { log("render: no input image @" + i); return; }
            fillYuv(img);
            venc.queueInputBuffer(ii, 0, encW * encH * 3 / 2, (i - firstFrame) * 1000000L / fps, 0);
            nFed++;
            drainVideo(false);
        } catch (Throwable t) { log("render: feed FAIL @" + i + " " + trace(t)); }
    }

    void drainVideo(boolean untilEos) {
        MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
        long deadline = SystemClock.uptimeMillis() + 4000;
        while (true) {
            int oi = venc.dequeueOutputBuffer(bi, 0);
            if (oi == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                vfmt = venc.getOutputFormat();
                tryOpenMux();
            } else if (oi >= 0) {
                ByteBuffer bb = venc.getOutputBuffer(oi);
                if ((bi.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) bi.size = 0;
                if (bi.size > 0 && muxStarted) {
                    bb.position(bi.offset); bb.limit(bi.offset + bi.size);
                    mux.writeSampleData(vtrack, bb, bi);
                    nVideo++;
                }
                boolean e = (bi.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
                venc.releaseOutputBuffer(oi, false);
                if (e) return;
            } else {
                if (!untilEos) return;
                if (SystemClock.uptimeMillis() > deadline) { log("video: drain timeout"); return; }
            }
        }
    }

    void tryOpenMux() {
        if (muxStarted || vfmt == null) return;
        try {
            outFile.getParentFile().mkdirs();
            mux = new MediaMuxer(sOutAbs, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
            if (afmt != null) atrack = mux.addTrack(afmt);
            vtrack = mux.addTrack(vfmt);
            mux.start();
            muxStarted = true;
            sHasAudio = (atrack >= 0) ? "1" : "0";
            for (int i = 0; i < aData.size(); i++) {
                long[] m = aMeta.get(i);
                MediaCodec.BufferInfo bi = new MediaCodec.BufferInfo();
                bi.set(0, aData.get(i).length, m[0], (int) m[1]);
                mux.writeSampleData(atrack, ByteBuffer.wrap(aData.get(i)), bi);
            }
            log("mux: started atrack=" + atrack + " vtrack=" + vtrack + " audioPackets=" + aData.size()
                    + " hasAudio=" + sHasAudio);
        } catch (Throwable t) { log("mux: FAIL " + trace(t)); }
    }

    void endVideo() {
        try {
            int ii = venc.dequeueInputBuffer(20000);
            if (ii >= 0) venc.queueInputBuffer(ii, 0, 0, nFed * 1000000L / fps,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            drainVideo(true);
        } catch (Throwable t) { log("video: eos FAIL " + trace(t)); }
        try { venc.stop(); venc.release(); } catch (Throwable t) {}
        try { if (mux != null) { mux.stop(); mux.release(); } } catch (Throwable t) {}
        log("video: done, frames fed=" + nFed + "/" + (lastFrame - firstFrame) + " samples written=" + nVideo
                + " total=" + (SystemClock.uptimeMillis() - videoT0) + "ms");
        try {
            MediaMetadataRetriever r = new MediaMetadataRetriever();
            r.setDataSource(sOutAbs);
            sFrames = nFed;   // 停单时它小于总帧数，报实际喂进去的那些
            sDurMs = Integer.parseInt(r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION));
            log("file: " + outName + " size=" + outFile.length() + "B dur=" + sDurMs + "ms "
                    + r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH) + "x"
                    + r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    + " hasAudio=" + r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO));
            // 别用 HAS_AUDIO 覆盖：无音轨文件上它回 null，会把「确实没有」冲成「未知」
            r.release();
        } catch (Throwable t) { log("file: readback FAIL " + trace(t)); }
        finishAll();
    }

    // ---------- 五，像素 ----------

    void fillYuv(Image img) {
        Bitmap src = encBmp != null ? encBmp : bmp;
        int w = src.getWidth(), h = src.getHeight();
        if (argb == null || argb.length != w * h) argb = new int[w * h];
        src.getPixels(argb, 0, w, 0, 0, w, h);
        Image.Plane[] p = img.getPlanes();
        int yRow = p[0].getRowStride(), yPix = p[0].getPixelStride();
        ByteBuffer yb = p[0].getBuffer();
        int uRow = p[1].getRowStride(), uPix = p[1].getPixelStride();
        ByteBuffer ub = p[1].getBuffer();
        int vRow = p[2].getRowStride(), vPix = p[2].getPixelStride();
        ByteBuffer vb = p[2].getBuffer();
        for (int y = 0; y < h; y++) {
            int yr = y * yRow;
            int cr = (y >> 1) * uRow;
            for (int x = 0; x < w; x++) {
                int c = argb[y * w + x];
                int r = (c >> 16) & 0xff, g = (c >> 8) & 0xff, bl = c & 0xff;
                int Y = ((66 * r + 129 * g + 25 * bl + 128) >> 8) + 16;
                yb.put(yr + x * yPix, (byte) Y);
                if ((y & 1) == 0 && (x & 1) == 0) {
                    int U = ((-38 * r - 74 * g + 112 * bl + 128) >> 8) + 128;
                    int V = ((112 * r - 94 * g - 18 * bl + 128) >> 8) + 128;
                    ub.put(cr + (x >> 1) * uPix, (byte) U);
                    vb.put(cr + (x >> 1) * vPix, (byte) V);
                }
            }
        }
    }

    // ---------- 六，收尾与工具 ----------

    void finishAll() {
        log("=== film end ===");
        releaseAll();
        if (sErr == null) {
            if (sPreview) {
                // preview 本来就不产 mp4，判据是「有没有落下 PNG」
                if (sStillPaths == null || sStillPaths.length() == 0)
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_PREVIEW_NONE, sOutAbs + ".log");
                else collectStillSkip();
            } else if (sStopped) {
                // 停下来的片子只含已渲那段，不拿大小当判据；keep=1 连成品一起删
                if (sKeep == 1) {
                    try { new File(sOutAbs).delete(); } catch (Throwable t) {}
                    if (sStillPaths != null && sStillPaths.length() > 0)
                        for (String q : sStillPaths.split(","))
                            try { if (q.length() > 0) new File(q).delete(); } catch (Throwable t2) {}
                }
                collectStillSkip();
            } else {
                File f = new File(sOutAbs);
                if (!f.exists() || f.length() < 2000)
                    sErr = String.format(Locale.ROOT, Words.RP_FILM_C_FAIL, sOutAbs + ".log");
                else collectStillSkip();
            }
        }
        state(sErr != null ? "fail" : (sStopped ? "stop" : "ok"), nFed, nFed / (double) fps);
        live(sErr != null ? "fail" : (sStopped ? "stop" : "done"), nFed, sTotalFrames, nFed / (double) fps);
        noteEnd();
        busy = false;
        sPending = false;
        if (sLatch != null) sLatch.countDown();
        // 常驻待命：不 finish。下次调用直接复用这个实例，系统就不会再播启动动画。
        try { setVisible(false); } catch (Throwable t) {}
        try { moveTaskToBack(true); } catch (Throwable t) {}
        log("film: standby");
    }

    /** 没抽到的帧：时间点超出片长，或这单中途失败。回给工具，别静默丢。 */
    void collectStillSkip() {
        if (stillSecs == null || stillDone == null) return;
        StringBuilder sk = new StringBuilder();
        for (int k = 0; k < stillSecs.length; k++) {
            if (stillDone[k]) continue;
            if (sk.length() > 0) sk.append(',');
            sk.append(trimSec(stillSecs[k]));
        }
        sStillSkip = sk.toString();
    }

    static String trimSec(double d) {
        if (Math.abs(d - Math.round(d)) < 0.001) return String.valueOf(Math.round(d));
        return String.format(Locale.ROOT, "%.2f", d);
    }

    static String nz(String s) {
        return s == null || s.length() == 0 ? "?" : s;
    }

    /** 文件所在目录，通知里报 PNG 落点用。 */
    static String dirOf(String abs) {
        if (abs == null) return "?";
        java.io.File p = new java.io.File(abs).getParentFile();
        return p == null ? abs : p.getAbsolutePath();
    }

    /** 功能页胶囊的唯一数据口：Kotlin 每秒读一次这几个静态量。 */
    static void live(String phase, int done, int total, double sec) {
        LIVE_ON = !("done".equals(phase) || "fail".equals(phase) || "stop".equals(phase));
        LIVE_ID = sJobId == null ? "" : sJobId;
        LIVE_PHASE = phase;
        LIVE_DONE = done;
        LIVE_TOTAL = total;
        LIVE_SEC = sec;
        LIVE_EST = sEstMs;
        LIVE_AT = SystemClock.uptimeMillis();
    }

    /** 按实测速度估剩下的毫秒；还没喂帧就退回开单时的估时。 -1＝算不出。 */
    long etaMs(int done, int total) {
        if (total <= done) return 0;
        long el = videoT0 > 0 ? SystemClock.uptimeMillis() - videoT0 : 0;
        if (done > 0 && el > 0) return (long) (el * (double) (total - done) / done);
        long wall = System.currentTimeMillis() - sJobT0;
        if (sEstMs > wall) return sEstMs - wall;
        return -1;
    }

    /** 渲染进度通知：启动一条，之后约一秒一次，带保存路径与预计剩余。 */
    void note(int done, int total) {
        if (sQuiet) return;
        try {
            String line1;
            long eta = -1;
            if (total <= 0) {
                line1 = sEstMs > 0
                        ? String.format(Locale.ROOT, Words.NT_FILM_PREP, Film.human(sEstMs))
                        : Words.NT_FILM_PREP_UNK;
                long wall = System.currentTimeMillis() - sJobT0;
                eta = sEstMs > wall ? sEstMs - wall : -1;
            } else {
                if (done < 0) done = 0;
                if (done > total) done = total;
                int pct = (int) (done * 100L / total);
                eta = etaMs(done, total);
                line1 = eta >= 0
                        ? String.format(Locale.ROOT, Words.NT_FILM_FRAME, done, total, pct, Film.human(eta))
                        : String.format(Locale.ROOT, Words.NT_FILM_FRAME_UNK, done, total, pct);
            }
            LIVE_ETA = eta;
            String line2 = String.format(Locale.ROOT, Words.NT_FILM_SAVE, sOutAbs == null ? "?" : sOutAbs);
            Notification.Builder b = new Notification.Builder(this, CH)
                    .setContentTitle(String.format(Locale.ROOT, Words.NT_FILM_T_START, nz(sJobId)))
                    .setContentText(line1)
                    .setStyle(new Notification.BigTextStyle().bigText(line1 + "\n" + line2))
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true);
            if (total > 0) b.setProgress(total, done, false);
            else b.setProgress(0, 0, true);
            nm.notify(NID, b.build());
        } catch (Throwable t) {}
    }

    /** preview 单没有帧号，按第几张报。 */
    void notePreview(int done, int total) {
        if (sQuiet) return;
        try {
            String line1 = String.format(Locale.ROOT, Words.NT_FILM_PREVIEW, done, total);
            String line2 = String.format(Locale.ROOT, Words.NT_FILM_SAVE_PNG, dirOf(sOutAbs));
            Notification.Builder b = new Notification.Builder(this, CH)
                    .setContentTitle(String.format(Locale.ROOT, Words.NT_FILM_T_START, nz(sJobId)))
                    .setContentText(line1)
                    .setStyle(new Notification.BigTextStyle().bigText(line1 + "\n" + line2))
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true);
            if (total > 0) b.setProgress(total, done, false);
            else b.setProgress(0, 0, true);
            nm.notify(NID, b.build());
        } catch (Throwable t) {}
    }

    /** 终态通知：成功／失败／停。别让「渲染中」那条常驻在通知栏里。 */
    void noteEnd() {
        if (sQuiet) return;
        try {
            String title;
            String body;
            if (sErr != null) {
                title = String.format(Locale.ROOT, Words.NT_FILM_T_FAIL, nz(sJobId));
                body = String.format(Locale.ROOT, Words.NT_FILM_FAIL, sErr,
                        (sOutAbs == null ? "?" : sOutAbs) + ".log");
            } else if (sStopped) {
                title = String.format(Locale.ROOT, Words.NT_FILM_T_STOP, nz(sJobId));
                body = String.format(Locale.ROOT, Words.NT_FILM_STOP, trimSec(sStopSec),
                        sOutAbs == null ? "?" : sOutAbs);
            } else {
                title = String.format(Locale.ROOT, Words.NT_FILM_T_DONE, nz(sJobId));
                long took = System.currentTimeMillis() - sJobT0;
                if (sPreview) {
                    int pn = sStillPaths == null || sStillPaths.length() == 0 ? 0 : sStillPaths.split(",").length;
                    body = String.format(Locale.ROOT, Words.NT_FILM_DONE_PNG, dirOf(sOutAbs), pn, Film.human(took));
                } else {
                    long sz = new java.io.File(sOutAbs == null ? "" : sOutAbs).length();
                    body = String.format(Locale.ROOT, Words.NT_FILM_DONE,
                            sOutAbs == null ? "?" : sOutAbs, sz / 1024, Film.human(took));
                }
            }
            String first = body;
            int nl = first.indexOf('\n');
            if (nl > 0) first = first.substring(0, nl);
            Notification.Builder b = new Notification.Builder(this, CH)
                    .setContentTitle(title)
                    .setContentText(first)
                    .setStyle(new Notification.BigTextStyle().bigText(body))
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setOngoing(false)
                    .setOnlyAlertOnce(true)
                    .setAutoCancel(true);
            if (sErr == null && !sStopped) b.setProgress(0, 0, false);
            nm.notify(NID, b.build());
        } catch (Throwable t) {}
    }

    /** 断点状态：一行 JSON 覆盖写 <out>.state。每 30 帧一次，终态再一次。 */
    void state(String st, int fp, double sec) {
        try {
            JSONObject j = new JSONObject();
            j.put("id", sJobId == null ? "" : sJobId);
            j.put("state", st);
            j.put("out", sOutAbs == null ? "" : sOutAbs);
            j.put("fp", fp);
            j.put("tf", sTotalFrames);
            j.put("sec", sec);
            j.put("dur", sDurSec);
            j.put("t0", sJobT0);
            j.put("preview", sPreview ? 1 : 0);
            j.put("still", sStillPaths == null ? "" : sStillPaths);
            j.put("times", sStillTimes == null ? "" : sStillTimes);
            j.put("err", sErr == null ? "" : sErr);
            FilmJob.writeState(sOutAbs, j);
        } catch (Throwable t) { }
    }

    /** 停单入口：只让正在跑的那单收尾。回 null ＝ 受理，非 null ＝ 拒的理由。 */
    public static String requestStop(String id, boolean keep) {
        FilmActivity f = inst;
        if (f == null || f.isDestroyed() || !f.busy) return Words.RP_FILM_STOP_IDLE;
        String cur = sJobId == null ? "" : sJobId;
        if (id != null && id.length() > 0 && cur.length() > 0 && !id.equals(cur))
            return String.format(Locale.ROOT, Words.RP_FILM_STOP_OTHER, cur, id);
        sStopReq = true;
        sKeep = keep ? 1 : 0;
        try { f.log("stop: flag set by request keep=" + sKeep); } catch (Throwable t) {}
        return null;
    }

    void releaseAll() {
        try { if (wl != null && wl.isHeld()) wl.release(); } catch (Throwable t) {}
        // 待命时保留 WebView 与虚拟屏：手里有内容，系统才不会把它当空壳回收
    }

    @Override protected void onPause() {
        super.onPause();
        forceResume("onPause");
    }

    @Override protected void onStop() {
        super.onStop();
        forceResume("onStop");
    }

    void forceResume(String why) {
        if (wv == null) return;
        try {
            wv.resumeTimers();
            wv.onResume();
            log("render: force resume @" + why);
        } catch (Throwable t) { log("render: resume FAIL " + t); }
    }

    @Override protected void onDestroy() {
        note2("onDestroy");
        sPending = false;
        if (inst == this) inst = null;
        LIVE_ON = false;
        LIVE_PHASE = "idle";
        try { nm.cancel(NID); } catch (Throwable t) {}
        releaseAll();
        try { if (wv != null) wv.destroy(); } catch (Throwable t) {}
        wv = null;
        try { if (bmp != null) bmp.recycle(); } catch (Throwable t) {}
        try { if (encBmp != null) encBmp.recycle(); } catch (Throwable t) {}
        try { if (subBmp != null) subBmp.recycle(); } catch (Throwable t) {}
        bmp = null; encBmp = null; canvas = null; encCanvas = null;
        subBmp = null; subCanvas = null; subPaint = null;
        try { if (stage != null) stage.close(); } catch (Throwable t) {}
        stage = null;
        super.onDestroy();
    }

    /** 页面 console 的计数：限 40 条，页面每帧打日志也不至于把 .log 撑爆。begin() 清零。 */
    int jsN;
    void jsLog(String m) {
        if (jsN > 40) return;
        if (jsN == 40) { jsN++; log("js: 已到 40 条，后面的不再记"); return; }
        jsN++;
        log(m);
    }

    void log(String m) {
        String line = SystemClock.uptimeMillis() + " " + m + "\n";
        sb.append(line);
        android.util.Log.i("film", m);
        try {
            if (logFile != null) {
                FileOutputStream fo = new FileOutputStream(logFile, true);
                fo.write(line.getBytes("UTF-8"));
                fo.close();
            }
        } catch (Throwable t) {}
    }

    synchronized void flush() {
        try {
            Uri u = newMedia("render.log", "text/plain");
            OutputStream os = getContentResolver().openOutputStream(u, "wt");
            os.write(sb.toString().getBytes("UTF-8"));
            os.close();
        } catch (Throwable t) {
            android.util.Log.e("renderprobe", "flush fail " + t);
        }
    }

    Uri newMedia(String name, String mime) {
        try {
            getContentResolver().delete(MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                MediaStore.MediaColumns.DISPLAY_NAME + "=?", new String[]{name});
        } catch (Throwable t) {}
        ContentValues cv = new ContentValues();
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/probe");
        return getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
    }

    String mediaSize(String name) {
        try (android.database.Cursor c = getContentResolver().query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                new String[]{MediaStore.MediaColumns.SIZE},
                MediaStore.MediaColumns.DISPLAY_NAME + "=?", new String[]{name}, null)) {
            if (c != null && c.moveToFirst()) return "" + c.getLong(0);
        } catch (Throwable t) {}
        return "?";
    }

    static byte[] concat(byte[] a, byte[] b) {
        byte[] r = new byte[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    static String unq(String v) {
        if (v == null) return "";
        v = v.trim();
        if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) {
            v = v.substring(1, v.length() - 1);
            StringBuilder o = new StringBuilder();
            for (int i = 0; i < v.length(); i++) {
                char c = v.charAt(i);
                if (c == '\\' && i + 1 < v.length()) {
                    char n = v.charAt(++i);
                    if (n == 'n') o.append('\n');
                    else if (n == 'r') o.append('\r');
                    else if (n == 't') o.append('\t');
                    else if (n == 'u' && i + 4 < v.length()) {
                        try { o.append((char) Integer.parseInt(v.substring(i + 1, i + 5), 16)); i += 4; }
                        catch (Throwable t) { o.append(n); }
                    } else o.append(n);
                } else o.append(c);
            }
            return o.toString();
        }
        return v;
    }

    static int intOf(String j, String k) {
        double d = numOf(j, k);
        return d == Double.MIN_VALUE ? -1 : (int) Math.round(d);
    }

    static double numOf(String j, String k) {
        int i = j.indexOf("\"" + k + "\"");
        if (i < 0) return Double.MIN_VALUE;
        i = j.indexOf(':', i);
        if (i < 0) return Double.MIN_VALUE;
        int s = i + 1;
        while (s < j.length() && " \t\r\n".indexOf(j.charAt(s)) >= 0) s++;
        int e = s;
        while (e < j.length() && (Character.isDigit(j.charAt(e)) || j.charAt(e) == '-' || j.charAt(e) == '.' || j.charAt(e) == 'e' || j.charAt(e) == 'E')) e++;
        if (e == s) return Double.MIN_VALUE;
        try { return Double.parseDouble(j.substring(s, e)); }
        catch (Throwable t) { return Double.MIN_VALUE; }
    }

    static String trace(Throwable t) {
        StringWriter w = new StringWriter();
        t.printStackTrace(new PrintWriter(w));
        String s = w.toString();
        return s.length() > 900 ? s.substring(0, 900) : s;
    }
}

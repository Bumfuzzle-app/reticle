package app.reticle;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;

/**
 * 请求光效的唯一状态源。
 *
 * 只存事实（谁在跑、跑多久、跑了几次）与一条包络（亮到几成），画法全在 GlowOverlay。
 * 包络是「能量」不是「动画」：来请求就往 1 抬，处理期间钉在 1，处理完先停 320ms 再按
 * 指数尾巴落回静息。所以连着来十条请求时，它一路抬着，不会闪十下再灭——接的是尾巴，
 * 不是重新起一遍。
 *
 * 引导页与开屏页不挂它：那两处底光只是展示，性质不同。
 */
public class GlowPulse {

    /** 静息亮度：没人敲门时下巴上那一层薄光，和引导页同一团光收下来的一档 */
    public static final float IDLE = 0.17f;

    /** 尾巴时长：从 0.88 落到静息，指数衰减的时间常数 */
    static final float TAIL_MS = 1250f;

    /** 完成后先钉住的时间，别一到 0 就往下掉，看着像松了一口气 */
    static final float HOLD_MS = 320f;

    static final String TAG_OVERLAY = "app.reticle.glow";

    static final java.util.concurrent.atomic.AtomicInteger IN_FLIGHT =
            new java.util.concurrent.atomic.AtomicInteger();

    static volatile long lastStart = 0L;
    static volatile long lastEnd = 0L;
    static volatile long lastMs = 0L;
    static volatile String lastTool = "";
    static volatile int total = 0;
    static volatile String lastArgs = "";      // 这条请求的参数摘要（给人看的一行）
    static volatile long lastBudget = 45000L;  // 这条请求的超时预算，界面进度条按它往下走
    static volatile long doneSeq = 0L;         // 每完成一条 +1，界面据此放一次强脉冲
    static volatile long seq = 0L;      // 每来一条 +1，画的人据此推波前
    static volatile float warm = 0f;    // 引导页交班带过来的余温
    static volatile long warmAt = 0L;
    static volatile boolean installed = false;

    private GlowPulse() { }

    // ───────── 事实 ─────────

    public static void begin(String tool) {
        begin(tool, "", 45000L);
    }

    /** tool＝工具名，args＝压成一行的参数摘要，budgetMs＝这次允许的最长在途（进度条走完＝超时）。 */
    public static void begin(String tool, String args, long budgetMs) {
        IN_FLIGHT.incrementAndGet();
        long now = SystemClock.uptimeMillis();
        lastStart = now;
        total++;
        seq++;
        if (tool != null && tool.length() > 0) lastTool = tool;
        lastArgs = args == null ? "" : args;
        lastBudget = budgetMs > 1000L ? budgetMs : 45000L;
    }

    public static void end() {
        if (IN_FLIGHT.decrementAndGet() < 0) IN_FLIGHT.set(0);
        long now = SystemClock.uptimeMillis();
        long d = now - lastStart;
        lastMs = d > 0L ? d : 0L;
        lastEnd = now;
        doneSeq++;
    }

    public static int inFlight() { return IN_FLIGHT.get(); }
    public static String tool() { return lastTool; }
    public static long lastMs() { return lastMs; }
    public static long lastStart() { return lastStart; }
    public static long lastEndAt() { return lastEnd; }
    public static long seq() { return seq; }
    public static int total() { return total; }
    public static String args() { return lastArgs; }
    public static long budget() { return lastBudget; }
    public static long doneSeq() { return doneSeq; }

    /** 交班：把引导页此刻的底光带过来，再让它自己落下去 */
    public static void warm(float v) {
        if (v <= 0f) return;
        if (v > warm) warm = v;
        warmAt = SystemClock.uptimeMillis();
    }

    // ───────── 包络 ─────────

    /** 目标亮度 0～1。含尾巴与交班余温；呼吸由画的人自己叠。 */
    public static float level() {
        long now = SystemClock.uptimeMillis();
        float w = 0f;
        if (warm > 0f) {
            float d = (now - warmAt) / 1000f;
            w = warm * (float) Math.exp(-d / 0.85f);
            if (w < 0.005f) { warm = 0f; w = 0f; }
        }
        if (IN_FLIGHT.get() > 0) return 1f;
        float tail;
        if (lastEnd == 0L) {
            tail = 0f;
        } else {
            long d = now - lastEnd;
            tail = d < HOLD_MS
                    ? 0.88f
                    : 0.88f * (float) Math.exp(-(d - HOLD_MS) / TAIL_MS);
        }
        float v = Math.max(IDLE, tail) + w;
        return v > 1f ? 1f : v;
    }

    // ───────── 挂到每个界面上 ─────────

    /** 在 Application 里调一次：除开屏与引导页，每个界面都长出一层同一个光 */
    public static void install(Application app) {
        if (installed) return;
        installed = true;
        try {
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                public void onActivityCreated(Activity a, Bundle b) { }
                public void onActivityStarted(Activity a) { }
                public void onActivityResumed(Activity a) { attach(a); }
                public void onActivityPaused(Activity a) { }
                public void onActivityStopped(Activity a) { }
                public void onActivitySaveInstanceState(Activity a, Bundle b) { }
                public void onActivityDestroyed(Activity a) { detach(a); }
            });
        } catch (Throwable t) { }
    }

    static void attach(Activity a) {
        try {
            String cn = a.getClass().getName();
            // 开屏与引导页不挂：它们的底光只是展示，不是这台机器在干活
            if (cn.endsWith("SplashActivity") || cn.endsWith("GuideActivity")) return;
            if (cn.endsWith("FilmActivity") || cn.endsWith("RenderActivity")) return;   // 干活窗口是透明的，不该带光
            android.view.ViewGroup decor = (android.view.ViewGroup) a.getWindow().getDecorView();
            if (decor.findViewWithTag(TAG_OVERLAY) != null) return;
            GlowOverlay v = new GlowOverlay(a);
            v.setTag(TAG_OVERLAY);
            decor.addView(v, new android.widget.FrameLayout.LayoutParams(-1, -1));
        } catch (Throwable t) { }
    }

    static void detach(Activity a) {
        try {
            android.view.ViewGroup decor = (android.view.ViewGroup) a.getWindow().getDecorView();
            android.view.View v = decor.findViewWithTag(TAG_OVERLAY);
            if (v != null) decor.removeView(v);
        } catch (Throwable t) { }
    }
}

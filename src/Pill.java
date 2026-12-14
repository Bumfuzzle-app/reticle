package app.reticle;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import org.json.JSONObject;

import java.io.File;

/**
 * 91 号单（2026-12-14）· 实况胶囊（Live Capsule），接替原来的小形象。
 *
 * 为什么新起一个类：Mascot.java 那张单子背着形象图、气泡、白条、morph、三态、拖边换边，
 * 胶囊只有一颗、位置固定，手势只要「点／长按／长按滑动」，硬往 Mascot 里塞只会把两套手势搅在一起。
 *
 * 显示逻辑（后端口径沿用 Mascot）：
 *   · McpServer 每收到一次 tools/call：begin() 先让胶囊出现（RUN 态、呼吸点）；
 *   · 工具返回：done() 换成结果态（OK／FAIL），停 2.6s／6s 后淡出；
 *   · 工具比 900ms 还快就等一等，避免一闪而过；RUN 兜底 20s，防止异常卡死。
 *
 * 交互（12-14 拍）：
 *   · 点一下：按下即轻微膨胀，松手弹簧回弹、带一次过冲；
 *   · 长按：膨胀后保持到手指松开；
 *   · 长按滑动：除膨胀外，胶囊沿手指方向微量偏移（阻尼 0.15，最多 8dp）。
 *
 * 视觉：半透明灰蒙版 + 一圈极细乳白描边；出现时模糊渐显（31+ 用 RenderEffect，30 退化为淡入＋微缩放）。
 * 位置：横向正中、纵向 13% 屏高。
 */
public class Pill {

    static final String PREFS = "settings";
    static final String K_ON = "pill_on";     // 显示实况胶囊（默认开）
    static final String K_LOCK = "pill_lock"; // 锁屏也显示（默认关）

    static final float Y_FRAC = 0.13f;        // 屏幕纵向位置（0~1，按窗口中心算）
    static final float UI_ALPHA = 0.9f;       // 整体不透明度（12-14：连内容一起略透）

    // 尺寸与外观（dp）
    static final float H_DP = 20.7f;
    static final float MIN_W_DP = 63.2f;
    static final float MAX_W_DP = 252.9f;
    static final float MARGIN_DP = 20f;       // 窗口余量：容纳 1.09 倍膨胀 + 8dp 偏移
    static final float PAD_L_DP = 9.3f;
    static final float PAD_R_DP = 10.4f;
    static final float DOT_DP = 4f;
    static final float GAP_DP = 5.45f;
    static final float TXT_SP = 13.6f;      // 单行主字（12-14 整体 +9%）
    static final float MAIN2_SP = 11.5f;    // 旧双行主字（保留常量）
    static final float NOTE_MAIN_SP = 12.26f;   // note 主位字号（原 12.5 的 90% 再 +9%）
    static final float NOTE_SP = 6.98f;      // 副行小字（6.4 再 +9%）
    static final float MAIN_LH_DP = 15.3f;   // 主行行高
    static final float NOTE_LH_DP = 7.2f;    // 副行行高
    static final float LINE_GAP_DP = 0.55f;  // 两行之间
    static final float PAD_V2_DP = 2.4f;     // 双行上下内边距
    static final float SUB_MIN_W_DP = 170f;  // 副行最多把胶囊撑到这么宽
    static final float MAX_SHIFT_DP = 8f;
    static final float SHIFT_GAIN = 0.15f;

    // 时长
    static final long LONG_MS = 400L;         // 长按判定
    static final long MIN_SHOW_MS = 900L;     // 再快的工具也至少给这么久
    static final long RUN_TTL = 20000L;
    static final long OK_TTL = 2600L;
    static final long FAIL_TTL = 6000L;
    static final long INFO_TTL = 8000L;
    static final long OUT_MS = 300L;          // 淡出后摘窗
    static final long DOUBLE_MS = 300L;       // 双击间隔
    static final long DOUBLE_QUIET_MS = 15000L; // 双击后静默

    // 消息种类（只影响点色与停留）
    static final int K_INFO = 0, K_RUN = 1, K_OK = 2, K_FAIL = 3;

    private static Pill S;

    private final AccessibilityService svc;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private Capsule view;
    private WindowManager.LayoutParams lp;

    private boolean added = false;
    private boolean shotHidden = false;
    private boolean cliHidden = false;
    private boolean held = false;      // 长按按住中：到点不收回，松手再给 1.4 秒
    private long quietUntil = 0L;      // 双击后的静默期：这段时间内不显现
    private int blockKind = 0;         // 0 无 / 1 film / 2 download（阻塞态与进度环）
    private long blockAt = 0L;
    private String blockBase = "";
    private long sleepMs = 0L;         // shell sleep 的总时长：进度环在这段时间里走满
    private Runnable progressTask = null;
    private int amberColor = 0xFFE3A657;
    private String fgPkg = null;
    private volatile long shownUntil = 0L;
    private volatile long beginAt = 0L;

    private int sw = 1080, sh = 1920;
    private android.content.BroadcastReceiver sysRx = null;
    private boolean framePosted = false;

    private final Runnable expireTask = new Runnable() { public void run() { sync(); } };
    private final Runnable removeTask = new Runnable() {
        public void run() {
            if (view == null || added == false) return;
            if (held) return;
            if (SystemClock.uptimeMillis() < shownUntil) return;
            if (shotHidden || cliHidden) return;
            removeNow();
        }
    };

    private final Choreographer.FrameCallback fc = new Choreographer.FrameCallback() {
        public void doFrame(long ns) {
            framePosted = false;
            Capsule v = view;
            if (v == null) return;
            boolean more = v.tick(ns);
            if (more) pump();
        }
    };

    private Pill(AccessibilityService s) { this.svc = s; }

    // ───────────────────────── 偏好（配置页与运行期共用） ─────────────────────────

    public static boolean isOn(Context c) {
        try { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_ON, true); }
        catch (Throwable t) { return true; }
    }

    public static void setOn(Context c, boolean v) {
        try { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_ON, v).apply(); } catch (Throwable t) { }
        final Pill m = S;
        if (m != null) m.ui.post(new Runnable() { public void run() {
            if (!isOn(m.svc)) m.shownUntil = 0L;
            m.sync();
            if (v) {
                m.ui.postDelayed(new Runnable() { public void run() {
                    if (isOn(m.svc)) m.show(Words.PILL_PREVIEW, null, K_INFO, 3000L);
                } }, 400L);
            }
        } });
    }

    /** 锁屏上是否也显示（默认关；开了窗口带 FLAG_SHOW_WHEN_LOCKED）。 */
    public static boolean lockOn(Context c) {
        try { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_LOCK, false); }
        catch (Throwable t) { return false; }
    }

    public static void setLockOn(Context c, boolean v) {
        try { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_LOCK, v).apply(); } catch (Throwable t) { }
        final Pill m = S;
        if (m != null) m.ui.post(new Runnable() { public void run() { m.applyLockFlags(); } });
    }

    // ───────────────────────── 生命周期 ─────────────────────────

    static synchronized void attach(AccessibilityService s) {
        try { if (S != null) S.destroy(); } catch (Throwable t) { }
        S = new Pill(s);
        S.setup();
    }

    static synchronized void detach() {
        Pill m = S;
        S = null;
        if (m != null) m.destroy();
    }

    /** 转屏：按新屏高重摆（横向正中由 gravity 管）。 */
    static synchronized void onRotate() {
        final Pill m = S;
        if (m == null) return;
        m.ui.post(new Runnable() { public void run() {
            DisplayMetrics dm = m.svc.getResources().getDisplayMetrics();
            if (dm != null) { m.sw = dm.widthPixels; m.sh = dm.heightPixels; }
            m.updateSize();
            m.log("rotate " + m.sw + "x" + m.sh);
        } });
    }

    private void setup() {
        try {
            DisplayMetrics dm = svc.getResources().getDisplayMetrics();
            if (dm != null) { sw = dm.widthPixels; sh = dm.heightPixels; }
            wm = (WindowManager) svc.getSystemService(Context.WINDOW_SERVICE);
            try { amberColor = Ui.amber(svc); } catch (Throwable t) { }
            view = new Capsule(svc);
            lp = baseLp();
            view.setLabel("", null, K_INFO);
            updateSize();
            applyTrusted();
            watchSys();
            log("attach screen=" + sw + "x" + sh + " on=" + isOn(svc) + " lock=" + lockOn(svc));
        } catch (Throwable t) {
            log("setup FAIL " + t);
        }
    }

    private WindowManager.LayoutParams baseLp() {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams();
        p.type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY;
        p.format = PixelFormat.TRANSLUCENT;
        p.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
        if (lockOn(svc)) p.flags |= WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
        p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        p.width = 1;
        p.height = 1;
        try { p.setTitle("ReticleCapsule"); } catch (Throwable t) { }
        return p;
    }

    /** 12+ 的 setTrustedOverlay 是隐藏 API，反射试一次，成不成留证据。 */
    private void applyTrusted() {
        try {
            java.lang.reflect.Method mm = WindowManager.LayoutParams.class.getMethod("setTrustedOverlay", boolean.class);
            if (lp != null) mm.invoke(lp, Boolean.TRUE);
            log("trustedOverlay=ok(api" + Build.VERSION.SDK_INT + ")");
        } catch (Throwable t) {
            log("trustedOverlay=NO(" + t.getClass().getSimpleName() + " api" + Build.VERSION.SDK_INT + ")");
        }
    }

    /** 现在是不是被锁屏挡着（没开锁屏显示时才成立）。无障碍覆盖层天生盖在锁屏上，只能自己藏。 */
    private boolean lockBlocked() {
        try {
            if (lockOn(svc)) return false;
            android.app.KeyguardManager km = (android.app.KeyguardManager) svc.getSystemService(Context.KEYGUARD_SERVICE);
            return km != null && km.isKeyguardLocked();
        } catch (Throwable t) { return false; }
    }

    /** 熄屏／亮屏／解锁三件事都会改变「该不该露头」，注册一次就够。 */
    private void watchSys() {
        try {
            android.content.IntentFilter f = new android.content.IntentFilter();
            f.addAction(android.content.Intent.ACTION_SCREEN_OFF);
            f.addAction(android.content.Intent.ACTION_SCREEN_ON);
            f.addAction(android.content.Intent.ACTION_USER_PRESENT);
            sysRx = new android.content.BroadcastReceiver() {
                public void onReceive(Context c, android.content.Intent it) {
                    final String a = it == null ? "" : it.getAction();
                    ui.post(new Runnable() { public void run() {
                        if (android.content.Intent.ACTION_SCREEN_OFF.equals(a)) {
                            if (lockBlocked() || !lockOn(svc)) { shownUntil = 0L; removeNow(); }
                        } else {
                            sync();
                        }
                    } });
                }
            };
            if (Build.VERSION.SDK_INT >= 33) svc.registerReceiver(sysRx, f, Context.RECEIVER_NOT_EXPORTED);
            else svc.registerReceiver(sysRx, f);
        } catch (Throwable t) { log("watchSys FAIL " + t); }
    }

    /** 锁屏显示开关改完要 updateViewLayout，光改 lp 不生效。 */
    private void applyLockFlags() {
        if (lp == null) return;
        boolean want = lockOn(svc);
        boolean has = (lp.flags & WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED) != 0;
        if (want == has) return;
        if (want) lp.flags |= WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
        else lp.flags &= ~WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED;
        if (added && wm != null && view != null) {
            try { wm.updateViewLayout(view, lp); } catch (Throwable t) { log("lock update FAIL " + t); }
        }
        log("lockScreen=" + want);
        sync();
    }

    private void destroy() {
        try { if (sysRx != null) svc.unregisterReceiver(sysRx); } catch (Throwable t) { }
        sysRx = null;
        try { ui.removeCallbacksAndMessages(null); } catch (Throwable t) { }
        removeNow();
        wm = null;
        view = null;
    }

    // ───────────────────────── 尺寸与窗口 ─────────────────────────

    private int dpf_(float v) {
        try { return (int) (v * svc.getResources().getDisplayMetrics().density + 0.5f); }
        catch (Throwable t) { return (int) v; }
    }

    private void updateSize() {
        if (view == null || lp == null) return;
        int w = (int) (view.capW + dpf_(MARGIN_DP) * 2f + 0.5f);
        int h = (int) (view.capH + dpf_(MARGIN_DP) * 2f + 0.5f);
        if (w < 1) w = 1;
        if (h < 1) h = 1;
        lp.width = w;
        lp.height = h;
        lp.y = Math.round(sh * Y_FRAC) - h / 2;
        if (added && wm != null) {
            try { wm.updateViewLayout(view, lp); } catch (Throwable t) { log("update FAIL " + t); }
        }
    }

    private void ensureAdded() {
        if (added || view == null || wm == null) return;
        if (lockBlocked()) return;
        if ((lp.flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE) != 0) {
            lp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
            log("恢复可触摸");
        }
        updateSize();
        view.prepareEnter();
        try {
            wm.addView(view, lp);
            added = true;
            log("addView ok " + lp.width + "x" + lp.height + " y=" + lp.y);
            pump();
        } catch (Throwable t) {
            log("addView FAIL " + t);
        }
    }

    private void removeNow() {
        if (view == null) return;
        view.reset();
        if (added && wm != null) {
            try { wm.removeView(view); } catch (Throwable t) { }
            added = false;
            log("removeView");
        }
        added = false;
    }

    /** 判定当前该不该在屏幕上，并把它对齐过去。 */
    private void sync() {
        if (view == null) return;
        long now = SystemClock.uptimeMillis();
        boolean on = isOn(svc) && !shotHidden && !cliHidden && !lockBlocked() && now >= quietUntil && (held || now < shownUntil);
        ui.removeCallbacks(removeTask);
        ui.removeCallbacks(expireTask);
        if (on) {
            ensureAdded();
            view.visTo(1f);
            if (!held) ui.postDelayed(expireTask, Math.max(1L, shownUntil - now));
        } else {
            view.visTo(0f);
            ui.postDelayed(removeTask, OUT_MS);
        }
    }

    private void pump() {
        if (framePosted) return;
        framePosted = true;
        Choreographer.getInstance().postFrameCallback(fc);
    }

    // ───────────────────────── 前台名单（在 AI 客户端里让位） ─────────────────────────

    static void onFgChange(CharSequence pkg) {
        final Pill m = S;
        if (m == null || pkg == null) return;
        final String p = pkg.toString();
        m.ui.post(new Runnable() { public void run() {
            m.fgPkg = p;
            m.applyCli();
        } });
    }

    private void applyCli() {
        boolean hide = false;
        try {
            if (fgPkg != null && !fgPkg.startsWith(svc.getPackageName())) hide = inList(fgPkg);
        } catch (Throwable t) { hide = false; }
        if (hide != cliHidden) {
            cliHidden = hide;
            log("client " + (hide ? "hide" : "show") + " pkg=" + fgPkg);
        }
        if (hide) {
            removeNow();
        } else {
            sync();
        }
    }

    private boolean inList(String pkg) {
        try {
            String s = Mascot.hidePkgs(svc);
            if (s == null || s.trim().length() == 0) return false;   // 12-14 用户口径：名单空＝不让位
            String[] ps = s.split("[,，;；\\s]+");
            for (int i = 0; i < ps.length; i++) {
                String q = ps[i].trim();
                if (q.length() > 0 && q.equals(pkg)) return true;
            }
        } catch (Throwable t) { }
        return false;
    }

    // ───────────────────────── 请求驱动 ─────────────────────────

    /** 请求开始：胶囊先出来，RUN 态。 */
    static void begin(Context c, String req) {
        final Pill m = S;
        if (m == null || req == null) return;
        try {
            JSONObject o = new JSONObject(req);
            if (!"tools/call".equals(o.optString("method", ""))) return;
            JSONObject p = o.optJSONObject("params");
            if (p == null) return;
            final String name = p.optString("name", "");
            if (name.length() == 0) return;
            JSONObject a = p.optJSONObject("arguments");
            if (a == null) a = new JSONObject();
            final String line = ToolTags.linePlain(name, a);
            final String note = noteOf(a);
            final int bk = blockKind(name, a);
            final String base = "shell".equals(name) ? ToolTags.shellAction(a.optString("command", "")) : ToolTags.verb(name, a);
            final long sms = bk == 3 ? sleepMs(a.optString("command", "")) : 0L;
            m.ui.post(new Runnable() { public void run() {
                m.beginAt = SystemClock.uptimeMillis();
                m.blockKind = bk;
                m.sleepMs = sms;
                m.blockAt = m.beginAt;
                m.blockBase = base;
                m.show(line, note, K_RUN, RUN_TTL);
                m.startProgress();
            } });
        } catch (Throwable t) { }
    }

    /** 请求结束：换成结果态；工具比 MIN_SHOW_MS 快就等一等。 */
    static void done(Context c, String req, String resp) {
        final Pill m = S;
        if (m == null || req == null) return;
        try {
            JSONObject o = new JSONObject(req);
            if (!"tools/call".equals(o.optString("method", ""))) return;
            JSONObject p = o.optJSONObject("params");
            if (p == null) return;
            final String name = p.optString("name", "");
            if (name.length() == 0) return;
            JSONObject a = p.optJSONObject("arguments");
            if (a == null) a = new JSONObject();
            final boolean bad = isBad(resp);
            final String text = bad ? failLine(name, a) : ToolTags.linePlain(name, a);
            final String note = noteOf(a);
            final int kind = bad ? K_FAIL : K_OK;
            final long ttl = bad ? FAIL_TTL : OK_TTL;
            final long wait = Math.max(0L, MIN_SHOW_MS - (SystemClock.uptimeMillis() - m.beginAt));
            m.ui.postDelayed(new Runnable() {
                public void run() {
                    m.blockKind = 0;
                    m.stopProgress();
                    if (m.view != null) m.view.setProgress(-1);
                    m.show(text, note, kind, ttl);
                }
            }, wait);
        } catch (Throwable t) { }
    }

    /** film、file/download、shell 的 sleep 才走阻塞态。 */
    private static int blockKind(String name, JSONObject a) {
        if ("film".equals(name)) return 1;
        if ("file".equals(name) && "download".equals(a.optString("action", "").trim().toLowerCase(java.util.Locale.ROOT))) return 2;
        if ("shell".equals(name) && sleepMs(a.optString("command", "")) > 0L) return 3;
        return 0;
    }

    /** 命令里第一个 sleep 的毫秒数（5／0.5／5s／1m 都认；没睡就是 0）。 */
    private static long sleepMs(String cmd) {
        if (cmd == null || cmd.length() == 0) return 0L;
        try {
            java.util.regex.Matcher mm = java.util.regex.Pattern
                    .compile("(?:^|[\\s;&|()])(?:\\S*/)?sleep\\s+([0-9]+(?:\\.[0-9]+)?)([smhSMH]?)")
                    .matcher(cmd);
            if (!mm.find()) return 0L;
            double v = Double.parseDouble(mm.group(1));
            String u = mm.group(2).toLowerCase(java.util.Locale.ROOT);
            if ("m".equals(u)) v *= 60.0;
            else if ("h".equals(u)) v *= 3600.0;
            long r = (long) (v * 1000.0);
            if (r < 300L) r = 300L;
            if (r > 3600000L) r = 3600000L;
            return r;
        } catch (Throwable t) { return 0L; }
    }

    private void startProgress() {
        stopProgress();
        if (blockKind == 0 || view == null) return;
        progressTask = new Runnable() { public void run() {
            if (blockKind == 0) return;
            tickBlock();
            if (blockKind != 0) ui.postDelayed(this, 500L);
        } };
        ui.postDelayed(progressTask, 600L);
    }

    private void stopProgress() {
        if (progressTask != null) { ui.removeCallbacks(progressTask); progressTask = null; }
    }

    /** 每 500ms：读真进度、画环；过了 3 秒换阻塞文案。 */
    private void tickBlock() {
        if (view == null) return;
        long now = SystemClock.uptimeMillis();
        long el = Math.max(0L, (now - blockAt) / 1000L);
        int pct;
        int eta = -1;
        if (blockKind == 3) {
            pct = sleepMs > 0L ? (int) Math.min(100L, (now - blockAt) * 100L / sleepMs) : -1;
        } else {
            int[] info = blockKind == 1 ? filmInfo(svc) : dlInfo();
            pct = info != null ? info[0] : -1;
            eta = info != null ? info[2] : -1;
        }
        view.setProgress(pct);
        if (el < 3L || !added) return;
        String main;
        if (blockKind == 3) {
            main = String.format(java.util.Locale.ROOT, Words.PILL_RUN_PLAIN, blockBase, el);
        } else if (pct >= 0) {
            main = String.format(java.util.Locale.ROOT,
                    blockKind == 1 ? Words.PILL_RUN_FILM : Words.PILL_RUN_DL, el, pct);
        } else {
            main = String.format(java.util.Locale.ROOT, Words.PILL_RUN_PLAIN, blockBase, el);
        }
        String sub = eta >= 0 ? String.format(java.util.Locale.ROOT, Words.PILL_ETA, eta) : "";
        view.setLabel(sub, main, K_RUN);
        shownUntil = now + RUN_TTL;
        if (el % 2L == 0L) log("block el=" + el + "s pct=" + pct + " eta=" + eta + " main=" + clip(main, 20));
        if (el > 900L) { blockKind = 0; stopProgress(); }
    }

    /** film 的 <out>.state 里拿当前在跑的那一单。 */
    private static int[] filmInfo(Context c) {
        try {
            File dir = Out.filmDir(c);
            File[] fs = dir == null ? null : dir.listFiles();
            if (fs == null) return null;
            File best = null;
            long bt = 0L;
            for (int i = 0; i < fs.length; i++) {
                File f = fs[i];
                if (f == null || !f.isFile() || !f.getName().endsWith(".state")) continue;
                long m = f.lastModified();
                if (m > bt) { bt = m; best = f; }
            }
            if (best == null) return null;
            JSONObject j = readJson(best);
            if (j == null || !"run".equals(j.optString("state"))) return null;
            int fp = j.optInt("fp", 0), tf = j.optInt("tf", 0);
            long t00 = j.optLong("t0", 0L);
            int pct = tf > 0 ? (int) (fp * 100L / tf) : 0;
            long el = t00 > 0L ? (System.currentTimeMillis() - t00) / 1000L : 0L;
            long eta = (fp > 0 && el > 0 && tf > fp) ? (long) ((el / (double) fp) * (tf - fp)) : -1L;
            return new int[]{ pct, (int) el, (int) eta };
        } catch (Throwable t) { return null; }
    }

    private static JSONObject readJson(File f) {
        try {
            java.io.FileInputStream fi = new java.io.FileInputStream(f);
            byte[] b = new byte[(int) f.length()];
            int n = fi.read(b);
            fi.close();
            if (n <= 0) return null;
            return new JSONObject(new String(b, 0, n, "UTF-8"));
        } catch (Throwable t) { return null; }
    }

    private static int[] dlInfo() {
        try { return Downloader.runningInfo(); } catch (Throwable t) { return null; }
    }

    /** 双击：立刻不可触摸（动画只是动画），收起并静默 15 秒。 */
    void dismissDouble() {
        long now = SystemClock.uptimeMillis();
        quietUntil = now + DOUBLE_QUIET_MS;
        shownUntil = 0L;
        untouchable(true);
        ui.removeCallbacks(expireTask);
        ui.removeCallbacks(removeTask);
        if (view != null) view.visTo(0f);
        ui.postDelayed(removeTask, OUT_MS);
        log("double tap：收起并静默 " + (DOUBLE_QUIET_MS / 1000L) + " 秒");
    }

    private void untouchable(boolean off) {
        if (lp == null) return;
        if (off) lp.flags |= WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        else lp.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        if (added && wm != null && view != null) {
            try { wm.updateViewLayout(view, lp); } catch (Throwable t) { }
        }
    }

    private void holdBegin() {
        if (held || !added) return;
        held = true;
        ui.removeCallbacks(expireTask);
    }

    private void holdEnd() {
        if (!held) return;
        held = false;
        shownUntil = Math.max(shownUntil, SystemClock.uptimeMillis() + 1400L);
        sync();
    }

    /** 失败行：不带图案，靠左侧状态点说话。 */
    private static String failLine(String name, JSONObject a) {
        String v = ToolTags.verb(name, a);
        return v + " · " + Words.MS_MIN_FAIL;
    }

    /** 探针：无障碍连上且 Pill 已建起来才为真。 */
    public static boolean alive() { return S != null; }

    /** 给工具返回用的探针：note 两行还放不下 ⇒ 太长（与绘制同一套字号／余量算）。 */
    static boolean noteTooLong(Context c, String req) {
        if (c == null || req == null) return false;
        try {
            JSONObject o = new JSONObject(req);
            if (!"tools/call".equals(o.optString("method", ""))) return false;
            JSONObject p = o.optJSONObject("params");
            if (p == null) return false;
            String name = p.optString("name", "");
            if (name.length() == 0) return false;
            JSONObject a = p.optJSONObject("arguments");
            if (a == null) a = new JSONObject();
            String note = noteOf(a);
            if (note.length() == 0) return false;

            DisplayMetrics dm = c.getResources().getDisplayMetrics();
            float dens = dm.density, sd = dm.scaledDensity;
            TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            tp.setTextSize(NOTE_MAIN_SP * sd);
            float fixed = (PAD_L_DP + DOT_DP + GAP_DP + PAD_R_DP) * dens;
            float maxText = Math.max(24f * dens, MAX_W_DP * dens - fixed);
            // note 现在占主位：判它会不会被胶囊最大宽截掉
            return tp.measureText(note) > maxText;
        } catch (Throwable t) { return false; }
    }

    /** 12-15：开关开着却没填 note ⇒ 在工具返回里提醒一句。填不填取决于 AI，这是唯一能提醒的地方。 */
    static boolean noteMissing(Context c, String req) {
        if (c == null || req == null) return false;
        try {
            if (!McpServer.noteOn(c)) return false;
            JSONObject o = new JSONObject(req);
            if (!"tools/call".equals(o.optString("method", ""))) return false;
            JSONObject p = o.optJSONObject("params");
            if (p == null) return false;
            if (p.optString("name", "").length() == 0) return false;
            JSONObject a = p.optJSONObject("arguments");
            return noteOf(a).length() == 0;
        } catch (Throwable t) { return false; }
    }

    /** 外部流程（构建环境等）借胶囊说一句。 */
    public static void hint(final String text) {
        final Pill m = S;
        if (m == null || text == null || text.length() == 0) return;
        m.ui.post(new Runnable() { public void run() { m.show(text, null, K_INFO, INFO_TTL); } });
    }

    private void show(String text, String note, int kind, long ttl) {
        if (view == null) return;
        long now = SystemClock.uptimeMillis();
        if (now < quietUntil) { log("静默期内不冒：" + clip(text, 24)); return; }
        boolean fresh = now >= shownUntil && !held;
        log("show k=" + kind + " ttl=" + ttl + " text=" + clip(text, 40)
                + (note != null && note.length() > 0 ? " note=" + clip(note, 40) : ""));
        view.setLabel(text, note, kind);
        if (fresh) {
            view.prepareEnter();
        } else {
            view.nudge();
        }
        shownUntil = now + ttl;
        if (isOn(svc) && !shotHidden) sync();
        else log("skip show（关／让路）：" + text);
    }

    /** 失败只看协议结构化字段：顶层 error，或 result.isError:true。 */
    /** note 参数：助手填的一句话简介；没填就是空。 */
    private static String noteOf(JSONObject a) {
        if (a == null) return "";
        String n = a.optString("note", "");
        if (n == null) return "";
        n = ToolTags.clean(n).replace('\n', ' ').trim();
        return n;
    }

    private static String clip(String s, int max) {
        if (s == null) return "";
        String r = s.replace('\n', ' ').trim();
        return r.length() > max ? r.substring(0, max) + "…" : r;
    }

    private static boolean isBad(String resp) {
        if (resp == null) return false;
        try {
            JSONObject o = new JSONObject(resp);
            if (o.has("error")) return true;
            JSONObject r = o.optJSONObject("result");
            return r != null && r.optBoolean("isError", false);
        } catch (Throwable t) { return false; }
    }

    // ───────────────────────── 让路 ─────────────────────────

    static void hideForShot() {
        final Pill m = S;
        if (m == null) return;
        m.ui.post(new Runnable() { public void run() {
            m.shotHidden = true;
            m.removeNow();
            m.log("shot: 摘窗");
        } });
    }

    static void restoreAfterShot() {
        final Pill m = S;
        if (m == null) return;
        m.ui.post(new Runnable() { public void run() {
            m.shotHidden = false;
            m.sync();
            m.log("shot: 放回（剩余 " + Math.max(0L, m.shownUntil - SystemClock.uptimeMillis()) + "ms）");
        } });
    }

    private void log(String s) {
        try { Mascot.logLine(svc, "pill: " + s); } catch (Throwable t) { }
    }

    // ═════════════════════════ 胶囊本体（自绘） ═════════════════════════

    final class Capsule extends View {

        final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final TextPaint tpNote = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint hi = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint dot = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rect = new RectF();

        float capW = 120f, capH = 40f;
        String label = "", shown = "";
        String note = "";
        String[] noteLines = null;
        boolean two = false;
        float twoT = 0f;      // 0 单行 / 1 双行（过渡用）
        int kind = K_INFO;

        // 入场／退场
        float vis = 0f, visFrom = 0f, visTarget = 0f;
        long visAt = 0L;

        // 弹簧：缩放与偏移
        final Spr sc = new Spr(1f);
        final Spr ox = new Spr(0f);
        final Spr oy = new Spr(0f);

        float ripple = -1f;
        float pulse = 0f;

        // 进度环（progress 是每一帧的显示值，progressTarget 是数据源给的目标）
        float progress = -1f;
        int progressTarget = -1;
        Path ringPath;
        PathMeasure ringPm;
        final Path segPath = new Path();
        float ringW = -1f, ringH = -1f;
        final Paint glowP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint amberP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint dotGlow = new Paint(Paint.ANTI_ALIAS_FLAG);

        boolean pressed = false, longFired = false, moved = false;
        long lastClickAt = 0L;
        float lastClickX = 0f, lastClickY = 0f;
        float downX = 0f, downY = 0f;
        long lastNs = 0L;
        float lastBlur = -1f;

        private final Runnable longTask = new Runnable() {
            public void run() {
                if (!pressed || moved) return;
                longFired = true;
                sc.to(1.09f);
                holdBegin();
                pump();
                log("long 按住膨胀 1.09（到点暂停）");
            }
        };

        Capsule(Context c) {
            super(c);
            tp.setColor(0xF2F6F2EA);
            tp.setTextAlign(Paint.Align.CENTER);
            try { tp.setLetterSpacing(0.01f); } catch (Throwable t) { }
            tpNote.setColor(0x99FFFFFF);   // 半透明白：比主字更虚
            tpNote.setTextAlign(Paint.Align.CENTER);
            glowP.setStyle(Paint.Style.STROKE);
            amberP.setStyle(Paint.Style.STROKE);
            line.setStyle(Paint.Style.STROKE);
            ring.setStyle(Paint.Style.STROKE);
        }

        private int dp(float v) {
            try { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }
            catch (Throwable t) { return (int) v; }
        }

        private float dpf(float v) {
            try { return v * getResources().getDisplayMetrics().density; }
            catch (Throwable t) { return v; }
        }

        private float sp(float v) {
            try { return v * getResources().getDisplayMetrics().scaledDensity; }
            catch (Throwable t) { return v; }
        }

        float fixedW() {
            return dpf(PAD_L_DP) + dpf(DOT_DP) + dpf(GAP_DP) + dpf(PAD_R_DP);
        }

        void setLabel(String s, String n, int k) {
            label = s == null ? "" : s.replace('\n', ' ').trim();
            note = n == null ? "" : n.replace('\n', ' ').trim();
            kind = k;
            boolean hasNote = note.length() > 0;
            two = hasNote && label.length() > 0;   // 副行为空就单行居中
            tp.setTextSize(sp(two ? NOTE_MAIN_SP : TXT_SP));
            tpNote.setTextSize(sp(NOTE_SP));
            float maxText = Math.max(dpf(24f), dpf(MAX_W_DP) - fixedW());
            // 12-14 用户口径：有 note 时 note 占主位（大字），工具名＋摘要退到下面小字
            String mainRaw = hasNote ? note : label;
            CharSequence cs = TextUtils.ellipsize(mainRaw, tp, maxText, TextUtils.TruncateAt.END);
            shown = cs == null ? "" : cs.toString();
            float mainW = tp.measureText(shown);
            float want = fixedW() + mainW;
            if (two) {
                float subWant = fixedW() + Math.min(tpNote.measureText(label), dpf(SUB_MIN_W_DP));
                if (subWant > want) want = subWant;   // 主行太短时，副行也能把胶囊撑开一点
            }
            if (want < dpf(MIN_W_DP)) want = dpf(MIN_W_DP);
            if (want > dpf(MAX_W_DP)) want = dpf(MAX_W_DP);
            capW = want;                       // 长度只认主位那一行
            noteLines = null;
            if (two) {
                float avail = Math.max(dpf(16f), capW - fixedW());
                noteLines = wrapNote(label, tpNote, avail);   // 副行＝工具名＋摘要，最多两行
            }
            if (two && noteLines != null && noteLines.length > 0) {
                capH = dpf(PAD_V2_DP) * 2f + dpf(MAIN_LH_DP) + dpf(LINE_GAP_DP) + dpf(NOTE_LH_DP) * noteLines.length;
            } else {
                two = false;
                capH = dpf(H_DP);
            }
            updateSize();
            invalidate();
        }

        /** note 折行：第一行塞满，剩下的一行省略号收尾（最多两行）。 */
        private String[] wrapNote(String t, TextPaint p, float maxW) {
            int n = t.length();
            int cut = 1;
            for (int i = 1; i <= n; i++) {
                if (p.measureText(t, 0, i) <= maxW) cut = i; else break;
            }
            if (cut >= n) return new String[]{ t };
            String l1 = t.substring(0, cut).trim();
            String rest = t.substring(cut).trim();
            CharSequence l2 = TextUtils.ellipsize(rest, p, maxW, TextUtils.TruncateAt.END);
            return new String[]{ l1, l2 == null ? "" : l2.toString() };
        }

        void setProgress(int p) {
            if (p < 0) {
                progressTarget = -1;
                if (progress >= 0f) { progress = -1f; invalidate(); }
                return;
            }
            if (p == progressTarget) return;
            progressTarget = p;
            pump();
        }

        void prepareEnter() {
            vis = 0f; visFrom = 0f; visTarget = 0f;
            visAt = SystemClock.uptimeMillis();
            sc.v = 0.94f; sc.vel = 0f; sc.target = 1f;
            ox.v = 0f; ox.vel = 0f; ox.target = 0f;
            oy.v = 0f; oy.vel = 0f; oy.target = 0f;
            ripple = -1f;
            lastBlur = -1f;
            twoT = two ? 1f : 0f;
            invalidate();
        }

        void reset() {
            vis = 0f; visTarget = 0f; visFrom = 0f;
            progress = -1f; progressTarget = -1;
            sc.v = 1f; sc.vel = 0f; sc.target = 1f;
            ox.v = 0f; ox.vel = 0f; ox.target = 0f;
            oy.v = 0f; oy.vel = 0f; oy.target = 0f;
            lastBlur = -1f;
            twoT = two ? 1f : 0f;
            if (Build.VERSION.SDK_INT >= 31) Api31.apply(this, 0f);
        }

        void visTo(float t) {
            if (visTarget == t && vis == t) return;
            visFrom = vis;
            visTarget = t;
            visAt = SystemClock.uptimeMillis();
            pump();
        }

        /** 已在屏上来新消息：轻跳一下，不重播入场。 */
        void nudge() {
            sc.vel += 1.9f;
            ripple = 0f;
            pump();
        }

        boolean tick(long ns) {
            if (lastNs == 0L) lastNs = ns;
            float dt = (ns - lastNs) / 1e9f;
            lastNs = ns;
            if (dt < 0f) dt = 0f;
            if (dt > 0.032f) dt = 0.032f;

            long now = SystemClock.uptimeMillis();

            if (vis != visTarget) {
                float dur = visTarget > vis ? 260f : 210f;
                float p = (now - visAt) / dur;
                if (p < 0f) p = 0f;
                if (p > 1f) p = 1f;
                float e = 1f - (1f - p) * (1f - p) * (1f - p);
                vis = visFrom + (visTarget - visFrom) * e;
                if (p >= 1f) vis = visTarget;
            }

            boolean more = false;
            if (sc.step(dt, 26f, 0.46f)) more = true;
            if (ox.step(dt, 24f, 0.52f)) more = true;
            if (oy.step(dt, 24f, 0.52f)) more = true;

            if (ripple >= 0f) {
                ripple += dt / 0.42f;
                if (ripple > 1f) ripple = -1f;
                more = true;
            }

            if (kind == K_RUN && vis > 0.01f) {
                pulse += dt * 4.4f;
                more = true;
            }

            float twoTgt = two ? 1f : 0f;
            if (Math.abs(twoT - twoTgt) > 0.001f) {
                twoT += (twoTgt - twoT) * Math.min(1f, dt * 12f);
                if (Math.abs(twoT - twoTgt) < 0.01f) twoT = twoTgt;
                more = true;
            }

            // 12-14 用户口径：琥珀条要平滑地长，不再 500ms 跳一格
            if (progressTarget < 0) {
                if (progress >= 0f) { progress = -1f; more = true; }
            } else if (blockKind == 3 && sleepMs > 0L) {
                // shell sleep：按时间线性算，每一帧都更新
                float p2 = Math.min(100f, (now - blockAt) * 100f / sleepMs);
                if (p2 < 0f) p2 = 0f;
                if (p2 > progress + 0.01f) { progress = p2; more = true; }
            } else {
                // 真进度（film／下载）本来是一段段跳的数，朝目标缓动过去
                float cur = progress < 0f ? 0f : progress;
                float d = progressTarget - cur;
                if (Math.abs(d) > 0.05f) {
                    float k = 1f - (float) Math.exp(-dt / 0.16f);
                    cur += d * k;
                    if (Math.abs(progressTarget - cur) < 0.08f) cur = progressTarget;
                    progress = cur;
                    more = true;
                } else if (progress < 0f) {
                    progress = progressTarget;
                    more = true;
                }
            }

            float blurPx = (1f - vis) * dpf(10f);
            if (lastBlur < 0f || Math.abs(blurPx - lastBlur) > dpf(1.1f) || (blurPx <= 0.2f && lastBlur > 0.2f)) {
                lastBlur = blurPx;
                if (Build.VERSION.SDK_INT >= 31) Api31.apply(this, blurPx);
            }

            invalidate();
            return more || vis != visTarget;
        }

        @Override
        protected void onDraw(Canvas cv) {
            float a = vis;
            if (a <= 0.002f) return;

            float w = capW, h = capH;
            float cx = getWidth() / 2f + ox.v;
            float cy = getHeight() / 2f + oy.v;
            float r = h / 2f;

            int layer = cv.saveLayerAlpha(0, 0, getWidth(), getHeight(), (int) (a * 255f * UI_ALPHA + 0.5f));

            cv.save();
            cv.translate(cx, cy);
            cv.scale(sc.v, sc.v);

            rect.set(-w / 2f, -h / 2f, w / 2f, h / 2f);

            bg.setShader(new LinearGradient(0f, -h / 2f, 0f, h / 2f, 0xC23D3D3D, 0xB32B2B2B, Shader.TileMode.CLAMP));
            cv.drawRoundRect(rect, r, r, bg);

            hi.setShader(new LinearGradient(0f, -h / 2f, 0f, h / 4f, 0x1FFFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP));
            cv.drawRoundRect(rect, r, r, hi);

            float lw = Math.max(1f, dpf(0.35f));   // 4x 屏＝1.4px；再细到 1px 会发虚
            line.setStrokeWidth(lw);
            line.setColor(0x80F7F3EA);   // 乳白 50%（用户 12-14 拍）
            cv.drawRoundRect(rect, r, r, line);

            if (progress > 0) drawProgress(cv, w, h, r);

            if (ripple >= 0f) {
                float rp = Math.min(1f, ripple);
                float grow = dpf(1.5f) + dpf(5f) * rp;
                ring.setStrokeWidth(Math.max(1f, dpf(0.9f)));
                ring.setColor(((int) ((1f - rp) * 150f) << 24) | 0x00F4EFE4);
                RectF rr = new RectF(rect.left - grow, rect.top - grow, rect.right + grow, rect.bottom + grow);
                cv.drawRoundRect(rr, r + grow, r + grow, ring);
            }

            float dotR = dpf(DOT_DP) / 2f;
            float dotX = -w / 2f + dpf(PAD_L_DP) + dotR;
            int dc = dotColor();
            float breathe = 0f;
            if (kind == K_RUN) breathe = 0.5f + 0.5f * (float) Math.sin(pulse);
            dot.setStyle(Paint.Style.FILL);
            dot.setColor((dc & 0x00FFFFFF) | ((int) (24f + 36f * breathe) << 24));
            cv.drawCircle(dotX, 0f, dotR * (2.15f + 0.35f * breathe), dot);
            dot.setColor(dc);
            cv.drawCircle(dotX, 0f, dotR, dot);

            float textLeft = dotX + dotR + dpf(GAP_DP);
            float textRight = w / 2f - dpf(PAD_R_DP);
            float textCx = (textLeft + textRight) / 2f;

            Paint.FontMetrics fm1 = tp.getFontMetrics();
            float mainCyTwo = -h / 2f + dpf(PAD_V2_DP) + dpf(MAIN_LH_DP) / 2f;
            float mainCy = mainCyTwo * twoT;      // 单行时正中，双行时上移
            cv.drawText(shown, textCx, mainCy - (fm1.ascent + fm1.descent) / 2f, tp);

            if (twoT > 0.01f && noteLines != null && noteLines.length > 0) {
                float subA = Math.max(0f, Math.min(1f, (twoT - 0.35f) / 0.65f));
                float baseY = -h / 2f + dpf(PAD_V2_DP) + dpf(MAIN_LH_DP) + dpf(LINE_GAP_DP);
                Paint.FontMetrics fm2 = tpNote.getFontMetrics();
                int oldA = tpNote.getAlpha();
                tpNote.setAlpha((int) (0x99f * subA));
                for (int i = 0; i < noteLines.length; i++) {
                    float cy2 = (baseY + dpf(NOTE_LH_DP) * (i + 0.5f)) * twoT + (1f - twoT) * dpf(2f);
                    cv.drawText(noteLines[i], textCx, cy2 - (fm2.ascent + fm2.descent) / 2f, tpNote);
                }
                tpNote.setAlpha(oldA);
            }

            cv.restore();
            cv.restoreToCount(layer);
        }

        /** 进度环：上方正中心起，顺时针，未完成段留白线。 */
        private void drawProgress(Canvas cv, float w, float h, float rad) {
            if (ringPath == null || Math.abs(ringW - w) > 0.5f || Math.abs(ringH - h) > 0.5f) {
                ringW = w; ringH = h;
                ringPath = new Path();
                float l = -w / 2f, t = -h / 2f, rr = w / 2f, bb = h / 2f, d = rad * 2f;
                ringPath.moveTo(0f, t);
                ringPath.lineTo(rr - rad, t);
                ringPath.arcTo(new RectF(rr - d, t, rr, t + d), -90f, 90f, false);
                ringPath.lineTo(rr, bb - rad);
                ringPath.arcTo(new RectF(rr - d, bb - d, rr, bb), 0f, 90f, false);
                ringPath.lineTo(l + rad, bb);
                ringPath.arcTo(new RectF(l, bb - d, l + d, bb), 90f, 90f, false);
                ringPath.lineTo(l, t + rad);
                ringPath.arcTo(new RectF(l, t, l + d, t + d), 180f, 90f, false);
                ringPath.lineTo(0f, t);
                ringPm = new PathMeasure(ringPath, false);
            }
            if (ringPm == null) return;
            float len = ringPm.getLength();
            if (len <= 0f) return;
            float p = Math.min(100, Math.max(0, progress)) / 100f;
            if (p <= 0.002f) return;
            segPath.reset();
            ringPm.getSegment(0f, len * p, segPath, true);

            int base = amberColor & 0x00FFFFFF;
            // 12-14 用户口径：不要光晕、不要头部圆点，只留一条实色，比白线粗一点
            amberP.setStrokeWidth(Math.max(1.5f, dpf(0.7f)));
            amberP.setColor(base | 0xFF000000);
            cv.drawPath(segPath, amberP);
        }

        private int dotColor() {
            switch (kind) {
                case K_RUN: return 0xFFCBE7FF;
                case K_OK: return 0xFF9FE7C2;
                case K_FAIL: return 0xFFFFB2A3;
                default: return 0xFFE9F0F7;
            }
        }

        private boolean hit(float x, float y) {
            float s = sc.v;
            float hw = capW * s / 2f + dpf(3f);
            float hh = capH * s / 2f + dpf(3f);
            float cx = getWidth() / 2f + ox.v;
            float cy = getHeight() / 2f + oy.v;
            return Math.abs(x - cx) <= hw && Math.abs(y - cy) <= hh;
        }

        @Override
        public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    if (!hit(e.getX(), e.getY())) return false;
                    long nowD = SystemClock.uptimeMillis();
                    float rx = e.getRawX(), ry = e.getRawY();
                    if (lastClickAt > 0L && nowD - lastClickAt < DOUBLE_MS
                            && Math.hypot(rx - lastClickX, ry - lastClickY) < dpf(9f)) {
                        lastClickAt = 0L;
                        pressed = false;
                        longFired = false;
                        ui.removeCallbacks(longTask);
                        Pill.this.dismissDouble();
                        return true;
                    }
                    lastClickX = rx;
                    lastClickY = ry;
                    pressed = true;
                    longFired = false;
                    moved = false;
                    downX = rx;
                    downY = ry;
                    sc.to(1.04f);
                    ripple = 0f;
                    ui.removeCallbacks(longTask);
                    ui.postDelayed(longTask, LONG_MS);
                    pump();
                    return true;
                }
                case MotionEvent.ACTION_MOVE: {
                    if (!pressed) return false;
                    float dx = e.getRawX() - downX;
                    float dy = e.getRawY() - downY;
                    float dist = (float) Math.hypot(dx, dy);
                    if (!longFired && dist > dpf(14f)) moved = true;
                    if (longFired) {
                        float lim = dpf(MAX_SHIFT_DP);
                        ox.to(clamp(dx * SHIFT_GAIN, -lim, lim));
                        oy.to(clamp(dy * SHIFT_GAIN, -lim, lim));
                        pump();
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL: {
                    if (!pressed) return false;
                    pressed = false;
                    ui.removeCallbacks(longTask);
                    if (longFired) {
                        log("release 偏移=(" + Math.round(ox.v) + "," + Math.round(oy.v) + ")");
                    } else if (!moved) {
                        lastClickAt = SystemClock.uptimeMillis();
                    }
                    longFired = false;
                    sc.to(1f);
                    ox.to(0f);
                    oy.to(0f);
                    holdEnd();
                    pump();
                    return true;
                }
                default:
                    return false;
            }
        }
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** 半隐式欧拉弹簧；dt 内切子步，避免大帧率下炸开。 */
    static final class Spr {
        float v, vel, target;

        Spr(float v) { this.v = v; this.target = v; }

        void to(float t) { target = t; }

        boolean step(float dt, float omega, float zeta) {
            int n = Math.max(1, (int) Math.ceil(dt / 0.006f));
            float h = dt / n;
            float k = omega * omega;
            float c = 2f * zeta * omega;
            for (int i = 0; i < n; i++) {
                float acc = k * (target - v) - c * vel;
                vel += acc * h;
                v += vel * h;
            }
            if (Math.abs(target - v) < 0.0006f && Math.abs(vel) < 0.004f) {
                v = target;
                vel = 0f;
                return false;
            }
            return true;
        }
    }

    /** 只在 31+ 加载：窗口内的模糊渐显。 */
    private static final class Api31 {
        static void apply(View v, float r) {
            try {
                if (r <= 0.25f) {
                    v.setRenderEffect(null);
                    return;
                }
                v.setRenderEffect(android.graphics.RenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP));
            } catch (Throwable t) { }
        }
    }
}

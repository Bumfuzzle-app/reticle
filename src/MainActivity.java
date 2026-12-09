package app.reticle;
import app.reticle.Ui.GlassCard;
import app.kt.NavBarView;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;


import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import app.kt.SplashGate;
import app.reticle.Ui;
import app.kt.CAct;
import app.kt.CBlock;
import app.kt.CItem;
import app.kt.AdvBridge;
import app.kt.CTheme;
import app.kt.ConfBridge;
import app.kt.HomeBridge;
import app.kt.HCluster;
import app.kt.HTool;
import app.kt.HParam;
import app.kt.HToolCard;
import androidx.compose.ui.platform.ComposeView;
import android.os.SystemClock;
import android.graphics.RenderEffect;
import android.graphics.Shader;

/**
 * Reticle 主界面 v2（26 号单 · Material 3 重建）
 * 30 号单（主题与极夜修正）：
 *   · 主题三套固定（浅色 / 深色 / 极夜），「跟随系统」在运行期选其中一套；切换主题不再 recreate，
 *     改为 setTheme + 就地重建视图树 → 无 handleRelaunchActivity、无黑↔白闪、当前页与滚动位置保持。
 *   · 极夜只在「深色生效」时应用（跟随系统＝浅色时绝不允许全黑）；极夜是记忆开关，只有用户自己能关。
 *   · 底部导航按系统 Insets 留安全区（手势条／三大金刚都不重叠）；顶部大标题加大下移，避开状态栏。
 * 结构：顶部大标题 → 分区小节 → 两列卡片网格 / 列表式条目 → 底部导航（功能·配置·高级）
 * 主题：跟随系统 / 浅色 / 深色；深色下可再开「极夜」（纯黑）
 * 点击反馈：卡片与列表项整条 ripple（M3 state layer）
 */
public class MainActivity extends AppCompatActivity {

    static final String PREFS = "settings";
    static final String K_THEME = "theme_mode";   // 0 跟随系统 / 1 浅色 / 2 深色
    static final String K_BLACK = "black_night";  // 极夜（纯黑）
    static final String Q = Character.toString((char) 34);

    /** ★138：岛包包名（伪装成地图的本地自用包，原子岛等功能只对它成立）。三包同源码，出包只换包名。 */
    static final String PKG_ISLAND = "com.google.android.apps.maps";

    FrameLayout root;                             // 29 号单：页面根＝玻璃条的背景采样源
    FrameLayout contentCol;                       // 内容宿主（顶部偏移到判定线，过线硬截断）
    NavBarView navBar;                             // 12-03 重做：底部导航（整页 Compose，内容走 layer 采样）
    FrameLayout host;
    LinearLayout pageFunc, pageConf, pageAdv;
    ScrollView svFunc;               // 12-03：高级页改 Compose，svAdv 随 Java 视图一起退
    TextView sMcpV, sA11yV, sShzV, sNotiV;
    TextView tvOut, tvTools;               // 12-03：tvLog 是旧诊断区遗留，零引用随高级页一起删
    LinearLayout cFunc;                      // 12-03：配置页与高级页都改 Compose，cConf／cAdv 随 Java 视图一起退
    ComposeView cFuncHome;      // 120 号单（2026-12-01）：功能页换血后是一个 ComposeView，画在 HomeFunc.kt
    final java.util.HashMap<String, String> toolDesc = new java.util.HashMap<String, String>();
    TextView tvA11yHint;       // 53 号单：无障碍「在册但没接上」时的一句人话指引（常态隐藏）
    View a11yFixBox;           // 53 号单：「修一次（重连无障碍）」按钮块（已连接时隐藏）
    final Handler ui = new Handler(Looper.getMainLooper());
    int tab = 0;
    private boolean homeWatchOn = false;
    private String homeSig = "";
    /** 权限卡：Shizuku 的授权结果回到主线程重读一遍（结果没有回调，界面就会停在旧状态） */
    private final rikka.shizuku.Shizuku.OnRequestPermissionResultListener shzPerm =
            new rikka.shizuku.Shizuku.OnRequestPermissionResultListener() {
                public void onRequestPermissionResult(int code, int grant) {
                    try { ui.post(new Runnable() { public void run() { refresh(); } }); } catch (Throwable t) { }
                }
            };
    private boolean suppressCheck = false;        // 程序性恢复分段选中时，先屏蔽回调
    private int appliedThemeRes = 0;              // 当前界面实际用的主题资源（onConfigurationChanged 比对用）
    private final int[] savedScroll = new int[]{0, 0, 0};
    private int sbTop = 0, sbBottom = 0;          // 系统栏高度（像素）
    private boolean firstInset = true;
    private boolean suppressTabAnim = false;      // 32 号单：本次 showTab 不播滑动动画（首次进入／主题就地重建）
    // 79 号单：检查更新（首页那行＋配置页状态）
    boolean uiFg = false;                          // 79 号单返工：在前台才弹窗（后台查到的先存着）
    UpdateCheck.Info pendingUpd;                   // 待弹的那一次：进前台再弹
    UpdateCheck.Info updInfo;
    boolean updDownloading, updShownSession;   // 84 号单：下载中不弹；一次前台会话只弹一次
    String updApkPath;
    boolean uiReady = false;   // 86.5：首帧占位期间为 false（onResume 的重活等 startUp 收尾）

    // ───── 12-09：预热排期（film／render 各一条）─────
    // 起窗口会把首页 pause 一下，开屏刚落地就起会撞上用户上滑进后台：页面抽搐、透明窗口从图标飞出来、
    // 最近任务卡片从「Reticle」变成「Reticle 渲染」。现在只在「前台＋有焦点＋最近没摸屏」时起，
    // 用户一离开（onUserLeaveHint）就撤单。
    boolean userLeaving;           // 已收到离开提示（本进程自己的预热也会给一次，见 tryWarm）
    long lastTouchAt;              // 最近一次触摸的 uptimeMillis
    Runnable warmFilmR, warmRenderR;
    boolean preheatBusy;           // 手动预热进行中（弹窗＋后台线程）
    android.app.Dialog preheatDlg;
    static final String K_PREHEAT = "preheat_auto";   // 高级页开关：默认关
    static final long WARM_DELAY_MS = 1800L;   // 开屏收尾／回前台后再等这么久
    static final long WARM_GAP_MS = 2000L;     // render 排在 film 之后再等这么久
    static final long WARM_QUIET_MS = 1500L;   // 最近这么久没摸屏才真起

    // ───── 开屏接管（2026-11-22）─────
    // 冷启动时窗口里是两层：底下首页壳体，上面开屏层。首页一建好就交叉，R 淡进糊里、首页从糊里浮出。
    FrameLayout stage;          // 舞台，窗口底色就是开屏底色，两层都挂它
    FrameLayout rootWrap;       // 首页外壳：交叉只淡它、糊它，root 自己保持不透明（玻璃条要采样）
    ComposeView veil;           // 开屏层，交叉完就摘掉
    boolean coldSplash;         // 本次是冷启动首屏，才播 R
    boolean brandSplash;        // 首启（没过引导）走品牌动画：R 上移、左移、eticle 浮现
    int guidePage;              // 调试：am start 带 --ei gp 2，直接落到引导第 3 页（2026-11-27）
    long coldT0;                // 冷启动起点，判最短展示
    boolean revealing;          // 交叉已开始，防重入
    boolean splashFocus;        // 窗口拿到过焦点

    Runnable pendingInAnim;   // 12-04：开屏期间压住的入场动画，交叉收尾后补播
    boolean barsHidden;        // 系统栏此刻是藏着的（开屏期间）
    boolean splashKicked;       // 开屏已起跑（时间轴与计时都从这一刻算）


    /** 86.5 号单 · 冷启动白屏：先贴一帧占位（同底色），起服务＋建页挪到首帧之后。
     *  老版本在 onCreate 里一口气起 5 个服务、再建三页＋玻璃条，最后才 setContentView——首帧得等这些
     *  全做完，用户看到的就是"点开白一下"。现在顺序改成：主题 → 占位底色 → 真画上去这一帧 → 起服务
     *  → 建页 → 换真界面。★只挪顺序、不改功能；「用户已停」清理仍在首次进入时做（不能省）。 */

    @Override protected void onCreate(Bundle b) {
        setTheme(themeRes());
        // 12-09：预热不再在 onCreate 里按 2s／3.5s 定时起。
        // 起窗口会把首页 pause 一下（userLeaving=true），开屏刚落地的那个点正好撞上用户上滑进后台；
        // 排期改到 finishReveal／onResume，见 armWarmups／tryWarm。
        lastTouchAt = SystemClock.uptimeMillis();
        appliedThemeRes = themeRes();
        super.onCreate(b);
        try { rikka.shizuku.Shizuku.addRequestPermissionResultListener(shzPerm); } catch (Throwable t) { }
        try { WindowCompat.setDecorFitsSystemWindows(getWindow(), false); } catch (Throwable t) { }
        // 2026-11-22：冷启动由开屏层接管首帧，占位色块让给 R；同进程再从桌面点回来不播，仍走色块
        coldSplash = false;
        try { guidePage = getIntent().getIntExtra("gp", 0); } catch (Throwable t) { }
        try { coldSplash = SplashGate.claimCold(); } catch (Throwable t) { }
        try { brandSplash = coldSplash && !OnboardActivity.done(this); } catch (Throwable t) { }   // 没过引导就是首启，走 B 路
        // 调试入口：命令行带 --ez brand 1 强制走 B 路（首启要清引导标记，麻烦）
        try { if (getIntent() != null && getIntent().getBooleanExtra("brand", false)) brandSplash = coldSplash; } catch (Throwable t) { }
        try {
            if (coldSplash) {
                boolean light = !nightActive();
                coldT0 = SystemClock.uptimeMillis();
                // 窗口底色＝开屏底色：从点击到 R 画出来这一整段不换色，首帧不闪
                int bg = SplashGate.bgArgb(light);
                getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg));
                stage = new FrameLayout(this);
                stage.setBackgroundColor(bg);
                veil = SplashGate.attach(this, light, brandSplash, new Runnable() { public void run() { openOnboard(); } });
                stage.addView(veil, new FrameLayout.LayoutParams(-1, -1));
                setContentView(stage);

                try { hideSystemBars(); } catch (Throwable t) { }   // 窗口没 attach 时这刀空转，kickSplash 会补
            } else {
                FrameLayout ph = new FrameLayout(this);
                ph.setBackgroundColor(col(android.R.attr.colorBackground, 0xFF101418));
                setContentView(ph);
            }
        } catch (Throwable t) { coldSplash = false; android.util.Log.e("SplashGate", "cold path threw", t); }
        try { guidePage = getIntent().getIntExtra("gp", 0); } catch (Throwable t) { }
        final Bundle bb = b;
        // 冷启动：等开屏那一帧真画出去再建首页；普通路径照旧 8ms
        if (coldSplash) scheduleBoot(bb); else ui.postDelayed(new Runnable() { public void run() { startUp(bb); } }, 8L);
    }
    boolean booted;             // startUp 只跑一次

    /** 2026-11-22 二修 · 首帧画完再建首页。
     *  原来 post(0) 抢在首帧绘制前跑 buildRoot，首帧被压后几十到几百毫秒，
     *  用户看到的是一段每次都不等长的黑屏。这里等这一帧真画出去再动手；
     *  窗口不可见时 Choreographer 不回调，所以另挂 600ms 兜底。 */
    void scheduleBoot(final Bundle b) {
        // 2026-11-26 首启：动画期间不建首页、也不起后台服务（否则会在开屏弹「无障碍已恢复」）；引导走完再起
        if (brandSplash) {
            return;
        }
        final Runnable boot = new Runnable() { public void run() {
            if (booted) return;
            booted = true;
            if (coldSplash && !splashKicked) { splashFocus = true; kickSplash(); }   // R 先起跑，别让 buildRoot 抢在前面
            if (coldSplash) ui.postDelayed(new Runnable() { public void run() { startUp(b); } }, 600L); else startUp(b);   // 等 R 擦完（0.52 s）再建树，前 0.6 s 只画 R
        } };
        try {
            android.view.Choreographer.getInstance().postFrameCallback(
                new android.view.Choreographer.FrameCallback() {
                    public void doFrame(long t) { ui.postDelayed(boot, 24L); }
                });
        } catch (Throwable t) { }
        ui.postDelayed(boot, 600L);
        // 兜底：交叉万一走不到 finishReveal（首页建不出来），服务也不能一直不起
        // 12-04：兜底不再绕过绘制门 —— requestServices 里照样等「首帧画出去 ＋ 交叉收尾」
        ui.postDelayed(new Runnable() { public void run() { requestServices(); } }, 3000L);
    }

    /**
     * 12-04 性能单 · 主服务为图形绘制让步。
     *
     * 冷启动实测：finishReveal 那一帧把六件事一口气做完（前台服务、三路后台线程、通知、
     * 无障碍写回、权限弹窗），主线程被拖住 —— HWUI 记到 Davey duration=1269ms、Skipped 141 frames。
     * 现在两道门 ＋ 分拍启动：
     *   门一 drawnOnce：首页至少真画出去一帧（OnPreDraw 给的信号）；
     *   门二 crossed：冷启动要等 veil 摘掉（交叉收尾），否则首页还是 0.01 透明度。
     * 过门之后每 120ms 只做一件事，谁也别跟绘制抢同一帧。
     */
    boolean servicesStarted, servicesQueued, drawnOnce, watchDraw;

    /** 请求启动后台服务（幂等）。所有调用点都走这里，真正启动由 pumpServices 排队。 */
    void requestServices() {
        if (servicesStarted || servicesQueued) return;
        // 2026-11-26：引导没走完前不唤后台服务，首启不能在开屏弹「无障碍已恢复」
        if (!OnboardActivity.done(this)) return;
        servicesQueued = true;
        pumpServices(0);
    }

    /** 等绘制证据：首页画过一帧、且开屏交叉已收；6 秒还没等到就不再等（不能永远不起服务）。 */
    void pumpServices(int attempt) {
        if (servicesStarted) return;
        boolean drawn = drawnOnce && root != null && root.isShown() && root.getWidth() > 0;
        boolean crossed = !(coldSplash && (veil != null || revealing));
        if ((!drawn || !crossed) && attempt < 30) {
            ui.postDelayed(new Runnable() { public void run() { pumpServices(attempt + 1); } }, 200L);
            return;
        }
        servicesStarted = true;
        stepServices(0);
    }

    /** 一拍一件事；ensure 会自己串联 A11yWatchdog／MemGuard／McpServer，重复调用都幂等。 */
    void stepServices(final int step) {
        try {
            switch (step) {
                case 0: WatchdogService.setUserStopped(this, false); break;   // 52 号单：手动打开＝恢复，必须早于 ensure
                case 1: WatchdogService.ensure(this); break;                  // 前台服务：通知渠道＋常驻通知
                case 2: McpServer.start(this); break;                         // 本地 MCP：建 socket、起 serve 线程
                case 3: A11yWatchdog.start(this); break;
                case 4: MemGuard.start(this); break;
                case 5: Notifier.resumeIsland(this); break;
                case 6: restoreA11yOnOpen(); break;                           // 86.6：在册没接上时写回一次（内部线程）
                case 7:
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 17);
                    }
                    break;
            }
        } catch (Throwable t) { }
        if (step < 7) ui.postDelayed(new Runnable() { public void run() { stepServices(step + 1); } }, step == 0 ? 60L : 120L);
    }

    /** 86.5 号单 · 真正的启动（原来 onCreate 里那一堆原样搬过来，只换执行时机）。 */
    void startUp(Bundle b) {
        if (!coldSplash) requestServices();   // 12-04：普通路径也走同一道门（首帧画出去才起）
        buildRoot();
        if (coldSplash && stage != null) {
            // 首页先挂进壳体透明待命；壳体不真给 0（原因见 crossSink），交叉一开始再逐帧抬上来
            rootWrap = new FrameLayout(this);
            rootWrap.setAlpha(0.01f);
            rootWrap.addView(root, new FrameLayout.LayoutParams(-1, -1));
            stage.addView(rootWrap, 0, new FrameLayout.LayoutParams(-1, -1));
            try { if (android.os.Build.VERSION.SDK_INT >= 31) applyWrapBlur(SplashGate.rootBlurPx(this)); } catch (Throwable t) { }
        } else {
            setContentView(root);
        }
        Ui.Shot.stale();
        applySystemBarAppearance();
        // 29 号单：命令行直达（一键验／回归脚本用）—— am start … --ei tab 2 [--ei navparam 1]
        int startTab = getSharedPreferences(PREFS, MODE_PRIVATE).getInt("last_tab", 0);
        try {
            if (b == null && getIntent() != null) {
                startTab = getIntent().getIntExtra("tab", startTab);
            }
        } catch (Throwable t) { }
        suppressTabAnim = true;   // 32 号单：首次进入不播滑动动画
        showTab(startTab);
        try { UpdateCheck.migrate(this); } catch (Throwable t) { }
        // 冷启动时引导等交叉完再上来；否则它会被 R 盖在底下先跑，用户看不见
            // 2026-12-01 修：这两句原来不看 onboard_done，每进一次首页就开一个引导实例；
            // startUp 与 finishReveal 各开一次 → 两个实例叠着，过完一个落回另一个的第一页。
            if (!OnboardActivity.done(this)) {
                try { app.kt.GuideActivity.open(this, guidePage); } catch (Throwable t) { }
            }
        // 86.5：页面就位——把原来靠 onResume 做的首屏刷新补上（占位那一帧期间 onResume 已先跑过）
        uiReady = true;
        try { maybeCheckUpdate(); } catch (Throwable t) { }
        try { refresh(); } catch (Throwable t) { }
        try { if (tab == 1) syncConf(); } catch (Throwable t) { }
        if (coldSplash) kickSplash(); else buildRest();   // 12-04：非冷启动，两页随后补
    }

    /** 开屏交叉：等够最短展示时间再切，首页备得太快也不让 R 一闪而过。 */
    void armReveal() {
        long shown = SystemClock.uptimeMillis() - coldT0;
        long wait = Math.max(0L, SplashGate.minShowMs(brandSplash) - shown);
        ui.postDelayed(new Runnable() { public void run() { if (rootWrap == null) { ui.postDelayed(this, 50); return; } runCross(); } }, wait);
    }

    /** 交叉本体：R 淡出、首页淡入，同一个动画推进；模糊只给首页，R 保持清晰 */
    void runCross() {
        if (revealing) return;
        revealing = true;
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
        va.setDuration((int) Math.max(120L, SplashGate.crossMs()));
        va.setInterpolator(new android.view.animation.PathInterpolator(0.33f, 0f, 0.2f, 1f));
        va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
            int blurStep = -1;
            public void onAnimationUpdate(android.animation.ValueAnimator a) {
                float p = (float) a.getAnimatedValue();
                try {
                    if (rootWrap != null) {
                        rootWrap.setAlpha(Math.max(p, 0.01f));
                        // 12-04：整屏 RenderEffect 每帧重建太贵（交叉段实测掉到 30fps）。
                        //  模糊分 5 档，只在跨档那一帧重建；alpha 照旧每帧走。
                        int st = (int) (p * 4f);
                        if (st > 4) st = 4;
                        if (st != blurStep) {
                            blurStep = st;
                            applyWrapBlur((1f - st / 4f) * SplashGate.rootBlurPx(MainActivity.this));
                        }
                    }
                    if (veil != null) veil.setAlpha(1f - p);
                } catch (Throwable t) { }
            }
        });
        va.addListener(new android.animation.AnimatorListenerAdapter() {
            public void onAnimationEnd(android.animation.Animator a) { finishReveal(); }
        });
        va.start();
    }

    /** 开屏起跑：只要窗口可见就开，R 的时间轴不等首页；交叉另由 armReveal 等首页就绪 */
    void kickSplash() {
        if (!coldSplash || splashKicked) return;
        if (!splashFocus) return;   // 只等窗口可见：R 的时间轴不依赖首页
        splashKicked = true;
        coldT0 = SystemClock.uptimeMillis();   // 时间轴与最短展示都从这一刻算
        try { SplashGate.start(); } catch (Throwable t) { }
        if (brandSplash) {
            // 2026-11-26：只认用户按下琥珀滴，绝不自动跳引导（用户明确要求）
        } else {
            armReveal();
        }

        try { syncBars(); } catch (Throwable t) { }   // 窗口可见了，系统栏可以藏了
    }

    /** 首启：从开屏直接进引导页，不经过首页（2026-11-26） */
    boolean onboardOpened;
    void openOnboard() {
        if (onboardOpened || isFinishing()) return;
        onboardOpened = true;
        try {
            float g = 1f;
            try { g = app.kt.SplashGate.INSTANCE.getGlowNow(); } catch (Throwable t2) { }
            float an = -1f;
            float ap = -1f;
            try { an = app.kt.SplashGate.INSTANCE.getAuroraNowNow(); } catch (Throwable t3) { }
            try { ap = app.kt.SplashGate.INSTANCE.getAuroraPhaseNow(); } catch (Throwable t4) { }
            app.kt.GuideActivity.open(this, guidePage, g, an, ap);
        } catch (Throwable t) {
            onboardOpened = false;
        }
    }

    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) { splashFocus = true; try { kickSplash(); } catch (Throwable t) { } }

        try { syncBars(); } catch (Throwable t) { }   // 失焦再回来，补一次同步
    }

    /** 交叉收尾：首页定格不透明、清掉模糊，摘掉开屏层，最后才把引导放上来。 */
    void finishReveal() {
        try { if (rootWrap != null) { rootWrap.setAlpha(1f); applyWrapBlur(0f); } } catch (Throwable t) { }
        try { if (stage != null && veil != null) stage.removeView(veil); } catch (Throwable t) { }
        veil = null;

        try { syncBars(); } catch (Throwable t) { }   // 开屏层摘掉了，系统栏放回来
            // 2026-12-01 修：这两句原来不看 onboard_done，每进一次首页就开一个引导实例；
            // startUp 与 finishReveal 各开一次 → 两个实例叠着，过完一个落回另一个的第一页。
            if (!OnboardActivity.done(this)) {
                try { app.kt.GuideActivity.open(this, guidePage); } catch (Throwable t) { }
            }
        revealing = false;                                  // 12-04：交叉收尾，服务门二的判据
        try { armWarmups(WARM_DELAY_MS); } catch (Throwable t) { }   // 12-09：开屏收尾后再排预热
        Runnable inAnim = pendingInAnim; pendingInAnim = null;
        if (inAnim != null) ui.postDelayed(inAnim, 40L);     // 12-04：入场动画挪到交叉之后
        buildRest();                                        // 12-04：交叉收完再补配置页／高级页
        requestServices();                                  // 交叉完了才起后台服务
    }

    /** 整页模糊只走 API 31+；低版本纯淡入，功能不依赖它 */
    void applyWrapBlur(float px) {
        if (rootWrap == null) return;
        if (android.os.Build.VERSION.SDK_INT < 31) return;
        try {
            if (px < 0.15f) rootWrap.setRenderEffect(null);
            else rootWrap.setRenderEffect(RenderEffect.createBlurEffect(px, px, Shader.TileMode.CLAMP));
        } catch (Throwable t) { }
    }

    /** ★71 B 线（2026-10-15）：从「让位名单」页回来时，就地把这行说明刷成最新勾选数。 */

    @Override protected void onResume() {
        super.onResume();
        userLeaving = false;
        try { if (!coldSplash || uiReady) armWarmups(WARM_DELAY_MS); } catch (Throwable t) { }
        // 2026-11-26 首启：从引导页回来，摘开屏层、建首页（动画期间刻意没建）
        if (brandSplash && onboardOpened && rootWrap == null && OnboardActivity.done(this)) {
            onboardOpened = false;
            coldSplash = false;
            try { armWarmups(WARM_DELAY_MS); } catch (Throwable t) { }
        try { guidePage = getIntent().getIntExtra("gp", 0); } catch (Throwable t) { }
            try { if (stage != null && veil != null) stage.removeView(veil); } catch (Throwable t) { }
            veil = null;
            ui.postDelayed(new Runnable() { public void run() { startUp(null); } }, 8L);
            return;
        }
        refreshFontState();   // 后台下完字体回到前台时把状态补上
        try { if (tab == 2) advTickStart(); } catch (Throwable t) { }   // 回到前台把高级页的状态与日志补刷一次
        uiFg = true;
        if (!uiReady) return;   // 86.5：首帧占位期间页面还没建（重活在 startUp 收尾补做）
        try { maybeCheckUpdate(); } catch (Throwable t) { }
        try { refresh(); } catch (Throwable t) { }
        try { if (tab == 1) syncConf(); } catch (Throwable t) { }
        // 79 号单返工：检查是在后台跑完的 → 结果先存着，回到前台这一下才弹（只弹给"用户正在看"的那一次）
        try {
            if (pendingUpd != null) {
                UpdateCheck.Info p = pendingUpd;
                pendingUpd = null;
                showUpdate(p, false);
            }
        } catch (Throwable t) { }
    }

    @Override protected void onDestroy() {
        try { dismissPreheatDialog(); } catch (Throwable t) { }
        try { rikka.shizuku.Shizuku.removeRequestPermissionResultListener(shzPerm); } catch (Throwable t) { }
        super.onDestroy();
    }

    @Override protected void onPause() {
        uiFg = false;
        try { advTickStop(); } catch (Throwable t) { }
        updShownSession = false;   // 84 号单：回后台再回来算新会话
        super.onPause();
    }

    /** 用户上滑／按 Home：立刻撤掉还没起的两条预热，别在切后台那一下起窗口。 */
    @Override public void onUserLeaveHint() {
        userLeaving = true;
        cancelWarmups();
        super.onUserLeaveHint();
    }

    /** 摸屏就记一笔：预热只在静置一段时间后才起，滚动／点按中间不插窗口。 */
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        try {
            if (ev != null) {
                int a = ev.getActionMasked();
                if (a == android.view.MotionEvent.ACTION_DOWN || a == android.view.MotionEvent.ACTION_MOVE)
                    lastTouchAt = SystemClock.uptimeMillis();
            }
        } catch (Throwable t) { }
        return super.dispatchTouchEvent(ev);
    }

    /** 排两条预热：film 在前，render 在后错开两秒；已经活着的实例不排。 */
    void armWarmups(long afterMs) {
        cancelWarmups();
        if (!preheatAuto()) return;                 // 12-09：默认关，用户自己开
        if (!OnboardActivity.done(this)) return;    // 首启还在引导里，别起窗口
        long now = SystemClock.uptimeMillis();
        lastTouchAt = now;                          // 排期这一刻起算静置
        if (FilmActivity.inst == null) {
            warmFilmR = new Runnable() { public void run() { tryWarm(true); } };
            ui.postDelayed(warmFilmR, afterMs);
        }
        if (RenderActivity.inst == null) {
            warmRenderR = new Runnable() { public void run() { tryWarm(false); } };
            ui.postDelayed(warmRenderR, afterMs + WARM_GAP_MS);
        }
    }

    void cancelWarmups() {
        if (warmFilmR != null) { try { ui.removeCallbacks(warmFilmR); } catch (Throwable t) { } warmFilmR = null; }
        if (warmRenderR != null) { try { ui.removeCallbacks(warmRenderR); } catch (Throwable t) { } warmRenderR = null; }
    }

    /**
     * 到点了：只有「前台、有焦点、用户没在走、最近没摸屏」才真起。
     * 不满足就不起，等 onResume 重排或 600ms 后再看——宁可这一轮不预热，也不在切后台那一下插窗口。
     */
    void tryWarm(boolean film) {
        if (isFinishing() || isDestroyed()) return;
        if (!preheatAuto()) return;         // 开关关了就别再起
        if (userLeaving || !uiFg) return;   // uiFg 就是「已 resume 且没 pause」
        if (!OnboardActivity.done(this)) return;
        if (!hasWindowFocus()) { rearm(film, 800L); return; }   // 通知栏／弹窗抢了焦点，等它回来
        long now = SystemClock.uptimeMillis();
        if (now - lastTouchAt < WARM_QUIET_MS) { rearm(film, 600L); return; }
        if (film) {
            warmFilmR = null;
            if (FilmActivity.inst != null) return;
            warmFilm();
        } else {
            warmRenderR = null;
            if (RenderActivity.inst != null || RenderActivity.sWarm) return;
            try { RenderActivity.preheat(this); } catch (Throwable t) { }
        }
    }

    /** 条件没到：过一会儿再看，不丢单。 */
    void rearm(final boolean film, long ms) {
        Runnable r = new Runnable() { public void run() { tryWarm(film); } };
        if (film) warmFilmR = r; else warmRenderR = r;
        ui.postDelayed(r, ms);
    }

    /** 预热用的小页面：320×240、10fps、0.1 秒、无音轨，一帧就走完。 */
    static final String WARM_HTML = "<!doctype html><html><body style='margin:0;background:#000'>"
            + "<svg width='100%' height='100%' viewBox='0 0 320 240' xmlns='http://www.w3.org/2000/svg'>"
            + "<rect width='320' height='240' fill='#111111'/></svg>"
            + "<script>window.DEMO={width:320,height:240,fps:10,duration:0.1};"
            + "function renderAt(t){return 1;}renderAt(0);window.__ready=true;</script></body></html>";

    /** film 的小单：真渲一帧才留得住（空壳会退后台被回收，见 film 技术文档 §六）。 */
    void warmFilm() {
        try {
            new Thread(new Runnable() {
                public void run() {
                    try {
                        FilmActivity.render(MainActivity.this, WARM_HTML,
                                new java.io.File(getExternalCacheDir(), "warmup.mp4").getAbsolutePath(), false, "", false, 0, false, -1, -1);
                        // 12-09：日志／diag／state 都在 external cache（原先删的是 internal 的同名文件，从来没删到）
                        try { new java.io.File(getExternalCacheDir(), "warmup.mp4").delete(); } catch (Throwable t2) { }
                        try { new java.io.File(getExternalCacheDir(), "warmup.mp4.log").delete(); } catch (Throwable t2) { }
                        try { new java.io.File(getExternalCacheDir(), "warmup.mp4.diag").delete(); } catch (Throwable t2) { }
                        try { new java.io.File(getExternalCacheDir(), "warmup.mp4.state").delete(); } catch (Throwable t2) { }
                    } catch (Throwable t) { }
                }
            }).start();
        } catch (Throwable t) { }
    }

    // ───── 12-09：预热开关与手动预热 ─────

    /** 高级页开关：默认关。开＝进入应用静置后自动预建两个窗口；关＝只留手动胶囊。 */
    boolean preheatAuto() {
        try { return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(K_PREHEAT, false); }
        catch (Throwable t) { return false; }
    }

    void setPreheatAuto(boolean on) {
        try { getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(K_PREHEAT, on).apply(); }
        catch (Throwable t) { }
    }

    static boolean aliveQ(android.app.Activity a) { return a != null && !a.isDestroyed(); }

    /** film 或 render 的窗口有一个不在，就算「需要预热」。 */
    boolean preheatNeeded() { return !aliveQ(FilmActivity.inst) || !aliveQ(RenderActivity.inst); }

    /** 手动预热：弹窗＋后台线程，把不在的窗口补起来；两个都在就直接回一句。 */
    void manualPreheat() {
        if (preheatBusy) return;
        if (!preheatNeeded()) { toast(Words.HF_PREHEAT_DONE); syncHome(); return; }
        preheatBusy = true;
        HomeBridge.preheatBusy = true;
        HomeBridge.bump();
        showPreheatDialog();
        new Thread(new Runnable() { public void run() {
            final boolean ok = doPreheat();
            ui.post(new Runnable() { public void run() {
                preheatBusy = false;
                HomeBridge.preheatBusy = false;
                dismissPreheatDialog();
                toast(ok ? Words.HF_PREHEAT_DONE : Words.HF_PREHEAT_FAIL);
                syncHome();
                syncAdv();
            } });
        } }).start();
    }

    /** 补窗口。film 先、render 后；每一步都是阻塞的，跑完再看两个实例在不在。 */
    boolean doPreheat() {
        try {
            if (!aliveQ(FilmActivity.inst)) {
                java.io.File out = new java.io.File(getExternalCacheDir(), "warmup.mp4");
                FilmActivity.render(this, WARM_HTML, out.getAbsolutePath(), false, "", false, 0, false, -1, -1);
                try { out.delete(); } catch (Throwable t) { }
                try { new java.io.File(getExternalCacheDir(), "warmup.mp4.log").delete(); } catch (Throwable t) { }
                try { new java.io.File(getExternalCacheDir(), "warmup.mp4.diag").delete(); } catch (Throwable t) { }
                try { new java.io.File(getExternalCacheDir(), "warmup.mp4.state").delete(); } catch (Throwable t) { }
            }
        } catch (Throwable t) { }
        try {
            if (!aliveQ(RenderActivity.inst)) {
                java.io.File png = new java.io.File(getCacheDir(), "warmup.png");
                RenderActivity.render(this, "# warm-up", null, 320, 1, png.getAbsolutePath(), "default", null, false);
                try { png.delete(); } catch (Throwable t) { }
            }
        } catch (Throwable t) { }
        for (int i = 0; i < 50 && preheatNeeded(); i++) {
            try { Thread.sleep(200L); } catch (Throwable t) { }
        }
        return !preheatNeeded();
    }

    /** 加载弹窗：转圈＋「加载中（请勿切换应用或上滑进入后台）」，玻璃面板与窗后都加重模糊。 */
    void showPreheatDialog() {
        try {
            dismissPreheatDialog();
            final android.app.Dialog d = new android.app.Dialog(this);
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            d.setCancelable(false);
            d.setCanceledOnTouchOutside(false);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(24), dp(22), dp(24), dp(20));
            box.setBackground(new Ui.GlassBg(box, 4, DLG_RADIUS_DP));
            box.setClipToOutline(true);
            box.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(DLG_RADIUS_DP));
                }
            });

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            android.widget.ProgressBar pb = new android.widget.ProgressBar(this);
            pb.setIndeterminate(true);
            try { pb.getIndeterminateDrawable().setTint(Ui.ink(this)); } catch (Throwable t) { }
            row.addView(pb, new LinearLayout.LayoutParams(dp(28), dp(28)));
            TextView tv = txt(Words.HF_PREHEAT_DLG_T, 16.5f, Ui.ink(this));
            tv.setTypeface(Ui.MED);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
            tlp.leftMargin = dp(12);
            row.addView(tv, tlp);
            box.addView(row, new LinearLayout.LayoutParams(-1, -2));

            TextView m = txt(Words.HF_PREHEAT_DLG_M, 13f, Ui.ink2(this));
            m.setLineSpacing(dp(3), 1f);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
            mlp.topMargin = dp(12);
            box.addView(m, mlp);

            TextView n = txt(Words.HF_PREHEAT_DLG_D, 11.5f, Ui.ink3(this));
            n.setLineSpacing(dp(2), 1f);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(-1, -2);
            nlp.topMargin = dp(10);
            box.addView(n, nlp);

            d.setContentView(box);
            Ui.dialogWindow(d, box);
            android.view.Window w = d.getWindow();
            if (w != null) {
                if (android.os.Build.VERSION.SDK_INT >= 31) {
                    try {
                        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                        w.getAttributes().setBlurBehindRadius(dp(40));
                        w.setAttributes(w.getAttributes());
                    } catch (Throwable t) { }
                }
                int wpx = getResources().getDisplayMetrics().widthPixels - dp(52);
                if (wpx < dp(240)) wpx = dp(240);
                w.setLayout(wpx, -2);
            }
            d.show();
            Ui.dialogIn(box);
            preheatDlg = d;
        } catch (Throwable t) { toast(Words.HF_PREHEAT_FAIL); }
    }

    void dismissPreheatDialog() {
        android.app.Dialog d = preheatDlg;
        preheatDlg = null;
        if (d != null) { try { d.dismiss(); } catch (Throwable t) { } }
    }

    @Override public void onConfigurationChanged(Configuration nc) {
        super.onConfigurationChanged(nc);
        // 跟随系统时系统深浅变了 → 就地换主题（不重建 Activity）
        if (themeRes() != appliedThemeRes) {
            applyThemeNow();
        } else {
            applySystemBarAppearance();
            if (root != null) root.requestApplyInsets();
        }
    }

    // ───────── 界面骨架 ─────────
    void buildRoot() {
        root = new FrameLayout(this);
        Ui.paint(root);
        try { root.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            public void onGlobalLayout() { Ui.Shot.poke(); applyCut(sbTop + dp(8)); }
        }); } catch (Throwable t) { }

        // —— 内容列（12-03：标题在滚动区里，这里只剩 host；判定线以外硬截断，不再叠模糊带）——
        host = new FrameLayout(this);
        contentCol = new FrameLayout(this);
        contentCol.addView(host, new FrameLayout.LayoutParams(-1, -1));
        cutFade = new CutFade(this);
        contentCol.addView(cutFade, new FrameLayout.LayoutParams(-1, dp(1)));

        // 12-03：contentCol 交给 NavBarView 的 Compose 托管（layer 采样），不再直接挂 root

        pageFunc = column(); pageConf = column(); pageAdv = column();
        int pageBg = 0x00000000;   // 1.1.52：页面透明，底下的网格背景透上来（切页改成交叠淡入）
        pageFunc.setBackgroundColor(pageBg); pageConf.setBackgroundColor(pageBg); pageAdv.setBackgroundColor(pageBg);
        svFunc = null;
        confBuilt = false; advPageBuilt = false; restBuilt = false;   // 12-04：每次建树都从零算
        buildFunc();
        // 12-04：配置页与高级页不在这里建 —— 两页 Compose 首次组合会跟开屏交叉抢同一帧。
        //  由 buildRest() 在首页首帧（冷启动＝交叉收尾）之后补上，showTab 里 ensure 兜底。

        // —— 底部导航（12-03 整条拆了重做）：内容与底栏同一个 Compose，
        //    玻璃采的是内容那一层的 GraphicsLayer，不再把 Java 视图重画进 canvas 当背景 ——
        navBar = new NavBarView(this);
        navBar.setTabs(new String[]{Words.NAV_TAB1, Words.NAV_TAB2, Words.NAV_TAB3}, new int[]{R.drawable.ic_tab_func, R.drawable.ic_tab_conf, R.drawable.ic_tab_adv});
        navBar.setThemeMode(glassTheme());
        navBar.setListener(new NavBarView.Listener() {
            public void onTabSelected(int index) { showTab(index); }
        });
        navBar.setContent(contentCol);   // 内容进 Compose，底栏才采得到那一层
        root.addView(navBar, new FrameLayout.LayoutParams(-1, -1));

        applyInsetsPad();
        hookInsets();
        watchFirstDraw();   // 12-04：首帧绘制信号，服务启动的门一
    }

    /** 12-04：配置页／高级页改成按需建，切页时兜底。 */
    boolean confBuilt, advPageBuilt, restBuilt;

    void ensureConf() {
        if (confBuilt) return;
        confBuilt = true;
        try { buildConf(); } catch (Throwable t) { }
    }

    void ensureAdv() {
        if (advPageBuilt) return;
        advPageBuilt = true;
        try { buildAdv(); } catch (Throwable t) { }
    }

    /** 首页画出去之后补另外两页。12-04：等主线程真空闲（IdleHandler）再做 ——
     *  两页 Compose 的组合成本省不掉，只能挑时候：挤在开屏后 1.5 秒做，冷启动 janky 会从 8% 涨到 11%。
     *  用户一直在滑（永不空闲）时 3 秒兜底。 */
    void buildRest() {
        if (restBuilt) return;
        restBuilt = true;
        ui.postDelayed(new Runnable() { public void run() {
            try {
                android.os.Looper.myQueue().addIdleHandler(new android.os.MessageQueue.IdleHandler() {
                    public boolean queueIdle() {
                        if (!confBuilt) { ensureConf(); attachHidden(pageConf); return true; }
                        if (!advPageBuilt) { ensureAdv(); attachHidden(pageAdv); }
                        return false;
                    }
                });
            } catch (Throwable t) { }
            ui.postDelayed(new Runnable() { public void run() {   // 兜底：一直不空闲也得补上
                if (!confBuilt) { ensureConf(); attachHidden(pageConf); }
                if (!advPageBuilt) { ensureAdv(); attachHidden(pageAdv); }
            } }, 3000L);
        } }, 120L);
    }

    /**
     * 12-04 切页单 · 把页面挂进 host 但藏起来，让 Compose 先组合一次。
     *
     * ComposeView 光 setContent 不组合：要 attach 进窗口、并且被 measure 过才建树。
     * 挂上再摘那版（warmPage）也不行 —— 一摘就 dispose，切页还得重来。所以索性常驻，
     * 切页只改可见性与做动画，组合一辈子只发生一次。
     */
    void attachHidden(View page) {
        if (page == null || host == null) return;
        try {
            if (page.getParent() == null) host.addView(page, new FrameLayout.LayoutParams(1, 1));   // 1px：组合照跑，布局便宜
            page.setVisibility(View.INVISIBLE);
            android.view.ViewGroup.LayoutParams lp = page.getLayoutParams();
            if (lp != null && (lp.width != 1 || lp.height != 1)) page.setLayoutParams(new FrameLayout.LayoutParams(1, 1));
        } catch (Throwable t) { }
    }

    /** 首页首帧的绘制信号（服务启动的门一）。只认第一次。 */
    void watchFirstDraw() {
        if (watchDraw || root == null) return;
        watchDraw = true;
        drawnOnce = false;
        try {
            root.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener() {
                public boolean onPreDraw() {
                    try { root.getViewTreeObserver().removeOnPreDrawListener(this); } catch (Throwable t) { }
                    drawnOnce = true;
                    return true;
                }
            });
        } catch (Throwable t) { drawnOnce = true; }
    }

    /** 30 号单：导航悬浮胶囊安全区；12-02：顶栏搬进内容区，这里只管状态栏留位与判定线 */
    void applyInsetsPad() {
        int line = sbTop + dp(8);   // 判定线固定：状态栏 + 余量，标题跟着内容滚
        int pad = contentPadTop();  // 12-04：页面顶部留出渐隐带的高度，静止时第一块不被吃掉
        HomeBridge.padTop = pad;
        try { HomeBridge.padTopState.setIntValue(pad); } catch (Throwable t) { }
        if (navBar != null) navBar.setMargins(navBottomMargin(), dp(28));
        try { HomeBridge.padBottom = pagePadBottom(); } catch (Throwable t) { }
        try { HomeBridge.padBottomState.setIntValue(HomeBridge.padBottom); } catch (Throwable t) { }
        ConfBridge.padTop = pad;
        try { ConfBridge.padBottom = pagePadBottom(); ConfBridge.bump(); } catch (Throwable t) { }
        try { AdvBridge.padTop = pad; AdvBridge.padBottom = pagePadBottom(); } catch (Throwable t) { }
        applyCut(line);
        HomeBridge.bump();
    }

    /** 判定线以上：硬截断（12-03）→ 渐隐带（12-04）。
     *  另两条路都实拍否掉了：host.setRenderEffect 在 Compose 托管的子树上纹丝不动；
     *  Compose graphicsLayer 里挂 AGSL RuntimeShader 也无痕（同一个坑）；自己拍 host 当糊图，
     *  一拍就把 ComposeView 拽去重排，拍到的和屏幕上的错位（重影，01:25 实拍）。
     *  最后落在最笨也最稳的一条：contentCol 上盖一层 CutFade，把 root 的网格背景拍成一张图，
     *  线以上整块盖死，线到线+BAND 分 36 段按 alpha 递减铺过去——不碰 xfermode，观感稳定。 */
    static final int BAND_DP = 48;
    static final int BAND_STEPS = 48;      // 每段 1dp，肉眼看不出台阶

    CutFade cutFade;

    /** 页面内容顶到哪：判定线 ＋ 渐隐带 */
    int contentPadTop() { return sbTop + dp(8) + dp(BAND_DP); }

    void applyCut(int line) {
        if (line <= 0 || host == null || cutFade == null) return;
        int w = host.getWidth();
        if (w <= 0) return;
        try { host.setClipBounds(new android.graphics.Rect(0, line, w, host.getHeight())); } catch (Throwable t) { }
        android.view.ViewGroup.LayoutParams lp = cutFade.getLayoutParams();
        int want = line + dp(BAND_DP);
        if (lp != null && lp.height != want) { lp.height = want; cutFade.setLayoutParams(lp); }
        cutFade.invalidate();
    }

    int cutLine = 0, cutW = 0, cutH = 0;   // 上一次量到的几何

    /** 判定线上方那一条：背景副本，线以上实心，带内分段淡出。只盖不接，触摸全穿透。 */
    class CutFade extends View {
        private final Paint p = new Paint(Paint.FILTER_BITMAP_FLAG);
        private Bitmap shot;
        private int shotW, shotH;

        CutFade(Context c) {
            super(c);
            setWillNotDraw(false);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        /** 只盖不接：底下的滚动、长按、点击都不挡 */
        @Override public boolean dispatchTouchEvent(MotionEvent e) { return false; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            int band = dp(BAND_DP);
            int line = h - band;
            if (w <= 0 || line <= 0) return;
            if (!ensureShot(w, line + band)) return;
            // 线以上：整块盖死，一点内容都不许越过来
            c.drawBitmap(shot, new android.graphics.Rect(0, 0, w, line),
                    new android.graphics.Rect(0, 0, w, line), p);
            // 带内：分段递减，越往下越透，滚上去的内容从这条带里化出去
            for (int i = 0; i < BAND_STEPS; i++) {
                int y0 = line + band * i / BAND_STEPS;
                int y1 = line + band * (i + 1) / BAND_STEPS;
                if (y1 <= y0) continue;
                float t = i / (float) (BAND_STEPS - 1);
                p.setAlpha(Math.round(255f * (float) Math.pow(1f - t, 0.85f)));
                c.drawBitmap(shot, new android.graphics.Rect(0, y0, w, y1),
                        new android.graphics.Rect(0, y0, w, y1), p);
            }
            p.setAlpha(255);
        }

        /** 把 root 那张网格背景拍成一张图；尺寸变了重拍（主题切换会重建整棵树，跟着重建） */
        private boolean ensureShot(int w, int h) {
            if (shot != null && shotW == w && shotH == h) return true;
            try {
                android.graphics.drawable.Drawable bg = (root != null) ? root.getBackground() : null;
                if (bg == null) return false;
                if (shot != null) shot.recycle();
                shot = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                Canvas bc = new Canvas(shot);
                int oh = (root != null && root.getHeight() > 0) ? root.getHeight()
                        : getResources().getDisplayMetrics().heightPixels;
                bg.setBounds(0, 0, w, oh);
                bg.draw(bc);
                shotW = w; shotH = h;
                return true;
            } catch (Throwable t) { shot = null; return false; }
        }
    }

    /** 100 F：菜单条离屏底＝max(系统导航栏, 条高×2/3)。 */
    int navBottomMargin() {
        return Math.max(sbBottom, Math.round(navH() * 2f / 3f));
    }

    /** 条高，单位像素，唯一来源在 NavBarView.H_DP。 */
    int navH() { return Math.round(NavBarView.H_DP * getResources().getDisplayMetrics().density); }

    /** 页面底部留白：条高 ＋ 条底边距 ＋ 与条再留 8 */
    int pagePadBottom() { return dp(24) + navH() + navBottomMargin() + dp(8); }

    void hookInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(root, new OnApplyWindowInsetsListener() {
            public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat ins) {
                try {
                    // 取「忽略可见性」的 inset：开屏期间系统栏是藏着的，getInsets 会给 0，
                    // 放回来那一帧整页会跳一下（顶栏上移、底栏换位）；ignoring 给的是真实栏高
                    Insets bars = ins.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.systemBars());
                    if (firstInset || bars.top != sbTop || bars.bottom != sbBottom) {
                        firstInset = false;
                        sbTop = bars.top; sbBottom = bars.bottom;
                        applyInsetsPad();
                    }
                } catch (Throwable t) { }
                return ins;
            }
        });
        root.requestApplyInsets();
    }

    void applySystemBarAppearance() {
        try {
            WindowInsetsControllerCompat wic = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            if (wic != null) {
                boolean night = nightActive();
                wic.setAppearanceLightStatusBars(!night);
                wic.setAppearanceLightNavigationBars(!night);
            }
        } catch (Throwable t) { }
    }

    /** 2026-11-23 · 开屏期间把状态栏与导航栏藏起来（用户 11-22 定「要」）。
     *  窗口还没 attach 时 getInsetsController 给 null，这一刀空转；
     *  真正生效是 kickSplash() 那一刀，那时窗口已可见并拿到焦点。 */
    void hideSystemBars() {
        try {
            WindowInsetsControllerCompat wic = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            if (wic != null) {
                wic.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                wic.hide(WindowInsetsCompat.Type.systemBars());
                barsHidden = true;
            }
        } catch (Throwable t) { }
    }

    /** 开屏结束把系统栏放回来，顺手把图标明暗按当前主题重设一遍。 */
    void showSystemBars() {
        try {
            WindowInsetsControllerCompat wic = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
            if (wic != null) { wic.show(WindowInsetsCompat.Type.systemBars()); barsHidden = false; }
        } catch (Throwable t) { }
        try { applySystemBarAppearance(); } catch (Throwable t) { }
    }

    /** 系统栏跟开屏同步：开屏在播就藏，播完了（或本来就没播）就露。
     *  失焦回来也补一刀 —— 用户在开屏中途按 Home 再回来，不该还是无栏的样子。 */
    void syncBars() {
        if (!coldSplash) return;
        boolean playing = splashKicked && veil != null;
        try { if (playing) hideSystemBars(); else showSystemBars(); } catch (Throwable t) { }
    }

    // ───────── 主题（30 号单重写）─────────
    // 三套固定主题：浅色 / 深色 / 极夜；「跟随系统」在运行期选其中一套。
    // 不再调用 AppCompatDelegate.setDefaultNightMode()（它必然导致 Activity 重建 → 闪烁 + 滚动回顶）。
    int themeRes() {
        if (!nightActive()) return R.style.Theme_Reticle;
        return blackOn() ? R.style.Theme_Reticle_Black : R.style.Theme_Reticle_Dark;
    }

    boolean isSystemNight() {
        try {
            Context app = getApplicationContext();
            if (app == null) app = this;
            int m = app.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return m == Configuration.UI_MODE_NIGHT_YES;
        } catch (Throwable t) { return false; }
    }

    /** 极夜只在「深色生效」时才应用：跟随系统＝浅色时绝不允许全黑 */
    boolean nightActive() {
        int mode = themeMode();
        if (mode == 2) return true;
        if (mode == 1) return false;
        return isSystemNight();
    }

    int themeMode() { return getSharedPreferences(PREFS, MODE_PRIVATE).getInt(K_THEME, 0); }
    boolean blackOn() { return getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean(K_BLACK, false); }

    void setThemeMode(int m) {
        if (m == themeMode()) return;   // 值未变就不动（防「重建→恢复选中→再重建」的循环）
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt(K_THEME, m).apply();
        applyThemeNow();
    }

    /** 极夜＝记忆开关：开了就一直留着（深色下永远是极夜），直到用户自己关掉；绝不因切主题复位 */
    void setBlack(boolean v) {
        if (v == blackOn()) return;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean(K_BLACK, v).apply();
        applyThemeNow();
    }

    /** 35 号单：配置页「重跑一遍引导」的副标题——「所有文件访问」没开时这里直接提醒（引导可跳过，但跳过要有入口）。 */
    String guideSub() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30 && !android.os.Environment.isExternalStorageManager())
                return Words.CF_GUIDE_D_TODO;
        } catch (Throwable t) { }
        return Words.CF_GUIDE_D;
    }

    /** 就地换主题：不 recreate，只重建视图树 → 保留当前页与滚动位置，无黑↔白闪 */
    void applyThemeNow() {
        saveScroll();
        setTheme(themeRes());
        appliedThemeRes = themeRes();
        buildRoot();
        stage = null; rootWrap = null; veil = null;   // 主题重建回普通根，开屏层早已撤
        setContentView(root);
        Ui.Shot.stale();
        applySystemBarAppearance();
        suppressTabAnim = true;   // 32 号单：主题就地重建不播滑动动画
        showTab(tab);
        restoreScroll();
        try { refresh(); } catch (Throwable t) { }
        buildRest();   // 12-04：主题就地重建后，两页在首页稳住之后补
    }

    /** 配置页改 Compose 后没有 ScrollView，滚动位置记在 ConfBridge.scrollY 上 */
    ScrollView scrollOf(int idx) { return idx == 0 ? svFunc : null; }   // 配置页与高级页都记在 bridge 上，别再回落成别人的 ScrollView

    void saveScroll() {
        for (int i = 0; i < 3; i++) {
            ScrollView s = scrollOf(i);
            if (s != null) savedScroll[i] = s.getScrollY();
        }
    }

    void restoreScroll() {
        final ScrollView s = scrollOf(tab);
        if (s == null) return;
        final int y = savedScroll[tab];
        s.post(new Runnable() { public void run() { try { s.scrollTo(0, y); } catch (Throwable t) { } } });
    }
    /** 32 号单：点标题翻牌 —— 0°→90° 转走、换字、-90°→0° 转来；全程只见正面，不出现镜像字 */
    /** 32 号单：标题两个面的字（beta 用主色、略小一号、保持 BOLD） */
    /** 32.1 修正：两面字号不同 → 先量出两面的最大宽高把标题钉死；翻牌时下方内容不跳、旋转中心也不漂 */
    /** 45 号单：大标题右边的圆形「?」——点一下进「详细说明」（目录＋章节，见 Manual.java / ManualActivity） */
    // ───────── 功能页（2026-12-01 换血：Java GlassCard → Compose）─────────
    /**
     * 这一页现在只挂一层 ComposeView：状态卡、动作条、工具箱、更新卡、落款都画在 HomeFunc.kt。
     * 这一侧管三件事——把状态推进 HomeBridge、把动作接成 Runnable、在 refresh() 里顺手同步一次。
     */
    void buildFunc() {
        cFunc = null;
        svFunc = null;
        tvOut = null;
        cFuncHome = new ComposeView(this);
        try {
            homeSetup();
            syncHome();
            syncHomeClusters();
            HomeBridge.attach(cFuncHome);
        } catch (Throwable t) { }
        pageFunc.addView(cFuncHome, new LinearLayout.LayoutParams(-1, -1));
    }

    /** 动作接给 Compose 页；Runnable 只在这里造一次，不在同步里反复 new */
    void homeSetup() {
        HomeBridge.actRefresh = new Runnable() { public void run() { refresh(); toast(Words.MA_MSG_STATUS_REFRESHED); } };
        HomeBridge.actSelfTest = new Runnable() { public void run() { selfTest(); } };
        HomeBridge.actTest = new Runnable() { public void run() { selfTest(); } };
        HomeBridge.actRestart = new Runnable() { public void run() { restart(); } };
        HomeBridge.actA11y = new Runnable() { public void run() { a11yCardHome(); } };
        HomeBridge.actNoti = new Runnable() { public void run() { askNotiHome(); } };
        HomeBridge.actShz = new Runnable() { public void run() { openShzHome(); } };
        HomeBridge.actFiles = new Runnable() { public void run() { askFilesHome(); } };
        HomeBridge.actFix = new Runnable() { public void run() { fixA11y(); } };
        HomeBridge.actUpd = new Runnable() { public void run() { downloadUpdate(); } };
        HomeBridge.actCopyAddr = new Runnable() { public void run() { copyUrl(); } };
        HomeBridge.actPreheat = new Runnable() { public void run() { manualPreheat(); } };
        startHomeWatch();
    }

    /** 状态块是活的：服务可能刚起、无障碍可能刚接回，页面不能只信启动那一帧。 */
    void startHomeWatch() {
        if (homeWatchOn) return;
        homeWatchOn = true;
        ui.postDelayed(new Runnable() { public void run() {
            try { if (uiReady && uiFg && tab == 0) syncHome(); } catch (Throwable t) { }
            ui.postDelayed(this, 2400L);
        } }, 2400L);
    }

    /** 通知格：没授权就直接问系统要一次，已授权就送到系统那一页 */
    void askNotiHome() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 17);
                return;
            }
            startActivity(new android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
        } catch (Throwable t) { toast(Words.HF_NO_PAGE); }
        try { refresh(); } catch (Throwable t) { }
    }

    /** Shizuku 卡：先把 binder 叫醒；已经授权就重读，没授权就发申请，没跑起来就把它拉到前台 */
    void openShzHome() {
        try {
            boolean binder = false;
            try { binder = rikka.shizuku.Shizuku.pingBinder(); } catch (Throwable t) { }
            if (!binder) {
                try { rikka.shizuku.ShizukuProvider.requestBinderForNonProviderProcess(this); } catch (Throwable t) { }
                try { binder = rikka.shizuku.Shizuku.pingBinder(); } catch (Throwable t) { }
            }
            if (!binder) {
                HomeBridge.say(Words.HF_SHZ_DEAD);
                try {
                    android.content.Intent i = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                    if (i != null) startActivity(i);
                } catch (Throwable t) { }
                return;
            }
            boolean granted = false;
            try {
                granted = rikka.shizuku.Shizuku.isPreV11()
                        || rikka.shizuku.Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
            } catch (Throwable t) { }
            if (!granted) {
                try {
                    rikka.shizuku.Shizuku.requestPermission(1203);
                    HomeBridge.say(Words.HF_SHZ_ASK);
                    return;
                } catch (Throwable t) { }
            }
            HomeBridge.say(Words.HF_SHZ_OK);
            refresh();
        } catch (Throwable t) { }
    }

    /** 无障碍卡：已连接＝重读；在册没连上＝先修一次；没开启＝先说一句，再点才跳系统页 */
    long a11yAskAt = 0L;
    void a11yCardHome() {
        try {
            long now = android.os.SystemClock.uptimeMillis();
            int st = A11yLink.state(this);
            if (st == A11yLink.ST_CONNECTED) {
                a11yAskAt = 0L;
                toast(Words.MA_A11Y_CONN_OK);
                refresh();
                return;
            }
            if (now - a11yAskAt < 9000L) {
                a11yAskAt = 0L;
                openA11y();
                return;
            }
            if (st == A11yLink.ST_IN_LIST_NO_CONN) {
                a11yAskAt = now;
                fixA11y();
                return;
            }
            a11yAskAt = now;
            HomeBridge.say(Words.HF_A11Y_AGAIN);
            refresh();
        } catch (Throwable t) { }
    }

    /** 所有文件卡：没有运行时弹窗，只能跳系统的应用专属页；已经开了就只报一句 */
    void askFilesHome() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 30 && !android.os.Environment.isExternalStorageManager()) {
                try {
                    startActivity(new android.content.Intent(
                            android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            android.net.Uri.parse("package:" + getPackageName())));
                } catch (Throwable t) {
                    startActivity(new android.content.Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
                }
                HomeBridge.say(Words.HF_FILES_JUMP);
                return;
            }
            HomeBridge.say(Words.HF_FILES_OK);
            refresh();
        } catch (Throwable t) { }
    }

    /** 把这一页要显示的运行状态推给 Compose；只在主线程调 */
    void syncHome() {
        try {
            HomeBridge.light = (Ui.tone(this) == Ui.LIGHT);
            HomeBridge.black = (Ui.tone(this) == Ui.BLACK);
            HomeBridge.padBottom = pagePadBottom();
            HomeBridge.verName = ver();
            boolean run = McpServer.isRunning();
            HomeBridge.mcpOn = run;
            HomeBridge.mcpText = run ? Words.MA_MCP_ON : Words.MA_MCP_OFF;
            HomeBridge.addr = "127.0.0.1:" + McpServer.getPort(this) + "/mcp";
            int ast = A11yLink.ST_UNKNOWN;
            try { ast = A11yLink.state(this); } catch (Throwable t) { }
            HomeBridge.a11yText = A11yLink.label(ast);
            HomeBridge.a11yLv = ast == A11yLink.ST_CONNECTED ? 2 : (ast == A11yLink.ST_IN_LIST_NO_CONN ? 1 : 0);
            String h = "";
            try { h = A11yLink.hintText(this); } catch (Throwable t) { }
            HomeBridge.hint = h == null ? "" : h;
            HomeBridge.fixOn = ast != A11yLink.ST_CONNECTED;
            String s = Words.MA_SHZ_ERR;
            try { s = shizukuState(); } catch (Throwable t) { }
            HomeBridge.shzText = s;
            HomeBridge.shzLv = s.indexOf('\u2713') >= 0 ? 2 : (Words.MA_SHZ_ERR.equals(s) ? 0 : 1);
            String nf;
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                nf = checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        == android.content.pm.PackageManager.PERMISSION_GRANTED ? Words.MA_NOTI_ON : Words.MA_NOTI_OFF;
            } else nf = Words.MA_NOTI_NA;
            HomeBridge.notiText = nf;
            HomeBridge.notiLv = Words.MA_NOTI_OFF.equals(nf) ? 0 : 2;
            boolean notiOk = HomeBridge.notiLv >= 2;
            boolean filesOk = true;
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                try { filesOk = android.os.Environment.isExternalStorageManager(); } catch (Throwable t) { filesOk = false; }
            }
            HomeBridge.filesText = filesOk ? Words.HF_PERM_FILES_ON : Words.HF_PERM_FILES_OFF;
            HomeBridge.filesLv = filesOk ? 2 : 0;
            // 自动预热已排上（或正在跑）时先不露胶囊，免得用户再点一次起第二个窗口
            HomeBridge.preheatNeed = preheatNeeded() && !preheatBusy && warmFilmR == null && warmRenderR == null;
            HomeBridge.preheatBusy = preheatBusy;
            boolean envOk = false;
            try { envOk = BuildEnv.ready(this); } catch (Throwable t) { }
            boolean a11yOk = ast == A11yLink.ST_CONNECTED;
            boolean shxOk = shxOk();
            int mlv;
            if (!run || (!a11yOk && !shxOk)) mlv = 0;
            else if (a11yOk && shxOk && envOk && notiOk && filesOk) mlv = 2;
            else mlv = 1;
            HomeBridge.mcpLv = mlv;
            String sig = (run ? "1" : "0") + "|" + ast + "|" + s + "|" + nf
                    + "|" + (filesOk ? "1" : "0") + "|" + mlv
                    + "|" + HomeBridge.verName + "|" + HomeBridge.padBottom
                    + "|" + (HomeBridge.light ? "1" : "0") + "|" + (HomeBridge.black ? "1" : "0")
                    + "|" + HomeBridge.a11yText + "|" + HomeBridge.shzText
                    + "|" + HomeBridge.notiText + "|" + HomeBridge.filesText
                    + "|" + (HomeBridge.preheatNeed ? "1" : "0") + (HomeBridge.preheatBusy ? "1" : "0");
            if (!sig.equals(homeSig)) { homeSig = sig; HomeBridge.bump(); }
        } catch (Throwable t) { }
    }

    /** 七簇数据推过去；排序口径与高级页一致——能用的排前面。工具卡按同一顺序摊平。 */
    void syncHomeClusters() {
        try {
            boolean a11y = false;
            try { a11y = A11yLink.state(this) == A11yLink.ST_CONNECTED; } catch (Throwable t) { }
            boolean env = BuildEnv.ready(this);
            boolean shx = shxOk();
            boolean filesOk = true;
            try { filesOk = android.os.Build.VERSION.SDK_INT < 30 || android.os.Environment.isExternalStorageManager(); }
            catch (Throwable t) { filesOk = false; }
            int n = ToolTags.clusterCount();
            if (n <= 0) return;
            int[] order = new int[n];
            int k = 0;
            for (int i = 0; i < n; i++) if (ToolTags.clusterWhy(i, a11y, env, shx, filesOk).length() == 0) order[k++] = i;
            for (int i = 0; i < n; i++) if (ToolTags.clusterWhy(i, a11y, env, shx, filesOk).length() > 0) order[k++] = i;
            HCluster[] out = new HCluster[n];
            java.util.ArrayList<HToolCard> cards = new java.util.ArrayList<HToolCard>();
            int total = 0;
            for (int oi = 0; oi < n; oi++) {
                final int ci = order[oi];
                String why = ToolTags.clusterWhy(ci, a11y, env, shx, filesOk);
                String[] ts = ToolTags.clusterTools(ci);
                HCluster hc = new HCluster();
                hc.name = ToolTags.clusterName(ci);
                hc.why = why;
                if (why.length() > 0 && (ci == 0 || ci == 1)) {
                    hc.fix = Words.MA_TILE_A11Y_SET;
                    hc.fixAct = new Runnable() { public void run() { openA11y(); } };
                } else if (why.length() > 0 && ci == 4) {
                    hc.fix = BuildEnv.dexHome(MainActivity.this) == null ? Words.MA_BUILD_TD_EX : Words.MA_BUILD_BTN_PREP;
                    hc.fixAct = new Runnable() { public void run() {
                        if (BuildEnv.dexHome(MainActivity.this) == null) {
                            BuildEnv.fetchDexAsync(MainActivity.this.getApplicationContext());
                            tickDex();
                        } else askPrepareEnv();
                    } };
                } else if (why.length() > 0 && ci == 5) {
                    // 12-09：构建类整簇灰掉。缺「所有文件访问」时环境会落私有目录，用户摸不到。
                    hc.fix = Words.MA_TILE_FILES_SET;
                    hc.fixAct = new Runnable() { public void run() { askFilesHome(); } };
                }
                HTool[] arr = new HTool[ts.length];
                for (int t = 0; t < ts.length; t++) {
                    String name = ts[t];
                    HTool ht = new HTool();
                    ht.en = name;
                    ht.cn = ToolTags.label(name);
                    ht.icon = ToolTags.icon(name);
                    ht.d = shortDesc(name);
                    arr[t] = ht;

                    HToolCard hc2 = new HToolCard();
                    hc2.name = name;
                    hc2.cn = ht.cn;
                    hc2.icon = ht.icon;
                    hc2.d = ht.d;
                    hc2.why = why;
                    hc2.fix = hc.fix;
                    hc2.fixAct = hc.fixAct;
                    hc2.cluster = oi;
                    hc2.params = paramsOf(name);
                    cards.add(hc2);
                    total++;
                }
                hc.tools = arr;
                out[oi] = hc;
            }
            HomeBridge.clusters = out;
            HomeBridge.cards = cards.toArray(new HToolCard[0]);
            HomeBridge.toolTotal = total;
            if (HomeBridge.cardAt >= cards.size()) HomeBridge.cardAt = 0;
        } catch (Throwable t) { }
    }

    /** 工具卡上的描述：取 tools/list 第一行，甩掉「细节 help:xx」那一行 */
    String shortDesc(String name) {
        try {
            org.json.JSONObject def = McpServer.toolDef(name, this);
            String d = def == null ? "" : def.optString("description", "");
            int p = d.indexOf('\n');
            return p >= 0 ? d.substring(0, p) : d;
        } catch (Throwable t) { return ""; }
    }

    /** 一个工具的参数表：名字、说明、是否必填。顺序按 schema 里的登记顺序 */
    HParam[] paramsOf(String name) {
        java.util.ArrayList<HParam> list = new java.util.ArrayList<HParam>();
        try {
            org.json.JSONObject def = McpServer.toolDef(name, this);
            if (def == null) return new HParam[0];
            org.json.JSONObject sc = def.optJSONObject("inputSchema");
            org.json.JSONObject props = sc == null ? null : sc.optJSONObject("properties");
            if (props == null) return new HParam[0];
            java.util.HashSet<String> req = new java.util.HashSet<String>();
            org.json.JSONArray ra = sc.optJSONArray("required");
            if (ra != null) for (int i = 0; i < ra.length(); i++) req.add(ra.optString(i));
            java.util.Iterator<String> it = props.keys();
            while (it.hasNext()) {
                String pn = it.next();
                org.json.JSONObject po = props.optJSONObject(pn);
                HParam hp = new HParam();
                hp.name = pn;
                String dd = po == null ? "" : po.optString("description", "");
                if (dd.length() == 0) dd = paramWhy(pn);
                hp.d = dd;
                hp.req = req.contains(pn);
                list.add(hp);
            }
        } catch (Throwable t) { }
        return list.toArray(new HParam[0]);
    }

    /** schema 里没写说明的几个坐标参数，界面上补一句人话 */
    String paramWhy(String k) {
        if (k.equals("x") || k.equals("y")) return Words.HF_PARAM_POS;
        if (k.equals("x1") || k.equals("y1")) return Words.HF_PARAM_POS1;
        if (k.equals("x2") || k.equals("y2")) return Words.HF_PARAM_POS2;
        return "";
    }

    /** 更新卡的内容：title 给 null 表示这一改只动说明与进度 */
    void updUi(String title, String desc, int pct, boolean vis) {
        try {
            if (title != null) HomeBridge.updTitle = title;
            HomeBridge.updDesc = desc == null ? "" : desc;
            HomeBridge.updPct = pct;
            HomeBridge.updOn = vis;
            HomeBridge.bump();
        } catch (Throwable t) { }
    }


    /** 权限子行：左侧一根竖导轨接住上面那行，一眼看出层级 */
    View statSub(int iconRes, String label, int which, boolean railDown) {
        FrameLayout box = new FrameLayout(this);
        View rail = new View(this);
        rail.setBackgroundColor(Ui.c(this, Ui.G_LINE));
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(dp(2), railDown ? -1 : dp(25));
        rlp.leftMargin = dp(27);
        rlp.gravity = Gravity.TOP;
        rail.setLayoutParams(rlp);
        box.addView(rail);
        View stub = new View(this);
        stub.setBackgroundColor(Ui.c(this, Ui.G_LINE));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(dp(11), dp(2));
        slp.leftMargin = dp(28);
        slp.gravity = Gravity.CENTER_VERTICAL;
        stub.setLayoutParams(slp);
        box.addView(stub);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(47), dp(10), dp(14), dp(10));
        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setImageTintList(android.content.res.ColorStateList.valueOf(Ui.ink3(this)));
        row.addView(ic, new LinearLayout.LayoutParams(dp(15), dp(15)));
        TextView l = txt(label, 13, Ui.ink2(this));
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(0, -2, 1f);
        llp.leftMargin = dp(12);
        row.addView(l, llp);
        TextView v = txt("…", 13.5f, Ui.ink(this));
        v.setTypeface(Ui.MED);
        row.addView(v);
        if (which == 1) sA11yV = v; else if (which == 2) sShzV = v; else sNotiV = v;
        box.addView(row);
        return box;
    }
    View statTile(int iconRes, String label, int which) {
        GlassCard c = card(true);
        final int w = which;
        c.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { refresh(); toast(Words.MA_MSG_STATUS_REFRESHED); } });
        LinearLayout in = new LinearLayout(this);
        in.setOrientation(LinearLayout.VERTICAL);
        in.setPadding(dp(16), dp(15), dp(16), dp(15));
        ImageView ic = new ImageView(this);
        ic.setImageResource(iconRes);
        ic.setImageTintList(ColorStateList.valueOf(Ui.ink3(this)));
        in.addView(ic, new LinearLayout.LayoutParams(dp(17), dp(17)));
        TextView v = txt("…", 21, Ui.ink(this));
        v.setTypeface(Ui.MED);
        v.setPadding(0, dp(13), 0, 0);
        in.addView(v);
        TextView l = txt(label, 11.5f, Ui.ink3(this));
        l.setLetterSpacing(0.04f);
        l.setPadding(0, dp(3), 0, 0);
        in.addView(l);
        if (w == 0) sMcpV = v; else if (w == 1) sA11yV = v; else if (w == 2) sShzV = v; else sNotiV = v;
        c.addView(in);
        return c;
    }


    // ───────── 配置页 ─────────
    static final int REQ_MASCOT = 6401;

    void pickMascotImage() {
        try {
            Intent mi = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            mi.addCategory(Intent.CATEGORY_OPENABLE);
            mi.setType("image/*");
            startActivityForResult(mi, REQ_MASCOT);
        } catch (Throwable t) {
            toast(Words.MS_IMG_PICKER_FAIL);
        }
    }




    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_MASCOT) return;
        toast(Mascot.takePickedImage(this, res == RESULT_OK ? data : null));
    }

    /** 通知块第一项：跳到本应用在系统里的通知设置页。 */
    void openAppNotiSettings() {
        try {
            Intent i2 = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i2.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
            i2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i2);
        } catch (Throwable t) { toast(Words.CF_NOTI_OPEN_FAIL); }
    }

    // ───────── 配置页（12-03 Compose 重绘：画面全在 kt/HomeConf.kt，这里只造模型与动作）─────────
    // Java 侧从此不碰这一页的视图：syncConf() 重推一份 CBlock[]，动作按 id 回到 confFire()。
    ComposeView cConfHome;

    void buildConf() {
        cConfHome = new ComposeView(this);
        try {
            ConfBridge.act = new CAct() {
                public void on(String id, int what, int v) { confFire(id, what, v); }
            };
            ConfBridge.actPoke = new Runnable() { public void run() { Ui.Shot.poke(); } };
            syncConf();
            ConfBridge.attach(cConfHome);
        } catch (Throwable t) { android.util.Log.e("Conf", "compose build failed", t); }
        pageConf.addView(cConfHome, new LinearLayout.LayoutParams(-1, -1));
    }

    /** 结构或数值变了就重推一份；滚动位置与折叠开合记在 ConfBridge 上，不会跳 */
    void syncConf() {
        try {
            CTheme.light = (Ui.tone(this) == Ui.LIGHT);
            CTheme.black = (Ui.tone(this) == Ui.BLACK);   // 12-03：主题判定挪到 CTheme，两页共用
            ConfBridge.padTop = contentPadTop();
            ConfBridge.padBottom = pagePadBottom();
            java.util.ArrayList<CBlock> bs = new java.util.ArrayList<CBlock>();
            bs.add(bkGuide());
            bs.add(bkConn());
            if (isIsland()) bs.add(bkLive());
            bs.add(bkNotic());
            bs.add(bkToken());
            bs.add(bkMascot());
            bs.add(bkWd());
            bs.add(bkLook());
            bs.add(bkLang());
            bs.add(bkUpd());
            bs.add(bkFont());
            ConfBridge.blocks = bs.toArray(new CBlock[0]);
            ConfBridge.bump();
        } catch (Throwable t) { android.util.Log.e("Conf", "sync failed", t); }
    }

    // ── 模型工厂：一行／一块，字段全在 HomeConf.kt 的 CItem / CBlock 上 ──
    static CItem cLead(String t) { CItem i = new CItem(); i.kind = CItem.LEAD; i.t = t; return i; }
    static CItem cNote(String t) { CItem i = new CItem(); i.kind = CItem.NOTE; i.t = t; return i; }
    static CItem cVal(String t) { CItem i = new CItem(); i.kind = CItem.VAL; i.t = t; return i; }
    static CItem cLink(String t) { CItem i = new CItem(); i.kind = CItem.VAL; i.t = t; i.link = true; return i; }
    static CItem cLine(String id, String t, String d) {
        CItem i = new CItem(); i.kind = CItem.LINE; i.id = id; i.t = t; i.d = d == null ? "" : d; return i;
    }
    static CItem cSw(String id, String t, String d, boolean on) {
        CItem i = new CItem(); i.kind = CItem.SW; i.id = id; i.t = t; i.d = d; i.on = on; return i;
    }
    /** 灰着的开关：点整行给一句提示（岛块工具不足两个时） */
    static CItem cSwOff(String id, String t, String d, boolean on) {
        CItem i = cSw(id, t, d, on); i.en = false; return i;
    }
    static CItem cBtn(String id, String t, String d) {
        CItem i = new CItem(); i.kind = CItem.BTN; i.id = id; i.t = t; i.d = d; return i;
    }
    static CItem cBtnHot(String id, String t, String d) { CItem i = cBtn(id, t, d); i.hot = true; return i; }
    static CItem cAct(String id, String t, String d) {
        CItem i = new CItem(); i.kind = CItem.ACT; i.id = id; i.t = t; i.d = d; return i;
    }
    static CItem cSl(String id, String t, String d, int min, int max, int step, int cur, String unit) {
        CItem i = new CItem(); i.kind = CItem.SL; i.id = id; i.t = t; i.d = d;
        i.min = min; i.max = max; i.step = step; i.v = cur; i.unit = unit; return i;
    }
    static CItem cPk(String id, String t, String d, String[] opts, int sel) {
        CItem i = new CItem(); i.kind = CItem.PK; i.id = id; i.t = t; i.d = d; i.opts = opts; i.sel = sel; return i;
    }
    static CItem cCard(CItem... kids) {
        CItem i = new CItem(); i.kind = CItem.CARD; i.kids = kids.length == 0 ? NO_ITEMS : kids; return i;
    }
    static final CItem[] NO_ITEMS = new CItem[0];

    static CBlock cSec(String t, CItem... its) {
        CBlock b = new CBlock(); b.kind = CBlock.SEC; b.t = t; b.items = its; return b;
    }
    static CBlock cFold(String key, String t, String state, boolean hot, String sub, CItem... its) {
        CBlock b = new CBlock(); b.kind = CBlock.FOLD; b.key = key; b.t = t; b.state = state;
        b.hot = hot; b.sub = sub; b.items = its; return b;
    }
    static CBlock cFoldSw(String key, String t, String sub, boolean on, CItem[] its, CBlock... kids) {
        CBlock b = new CBlock(); b.kind = CBlock.FOLDSW; b.key = key; b.t = t; b.sub = sub; b.on = on;
        b.items = its == null ? NO_ITEMS : its; b.kids = kids.length == 0 ? NO_BLOCKS : kids; return b;
    }
    static CBlock cGroup(boolean dim, CItem[] its, CBlock... kids) {
        CBlock b = new CBlock(); b.kind = CBlock.GROUP; b.dim = dim;
        b.items = its == null ? NO_ITEMS : its; b.kids = kids.length == 0 ? NO_BLOCKS : kids; return b;
    }
    static final CBlock[] NO_BLOCKS = new CBlock[0];


    // ── 逐块 ──
    CBlock bkGuide() {
        return cSec(Words.CF_SEC_GUIDE, cLine("guide", Words.CF_GUIDE_T, guideSub()));
    }

    CBlock bkConn() {
        return cSec(Words.CF_SEC_CONN,
                cLead(Words.CF_CONN_LEAD),
                cBtn("copy_hname", Words.CF_BTN_HNAME, Words.CF_HINT_HNAME),
                cBtn("copy_hvalue", Words.CF_BTN_HVALUE, Words.CF_HINT_HVALUE),
                cBtn("copy_url", Words.CF_BTN_URL, Words.CF_HINT_URL));
    }

    CBlock bkNotic() {
        return cFold("notic", Words.CF_SEC_NOTI, notiStateText(),
                Notifier.keepOnline(this) || Notifier.keepWd(this), Words.CF_FOLD_SUB_NOTI,
                cLine("noti_sys", Words.CF_NOTI_OPEN_T, Words.CF_NOTI_OPEN_D),
                cSw("noti_online", Words.CF_SW_ONLINE_T, Words.CF_SW_ONLINE_D, Notifier.keepOnline(this)),
                cSw("noti_wdn", Words.CF_SW_WDN_T, Words.CF_SW_WDN_D, Notifier.keepWd(this)),
                cSw("vib", Words.CF_SW_VIB_T, Words.CF_SW_VIB_D, McpServer.vibrateThroughSilent(this)),
                cNote(Words.CF_NOTI_NOTE));
    }

    CBlock bkToken() {
        return cFold("token", Words.CF_SEC_TOKEN, Words.CF_FOLD_PORT_FMT + McpServer.getPort(this), true,
                Words.CF_FOLD_SUB_TOKEN,
                cNote(Words.CF_TOKEN_WHAT),
                cNote(Words.CF_TOKEN_HOW),
                cBtn("token_new", Words.CF_BTN_TOKEN_NEW, Words.CF_HINT_TOKEN_NEW),
                cBtn("hname_set", Words.CF_BTN_HNAME_SET, Words.CF_HINT_HNAME_SET),
                cNote(Words.CF_LINK_WHAT),
                cBtn("port_new", Words.CF_BTN_PORT_NEW, Words.CF_HINT_PORT_NEW),
                cCard(cVal(Words.CF_ADDR_LINE + logTime()),
                        cLink(fullUrl()),
                        cVal(Words.CF_ADDR_HNAME + McpServer.getHeaderName(this))));
    }

    CBlock bkMascot() {
        final boolean min = Mascot.minimal(this);
        java.util.ArrayList<CItem> v = new java.util.ArrayList<CItem>();
        v.add(cSw("ms_on", Words.CF_SW_MASCOT_T, Words.CF_SW_MASCOT_D, Mascot.isOn(this)));
        v.add(cSw("ms_min", Words.CF_SW_MINIMAL_T, Words.CF_SW_MINIMAL_D, min));
        if (!min) {
            v.add(cLine("ms_img", Words.CF_ITEM_MASCOT_IMG, Words.CF_ITEM_MASCOT_IMG_D));
            v.add(cSl("ms_alpha", Words.CF_MASCOT_ALPHA_T, Words.CF_MASCOT_ALPHA_D,
                    20, 100, 5, Math.round(Mascot.alpha(this) * 100), "%"));
            v.add(cLine("ms_pos", Words.CF_MASCOT_POS_T, posDescText()));
            v.add(cLine("ms_hide", Words.CF_HIDE_T, hideDescText()));
            v.add(cSw("ms_vert", Words.CF_SW_MASCOT_VERT_T, Words.CF_SW_MASCOT_VERT_D, Mascot.vertPref(this)));
            v.add(cSw("ms_mirror", Words.CF_SW_MASCOT_MIRROR_T, Words.CF_SW_MASCOT_MIRROR_D, Mascot.mirror(this)));
        }
        v.add(cLine("ms_pkgs", Words.CF_HIDE_PKGS_T, hidePkgsDescText()));
        v.add(cNote(Words.CF_MOT_HEAD));
        v.add(cSw("mot_en", Words.CF_MOT_T, Words.CF_MOT_D, Morph.enabled(this)));
        v.add(cPk("mot_feel", Words.CF_FEEL_T, feelDescText(), Morph.PRESET_NAMES, Morph.preset(this)));
        v.add(cPk("mot_curve", Words.CF_CURVE_T, curveDescText(), CURVE_LABELS, curveSel()));
        v.add(cSl("mot_dur", Words.CF_MOT_DUR_T, Words.CF_MOT_DUR_D,
                150, 900, 10, Morph.dur(this), " ms"));
        v.add(cSl("mot_maxw", Words.CF_MOT_MAXW_T, Words.CF_MOT_MAXW_D,
                100, 260, 5, Morph.maxWdp(this), " dp"));
        v.add(cSl("mot_maxh", Words.CF_MOT_MAXH_T, Words.CF_MOT_MAXH_D,
                40, 140, 2, Morph.maxHdp(this), " dp"));
        v.add(cNote(Words.CF_BAR_HEAD));
        v.add(cSl("bar_thick", Words.CF_BAR_THICK_T, Words.CF_BAR_THICK_D,
                3, 16, 1, Morph.barThickDp(this), " dp"));
        v.add(cSl("bar_len", Words.CF_BAR_LEN_T, Words.CF_BAR_LEN_D,
                40, 96, 2, Morph.barLenDp(this), " dp"));
        v.add(cSl("bar_r", Words.CF_BAR_R_T, Words.CF_BAR_R_D,
                0, 24, 1, Morph.barRadiusDp(this), " dp"));
        v.add(cSl("bar_a", Words.CF_BAR_A_T, Words.CF_BAR_A_D,
                20, 100, 5, Morph.barAlpha(this), "%"));
        v.add(cSl("bub_a", Words.CF_BUB_A_T, Words.CF_BUB_A_D,
                20, 100, 5, Morph.bubAlpha(this), "%"));
        v.add(cBtn("mot_def", Words.CF_MOT_DEF_T, Words.CF_MOT_DEF_D));
        v.add(cBtn("mot_play", Words.CF_MOT_PLAY_T, Words.CF_MOT_PLAY_D));
        CBlock b = cFold("mascot", Words.CF_SEC_MASCOT, min ? Words.CF_FOLD_ON : Words.CF_FOLD_OFF, min,
                Words.CF_FOLD_SUB_MASCOT, v.toArray(new CItem[0]));
        return b;
    }

    CBlock bkWd() {
        boolean on = A11yWatchdog.isOn(this);
        return cFold("wd", Words.CF_FOLD_WD, on ? Words.CF_FOLD_ON : Words.CF_FOLD_OFF, on, Words.CF_FOLD_SUB_WD,
                cSw("wd_on", Words.CF_SW_WD_T, Words.CF_SW_WD_D, on),
                cVal(A11yWatchdog.statusLine(this)),
                cLine("wd_check", Words.CF_ITEM_WD_CHECK, Words.CF_ITEM_WD_CHECK_D),
                cNote(Words.CF_A11Y_LINK_LEAD),
                cBtn("a11y_fix", Words.MA_BTN_A11Y_FIX, Words.MA_BTN_A11Y_FIX_D),
                cSw("boot_on", Words.CF_SW_BOOT_T, Words.CF_SW_BOOT_D, BootReceiver.isOn(this)),
                cLine("boot_goto", Words.CF_BOOT_GOTO_T, Words.CF_BOOT_GOTO_D),
                cVal(Words.MEM_LINE_PREFIX + MemGuard.statusLine(this)));
    }

    CBlock bkLook() {
        boolean night = nightActive();
        String state = night ? Words.CF_FOLD_NIGHT + (blackOn() ? Words.CF_FOLD_BLACK : "") : Words.CF_FOLD_LIGHT;
        CItem blk = cSw("black", Words.CF_BLACK_T, night ? Words.CF_BLACK_D_ON : Words.CF_BLACK_D_OFF, blackOn());
        blk.en = night;
        return cFold("look", Words.CF_SEC_LOOK, state, night, Words.CF_FOLD_SUB_LOOK,
                cPk("theme", "", "", new String[]{Words.CF_THEME_SYS, Words.CF_THEME_LIGHT, Words.CF_THEME_DARK},
                        themeMode()),
                blk);
    }

    /** 语言胶囊（2026-12-04）：标题两行并写、不随语言变；选中立刻换字并重载界面 */
    CBlock bkLang() {
        return cSec(Words.CF_LANG_T,
                cPk("lang", "", Words.CF_LANG_D, Words.CF_LANG_OPTS, Lang.en() ? 1 : 0));
    }

    CBlock bkUpd() {
        return cFold("upd", Words.UPD_SEC, updTagText(), false, Words.CF_FOLD_SUB_UPD,
                cSw("upd_on", Words.UPD_SW_T, Words.UPD_SW_D, UpdateCheck.on(this)),
                cLine("upd_now", Words.UPD_NOW_T, Words.UPD_NOW_D),
                cLine("upd_api", Words.UPD_API_T,
                        String.format(java.util.Locale.ROOT, Words.UPD_API_D_FMT, UpdateCheck.endpoint(this))),
                updCard());
    }

    /** 更新状态卡：四行各占一行 ＋ 复制键（有线上地址才出）＋ 清除记录 */
    CItem updCard() {
        String ug = UpdateCheck.infoTag(this), uu = UpdateCheck.infoUrl(this);
        try {
            if (ug != null && ug.length() > 0
                    && UpdateCheck.cmp(UpdateCheck.parseVer(ug), UpdateCheck.parseVer(UpdateCheck.localVer(this))) <= 0) {
                UpdateCheck.clearInfo(this);
                ug = ""; uu = "";
            }
        } catch (Throwable t) { }
        boolean hasIp = ug != null && ug.length() > 0 && uu != null && uu.length() > 0;
        String lv = UpdateCheck.localVer(this);
        java.util.ArrayList<CItem> v = new java.util.ArrayList<CItem>();
        v.add(cVal(String.format(java.util.Locale.ROOT, Words.UPD_LAST_FMT, updWhenText())));
        v.add(cVal(String.format(java.util.Locale.ROOT, Words.UPD_SEEN_FMT, updSeenText())));
        v.add(cVal(hasIp ? String.format(java.util.Locale.ROOT, Words.UPD_ADDR_VER_FMT, lv, stripV(ug))
                : String.format(java.util.Locale.ROOT, Words.UPD_ADDR_NONE_FMT, lv)));
        if (hasIp) {
            v.add(cVal(uu));
            v.add(cBtnHot("upd_copy", Words.UPD_COPY_T, ""));
        }
        v.add(cAct("upd_clr", Words.UPD_CLR_T, Words.UPD_CLR_D));
        return cCard(v.toArray(new CItem[0]));
    }

    CBlock bkFont() {
        boolean any = Fonts.anyInstalled(this);
        return cFold("font", Words.CF_SEC_FONT, any ? Words.CF_FOLD_ON : Words.CF_FOLD_OFF, any,
                Words.CF_FOLD_SUB_FONT,
                cVal(Fonts.status(this)),
                cNote(Words.CF_FONT_LEAD),
                cBtn("font_lib", Words.CF_LIB_OPEN, Words.CF_LIB_OPEN_D));
    }
    /** 岛包专属：安卓实况通知（只在白名单包名成立，主包与副包不显示） */
    CBlock bkLive() {
        final boolean keep = Notifier.keepIdle(this);
        final boolean live = Notifier.liveEnabled(this);
        // 两级闸：总开关关＝下面全灰；总开关开着但「空闲后不继续展示」＝除这一行本身外全灰。
        // 原来只有后者、且只罩子分组，所以「空闲后是否继续展示」和「最后一条持续时间」永远亮着。
        final boolean allButKeep = !live;
        final boolean rest = !live || !keep;
        final int tools = Notifier.toolCount(this);
        final String tick = String.format(java.util.Locale.ROOT, Words.CF_LIVE_SEC_FMT,
                Notifier.tickMs(this) / 1000f);

        java.util.ArrayList<CItem> g = new java.util.ArrayList<CItem>();
        g.add(cSw("lv_black", Words.LV_BLACK_T, Words.LV_BLACK_D, Notifier.blackIdle(this)));
        g.add(cLine("lv_idle", Words.LV_IDLE_T, Notifier.idleSec(this) + Words.LV_SEC_UNIT));
        if (tools >= 2) {
            g.add(cLine("lv_rot", Words.LV_ROT_T, Notifier.rotSec(this) + Words.LV_SEC_UNIT));
            g.add(cSw("lv_rand", Words.LV_RAND_T, Words.LV_RAND_D, Notifier.rotRand(this)));
        } else {
            g.add(cLine("lv_rot", Words.LV_ROT_T, Words.LV_NEED2));
            g.add(cSwOff("lv_rand", Words.LV_RAND_T, Words.LV_NEED2, Notifier.rotRand(this)));
        }

        CItem keepRow = cSw("lv_keep", Words.LV_KEEP_T, Words.LV_KEEP_D, keep);
        keepRow.dim = allButKeep;
        CItem lastRow = cLine("lv_last", Words.LV_LAST_T, Notifier.lastSec(this) + Words.LV_SEC_UNIT);
        lastRow.dim = rest;
        CBlock out = cFoldSw("live", Words.LV_SEC_TITLE, Words.LV_SEC_SUB, live,
                new CItem[]{
                        cNote(Words.LV_LEAD),
                        keepRow,
                        lastRow
                },
                cGroup(rest, g.toArray(new CItem[0]),
                        cFoldSw("lv_cpu", Words.LV_CPU_T,
                                Notifier.cpuOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.cpuOn(this),
                                new CItem[]{ cNote(Words.LV_CPU_D), cLine("lv_tick", Words.LV_TICK_T, tick) }),
                        cFoldSw("lv_ctemp", Words.LV_CTEMP_T,
                                Notifier.ctempOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.ctempOn(this),
                                new CItem[]{ cNote(Words.LV_CTEMP_D), cLine("lv_tick", Words.LV_TICK_T, tick) }),
                        cFoldSw("lv_gpu", Words.LV_GPU_T,
                                Notifier.gpuOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.gpuOn(this),
                                new CItem[]{ cNote(Words.LV_GPU_D), cLine("lv_tick", Words.LV_TICK_T, tick) }),
                        cFoldSw("lv_mem", Words.LV_MEM_T,
                                Notifier.memOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.memOn(this),
                                new CItem[]{ cNote(Words.LV_MEM_D), cLine("lv_tick", Words.LV_TICK_T, tick) }),
                        cFoldSw("lv_cd", Words.LV_CD_T,
                                Notifier.cdOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.cdOn(this),
                                new CItem[]{
                                        cNote(Words.LV_CD_D),
                                        cLine("lv_cd_body", Words.LV_CD_BODY_T, Notifier.cdTexts(this).length() == 0
                                                ? Words.CF_WIDGET_UNSET : cdDesc()),
                                        cLine("lv_cd_n", Words.LV_CD_N_T, Notifier.cdN(this) + Words.CF_LIVE_N2),
                                        cLine("lv_cd_sec", Words.LV_CD_SEC_T,
                                                Notifier.cdSec(this) + Words.LV_SEC_UNIT)
                                }),
                        cFoldSw("lv_power", Words.LV_POWER_T,
                                Notifier.powerOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.powerOn(this),
                                new CItem[]{
                                        cNote(Words.LV_POWER_D),
                                        cLine("lv_power_sec", Words.LV_POWER_SEC_T,
                                                String.format(java.util.Locale.ROOT, Words.CF_LIVE_SEC_FMT,
                                                        Notifier.powerMs(this) / 1000f))
                                }),
                        cFoldSw("lv_text", Words.LV_TEXT_T,
                                Notifier.textOn(this) ? Words.LV_ON : Words.LV_OFF, Notifier.textOn(this),
                                new CItem[]{
                                        cNote(Words.LV_TEXT_D),
                                        cLine("lv_text_body", Words.LV_TEXT_BODY_T,
                                                Notifier.widgetTexts(this).length() == 0
                                                        ? Words.CF_WIDGET_UNSET : textLinesDesc()),
                                        cLine("lv_text_n", Words.LV_TEXT_N_T,
                                                Notifier.textN(this) + Words.CF_LIVE_N2),
                                        cLine("lv_text_sec", Words.LV_TEXT_SEC_T,
                                                Notifier.textSec(this) + Words.LV_SEC_UNIT),
                                        tools >= 2
                                                ? cSw("lv_trand", Words.LV_TEXT_RAND_T, Words.LV_TEXT_RAND_D,
                                                Notifier.textRand(this))
                                                : cSwOff("lv_trand", Words.LV_TEXT_RAND_T, Words.LV_TEXT_RAND_D,
                                                Notifier.textRand(this))
                                })
                ));
        return out;
    }

    // ── 动作分诊：id 是哪一行，what 是哪种动作 ──
    void confFire(String id, int what, int v) {
        if (id == null || id.length() == 0) return;
        switch (what) {
            case ConfBridge.SL: confSlide(id, v); return;
            case ConfBridge.SL_END: syncConf(); return;
            case ConfBridge.SW: confSw(id, v != 0); return;
            case ConfBridge.PK: confPick(id, v); return;
            default: break;
        }
        if ("guide".equals(id)) { app.kt.SplashActivity.openRewalk(this); return; }
        if ("copy_hname".equals(id)) { copyHName(); return; }
        if ("copy_hvalue".equals(id)) { copyHValue(); return; }
        if ("copy_url".equals(id) || "addr".equals(id)) { copyUrl(); return; }
        if ("noti_sys".equals(id)) { openAppNotiSettings(); return; }
        if ("token_new".equals(id)) { confirmRegenToken(); return; }
        if ("hname_set".equals(id)) { askHeaderName(); return; }
        if ("port_new".equals(id)) { askPort(); return; }
        if ("ms_img".equals(id)) { pickMascotImage(); return; }
        if ("ms_pos".equals(id)) { cyclePos(); return; }
        if ("ms_hide".equals(id)) { cycleHideMode(); return; }
        if ("ms_pkgs".equals(id)) { AppPickActivity.open(this); return; }
        if ("wd_check".equals(id)) { wdCheckNow(); return; }
        if ("a11y_fix".equals(id)) { fixA11y(); return; }
        if ("boot_goto".equals(id)) {
            if (!BootReceiver.openAutoStart(this)) toast(Words.CF_BOOT_GOTO_FAIL);
            return;
        }
        if ("upd_now".equals(id)) { checkUpdateManual(); return; }
        if ("upd_api".equals(id)) { askUpdApi(); return; }
        if ("upd_copy".equals(id)) { copyUpdUrl(); return; }
        if ("upd_clr".equals(id)) { clearUpdRecords(); return; }
        if ("font_lib".equals(id)) { FontActivity.open(this); return; }
        if ("mot_def".equals(id)) {
            Morph.applyDefaults(this);
            Mascot.morphReload();
            syncConf();
            confFlash(Words.CF_MOT_DEF_OK);
            refresh();
            return;
        }
        if ("mot_play".equals(id)) {
            if (!Mascot.minimal(this)) { toast(Words.CF_MOT_PLAY_NO); return; }
            Mascot.morphPlay();
            return;
        }
        // ── 岛块：数值都走整数输入框，填完重推一遍模型 ──
        if ("lv_last".equals(id)) {
            askInt(Words.LV_LAST_T, Words.LV_LAST_D, Notifier.lastSec(this), 1, 3600, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setLastSec(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_idle".equals(id)) {
            askInt(Words.LV_IDLE_T, Words.LV_IDLE_D, Notifier.idleSec(this), 1, 600, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setIdleSec(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_rot".equals(id)) {
            if (Notifier.toolCount(this) < 2) { toast(Words.LV_NEED2); return; }
            askInt(Words.LV_ROT_T, Words.LV_ROT_D, Notifier.rotSec(this), 5, 600, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setRotSec(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_tick".equals(id)) { askTickSec(); return; }
        if ("lv_cd_body".equals(id)) { askCdTexts(); return; }
        if ("lv_cd_n".equals(id)) {
            askInt(Words.LV_CD_N_T, Words.LV_CD_N_D, Notifier.cdN(this), 1, 20, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setCdN(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_cd_sec".equals(id)) {
            askInt(Words.LV_CD_SEC_T, Words.LV_CD_SEC_D, Notifier.cdSec(this), 1, 600, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setCdSec(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_power_sec".equals(id)) { askPowerSec(); return; }
        if ("lv_text_body".equals(id)) { askWidgetTexts(); return; }
        if ("lv_text_n".equals(id)) {
            askInt(Words.LV_TEXT_N_T, Words.LV_TEXT_N_D, Notifier.textN(this), 1, 20, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setTextN(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_text_sec".equals(id)) {
            askInt(Words.LV_TEXT_SEC_T, Words.LV_TEXT_SEC_D, Notifier.textSec(this), 1, 600, new NotifierIntCB() {
                public void onValue(int x) { Notifier.setTextSec(MainActivity.this, x); }
            });
            return;
        }
        if ("lv_rand".equals(id) || "lv_trand".equals(id)) {
            if (Notifier.toolCount(this) < 2) toast(Words.LV_NEED2);
        }
    }

    void confSw(String id, boolean v) {
        if ("vib".equals(id)) {
            McpServer.setVibrateThroughSilent(this, v);
            toast(v ? Words.CF_MSG_VIB_ON : Words.CF_MSG_VIB_OFF);
        } else if ("noti_online".equals(id)) {
            Notifier.setKeepOnline(this, v);
            syncConf();
            confFlash(v ? Words.CF_MSG_ONLINE_ON : Words.CF_MSG_ONLINE_OFF);
            return;
        } else if ("noti_wdn".equals(id)) {
            Notifier.setKeepWd(this, v);
            syncConf();
            confFlash(v ? Words.CF_MSG_WDN_ON : Words.CF_MSG_WDN_OFF);
            return;
        } else if ("ms_on".equals(id)) {
            Mascot.setOn(this, v);
            toast(v ? Words.CF_MSG_MASCOT_ON : Words.CF_MSG_MASCOT_OFF);
        } else if ("ms_min".equals(id)) {
            Mascot.setMinimal(this, v);
            toast(v ? Words.CF_MSG_MINIMAL_ON : Words.CF_MSG_MINIMAL_OFF);
        } else if ("ms_vert".equals(id)) {
            Mascot.setVert(this, v);
            toast(v ? Words.CF_MSG_MASCOT_VERT_ON : Words.CF_MSG_MASCOT_VERT_OFF);
            Mascot.preview(Words.CF_MASCOT_POS_T + "：" + Words.CF_MASCOT_POS_NAMES[Mascot.posMode(this)]);
        } else if ("ms_mirror".equals(id)) {
            Mascot.setMirror(this, v);
            toast(v ? Words.CF_MSG_MASCOT_MIRROR_ON : Words.CF_MSG_MASCOT_MIRROR_OFF);
        } else if ("mot_en".equals(id)) {
            Morph.setEnabled(this, v);
            Mascot.logLine(this, Words.CF_MOT_LOG_OFF + (v ? Words.CF_MOT_LOG_ON : Words.CF_MOT_LOG_OFFV));
            toast(v ? Words.CF_MOT_ON : Words.CF_MOT_OFF);
        } else if ("wd_on".equals(id)) {
            A11yWatchdog.setOn(this, v);
            toast(v ? Words.CF_MSG_WD_ON : Words.CF_MSG_WD_OFF);
            refresh();
        } else if ("boot_on".equals(id)) {
            BootReceiver.setOn(this, v);
            toast(v ? Words.CF_MSG_BOOT_ON : Words.CF_MSG_BOOT_OFF);
            refresh();
        } else if ("black".equals(id)) {
            setBlack(v);
            return;
        } else if ("upd_on".equals(id)) {
            UpdateCheck.setOn(this, v);
            toast(v ? Words.UPD_MSG_ON : Words.UPD_MSG_OFF);
        } else if ("live".equals(id)) {
            Notifier.setLiveEnabled(this, v);
            toast(v ? Words.LV_SET_ON : Words.LV_SET_OFF);
        } else if ("lv_keep".equals(id)) {
            Notifier.setKeepIdle(this, v);
        } else if ("lv_black".equals(id)) {
            Notifier.setBlackIdle(this, v);
        } else if ("lv_rand".equals(id)) {
            Notifier.setRotRand(this, v);
        } else if ("lv_cpu".equals(id)) {
            Notifier.setCpuOn(this, v);
        } else if ("lv_ctemp".equals(id)) {
            Notifier.setCtempOn(this, v);
        } else if ("lv_gpu".equals(id)) {
            Notifier.setGpuOn(this, v);
        } else if ("lv_mem".equals(id)) {
            Notifier.setMemOn(this, v);
        } else if ("lv_cd".equals(id)) {
            Notifier.setCdOn(this, v);
        } else if ("lv_power".equals(id)) {
            Notifier.setPowerOn(this, v);
        } else if ("lv_text".equals(id)) {
            Notifier.setTextOn(this, v);
        } else if ("lv_trand".equals(id)) {
            Notifier.setTextRand(this, v);
        }
        syncConf();
    }

    void confPick(String id, int i) {
        if ("theme".equals(id)) { setThemeMode(i); return; }
        if ("lang".equals(id)) {   // 2026-12-04：文案在模型与 Compose 里各存一份，换语言只能整棵重建
            String want = (i == 1) ? Lang.EN : Lang.ZH;
            if (want.equals(Lang.code())) { syncConf(); return; }
            Lang.set(this, want);
            ui.postDelayed(new Runnable() { public void run() { recreate(); } }, 120L);
            return;
        }
        if ("mot_feel".equals(id)) {
            if (Morph.preset(this) == i) return;
            Morph.applyPreset(this, i);
            morphChanged(true, "\u624b\u611f\u2192" + Morph.PRESET_NAMES[i],
                    "\u624b\u611f\uff1a" + Morph.PRESET_NAMES[i] + " \u00b7 " + Morph.dur(this) + "ms");
            return;
        }
        if ("mot_curve".equals(id)) {
            if (i < 0 || i >= CURVE_ORDER.length) return;
            int e = CURVE_ORDER[i];
            if (Morph.easeMode(this) == e) return;
            Morph.si(this, Morph.K_EASE, e);
            morphChanged(false, "\u66f2\u7ebf\u2192" + Morph.EASE_NAMES[e], "\u66f2\u7ebf\uff1a" + Morph.EASE_NAMES[e]);
            return;
        }
        syncConf();
    }

    /** 拖滑杆：只写值＋让形象重载，不重推模型（手指抬起那一下再推） */
    void confSlide(String id, int v) {
        if ("ms_alpha".equals(id)) { Mascot.setAlpha(this, v / 100f); return; }
        if ("mot_dur".equals(id)) {
            Morph.si(this, Morph.K_DUR, v);
            Morph.markCustom(this);
            Mascot.morphReload();
            return;
        }
        if ("mot_maxw".equals(id)) Morph.si(this, Morph.K_MAXW, v);
        else if ("mot_maxh".equals(id)) Morph.si(this, Morph.K_MAXH, v);
        else if ("bar_thick".equals(id)) Morph.si(this, Morph.K_BAR_THICK, v);
        else if ("bar_len".equals(id)) Morph.si(this, Morph.K_BAR_LEN, v);
        else if ("bar_r".equals(id)) Morph.si(this, Morph.K_BAR_R, v);
        else if ("bar_a".equals(id)) Morph.si(this, Morph.K_BAR_ALPHA, v);
        else if ("bub_a".equals(id)) Morph.si(this, Morph.K_BUB_ALPHA, v);
        else return;
        Mascot.morphReload();
    }

    /** 曲线四档：id 序 → 真实档位号（匀速／先快／先慢／过冲） */
    static final int[] CURVE_ORDER = {0, 1, 3, 2};
    static final String[] CURVE_LABELS = {Words.CF_CURVE_1, Words.CF_CURVE_2, Words.CF_CURVE_3, Words.CF_CURVE_4};

    int curveSel() {
        int now = Morph.easeMode(this);
        for (int i = 0; i < CURVE_ORDER.length; i++) if (CURVE_ORDER[i] == now) return i;
        return -1;
    }

    // ── 12-03：这几个原来直接写 TextView，现在一律重推模型 ──
    void rebuildConfUi() { syncConf(); }
    void confFlash(String s) {
        ConfBridge.say(s);
        try { Mascot.logLine(this, "conf: 屏上反馈=" + s); } catch (Throwable t) { }
    }
    void refreshUpdState() { try { if (tab == 1) syncConf(); } catch (Throwable t) { } }
    void refreshFontState() { try { if (tab == 1) syncConf(); } catch (Throwable t) { } }
    void cyclePos() {
        int next = (Mascot.posMode(this) + 1) % Words.CF_MASCOT_POS_NAMES.length;
        Mascot.setPosMode(this, next);
        toast(String.format(java.util.Locale.ROOT, Words.CF_MSG_MASCOT_POS_FMT, Words.CF_MASCOT_POS_NAMES[next]));
        Mascot.preview(Words.CF_MASCOT_POS_T + "：" + Words.CF_MASCOT_POS_NAMES[Mascot.posMode(this)]);
        syncConf();
    }
    void cycleHideMode() {
        int next = (Mascot.hideMode(this) + 1) % Mascot.HIDE_MODE_NAMES.length;
        Mascot.setHideMode(this, next);
        toast(String.format(java.util.Locale.ROOT, Words.CF_MSG_HIDE_MODE_FMT, Mascot.hideModeName(next)));
        syncConf();
    }
    /** 手感那行小字：说体感；自定义时明说会覆盖 */
    String feelDescText() {
        int p = Morph.preset(this);
        if (p < 0) return Words.CF_FEEL_CUS;
        return (p >= 0 && p < Words.CF_FEEL_D.length) ? Words.CF_FEEL_D[p] : Words.CF_FEEL_D[1];
    }
    /** 曲线那行小字 */
    String curveDescText() {
        int e = Morph.easeMode(this);
        return (e >= 0 && e < Words.CF_CURVE_D.length) ? Words.CF_CURVE_D[e] : Words.CF_CURVE_CUS;
    }
    /** 通知块母标题右侧那句：现在常驻几条。 */
    String notiStateText() {
        boolean a = Notifier.keepOnline(this), b = Notifier.keepWd(this);
        if (a && b) return Words.CF_NOTI_ST_BOTH;
        if (a) return Words.CF_NOTI_ST_ONLINE;
        if (b) return Words.CF_NOTI_ST_WD;
        return Words.CF_NOTI_ST_NONE;
    }










    /** 清掉「上次检查／上次提示的版本／上次用的源」（含验收侧那份），界面立刻跟着变。 */
    void clearUpdRecords() {
        UpdateCheck.clearRecords(this);
        refreshUpdState();
        toast(Words.UPD_CLR_OK);
    }


    // 12-03：导航条参数组／蒙版滑杆／动效滑杆三套随旧底栏一起删（配置页那几根早没了）

    /** 玻璃条明暗跟主题走：浅色＝白玻璃 / 深色＝烟灰 / 极夜＝近黑（黑底上高光收弱） */
    int glassTheme() { if (!nightActive()) return 0; return blackOn() ? 2 : 1; }


    // ───────── 高级页（12-03 Compose 重绘：画面在 kt/HomeAdv.kt，这里只推模型与动作）─────────
    // 试验板块整块已丢，这一页只剩构建环境与日志两块。
    ComposeView cAdvHome;

    void buildAdv() {
        cAdvHome = new ComposeView(this);
        try {
            AdvBridge.act = new CAct() {
                public void on(String id, int what, int v) { advFire(id, what, v); }
            };
            AdvBridge.actPoke = new Runnable() { public void run() { Ui.Shot.poke(); } };
            syncAdv();
            AdvBridge.attach(cAdvHome);
            envReplan();          // 首帧字段是空的，盘一遍把内容填上（走 shell，跑在线程里）
            ocrReplan();          // 识图卡同样先盘一遍（模型齐不齐、哪档在跑）
        } catch (Throwable t) { android.util.Log.e("Adv", "compose build failed", t); }
        pageAdv.addView(cAdvHome, new LinearLayout.LayoutParams(-1, -1));
    }
    /** ★66：气泡方向那一行的说明（含"当前："，供就地更新）。 */
    String posDescText() {
        return Words.CF_MASCOT_POS_D + Words.CF_CUR + Words.CF_MASCOT_POS_NAMES[Mascot.posMode(this)];
    }

    // ★93.5：极简模式不再靠「置灰」——极简开着＝换一整套设置项（buildConf 里直接不建形象那几行），
    //   所以 87 的 applyMinimalGray 与 88.8 的 morphManual 随 UI 一起退场（参数与能力一个没删）。







    /** 时长滑杆改了 ⇒ 手感成「自定义」：那排单选不许再显示着"标准"说谎，小字也跟着改。 */



    /** ★93.5：换手感／曲线之后——写日志、刷新小字；极简开着就当场播一遍（不用再滚到底点「播一遍」）。 */
    void morphChanged(boolean rebuild, String what, String flash) {
        try {
            Mascot.logLine(this, "conf: " + what + "（时长=" + Morph.dur(this) + "ms 曲线=" + Morph.EASE_NAMES[Morph.easeMode(this)]
                    + " 手感=" + Morph.presetName(this) + "）");
        } catch (Throwable t) { }
        Mascot.morphReload();
        if (rebuild) syncConf(); else ConfBridge.bump();
        if (Mascot.minimal(this)) {
            confFlash(flash);
            ui.postDelayed(new Runnable() { public void run() { Mascot.morphPlay(); } }, rebuild ? 420 : 260);
        } else {
            confFlash(flash + Words.CF_MOT_NO_MIN);
        }
    }

    /** ★88：改自定义贝塞尔的某一段（0~3），并自动切到「自定义贝塞尔」。 */
    void setBezPart(int idx, int pct) {
        float[] b = Morph.bez(this);
        if (idx >= 0 && idx < 4) b[idx] = pct / 100f;
        Morph.setBez(this, b[0], b[1], b[2], b[3]);
        Morph.si(this, Morph.K_EASE, 4);
        Morph.markCustom(this);
        Mascot.morphReload();
    }




    void setEnabledDeep(View v, boolean en) {
        v.setEnabled(en);
        // ★88.7：绝不碰 clickable——子 View 一旦 clickable=true 又没有自己的 listener，就会把点击吃掉（让位名单点不动的根因）
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) setEnabledDeep(g.getChildAt(i), en);
        }
    }

    String hideDescText() {
        return Words.CF_HIDE_D + Words.CF_CUR + Mascot.hideModeName(Mascot.hideMode(this));
    }

    String hidePkgsDescText() {
        int n = 0;
        try {
            String v = Mascot.hidePkgs(this);
            if (v != null) {
                String[] a = v.split(",");
                for (int i = 0; i < a.length; i++) if (a[i].trim().length() > 0) n++;
            }
        } catch (Throwable t) { }
        return Words.CF_HIDE_PKGS_D + "\n" + String.format(java.util.Locale.ROOT, Words.CF_HIDE_PKGS_COUNT_FMT, n);
    }

    /** ★69.5：隐藏名单＝用户自己填的包名（换客户端不用找人改代码）。 */
    void askHidePkgs(final TextView liveDesc) {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        et.setText(Mascot.hidePkgs(this));
        try { et.setSelection(et.getText().length()); } catch (Throwable t) { }
        reticleDialog(Words.CF_HIDE_PKGS_DLG_T, Words.CF_HIDE_PKGS_DLG_ASK, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                String nm = et.getText() == null ? "" : et.getText().toString().trim();
                Mascot.setHidePkgs(MainActivity.this, nm);
                toast(Words.CF_MSG_HIDE_PKGS_A + Mascot.hidePkgs(MainActivity.this));
                if (liveDesc != null) liveDesc.setText(hidePkgsDescText());
            }
        });
    }
    /** 点一下循环：黑胶囊 → 功耗 → 文字轮播 → 黑胶囊。 */
    // ★135（2026-10-23）· 小工具新版界面辅助（选项式 + 多段轮播）
    String widgetModeShort() {
        int m = Notifier.widgetMode(this);
        if (m == Notifier.WIDGET_POWER) return Words.CF_WIDGET_MODE_POWER;
        if (m == Notifier.WIDGET_TEXT) return Words.CF_WIDGET_MODE_TEXT;
        return Words.CF_WIDGET_MODE_OFF;
    }
    void askWidgetTexts() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(false);
        et.setMinLines(3);
        et.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setText(Notifier.widgetTexts(this));
        try { et.setSelection(et.getText().length()); } catch (Throwable t) { }
        reticleDialog(Words.CF_WIDGET_TEXTS_T, Words.CF_WIDGET_TEXTS_ASK, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                String v = et.getText() == null ? "" : et.getText().toString();
                Notifier.setWidgetTexts(MainActivity.this, v);
                rebuildConfUi();
            }
        });
    }
    void askCdTexts() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(false);
        et.setMinLines(4);
        et.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        et.setText(Notifier.cdTexts(this));
        try { et.setSelection(et.getText().length()); } catch (Throwable t) { }
        reticleDialog(Words.LV_CD_BODY_T, Words.LV_CD_BODY_D, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                String v = et.getText() == null ? "" : et.getText().toString();
                Notifier.setCdTexts(MainActivity.this, v);
                rebuildConfUi();
            }
        });
    }
    void askTickSec() {
        askInt(Words.LV_TICK_T, Words.LV_TICK_D, Notifier.tickMs(this) / 1000, 1, 10, new NotifierIntCB() {
            public void onValue(int v) { Notifier.setTickMs(MainActivity.this, v * 1000); }
        });
    }
    String cdDesc() {
        String[] seg = Notifier.cdLines(this);
        if (seg.length == 0) return Words.CF_WIDGET_UNSET;
        return String.format(java.util.Locale.ROOT, Words.CF_LIVE_LINE_FMT, seg.length, seg[0]);
    }




    // ───────── 通用组件 ─────────
    interface SwitchCB { void onChanged(boolean v); }

    LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }



    View sectionTitle(String s) {
        return Ui.sectionLabel(this, s);
    }


    GlassCard card(boolean clickable) {
        GlassCard c = new GlassCard(this);
        if (clickable) c.pressable();
        return c;
    }






    /** 32 号单：当前应显示的页面对象（用来判断某张旧页是否已被换下去） */
    View curPage() { return (tab == 0) ? pageFunc : (tab == 1 ? pageConf : pageAdv); }

    void showTab(int idx) {
        final boolean noAnim = suppressTabAnim;
        suppressTabAnim = false;
        if (idx != tab) saveScroll();     // 切页前记住当前页滚动位置（主题切换的重建不走这里）
        final int old = tab;
        final View prev = curPage();      // 12-04：改 tab 之前记住旧页
        tab = idx;
        try { getSharedPreferences(PREFS, MODE_PRIVATE).edit().putInt("last_tab", idx).apply(); } catch (Throwable t) { }
        if (idx == 1) ensureConf(); else if (idx == 2) ensureAdv();   // 12-04：按需补建
        final View page = (idx == 0) ? pageFunc : (idx == 1 ? pageConf : pageAdv);

        // —— 12-04：三页常驻 host，切页不再 add／remove ——
        //   原来每次切页 removeView 旧页、addView 新页，ComposeView 一摘一挂就 dispose 组合，
        //   第一次进配置页要重新组合 118ms＋90ms、高级页 82ms＋82ms（framestats 实测）。
        //   现在缺的补挂、旧页淡出后转 INVISIBLE、新页 VISIBLE 并置顶；组合只在 buildRest 那次发生。
        for (int i = 0; i < 3; i++) {
            View v = (i == 0) ? pageFunc : (i == 1 ? pageConf : pageAdv);
            if (v == null) continue;
            try { v.animate().cancel(); } catch (Throwable t) { }
            if (v == page) {
                try { v.setTranslationX(0f); v.setScaleX(1f); v.setScaleY(1f); v.setAlpha(1f); } catch (Throwable t) { }
                if (v.getParent() == null) host.addView(v, new FrameLayout.LayoutParams(-1, -1));
                android.view.ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp != null && (lp.width != -1 || lp.height != -1)) v.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));
            } else if (v != prev) {
                // 12-04 修：非当前页一律藏住。冷启动时这两页还是空容器，上一版在这里把它们全屏挂进 host，
                //   buildRest 一两秒后一填内容就露出来，三页直接叠在屏幕上（用户实拍）。
                try { v.setVisibility(View.INVISIBLE); } catch (Throwable t) { }
            }
        }
        boolean anim = (prev != null) && prev != page && !noAnim && idx != old && host.isLaidOut();
        final boolean firstShow = !uiReady;
        try { page.setVisibility(View.VISIBLE); page.bringToFront(); } catch (Throwable t) { }
        if (anim) {
            Ui.pageOut(prev);
            Ui.pageIn(page, idx > old ? 1 : -1, true);
            page.postDelayed(new Runnable() { public void run() {
                try { if (prev != curPage()) prev.setVisibility(View.INVISIBLE); } catch (Throwable t) { }
            } }, 220);
        } else {
            try {
                page.setAlpha(1f); page.setTranslationY(0f); page.setTranslationX(0f);
                page.setScaleX(1f); page.setScaleY(1f);
            } catch (Throwable t) { }
            if (prev != null && prev != page) { try { prev.setVisibility(View.INVISIBLE); } catch (Throwable t) { } }
        }
        if (anim || firstShow) {
            final android.view.ViewGroup vg = pageColumn(page);
            if (vg != null) {
                Runnable in = new Runnable() {
                    public void run() { if (idx == 1) Ui.confIn(vg); else Ui.stagger(vg); }
                };
                // 12-04：开屏还在播时压住入场动画，交叉收尾后补播（见 pendingInAnim）
                if (coldSplash && veil != null) pendingInAnim = in; else page.postDelayed(in, anim ? 70 : 30);
            }
        }
        if (idx == 1) syncConf();          // 12-03：进配置页重推一遍，状态行不带旧值
        if (idx == 2) advTickStart(); else advTickStop();   // 12-03：高级页的 0.9 秒节拍
        // 29 号单：与玻璃条同步选中档（条自己已经选好了就不重复动画；避免回调打回旋）
        if (navBar != null && navBar.getSelectedIndex() != idx) navBar.setSelectedIndex(idx);
        Ui.Shot.stale();
    }

    void ripple(View v) {
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            if (getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true) && tv.resourceId != 0) {
                v.setForeground(getDrawable(tv.resourceId));
            }
        } catch (Throwable t) { }
    }

    /** 页面里的内容列（ScrollView 的第一个孩子），首屏逐条落位要用。 */
    android.view.ViewGroup pageColumn(View page) {
        try {
            if (page instanceof FrameLayout && ((FrameLayout) page).getChildCount() > 0) {
                View sv = ((FrameLayout) page).getChildAt(0);
                if (sv instanceof android.view.ViewGroup && ((android.view.ViewGroup) sv).getChildCount() > 0) {
                    View col = ((android.view.ViewGroup) sv).getChildAt(0);
                    if (col instanceof android.view.ViewGroup) return (android.view.ViewGroup) col;
                }
            }
        } catch (Throwable t) { }
        return null;
    }

    // ═══════════ 1.1.52：全应用统一的玻璃对话框 ═══════════
    // 面板＝玻璃（Android 12 起叠系统窗后真模糊），主按钮＝墨色实心药丸，次按钮＝纯字，输入框＝淡底圆角。
    // 三套主题同口径：浅色是白玻璃，深色是烟灰玻璃，极夜是近黑玻璃。
    private static final int[] DLG_PANEL  = {0xFFF6F7FA, 0xFF1A1D23, 0xFF0B0C10};  // 面板底（浅 / 深 / 极夜）
    private static final int[] DLG_STROKE = {0x14000000, 0x24FFFFFF, 0x1CFFFFFF};  // 面板描边
    private static final int[] DLG_ACCENT = {0xFF11141A, 0xFFF2F4F8, 0xFFEDF0F5};  // 标题/强调色
    private static final int[] DLG_ON_ACC = {0xFFFFFFFF, 0xFF11141A, 0xFF11141A};  // 实心按钮上的字色
    private static final int[] DLG_INPUT = {0x0D0F1218, 0x1AFFFFFF, 0x16FFFFFF};
    private static final int DLG_RADIUS_DP = 32;

    int dlgTheme() { if (!nightActive()) return 0; return blackOn() ? 2 : 1; }    // 与 glassTheme() 同一口径

    /** 统一对话框：标题 ＋ 正文（都可留空）＋ 可选的自定义视图（如输入框）＋ 取消/确定两颗按钮。 */
    void reticleDialog(String title, String message, View extra, String cancelLabel, String okLabel, final Runnable onOk) {
        try {
            final int t = dlgTheme();
            final android.app.Dialog d = new android.app.Dialog(this);
            try { android.view.Window w = d.getWindow(); if (w != null) w.setDimAmount(0.72f); } catch (Throwable th) { }
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

            LinearLayout box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setPadding(dp(24), dp(22), dp(24), dp(16));
            box.setBackground(new Ui.GlassBg(box, 4, DLG_RADIUS_DP));
            box.setClipToOutline(true);              // 子视图（输入框等）不越出圆角
            box.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(DLG_RADIUS_DP));
                }
            });

            if (title != null && title.length() > 0) {
                TextView tv = txt(title, 17, Ui.ink(this));
                tv.setTypeface(Ui.MED);
                tv.setLetterSpacing(0.01f);
                box.addView(tv, new LinearLayout.LayoutParams(-1, -2));
            }
            if (message != null && message.length() > 0) {
                TextView tv = txt(message, 13, Ui.ink2(this));
                tv.setLineSpacing(dp(3), 1f);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = dp(10);
                box.addView(tv, lp);                 // 提示文案原样保留（一键复制那类提示不动）
            }
            if (extra != null) {
                if (extra instanceof android.widget.EditText) {
                    android.widget.EditText et = (android.widget.EditText) extra;
                    styleDlgInput(et, t);
                    et.requestFocus();            // 49 号单补：一打开就聚焦输入框（否则助手侧 input/paste 找不到焦点框、写不进去）
                }
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.topMargin = dp(14);
                box.addView(extra, lp);              // ★显式 LayoutParams
            }

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
            rowLp.topMargin = dp(20);
            box.addView(row, rowLp);

            if (cancelLabel != null && cancelLabel.length() > 0) {
                TextView c = dlgBtn(cancelLabel, t, false);
                c.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) { try { d.dismiss(); } catch (Throwable x) { } }
                });
                row.addView(c);
            }
            if (okLabel != null && okLabel.length() > 0) {
                TextView o = dlgBtn(okLabel, t, true);
                o.setOnClickListener(new View.OnClickListener() {
                    public void onClick(View v) {
                        try { d.dismiss(); } catch (Throwable x) { }
                        if (onOk != null) onOk.run();
                    }
                });
                LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-2, -2);
                olp.leftMargin = dp(8);
                row.addView(o, olp);
            }

            d.setContentView(box);
            d.setCanceledOnTouchOutside(true);
            Ui.dialogWindow(d, box);
            android.view.Window w = d.getWindow();
            if (w != null) {
                int wpx = getResources().getDisplayMetrics().widthPixels - dp(52);
                if (wpx < dp(240)) wpx = dp(240);
                w.setLayout(wpx, -2);                // 宽＝屏宽-52dp；高＝内容自适应
            }
            d.show();
            Ui.dialogIn(box);
        } catch (Throwable t) { toast(Words.CF_MSG_DLG_ERR + t); }
    }

    /** 对话框按钮：主＝墨色实心药丸＋反色字；次＝纯字。 */
    TextView dlgBtn(String label, int t, boolean primary) {
        TextView b = new TextView(this);
        b.setText(label);
        b.setTextSize(14.5f);
        b.setTypeface(Ui.MED);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(primary ? 24 : 18), dp(12), dp(primary ? 24 : 18), dp(12));
        b.setClickable(true);
        b.setFocusable(true);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(999));
        if (primary) {
            g.setColor(Ui.onFill(this));
            b.setTextColor(Ui.onFillText(this));
        } else {
            g.setColor(0x00000000);
            b.setTextColor(Ui.ink2(this));
        }
        b.setBackground(g);
        Ui.ripple(b);
        return b;
    }

    /** 对话框里的输入框：淡底圆角、主题字色（★功能与校验逻辑一律不动，只换皮）。 */
    void styleDlgInput(android.widget.EditText et, int t) {
        try {
            GradientDrawable g = new GradientDrawable();
            g.setColor(DLG_INPUT[t]);
            g.setCornerRadius(dp(14));
            et.setBackground(g);
            et.setTextColor(Ui.ink(this));
            et.setHintTextColor(Ui.ink3(this));
            et.setPadding(dp(14), dp(12), dp(14), dp(12));
        } catch (Throwable x) { }
    }

    /** 86.6：打开 App＝重新挂手。划掉卡片后系统会把我们这条无障碍摘掉（实测 enabled_accessibility_services
     *  整个键都没了）；这一步把它写回，并如实说成没成。★后台线程做，主线程只负责界面先出来。 */
    void restoreA11yOnOpen() {
        // 12-05 修：这条路原来不看开关——用户在配置页关掉「掉了自动重开」，每次冷启动照样改写系统名单、
        //   再弹一句「无障碍已自动恢复」。开关关着就一步都不做，只在日志留一行。
        if (!A11yWatchdog.isOn(this)) {
            Mascot.logLine(this, "a11y: 看门狗开关是关的 ⇒ 打开即挂手跳过（不改名单、不弹提示）");
            return;
        }
        Thread t = new Thread(new Runnable() {
            public void run() {
                try {
                    // 12-05：系统绑定本来要一两秒（实测 onServiceConnected 在进程起后约 1.9 秒），
                    //   这里先等 3 秒。等到就什么都不做——以前不等，于是每次冷启动都当成掉线，
                    //   白改写一次名单，再弹「已自动恢复」。
                    for (int i = 0; i < 15 && !A11yLink.isConnected(); i++) {
                        try { Thread.sleep(200L); } catch (Throwable x) { }
                    }
                    if (A11yLink.isConnected()) {
                        Mascot.logLine(MainActivity.this, "a11y: 打开即挂手——系统自己接上了，不动名单");
                        return;                            // 已经连上，别吵
                    }
                    if (A11yLink.state(MainActivity.this) == A11yLink.ST_IN_LIST_NO_CONN) {
                        // 在册但没接上（划掉卡片后最常见）：删名→写回，逼系统重新绑一次
                        try { A11yLink.repair(MainActivity.this, true); } catch (Throwable x) { }
                    } else {
                        try { A11yWatchdog.tick(MainActivity.this, false); } catch (Throwable x) { }
                    }
                    // ★87（86.6 的账）：系统重新绑一次要时间，别立刻下结论——最多等 6 秒（每 200ms 看一眼）
                    boolean conn = false;
                    long t0 = System.currentTimeMillis();
                    for (int i = 0; i < 30; i++) {
                        conn = A11yLink.isConnected();
                        if (conn) break;
                        try { Thread.sleep(200L); } catch (Throwable x) { }
                    }
                    Mascot.logLine(MainActivity.this, "a11y: 打开即挂手，等 " + (System.currentTimeMillis() - t0) + "ms ⇒ " + (conn ? "已连上" : "仍未连上"));
                    final boolean ok = conn;
                    runOnUiThread(new Runnable() {
                        public void run() {
                            String m = ok ? Words.MA_A11Y_BACK_OK : Words.MA_A11Y_BACK_FAIL;
                            toast(m);
                            try { android.widget.Toast.makeText(MainActivity.this, m, android.widget.Toast.LENGTH_LONG).show(); } catch (Throwable t) { }
                        }
                    });
                } catch (Throwable t) { }
            }
        });
        t.setDaemon(true);
        t.start();
    }

    void toast(String s) {
        try { if (tvOut != null) tvOut.setText(s); } catch (Throwable t) { }
        try { HomeBridge.say(s); } catch (Throwable t) { }   // 120 号单：同一句话也落到功能页的回执条
    }

    /** 120 号单：原来写 tvOut 的地方都改走这里（tvOut 随旧功能页一起退场） */
    void out(String s) {
        try { if (tvOut != null) tvOut.setText(s); } catch (Throwable t) { }
        try { HomeBridge.say(s); } catch (Throwable t) { }
    }

    TextView txt(String s, int size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    TextView txt(String s, float size, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        return t;
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    int colVariant() { return col(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF9AA0A6); }

    int col(int attr, int fallback) {
        try {
            android.util.TypedValue tv = new android.util.TypedValue();
            if (getTheme().resolveAttribute(attr, tv, true)) {
                if (tv.resourceId != 0) return getResources().getColor(tv.resourceId, getTheme());
                if (tv.data != 0) return tv.data;
            }
        } catch (Throwable t) { }
        return fallback;
    }

    // ───────── 业务（沿用 0.16.x 逻辑，只换外壳） ─────────
    void refresh() {
        try {
            int good = Ui.good(this);
            int bad = Ui.bad(this);
            boolean run = McpServer.isRunning();
            if (sMcpV != null) { sMcpV.setText(run ? Words.MA_MCP_ON : Words.MA_MCP_OFF); sMcpV.setTextColor(run ? good : bad); }
            int ast = A11yLink.ST_UNKNOWN;
            int warn = Ui.amber(this);
            try { ast = A11yLink.state(this); } catch (Throwable t) { }
            String a = A11yLink.label(ast);
            if (sA11yV != null) {
                sA11yV.setText(a);
                sA11yV.setTextColor(ast == A11yLink.ST_CONNECTED ? good : (ast == A11yLink.ST_IN_LIST_NO_CONN ? warn : bad));
            }
            try {
                String hint = A11yLink.hintText(this);
                if (tvA11yHint != null) {
                    if (hint.length() > 0) { tvA11yHint.setText(hint); tvA11yHint.setVisibility(View.VISIBLE); }
                    else { tvA11yHint.setText(""); tvA11yHint.setVisibility(View.GONE); }
                }
                if (a11yFixBox != null) a11yFixBox.setVisibility(ast == A11yLink.ST_CONNECTED ? View.GONE : View.VISIBLE);
            } catch (Throwable t) { }
            String s = shizukuState();
            if (sShzV != null) { sShzV.setText(s); sShzV.setTextColor(s.contains("✓") ? good : bad); }
            String nf = (android.os.Build.VERSION.SDK_INT >= 33)
                    ? (checkSelfPermission("android.permission.POST_NOTIFICATIONS") == android.content.pm.PackageManager.PERMISSION_GRANTED ? Words.MA_NOTI_ON : Words.MA_NOTI_OFF)
                    : Words.MA_NOTI_NA;
            if (sNotiV != null) { sNotiV.setText(nf); sNotiV.setTextColor(Words.MA_NOTI_OFF.equals(nf) ? bad : good); }
            loadTools();
            renderClusters();
            if (tab == 1) syncConf();   // 12-03：配置页改 Compose，状态行跟着重推
            syncHome();   // 120 号单：功能页那几格跟着重读一遍
        } catch (Throwable t) { }
    }

    void selfTest() {
        out(Words.MA_MSG_SELFTESTING);
        new Thread(new Runnable() { public void run() {
            final String st;
            try { st = McpServer.selfTestBrief(McpServer.selfTest(MainActivity.this)); }
            catch (Throwable t) {
                ui.post(new Runnable() { public void run() { out(Words.MA_MSG_SELFTEST_ERR + t); } });
                return;
            }
            final String a = a11yCard() + "（在册：" + a11yState() + "）";
            final String s = shizukuState();
            ui.post(new Runnable() { public void run() {
                out(Words.MA_SELFTEST_HEAD + "\n· 无障碍：" + a + "\n· Shizuku：" + s + "\n· 本地服务：" + st);
                refresh();
            } });
        } }).start();
    }

    void restart() {
        try {
            McpServer.start(this);
            toast(Words.MA_MSG_RESTARTED);
            refresh();
        } catch (Throwable t) { toast(Words.MA_MSG_RESTART_ERR + t); }
    }

    void wdCheckNow() {
        toast(Words.CF_MSG_CHECKING);
        new Thread(new Runnable() { public void run() {
            String r;
            try { r = A11yWatchdog.tick(MainActivity.this, false); } catch (Throwable t) { r = Words.CF_MSG_ERR_PREFIX + t; }
            final String fr = r;
            ui.post(new Runnable() { public void run() { toast(Words.CF_MSG_WD_PREFIX + fr); refresh(); } });
        } }).start();
    }

    void openA11y() {
        try {
            Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        } catch (Throwable t) { }
    }


    /** 50 号单：三个按钮各贴各的框（请求头名称 / 请求头值（令牌） / 链接地址） */
    void copyHName() {
        try {
            String hn = McpServer.getHeaderName(this);
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("mcp-hname", hn));
            toast(Words.CF_MSG_HNAME_OK_A + hn + Words.CF_MSG_HNAME_OK_B);
        } catch (Throwable t) { toast(Words.CF_MSG_HNAME_ERR + t); }
    }

    void copyHValue() {
        try {
            String bearer = "Bearer " + McpServer.getToken(this);
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("mcp-hvalue", bearer));
            toast(Words.CF_MSG_HVALUE_OK_A + bearer.length() + Words.CF_MSG_HVALUE_OK_B);
        } catch (Throwable t) { toast(Words.CF_MSG_HVALUE_ERR + t); }
    }

    void copyUrl() {
        try {
            String url = fullUrl();
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("mcp-url", url));
            toast(Words.CF_MSG_URL_OK_A + url + Words.CF_MSG_URL_OK_B);
        } catch (Throwable t) { toast(Words.CF_MSG_URL_ERR + t); }
    }

    String fullUrl() { return "http://127.0.0.1:" + McpServer.getPort(this) + "/mcp"; }

    /** 51 号单：改请求头名称（默认 Authorization）——改完要提醒去 RikkaHub 同步改 */
    void askHeaderName() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        et.setText(McpServer.getHeaderName(this));
        try { et.setSelection(et.getText().length()); } catch (Throwable t) { }
        reticleDialog(Words.CF_HNAME_DLG_T, Words.CF_HNAME_DLG_ASK, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                String nm = et.getText() == null ? "" : et.getText().toString().trim();
                if (!McpServer.setHeaderName(MainActivity.this, nm)) { toast(Words.CF_HNAME_BAD); return; }
                toast(Words.CF_MSG_HNAME_SET_A + McpServer.getHeaderName(MainActivity.this) + Words.CF_MSG_HNAME_SET_B);
                try { refresh(); } catch (Throwable t) { }
            }
        });
    }

    /** 51 号单：重新生成令牌（先问一句；旧令牌立刻失效，RikkaHub 里要重新粘一次） */
    void confirmRegenToken() {
        reticleDialog(Words.CF_BTN_TOKEN_NEW, Words.CF_TOKEN_ASK, null, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                try { McpServer.regenerateToken(MainActivity.this); } catch (Throwable t) { }
                toast(Words.CF_MSG_TOKEN_NEW);
                try { refresh(); } catch (Throwable t) { }
            }
        });
    }

    /** 51 号单：换端口＝换新地址（服务按新端口重启；旧端口随之不再监听） */
    void askPort() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        reticleDialog(Words.CF_PORT_DLG_T, Words.CF_PORT_DLG_ASK_A + McpServer.getPort(this) + Words.CF_PORT_DLG_ASK_B, et,
                Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                int p = -1;
                try { p = Integer.parseInt(et.getText().toString().trim()); } catch (Throwable t) { p = -1; }
                if (p < 1024 || p > 65535 || !McpServer.setPort(MainActivity.this, p)) { toast(Words.CF_PORT_BAD); return; }
                try { McpServer.restart(MainActivity.this); } catch (Throwable t) { }
                toast(Words.CF_MSG_PORT_SET_A + fullUrl() + Words.CF_MSG_PORT_SET_B);
                try { refresh(); } catch (Throwable t) { }
            }
        });
    }

    void loadTools() {
        new Thread(new Runnable() { public void run() {
            final String r = mcp("{" + Q + "jsonrpc" + Q + ":" + Q + "2.0" + Q + "," + Q + "id" + Q + ":7," + Q + "method" + Q + ":" + Q + "tools/list" + Q + "," + Q + "params" + Q + ":{}" + "}");
            ui.post(new Runnable() { public void run() { renderTools(r); } });
        } }).start();
    }

    void renderTools(String r) {
        if (tvTools == null) return;
        StringBuilder sb = new StringBuilder();
        int i = 0, cnt = 0;
        String A = Q + "name" + Q + ":" + Q;
        String B = Q + "description" + Q + ":" + Q;
        while (true) {
            int p = r.indexOf(A, i);
            if (p < 0) break;
            int q = r.indexOf(Q, p + A.length());
            if (q < 0) break;
            String name = r.substring(p + A.length(), q);
            String desc = "";
            int d0 = r.indexOf(B, q);
            if (d0 > 0 && d0 - q < 300) {
                int d1 = r.indexOf(Q, d0 + B.length());
                if (d1 > 0) desc = r.substring(d0 + B.length(), d1);
            }
            toolDesc.put(name, desc);
            sb.append("· ").append(name).append(" —— ").append(cut(desc, 56)).append("\n");
            i = q + 1;
            cnt++;
        }
        tvTools.setText(cnt == 0 ? (Words.MA_DIAG_FAIL + cut(r, 120)) : (Words.MA_DIAG_COUNT_A + cnt + Words.MA_DIAG_COUNT_B + "\n" + sb.toString()));
        try { renderClusters(); } catch (Throwable t) { }
    }

    String mcp(String body) {
        try {
            String token = McpServer.getToken(this);
            Socket s = new Socket();
            s.connect(new InetSocketAddress("127.0.0.1", McpServer.getPort(this)), 2500);
            s.setSoTimeout(8000);
            byte[] bb = body.getBytes(StandardCharsets.UTF_8);
            String head = "POST /mcp HTTP/1.1\r\nHost: 127.0.0.1\r\n" + McpServer.getHeaderName(this) + ": Bearer " + token
                    + "\r\nContent-Type: application/json\r\nContent-Length: " + bb.length + "\r\nConnection: close\r\n\r\n";
            OutputStream o = s.getOutputStream();
            o.write(head.getBytes(StandardCharsets.UTF_8));
            o.write(bb);
            o.flush();
            ByteArrayOutputStream rb = new ByteArrayOutputStream();
            InputStream in = s.getInputStream();
            byte[] buf = new byte[4096];
            int r;
            while ((r = in.read(buf)) > 0) rb.write(buf, 0, r);
            s.close();
            return new String(rb.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable t) { return "ERR " + t; }
    }

    String ver() {
        try {
            PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
            return p.versionName;
        } catch (Throwable t) { return "?"; }
    }

    /** 53 号单：修一次（重连无障碍）——删名→写回，逼系统重新绑；只动 Reticle 自己那条，不占主线程。 */
    void fixA11y() {
        out(Words.MA_MSG_A11Y_FIXING);
        new Thread(new Runnable() { public void run() {
            String rr;
            try { rr = A11yLink.repair(MainActivity.this, true); } catch (Throwable t) { rr = Words.A11Y_REP_ERR + t; }
            final String r = rr;
            ui.post(new Runnable() { public void run() {
                String msg = Words.MA_MSG_A11Y_FIXED + r;
                out(msg);
                try { android.widget.Toast.makeText(MainActivity.this, msg, android.widget.Toast.LENGTH_LONG).show(); } catch (Throwable t) { }
                refresh();
            } });
        } }).start();
    }

    /** 53 号单：卡与自检的统一口径（在册 ＋ 有没有接上，两件事一起报）。 */
    String a11yCard() {
        try { return A11yLink.label(A11yLink.state(this)); } catch (Throwable t) { return Words.MA_A11Y_ERR; }
    }

    String a11yState() {
        try {
            String v = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (v == null) return Words.MA_A11Y_EMPTY;
            if (v.contains("app.reticle/app.reticle.VeriService")) return Words.MA_A11Y_ON;
            if (v.contains("app.reticle/.VeriService")) return Words.MA_A11Y_ON;
            if (v.contains("app.reticle")) return Words.MA_A11Y_MAYBE;
            return Words.MA_A11Y_OFF;
        } catch (Throwable t) { return Words.MA_A11Y_ERR; }
    }

    String shizukuState() {
        try {
            if (!rikka.shizuku.Shizuku.pingBinder()) return Words.MA_SHZ_OFF;
            if (rikka.shizuku.Shizuku.isPreV11()) return Words.MA_SHZ_OLD;
            boolean g = rikka.shizuku.Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
            return g ? Words.MA_SHZ_OK : Words.MA_SHZ_NO;
        } catch (Throwable t) { return Words.MA_SHZ_ERR; }
    }

    String logTime() {
        try {
            File f = new File(Home.sub(this, "logs"), "mcp.log");
            if (!f.exists()) return Words.CF_LOG_NONE;
            long d = System.currentTimeMillis() - f.lastModified();
            if (d < 60000) return (d / 1000) + Words.CF_LOG_SEC;
            if (d < 3600000) return (d / 60000) + Words.CF_LOG_MIN;
            return (d / 3600000) + Words.CF_LOG_HOUR;
        } catch (Throwable t) { return "?"; }
    }

    String tail(int n) {
        try {
            File f = new File(Home.sub(this, "logs"), "mcp.log");
            if (!f.exists()) return Words.MA_LOG_NOFILE;
            long len = f.length();
            long st = Math.max(0, len - 6000);
            FileInputStream in = new FileInputStream(f);
            long sk = 0;
            while (sk < st) { long k = in.skip(st - sk); if (k <= 0) break; sk += k; }
            byte[] buf = new byte[(int) (len - sk)];
            int off = 0, r;
            while (off < buf.length && (r = in.read(buf, off, buf.length - off)) > 0) off += r;
            in.close();
            String[] lines = new String(buf, 0, off, StandardCharsets.UTF_8).split("\n");
            StringBuilder sb = new StringBuilder();
            for (int i = Math.max(0, lines.length - n); i < lines.length; i++) sb.append(lines[i]).append("\n");
            String s = sb.toString();
            return s.isEmpty() ? Words.MA_LOG_EMPTY : s;
        } catch (Throwable t) { return Words.MA_LOG_ERR; }
    }

    String cut(String s, int n) {
        if (s == null) return "";
        s = s.replace("\n", " ");
        return s.length() > n ? s.substring(0, n) + "…" : s;
    }

    // ═══════════════════════ 12-03 高级页：构建环境 ＋ 日志（12-03 Compose 重绘）═══════════════════════
    // 数据源就是 gradle 工具那一套：Chain.ALL 八件、Env.deploy 七条判据，界面不另立口径。
    // 下载只取料，安装才解包落位；中间那道门是「sha256 全过」。
    // 画面全在 kt/HomeAdv.kt（行件复用 HomeConf 那一套）：这一侧只写 advXxx 显示字段，
    // syncAdv() 把字段造成 CBlock[] 推过去，动作按 id 回 advFire()。

    static final int EP_PLAN = 0, EP_RUN_DL = 1, EP_RUN_IN = 2, EP_READY = 3, EP_STOPPING = 4;

    boolean envReady = false, envNoShx = false;
    int envItems = 0, envNeed = 0, envVerified = 0, envFiles = 0, envPhase = EP_PLAN;
    long envBytes = 0L;
    String envRoot = "";
    boolean advTicking = false;
    Runnable advTickR;

    // ── 显示字段：envPaint／envPaintRun／logLive 只写这些，syncAdv 读它们造模型 ──
    String advHead = "", advSub = "", advStat = "", advItem = "";
    String advDlL = "", advDlH = "", advGoL = "", advGoH = "";
    boolean advDlOn = false, advGoOn = false, advDlHot = false, advGood = false;
    float advFill = 0f;
    String[] advLogs = new String[0];

    // ── 识图卡（12-04）：OCR 两档引擎的显示字段，paint 只写这些 ──
    static final int OP_PLAN = 0, OP_RUN = 1, OP_STOP = 2;
    int ocrPhase = OP_PLAN;
    int ocrHave = 0;
    long ocrUsed = 0L;
    String ocrCur = OcrEng.ML;          // 后台算出的「真正在跑那档」，主线程不碰引擎
    String ocrFail = "";                // 二档起不来的原因
    String ocrHead = "", ocrSub = "", ocrStat = "";
    String ocrDlL = "", ocrDlH = "", ocrDelL = "", ocrDelH = "";
    boolean ocrDlOn = false, ocrDelOn = false, ocrDlHot = false, ocrGood = false;
    boolean ocrEnOn = false, ocrEnAvail = false;
    float ocrFill = 0f;
    int ocrPkSel = 0;
    String advSig = "";
    boolean advBuilt = false;
    boolean advFoldSeeded = false;

    static final class EnvSnap { int items, need, verified, installed, files; long bytes; boolean ready, noShx; String root = ""; }

    // ───────── 模型：五块，关于 Reticle ／ 构建环境 ／ 识图 ／ note ／ 日志 ─────────

    /** 造模型推给 Compose。显示内容一个字符没变就不 bump——0.9 秒的节拍不空转整页重组。 */
    void syncAdv() {
        try {
            CTheme.light = (Ui.tone(this) == Ui.LIGHT);
            CTheme.black = (Ui.tone(this) == Ui.BLACK);
            // 12-05：折叠默认值只在第一次造模型时种一次；之后以用户点的为准（open 是跨页的 map）
            if (!advFoldSeeded) {
                advFoldSeeded = true;
                try { if (!ConfBridge.open.containsKey("about")) ConfBridge.open.put("about", true); } catch (Throwable t) { }
            }
            AdvBridge.padTop = contentPadTop();
            AdvBridge.padBottom = pagePadBottom();
            java.util.ArrayList<CBlock> bs = new java.util.ArrayList<CBlock>();
            bs.add(bkAbout());      // 12-05：关于 Reticle 卡提到整页最上（原来在第四块）
            bs.add(bkEnv());
            bs.add(bkOcr());
            bs.add(bkNote());
            // 12-09：落点写死之后，「输出目录」开关折成「产物」卡——只报占用与清理，不再给选择。
            OutStat.S pfs = OutStat.scan(this, true);
            OutStat.S prs = OutStat.scan(this, false);
            String prodSig = pfs.files + "|" + pfs.bytes + "|" + prs.files + "|" + prs.bytes;
            bs.add(bkProd(pfs, prs));
            bs.add(bkPreheat());
            bs.add(bkLog());
            AdvBridge.blocks = bs.toArray(new CBlock[0]);
            String sig = envPhase + "\u0001" + advHead + "\u0001" + advSub + "\u0001" + advStat
                    + "\u0001" + advItem + "\u0001" + advFill + "\u0001" + advGood
                    + "\u0001" + advDlL + "\u0001" + advDlH + "\u0001" + advDlOn + "\u0001" + advDlHot
                    + "\u0001" + advGoL + "\u0001" + advGoH + "\u0001" + advGoOn
                    + "\u0001" + java.util.Arrays.asList(advLogs)
                    + "\u0001" + ocrPhase + "\u0001" + ocrHave + "\u0001" + ocrUsed
                    + "\u0001" + ocrCur + "\u0001" + ocrFail
                    + "\u0001" + ocrHead + "\u0001" + ocrSub + "\u0001" + ocrStat
                    + "\u0001" + ocrFill + "\u0001" + ocrGood + "\u0001" + ocrPkSel
                    + "\u0001" + ocrDlL + "\u0001" + ocrDlH + "\u0001" + ocrDlOn + "\u0001" + ocrDlHot
                    + "\u0001" + ocrDelL + "\u0001" + ocrDelH + "\u0001" + ocrDelOn
                    + "\u0001" + ocrEnOn + "\u0001" + ocrEnAvail
                    + "\u0001" + McpServer.noteOn(this)
                    + "\u0001" + prodSig
                    + "\u0001" + (preheatAuto() ? "1" : "0");
            if (advBuilt && sig.equals(advSig)) return;
            advSig = sig;
            advBuilt = true;
            AdvBridge.bump();
        } catch (Throwable t) { android.util.Log.e("Adv", "sync failed", t); }
    }

    CBlock bkEnv() {
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        is.add(cHead(advHead, advSub));
        is.add(cBar(advFill, advGood));
        if (advStat.length() > 0) is.add(cNote(advStat));
        if (advItem.length() > 0) is.add(cLead(advItem));
        CItem dl = advDlHot ? cBtnHot("env_dl", advDlL, advDlH) : cBtn("env_dl", advDlL, advDlH);
        dl.en = advDlOn; dl.adv = true;
        is.add(dl);
        CItem go = cBtn("env_go", advGoL, advGoH);
        go.en = advGoOn; go.adv = true;
        is.add(go);
        CBlock b = cFold("adv_env", Words.MA_SEC_ENV, "", false, advSub, is.toArray(new CItem[0]));
        b.adv = true;                     // 高级页的块：展开重绘与动作都回 AdvBridge
        return b;
    }

    /** 识图卡：一档 ML Kit（随包保底）／二档 RapidOCR（模型按需下），单选切换。
     *  形状照构建环境那张：HEAD 状态 ＋ BAR 进度 ＋ NOTE 当前引擎 ＋ 单选 ＋ 两颗键。 */
    CBlock bkOcr() {
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        is.add(cHead(ocrHead, ocrSub));
        is.add(cBar(ocrFill, ocrGood));
        if (ocrStat.length() > 0) is.add(cNote(ocrStat));
        CItem pk = cPk("ocr_eng", Words.MA_OCR_PK_T, Words.MA_OCR_PK_D, Words.MA_OCR_OPTS, ocrPkSel);
        pk.adv = true;                       // 这一行属于高级页，动作回 AdvBridge
        is.add(pk);
        CItem sw = cSw("ocr_en", Words.MA_OCR_SW_T,
                ocrEnAvail ? Words.MA_OCR_SW_D : Words.MA_OCR_SW_OFF_D, ocrEnOn);
        sw.en = ocrEnAvail; sw.adv = true;
        is.add(sw);
        CItem dl = ocrDlHot ? cBtnHot("ocr_dl", ocrDlL, ocrDlH) : cBtn("ocr_dl", ocrDlL, ocrDlH);
        dl.en = ocrDlOn; dl.adv = true;
        is.add(dl);
        CItem de = cBtn("ocr_del", ocrDelL, ocrDelH);
        de.en = ocrDelOn; de.adv = true;
        is.add(de);
        is.add(cLead(Words.MA_OCR_LEAD));
        CBlock b = cFold("adv_ocr", Words.MA_SEC_OCR, "", false, ocrSub, is.toArray(new CItem[0]));
        b.adv = true;
        return b;
    }

    /** note 参数卡（12-04）：默认收起，右侧胶囊说开没开；展开才是开关与它影响什么。
     *  收起态不给开关，所以用 FOLD 而不是 FOLDSW。 */
    CBlock bkNote() {
        boolean on = McpServer.noteOn(this);
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        CItem sw = cSw("note_need", Words.MA_NOTE_SW_T, Words.MA_NOTE_SW_D, on);
        sw.adv = true;
        is.add(sw);
        is.add(cNote(Words.MA_NOTE_LEAD));
        is.add(cLead(Words.MA_NOTE_EG));
        CBlock b = cFold("note", Words.MA_NOTE_T, on ? Words.CF_FOLD_ON : Words.CF_FOLD_OFF, on,
                Words.MA_NOTE_SUB, is.toArray(new CItem[0]));
        b.adv = true;
        return b;
    }

    /** 产物卡（12-09）：落点写死之后，这一块只报「落在哪、占多少、清中间件」。
     *  统计由 syncAdv 先扫一遍，签名与卡片共用那份结果，不扫两次。 */
    CBlock bkProd(OutStat.S sf, OutStat.S sr) {
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        is.add(cNote(String.format(java.util.Locale.ROOT, Words.MA_PROD_DIR,
                Out.filmDir(this).getAbsolutePath(), Out.renderDir(this).getAbsolutePath())));
        is.add(cNote(String.format(java.util.Locale.ROOT, Words.MA_PROD_FILM, OutStat.line(sf))));
        is.add(cNote(String.format(java.util.Locale.ROOT, Words.MA_PROD_RENDER, OutStat.line(sr))));
        is.add(cLead(Words.MA_PROD_LEAD));
        CItem b = cBtn("out_clean", Words.MA_PROD_CLEAN, Words.MA_PROD_CLEAN_SUB);
        b.adv = true;
        is.add(b);
        CBlock blk = cFold("prod", Words.MA_PROD_T,
                String.format(java.util.Locale.ROOT, Words.MA_PROD_CAP, sf.files, sr.files), false,
                Words.MA_PROD_SUB, is.toArray(new CItem[0]));
        blk.adv = true;
        return blk;
    }

    /** 渲染预热卡（12-09）：默认关。展开才解释 film／render 为什么需要窗口，以及自动预热的闪屏风险。 */
    CBlock bkPreheat() {
        final boolean on = preheatAuto();
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        CItem sw = cSw("preheat_auto", Words.MA_PREHEAT_SW_T,
                on ? Words.MA_PREHEAT_SW_ON : Words.MA_PREHEAT_SW_OFF, on);
        sw.adv = true;
        is.add(sw);
        is.add(cNote(Words.MA_PREHEAT_MECH));
        is.add(cNote(Words.MA_PREHEAT_RISK));
        CBlock b = cFold("preheat", Words.MA_PREHEAT_T, on ? Words.CF_FOLD_ON : Words.CF_FOLD_OFF, on,
                Words.MA_PREHEAT_SUB, is.toArray(new CItem[0]));
        b.adv = true;
        return b;
    }

    CBlock bkLog() {
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        if (advLogs.length == 0) is.add(cLead(Words.MA_LOG_LIVE_NONE));
        else for (int i = 0; i < advLogs.length; i++) is.add(cLog(advLogs[i]));
        CItem la = cBtn("log_all", Words.MA_LOG_BTN_ALL, "");
        la.adv = true;
        is.add(la);
        return cSec(Words.MA_SEC_LOG, is.toArray(new CItem[0]));
    }

    /** 关于 Reticle 卡（12-04）：默认收起，展开三条入口，跳到 Docs 那三页。 */
    CBlock bkAbout() {
        java.util.ArrayList<CItem> is = new java.util.ArrayList<CItem>();
        CItem a = cLine("abt_lic", Words.ABT_LIC_T, Words.ABT_LIC_D); a.adv = true; is.add(a);
        CItem b = cLine("abt_author", Words.ABT_AUTHOR_T, Words.ABT_AUTHOR_D); b.adv = true; is.add(b);
        CItem c = cLine("abt_manual", Words.ABT_MANUAL_T, Words.ABT_MANUAL_D); c.adv = true; is.add(c);
        CBlock k = cFold("about", Words.ABT_T, "", false, Words.ABT_SUB, is.toArray(new CItem[0]));
        k.adv = true;
        return k;
    }

    /** 高级页只多这三种行，其余沿用配置页的工厂 */
    static CItem cHead(String t, String d) {
        CItem i = new CItem(); i.kind = CItem.HEAD; i.t = t; i.d = d == null ? "" : d; return i;
    }
    static CItem cBar(float fill, boolean good) {
        CItem i = new CItem(); i.kind = CItem.BAR; i.fill = fill; i.ok = good; return i;
    }
    /** 日志行首是 HH:mm:ss，切出来给时间戳那一格，正文照常 */
    static CItem cLog(String line) {
        CItem i = new CItem(); i.kind = CItem.LOG;
        String s = line == null ? "" : line.trim();
        int sp = s.indexOf(' ');
        if (sp > 0 && sp <= 9 && s.charAt(0) >= '0' && s.charAt(0) <= '9') {
            i.pre = s.substring(0, sp); i.t = s.substring(sp + 1);
        } else i.t = s;
        return i;
    }

    /** 三个按钮的落点；跑动态那两帧的互斥靠 envPhase，不靠视图 enabled */
    void advFire(String id, int what, int v) {
        if ("env_dl".equals(id)) {
            if (!advDlOn) return;
            if (envPhase == EP_RUN_DL) envStop(); else envStartDownload();
        } else if ("env_go".equals(id)) {
            if (!advGoOn) return;
            envStartInstall();
        } else if ("ocr_dl".equals(id)) {
            if (!ocrDlOn) return;
            if (ocrPhase == OP_RUN) ocrStop(); else ocrStart();
        } else if ("ocr_del".equals(id)) {
            if (!ocrDelOn) return;
            ocrDelete();
        } else if ("ocr_eng".equals(id) && what == ConfBridge.PK) {
            ocrSwitch(v);
        } else if ("abt_lic".equals(id)) {
            ManualActivity.openDoc(this, Docs.LIC);
        } else if ("abt_author".equals(id)) {
            ManualActivity.openDoc(this, Docs.AUTHOR);
        } else if ("abt_manual".equals(id)) {
            ManualActivity.openDoc(this, Docs.MANUAL);
        } else if ("note_need".equals(id) && what == ConfBridge.SW) {
            McpServer.setNoteOn(this, v != 0);
            syncAdv();
        } else if ("out_clean".equals(id)) {
            toast(OutStat.clean(this));
            syncAdv();
        } else if ("preheat_auto".equals(id) && what == ConfBridge.SW) {
            boolean on = v != 0;
            setPreheatAuto(on);
            if (!on) cancelWarmups();
            toast(on ? Words.MA_PREHEAT_TOAST_ON : Words.MA_PREHEAT_TOAST_OFF);
            syncAdv();
            syncHome();
        } else if ("ocr_en".equals(id) && what == ConfBridge.SW) {
            ocrToggleEn(v != 0);
        } else if ("log_all".equals(id)) {
            showAllLog();
        }
    }

    /** 盘一遍：几件、几个文件、缺多少、校验过几件、运行时在不在。走 shell，别在主线程调。 */
    EnvSnap envProbe() {
        EnvSnap s = new EnvSnap();
        try {
            s.noShx = !shxOk();
            File root = Chain.root(this, new org.json.JSONObject());
            java.util.Map<String, Integer> has = Chain.probeFlags(root);
            for (int i = 0; i < Chain.ALL.length; i++) {
                Chain.It it = Chain.ALL[i];
                if (!Chain.required(it)) continue;      // 没有内置源的件不计入必需
                s.items++;
                s.files += Chain.fileCount(it);
                boolean in = Chain.state(it, has) == 2;
                if (in) s.installed++;
                boolean sd = !in && Chain.staged(this, it).length() > 0;
                boolean lc = !in && !sd && Chain.localCandidate(it);
                if (in || sd || lc) s.verified++;
                else { s.need++; s.bytes += Math.max(0L, it.bytes); }
            }
            s.root = root.getAbsolutePath();
            s.ready = s.installed == s.items && Env.deployed(root);   // 料仓里真解开了 ＋ 运行时铺好，才算就位
        } catch (Throwable t) { }
        return s;
    }

    void envReplan() {
        new Thread(new Runnable() { public void run() {
            final EnvSnap s = envProbe();
            ui.post(new Runnable() { public void run() {
                envItems = s.items;
                envNeed = s.need;
                envVerified = s.verified;
                envFiles = s.files;
                envBytes = s.bytes;
                envRoot = s.root;
                envReady = s.ready;
                envNoShx = s.noShx;
                if (envPhase != EP_RUN_DL && envPhase != EP_RUN_IN) envPhase = envReady ? EP_READY : EP_PLAN;
                envPaint();
            } });
        } }).start();
    }

    /** 静态一帧：还缺件／齐了待部署／已就位。跑动那三态在 envPaintRun 与 envStop。 */
    void envPaint() {
        if (envPhase == EP_RUN_DL || envPhase == EP_RUN_IN || envPhase == EP_STOPPING) return;
        if (envReady) {
            envPhase = EP_READY;
            advHead = Words.MA_ENV_HEAD_READY;
            advSub = String.format(java.util.Locale.ROOT, Words.MA_ENV_SUB_READY_FMT, envFiles, envRoot);
            advFill = 1f; advGood = true;
            advStat = Words.MA_ENV_STAT_READY;
            advItem = Words.MA_ENV_ITEM_READY;
            advDlL = Words.MA_ENV_BTN_DL_DONE; advDlH = Words.MA_ENV_BTN_DL_DONE_D;
            advDlOn = false; advDlHot = false;
            advGoL = Words.MA_ENV_BTN_REDEPLOY; advGoH = Words.MA_ENV_BTN_REDEPLOY_D; advGoOn = !envNoShx;
            syncAdv();
            return;
        }
        boolean all = envNeed == 0 && envItems > 0;
        advHead = all ? Words.MA_ENV_HEAD_ALL
                : String.format(java.util.Locale.ROOT, Words.MA_ENV_HEAD_PLAN_FMT, envNeed, envItems);
        advSub = envNoShx ? Words.MA_ENV_SUB_NOSHX
                : (all ? String.format(java.util.Locale.ROOT, Words.MA_ENV_SUB_ALL_FMT, envFiles, envVerified)
                       : String.format(java.util.Locale.ROOT, Words.MA_ENV_SUB_PLAN_FMT, envFiles,
                           Downloader.human(envBytes), envVerified));
        advFill = envItems > 0 ? envVerified * 1f / envItems : 0f;
        advGood = all;
        advStat = envNoShx ? ""
                : (all ? Words.MA_ENV_STAT_ALL
                       : String.format(java.util.Locale.ROOT, Words.MA_ENV_STAT_PLAN_FMT, envVerified, envItems));
        advItem = Words.MA_ENV_ITEM_PLAN;
        if (all) {
            advDlL = Words.MA_ENV_BTN_DL_DONE; advDlH = Words.MA_ENV_BTN_DL_DONE_D;
            advDlOn = false; advDlHot = false;
            advGoL = Words.MA_ENV_BTN_GO; advGoH = Words.MA_ENV_BTN_GO_D; advGoOn = !envNoShx;
        } else {
            advDlL = Words.MA_ENV_BTN_DL;
            advDlH = String.format(java.util.Locale.ROOT, Words.MA_ENV_BTN_DL_D, Downloader.human(envBytes));
            advDlOn = true; advDlHot = false;
            advGoL = Words.MA_ENV_BTN_GO; advGoH = Words.MA_ENV_BTN_GO_OFF_D; advGoOn = false;
        }
        syncAdv();
    }

    /** 运行态一帧：读 Env 写的那份状态文件，0.9 秒一次。 */
    void envPaintRun(boolean dl, int i, int n, String label, long done, long total, long sp) {
        int pct;
        if (dl) pct = total > 0 ? (int) Math.min(100L, done * 100L / total) : 0;
        else pct = n > 0 ? (int) Math.min(100L, (long) i * 100L / n) : 0;
        advHead = String.format(java.util.Locale.ROOT,
                dl ? Words.MA_ENV_HEAD_DL_FMT : Words.MA_ENV_HEAD_IN_FMT, i, n);
        advSub = String.format(java.util.Locale.ROOT, Words.MA_ENV_SUB_RUN_FMT, envFiles,
                Downloader.human(total > 0 ? total : envBytes));
        advFill = pct / 100f; advGood = false;
        if (dl) {
            String speed = sp > 0 ? Downloader.human(sp) : "—";
            String eta = (sp > 0 && total > done) ? etaText((total - done) / sp) : "—";
            advStat = String.format(java.util.Locale.ROOT, Words.MA_ENV_STAT_FMT, pct,
                    speed, Downloader.human(done), Downloader.human(total), eta);
        } else {
            advStat = Words.MA_ENV_STAT_IN;
        }
        advItem = label.length() > 0
                ? String.format(java.util.Locale.ROOT, Words.MA_ENV_ITEM_FMT, label) : "";
        boolean can = envPhase == EP_RUN_DL;
        advDlL = Words.MA_ENV_BTN_STOP; advDlH = Words.MA_ENV_BTN_STOP_D;
        advDlOn = can; advDlHot = can && dl;
        advGoL = Words.MA_ENV_BTN_GO; advGoH = Words.MA_ENV_BTN_GO_OFF_D; advGoOn = false;
        syncAdv();
    }

    String etaText(long sec) {
        if (sec < 1) sec = 1;
        if (sec < 60) return sec + " " + Words.NT_T_SEC;
        long m = sec / 60L, h = m / 60L;
        if (h > 0) return h + " " + Words.NT_T_HOUR + " " + (m % 60L) + " " + Words.NT_T_MIN;
        return m + " " + Words.NT_T_MIN + " " + (sec % 60L) + " " + Words.NT_T_SEC;
    }

    long numl(String s) {
        try { return Long.parseLong(s == null ? "" : s.trim()); } catch (Throwable t) { return 0L; }
    }

    void envLive() {
        if (!advBuilt) return;
        java.util.Map<String, String> st = Env.stateOf(this);
        String ph = st.get("phase");
        // 进程被杀过的话状态文件还停在 downloading：本进程没人在跑、文件也不新鲜，就当它没在跑
        boolean live = Chain.BUSY || (System.currentTimeMillis() - numl(st.get("at")) < 3000L);
        if (!live) {
            if (envPhase == EP_RUN_DL || envPhase == EP_RUN_IN || envPhase == EP_STOPPING) {
                envPhase = EP_PLAN;
                envReplan();
            }
            return;
        }
        if ("downloading".equals(ph) || "installing".equals(ph) || "deploying".equals(ph)) {
            boolean dl = "downloading".equals(ph);
            int i = (int) numl(st.get("i")), n = (int) numl(st.get("n"));
            long done = numl(st.get("done")), total = numl(st.get("total")), sp = numl(st.get("speed"));
            String label = st.get("label");
            envPhase = dl ? EP_RUN_DL : EP_RUN_IN;
            envPaintRun(dl, i, n, label == null ? "" : label, done, total, sp);
        } else if (envPhase == EP_RUN_DL || envPhase == EP_RUN_IN || envPhase == EP_STOPPING) {
            envPhase = EP_PLAN;
            envReplan();
        }
    }

    void envStartDownload() {
        if (envPhase == EP_RUN_DL || envPhase == EP_RUN_IN) { toast(Words.MA_ENV_MSG_BUSY); return; }
        reticleDialog(Words.MA_ENV_DLG_T, Words.MA_ENV_DLG_C, null, null, Words.MA_ENV_DLG_OK, null);
        toast(Words.MA_ENV_MSG_START);
        envPhase = EP_RUN_DL;
        envPaintRun(true, 0, envItems, "", 0, envBytes, 0);
        advTickStart();
        new Thread(new Runnable() { public void run() {
            final String r = Env.downloadNow(MainActivity.this, new org.json.JSONObject());
            ui.post(new Runnable() { public void run() {
                if (r.length() > 0) toast(cut(String.format(java.util.Locale.ROOT, Words.MA_ENV_ERR_FMT, r), 140));
                envPhase = EP_PLAN;
                envReplan();
            } });
        } }).start();
    }

    void envStop() {
        Chain.STOP = true;
        envPhase = EP_STOPPING;
        advDlL = Words.MA_ENV_BTN_STOPPING; advDlH = Words.MA_ENV_BTN_STOP_D;
        advDlOn = false; advDlHot = false;
        toast(Words.MA_ENV_MSG_STOPPING);
        syncAdv();
    }

    void envStartInstall() {
        if (envPhase == EP_RUN_DL || envPhase == EP_RUN_IN) { toast(Words.MA_ENV_MSG_BUSY); return; }
        if (!shxOk()) { toast(Words.MA_ENV_MSG_NEED_SHX); return; }
        toast(Words.MA_ENV_MSG_GO);
        envPhase = EP_RUN_IN;
        envPaintRun(false, 0, envItems, "", 0, 0, 0);
        advTickStart();
        new Thread(new Runnable() { public void run() {
            final String r = Env.installNow(MainActivity.this, new org.json.JSONObject());
            ui.post(new Runnable() { public void run() {
                envPhase = EP_PLAN;
                toast(r.length() == 0 ? Words.MA_ENV_MSG_DONE : Words.MA_ENV_MSG_FAIL + cut(r, 120));
                envReplan();
            } });
        } }).start();
    }

    // ───────── 识图卡（12-04）：模型下载 / 删除 / 切档 ─────────

    /** 后台盘：几件、占多大、哪档真在跑（curId 会触发一次加载，别放主线程）。 */
    void ocrReplan() {
        new Thread(new Runnable() { public void run() {
            final int have = OcrModels.have(MainActivity.this);
            final long used = OcrModels.used(MainActivity.this);
            final String cur = OcrEng.curId();
            final String fail = OcrEng.lastErr;
            ui.post(new Runnable() { public void run() {
                ocrHave = have;
                ocrUsed = used;
                ocrCur = cur;
                ocrFail = fail == null ? "" : fail;
                if (ocrPhase == OP_PLAN) ocrPaint();
            } });
        } }).start();
    }

    /** 静态一帧：装了没、跑哪档、两颗键什么状态。 */
    void ocrPaint() {
        if (ocrPhase != OP_PLAN) return;
        boolean sel = OcrEng.RAPID.equals(OcrEng.sel());
        ocrPkSel = sel ? 1 : 0;
        boolean ready = ocrHave >= OcrModels.NAMES.length;
        ocrEnAvail = ready;
        ocrEnOn = ready && OcrEng.enOn();
        String dir = OcrModels.dir(this).getAbsolutePath();
        if (ready) {
            ocrFill = 1f; ocrGood = true;
            ocrSub = String.format(java.util.Locale.ROOT, Words.MA_OCR_SUB_READY_FMT,
                    Downloader.human(ocrUsed), dir);
            if (sel && OcrEng.RAPID.equals(ocrCur)) {
                ocrHead = Words.MA_OCR_HEAD_RAPID;
                ocrStat = Words.MA_OCR_STAT_RAPID;
            } else {
                ocrHead = Words.MA_OCR_HEAD_IDLE;
                ocrStat = sel && ocrFail.length() > 0
                        ? String.format(java.util.Locale.ROOT, Words.MA_OCR_STAT_FAIL_FMT, cut(ocrFail, 80))
                        : Words.MA_OCR_STAT_IDLE;
            }
            ocrDlL = Words.MA_OCR_BTN_AGAIN; ocrDlH = Words.MA_OCR_BTN_AGAIN_D;
            ocrDlOn = true; ocrDlHot = false;
            ocrDelL = Words.MA_OCR_BTN_DEL;
            ocrDelH = String.format(java.util.Locale.ROOT, Words.MA_OCR_BTN_DEL_D, Downloader.human(ocrUsed));
            ocrDelOn = true;
        } else {
            ocrFill = ocrHave / (float) OcrModels.NAMES.length; ocrGood = false;
            ocrHead = Words.MA_OCR_HEAD_ML;
            ocrSub = String.format(java.util.Locale.ROOT, Words.MA_OCR_SUB_IDLE_FMT,
                    OcrModels.NAMES.length - ocrHave, Downloader.human(OcrModels.TOTAL));
            ocrStat = Words.MA_OCR_STAT_ML;
            ocrDlL = Words.MA_OCR_BTN_DL;
            ocrDlH = String.format(java.util.Locale.ROOT, Words.MA_OCR_BTN_DL_D, Downloader.human(OcrModels.TOTAL));
            ocrDlOn = true; ocrDlHot = false;
            ocrDelL = Words.MA_OCR_BTN_DEL;
            ocrDelH = String.format(java.util.Locale.ROOT, Words.MA_OCR_BTN_DEL_D, Downloader.human(ocrUsed));
            ocrDelOn = ocrUsed > 0;
        }
        syncAdv();
    }

    /** 跑动一帧：0.9 秒读一次 OcrModels 的静态字段。 */
    void ocrLive() {
        if (ocrPhase != OP_RUN) return;
        if (!OcrModels.running()) return;
        int i = OcrModels.idx;
        long d = OcrModels.done, t = OcrModels.total, sp = OcrModels.bps;
        int pct = t > 0 ? (int) Math.min(100L, d * 100L / t) : 0;
        ocrHead = String.format(java.util.Locale.ROOT, Words.MA_OCR_HEAD_DL, i + 1, OcrModels.NAMES.length);
        ocrSub = String.format(java.util.Locale.ROOT, Words.MA_OCR_HEAD_DL_D, Downloader.human(OcrModels.TOTAL));
        ocrFill = pct / 100f; ocrGood = false;
        ocrStat = String.format(java.util.Locale.ROOT, Words.MA_OCR_STAT_RUN_FMT, pct,
                sp > 0 ? Downloader.human(sp) : "—", Downloader.human(d), Downloader.human(t));
        ocrDlL = Words.MA_OCR_BTN_STOP; ocrDlH = Words.MA_OCR_BTN_STOP_D;
        ocrDlOn = true; ocrDlHot = true;
        ocrDelL = Words.MA_OCR_BTN_DEL; ocrDelH = ""; ocrDelOn = false;
        syncAdv();
    }

    void ocrStart() {
        if (ocrPhase == OP_RUN) { toast(Words.MA_OCR_MSG_BUSY); return; }
        reticleDialog(Words.MA_OCR_DLG_T, Words.MA_OCR_DLG_C, null, null, Words.MA_OCR_DLG_OK, null);
        toast(Words.MA_OCR_MSG_START);
        ocrPhase = OP_RUN;
        ocrHead = String.format(java.util.Locale.ROOT, Words.MA_OCR_HEAD_DL, 1, OcrModels.NAMES.length);
        ocrSub = String.format(java.util.Locale.ROOT, Words.MA_OCR_HEAD_DL_D, Downloader.human(OcrModels.TOTAL));
        ocrFill = 0f; ocrGood = false; ocrStat = "";
        ocrDlL = Words.MA_OCR_BTN_STOP; ocrDlH = Words.MA_OCR_BTN_STOP_D;
        ocrDlOn = true; ocrDlHot = true;
        ocrDelL = Words.MA_OCR_BTN_DEL; ocrDelH = ""; ocrDelOn = false;
        syncAdv();
        advTickStart();
        new Thread(new Runnable() { public void run() {
            final String r = OcrModels.download(MainActivity.this);
            ui.post(new Runnable() { public void run() {
                ocrPhase = OP_PLAN;
                if (r.length() == 0) {
                    OcrEng.setSel(OcrEng.RAPID);
                    OcrEng.drop();
                    toast(Words.MA_OCR_MSG_DONE);
                } else if ("stopped".equals(r)) {
                    toast(Words.MA_OCR_MSG_STOPPED);
                } else {
                    toast(cut(String.format(java.util.Locale.ROOT, Words.MA_OCR_ERR_FMT, r), 140));
                }
                ocrReplan();
            } });
        } }).start();
    }

    void ocrStop() {
        OcrModels.stop = true;
        ocrPhase = OP_STOP;
        ocrDlL = Words.MA_OCR_BTN_STOP; ocrDlH = Words.MA_OCR_BTN_STOP_D;
        ocrDlOn = false; ocrDlHot = false;
        syncAdv();
    }

    void ocrDelete() {
        if (ocrPhase == OP_RUN) { toast(Words.MA_OCR_MSG_BUSY); return; }
        reticleDialog(Words.MA_OCR_DLG_DEL_T,
                String.format(java.util.Locale.ROOT, Words.MA_OCR_DLG_DEL_C, Downloader.human(ocrUsed)),
                null, Words.MA_DLG_CANCEL, Words.MA_OCR_DLG_DEL_OK, new Runnable() { public void run() {
            OcrModels.clear(MainActivity.this);
            OcrEng.setSel(OcrEng.ML);
            OcrEng.drop();
            toast(Words.MA_OCR_MSG_DEL);
            ocrReplan();
        } });
    }

    /** 英文增强开关：只影响 RapidOCR 那档；模型不在就提示先下。加载放后台。 */
    void ocrToggleEn(final boolean on) {
        if (on && ocrHave < OcrModels.NAMES.length) {
            toast(Words.MA_OCR_MSG_NEED_DL);
            ocrReplan();
            return;
        }
        OcrEng.setEn(on);
        ocrEnOn = on;
        syncAdv();
        new Thread(new Runnable() { public void run() {
            final String r = on ? RapidOcr.loadEn(MainActivity.this) : "";
            ui.post(new Runnable() { public void run() {
                if (on && r.length() > 0) {
                    ocrEnOn = false;
                    OcrEng.setEn(false);
                    toast(cut(String.format(java.util.Locale.ROOT, Words.MA_OCR_ERR_EN_FMT, r), 120));
                } else {
                    toast(on ? Words.MA_OCR_MSG_EN_ON : Words.MA_OCR_MSG_EN_OFF);
                }
                ocrReplan();
            } });
        } }).start();
    }

    /** 切档：0＝ML Kit，1＝RapidOCR。加载放后台，成了才提示，起不来会自己退回一档。 */
    void ocrSwitch(final int v) {
        if (v == 1 && ocrHave < OcrModels.NAMES.length) {
            toast(Words.MA_OCR_MSG_NEED_DL);
            ocrReplan();
            return;
        }
        OcrEng.setSel(v == 1 ? OcrEng.RAPID : OcrEng.ML);
        OcrEng.drop();
        new Thread(new Runnable() { public void run() {
            final String cur = OcrEng.curId();
            final String err = OcrEng.lastErr;
            ui.post(new Runnable() { public void run() {
                if (v == 1 && !OcrEng.RAPID.equals(cur)) {
                    toast(cut(String.format(java.util.Locale.ROOT, Words.MA_OCR_STAT_FAIL_FMT, err), 120));
                } else {
                    toast(v == 1 ? Words.MA_OCR_MSG_SWITCH : Words.MA_OCR_MSG_SWITCH_ML);
                }
                ocrReplan();
            } });
        } }).start();
    }

    /** 旧口子收口：手工链那套没了，缺环境一律去高级页（那颗下载键就是它）。 */
    void askPrepareEnv() {
        try {
            showTab(2);
            toast(Words.MA_ENV_MSG_JUMP);
        } catch (Throwable t) { }
    }

    /** 高级页那根 0.9 秒的节拍：只在页面上、在前台时跑，切走就停。 */
    void advTickStart() {
        if (advTickR == null) advTickR = new Runnable() { public void run() {
            if (!advTicking) return;
            if (tab != 2 || !uiFg) { advTicking = false; return; }
            envLive();
            ocrLive();
            logLive();
            ui.postDelayed(advTickR, 900L);
        } };
        if (advTicking) return;
        advTicking = true;
        ui.post(advTickR);
    }

    void advTickStop() {
        advTicking = false;
        try { if (advTickR != null) ui.removeCallbacks(advTickR); } catch (Throwable t) { }
    }

    // ───────── 日志（近 6 条 ＋ 全量近 1000 条） ─────────

    /** 近 6 条读进字段，画由 HomeAdv 管；跟构建运行日志不是一个文件 */
    void logLive() {
        try { advLogs = Chain.logLines(this, 6); } catch (Throwable t) { advLogs = new String[0]; }
        syncAdv();
    }

    void showAllLog() {
        String[] ls = Chain.logLines(this, 1000);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ls.length; i++) { if (i > 0) sb.append('\n'); sb.append(ls[i]); }
        final String body = sb.length() == 0 ? Words.MA_LOG_LIVE_NONE : sb.toString();
        TextView tv = txt(body, 11.5f, colVariant());
        tv.setLineSpacing(dp(4), 1f);
        tv.setPadding(dp(12), dp(12), dp(12), dp(12));
        android.widget.ScrollView sv = new android.widget.ScrollView(this) {
            @Override protected void onMeasure(int w, int h) {
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(dp(380), MeasureSpec.AT_MOST));
            }
        };
        sv.setBackground(new Ui.ChipBg(this, 14).fill(nightActive() ? 0xF00A0C10 : 0xF6EFF1F6));
        sv.addView(tv);
        reticleDialog(Words.MA_LOG_DLG_T,
                String.format(java.util.Locale.ROOT, Words.MA_LOG_DLG_N_FMT, ls.length),
                sv, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, null);
    }

    /** 工具按簇渲染：就绪的排前面；未就绪默认折叠、置灰、排后面；按钮与进度贴脸。 */
    // 12-03：高级页那套 Java 簇列表已经撤了，下面这几样只留给功能页的 Compose 簇（renderClustersInto 是死路）。
    boolean dexTicking = false;

    void renderClusters() {
        syncHomeClusters();                       // 功能页换成 Compose，数据推过去
    }


    /** 下载中每秒刷一次进度；下完自动停并刷一下打包板块。 */
    void tickDex() {
        if (dexTicking) return;
        dexTicking = true;
        ui.postDelayed(new Runnable() { public void run() {
            renderClusters();
            if (BuildEnv.DEX_PCT >= 0 && BuildEnv.DEX_PCT < 101) ui.postDelayed(this, 900);
            else { dexTicking = false; envReplan(); }
        } }, 900);
    }
    /** shell 身份（Shizuku）通不通——装包那一步要用它。 */
    boolean shxOk() {
        try {
            if (!rikka.shizuku.Shizuku.pingBinder()) return false;
            if (rikka.shizuku.Shizuku.isPreV11()) return true;
            return rikka.shizuku.Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) { return false; }
    }

    // ═════════ 79 号单：检查更新（检查 → 提示 → 下载 → 校验 → 拉系统安装器） ═════════

    /** 84 号单：每次进前台问一次；10 分钟节流在 UpdateCheck 里。没新版／失败都静默（日志里有）。 */
    void maybeCheckUpdate() {
        if (!UpdateCheck.on(this)) return;
        if (updDownloading) { UpdateCheck.log(this, "正在下载更新 ⇒ 这次不查也不弹"); return; }
        UpdateCheck.checkOnOpen(this, new UpdateCheck.CB() {
            public void onResult(final UpdateCheck.Info inf, boolean skipped) {
                if (inf == null || inf.err.length() > 0) return;
                if (!inf.newer) {   // 96 号单 D：没新版 ⇒ 地址行清空，不留旧地址
                    if (!updDownloading) {
                        UpdateCheck.clearInfo(MainActivity.this);
                        runOnUiThread(new Runnable() { public void run() { refreshUpdState(); } });
                    }
                    return;
                }
                runOnUiThread(new Runnable() { public void run() { try { showUpdate(inf, false); } catch (Throwable t) { } } });
            }
        });
    }

    /** 配置页「立即检查」：用户明确要查，跳过节流；结果当场说一句。 */
    void checkUpdateManual() {
        if (!UpdateCheck.on(this)) { toast(Words.UPD_MSG_OFF); return; }
        if (updDownloading) { toast(Words.UPD_MSG_DL_WAIT); return; }   // 96 号单 C：下载中点检查，不许静默
        toast(Words.UPD_STATE_CHECKING);
        UpdateCheck.checkNow(this, new UpdateCheck.CB() {
            public void onResult(final UpdateCheck.Info inf, boolean skipped) {
                runOnUiThread(new Runnable() { public void run() {
                    if (inf != null && inf.err.length() > 0) { refreshUpdState(); toast(Words.UPD_STATE_FAIL); return; }
                    if (inf != null && inf.newer) {
                        UpdateCheck.saveInfo(MainActivity.this, inf.tag, inf.url);   // 96 号单 D：地址留着，成功失败都能复制
                        refreshUpdState();
                        showUpdate(inf, true);
                        return;
                    }
                    UpdateCheck.clearInfo(MainActivity.this);   // 没新版 ⇒ 清掉上一次的旧地址，别误导
                    refreshUpdState();
                    toast(String.format(java.util.Locale.ROOT, Words.UPD_MSG_UP_TO_DATE_FMT, UpdateCheck.localVer(MainActivity.this)));
                } });
            }
        });
    }

    /**
     * 有新版：首页那一行显出来；没点过「不再提示」且本会话没弹过就弹窗。
     * force=true ＝ 用户主动点「立即检查」，不受会话去重限制。
     */
    void showUpdate(final UpdateCheck.Info inf, boolean force) {
        updInfo = inf;
        UpdateCheck.saveInfo(this, inf.tag, inf.url);   // 96 号单 D：查到过就留地址（成功失败都能复制）
        updApkPath = null;
        String v = inf.tag;
        if (v.length() > 0 && (v.charAt(0) == 'v' || v.charAt(0) == 'V')) v = v.substring(1);
        if (!uiFg) {
            pendingUpd = inf;
            UpdateCheck.log(this, "查到新版但界面不在前台 ⇒ 先存着，回前台再弹");
            return;
        }
        // 120 号单：更新卡进了 Compose，这里只把内容推过去，不再摆 TextView
        String sz = mb(inf.size);
        updUi(String.format(java.util.Locale.ROOT, Words.UPD_NEW_T_FMT, v),
                sz.length() == 0
                        ? String.format(java.util.Locale.ROOT, Words.UPD_NEW_D_NOSIZE_FMT, UpdateCheck.localVer(this))
                        : String.format(java.util.Locale.ROOT, Words.UPD_NEW_D_FMT, UpdateCheck.localVer(this), sz),
                -1, true);
        refreshUpdState();
        if (updDownloading) {
            UpdateCheck.log(this, "正在下载更新 ⇒ 不弹窗");
            if (force) toast(Words.UPD_MSG_DL_WAIT);   // 96 号单 C：用户主动查的，不许静默
            return;
        }
        if (!force && UpdateCheck.seenAlready(this, inf.tag)) { UpdateCheck.log(this, "这个版本点过「不再提示」⇒ 不弹"); return; }
        if (updShownSession && !force) { UpdateCheck.log(this, "本会话已经弹过 ⇒ 不弹"); return; }
        showUpdateDialog(inf, v);
    }

    /** 84 号单弹窗：版本号一行，公告区可滚（限高屏幕三分之一），两个按钮。公告纯文本，不当 HTML。 */
    void showUpdateDialog(final UpdateCheck.Info inf, String v) {
        updShownSession = true;
        final int t = dlgTheme();
        final boolean subApp = subPkg();   // 96 号单 E：副包只给地址
        final android.app.Dialog d = new android.app.Dialog(this);
        d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22), dp(20), dp(22), dp(14));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(DLG_PANEL[t]);
        bg.setCornerRadius(dp(DLG_RADIUS_DP));
        bg.setStroke(dp(1), DLG_STROKE[t]);
        box.setBackground(bg);
        box.setClipToOutline(true);

        TextView title = txt(String.format(java.util.Locale.ROOT, Words.UPD_DLG_T_FMT, v), 18, DLG_ACCENT[t]);
        title.setTypeface(null, Typeface.BOLD);
        box.addView(title, new LinearLayout.LayoutParams(-1, -2));
        if (!subApp) {   // 99 号单 A：主包走应用内下载通道时的劝退语
            TextView warn = txt(Words.UPD_INAPP_WARN, 12, col(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFFAAB4C0));
            warn.setLineSpacing(dp(3), 1f);
            LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, -2);
            wlp.topMargin = dp(8);
            box.addView(warn, wlp);
        }

        String sz = mb(inf.size);
        String sub = (sz.length() == 0)
                ? String.format(java.util.Locale.ROOT, Words.UPD_DLG_MSG_NOSIZE_FMT, UpdateCheck.localVer(this))
                : String.format(java.util.Locale.ROOT, Words.UPD_DLG_MSG_FMT, UpdateCheck.localVer(this), sz);
        TextView subTv = txt(sub, 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(6);
        box.addView(subTv, slp);

        final TextView bodyTv = txt(UpdateCheck.plainBody(inf.body), 13, col(com.google.android.material.R.attr.colorOnSurface, 0xFFECF0F6));
        bodyTv.setLineSpacing(dp(4), 1f);
        CapScroll sv = new CapScroll(this, (int) (getResources().getDisplayMetrics().heightPixels / 3f));
        sv.addView(bodyTv, new android.widget.FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(-1, -2);
        vlp.topMargin = dp(12);
        box.addView(sv, vlp);
        final TextView moreTv = txt("上下滑动看更多", 11, colVariant());
        moreTv.setVisibility(View.GONE);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(-1, -2);
        mlp.topMargin = dp(4);
        box.addView(moreTv, mlp);
        sv.post(new Runnable() { public void run() {
            try { if (bodyTv.getHeight() > sv.getHeight()) moreTv.setVisibility(View.VISIBLE); } catch (Throwable t) { }
        } });

        final android.widget.ProgressBar pb = new android.widget.ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(0);
        pb.setVisibility(View.GONE);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-1, dp(6));
        plp.topMargin = dp(12);
        box.addView(pb, plp);

        final TextView progTv = txt("", 12, colVariant());
        progTv.setVisibility(View.GONE);
        progTv.setLineSpacing(dp(3), 1f);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2);
        tlp.topMargin = dp(6);
        box.addView(progTv, tlp);

        // 99 号单 A：复制官网地址＝主按钮（大、占满宽度）；立即更新／不再提示降级靠边
        final TextView copyBtn = dlgBtn(Words.UPD_COPY_T, t, true);
        copyBtn.setTextSize(16);
        copyBtn.setPadding(dp(20), dp(14), dp(20), dp(14));
        copyBtn.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { copyUpdUrl(); } });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.topMargin = dp(16);
        box.addView(copyBtn, clp);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-1, -2);
        rowLp.topMargin = dp(8);
        box.addView(row, rowLp);

        TextView no = dlgBtn(Words.UPD_DLG_LATER, t, false);
        no.setTextSize(13);
        no.setPadding(dp(14), dp(8), dp(14), dp(8));
        no.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
            try { d.dismiss(); } catch (Throwable e) { }
            UpdateCheck.markSeen(MainActivity.this, inf.tag);   // 同版本永久不弹，下个版本照弹
            refreshUpdState();
        } });
        row.addView(no);

        if (!subApp) {   // 副包本来就没有「立即更新」，保持只给复制
            final TextView yes = dlgBtn(Words.UPD_DLG_NOW, t, false);
            yes.setTextSize(13);
            yes.setPadding(dp(14), dp(8), dp(14), dp(8));
            yes.setOnClickListener(new View.OnClickListener() { public void onClick(View x) {
                if (inf.url.length() == 0) { toast(Words.UPD_STATE_FAIL); return; }
                if (!UpdateCheck.canInstall(MainActivity.this)) { toast(Words.UPD_NEED_PERM); UpdateCheck.openInstallSetting(MainActivity.this); return; }
                startDownloadInDialog(d, inf, pb, progTv, yes);
            } });
            LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(-2, -2);
            olp.leftMargin = dp(10);
            row.addView(yes, olp);
        }

        d.setContentView(box);
        d.setCanceledOnTouchOutside(true);   // 点外面／返回＝这次不弹，下次进前台再弹
        android.view.Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            android.view.WindowManager.LayoutParams wp = w.getAttributes();
            wp.dimAmount = 0.55f;
            w.setAttributes(wp);
            int wpx = getResources().getDisplayMetrics().widthPixels - dp(48);
            if (wpx < dp(240)) wpx = dp(240);
            w.setLayout(wpx, -2);
        }
        box.setAlpha(0f);
        box.setScaleX(0.94f);
        box.setScaleY(0.94f);
        d.show();
        box.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).start();
    }

    /** 弹窗里「立即更新」：就地显示百分比＋速度＋剩余时间；下完关窗拉系统安装器。 */
    void startDownloadInDialog(final android.app.Dialog d, final UpdateCheck.Info inf,
                               final android.widget.ProgressBar pb, final TextView progTv, final TextView btn) {
        updDownloading = true;
        updApkPath = null;
        if (btn != null) btn.setEnabled(false);
        pb.setVisibility(View.VISIBLE);
        pb.setProgress(0);
        progTv.setVisibility(View.VISIBLE);
        progTv.setText(Words.UPD_DL_START);
        UpdateCheck.downloadAsync(this, inf, new UpdateCheck.DCB() {
            public void onProgress(final int pct, final long got, final long total, final long bps, final long eta) {
                runOnUiThread(new Runnable() { public void run() {
                    if (pct < 0) { progTv.setText(Words.UPD_VERIFY); return; }
                    pb.setProgress(pct);
                    progTv.setText(String.format(java.util.Locale.ROOT, Words.UPD_DL_PCT_FMT, pct)
                            + "\n" + String.format(java.util.Locale.ROOT, Words.UPD_DL_SPD_FMT, speedText(bps))
                            + "\n" + etaLine(eta));
                } });
            }
            public void onNote(final String msg) {   // 96 号单 A：换中转时说一句
                runOnUiThread(new Runnable() { public void run() {
                    if (progTv != null) { progTv.setVisibility(View.VISIBLE); progTv.setText(msg); }
                } });
            }
            public void onDone(final File f, final boolean ok, final String msg) {
                runOnUiThread(new Runnable() { public void run() {
                    updDownloading = false;
                    if (btn != null) btn.setEnabled(true);
                    if (!ok) {
                        pb.setVisibility(View.GONE);
                        progTv.setText(msg);
                        toast(msg);
                        return;
                    }
                    updApkPath = f.getAbsolutePath();
                    progTv.setText(Words.UPD_READY);
                    try { d.dismiss(); } catch (Throwable t) { }
                    String err = UpdateCheck.install(MainActivity.this, f);
                    if (err != null) toast(err);
                } });
            }
        });
    }

    /** 点首页那一行：没下载过就下（带进度），下好了拉安装器。 */
    void downloadUpdate() {
        if (subPkg()) { copyUpdUrl(); return; }   // 96 号单 E：副包不给装，只给地址
        if (updDownloading) { toast(Words.UPD_DL_START); return; }
        if (updApkPath != null) {
            String err = UpdateCheck.install(this, new File(updApkPath));
            if (err != null) toast(err);
            return;
        }
        if (updInfo == null) { checkUpdateManual(); return; }
        if (!UpdateCheck.canInstall(this)) { toast(Words.UPD_NEED_PERM); UpdateCheck.openInstallSetting(this); return; }
        updDownloading = true;
        updUi(null, Words.UPD_DL_START, 0, true);

        UpdateCheck.downloadAsync(this, updInfo, new UpdateCheck.DCB() {
            public void onProgress(final int pct, final long got, final long total, final long bps, final long eta) {
                runOnUiThread(new Runnable() { public void run() {
                    if (pct < 0) { updUi(null, Words.UPD_VERIFY, 0, true); return; }
                    updUi(null, String.format(java.util.Locale.ROOT, Words.UPD_DL_PCT_FMT, pct)
                            + "，" + speedText(bps) + "，" + etaLine(eta), pct, true);





                } });
            }
            public void onNote(final String msg) {   // 96 号单 A：换中转时说一句
                runOnUiThread(new Runnable() { public void run() {
                if (msg != null) updUi(null, msg, -1, true);
                } });
            }
            public void onDone(final File f, final boolean ok, final String msg) {
                runOnUiThread(new Runnable() { public void run() {
                    updDownloading = false;

                    if (!ok) { updUi(null, msg, -1, true); toast(msg); return; }
                    updApkPath = f.getAbsolutePath();
                    updUi(null, Words.UPD_READY, 100, true);
                    String err = UpdateCheck.install(MainActivity.this, f);
                    if (err != null) toast(err);
                } });
            }
        });
    }

    // 84 号单：进度文案小工具（只有百分比不行，要速度与剩余时间）
    static String speedText(long bps) {
        if (bps <= 0) return Words.UPD_ETA_UNKNOWN;
        if (bps >= 1048576L) return String.format(java.util.Locale.ROOT, "%.1f MB/s", bps / 1048576.0);
        return String.format(java.util.Locale.ROOT, "%.0f KB/s", bps / 1024.0);
    }

    static String etaLine(long sec) {
        if (sec < 0) return String.format(java.util.Locale.ROOT, Words.UPD_DL_ETA_FMT, Words.UPD_ETA_UNKNOWN);
        if (sec < 60) return String.format(java.util.Locale.ROOT, Words.UPD_DL_ETA_FMT, sec + " 秒");
        long m = (sec + 59) / 60;
        if (m < 60) return String.format(java.util.Locale.ROOT, Words.UPD_DL_ETA_FMT, m + " 分钟");
        return String.format(java.util.Locale.ROOT, Words.UPD_DL_ETA_FMT, (m / 60) + " 小时 " + (m % 60) + " 分");
    }

    /** 公告区限高：ScrollView 自己压住最大高度（最多屏幕三分之一）。 */
    static class CapScroll extends android.widget.ScrollView {
        int cap;
        CapScroll(android.content.Context c, int capPx) { super(c); cap = capPx; }
        @Override protected void onMeasure(int w, int h) {
            super.onMeasure(w, h);
            if (cap > 0 && getMeasuredHeight() > cap) setMeasuredDimension(getMeasuredWidth(), cap);
        }
    }

    /** 更新块那两行状态（各自占一行，谁也不压谁）：上次检查时刻 ＋ 已提示的版本。 */
    String updWhenText() {
        long ms = UpdateCheck.lastMs(this);
        return (ms <= 0) ? Words.UPD_STATE_NEVER
                : new java.text.SimpleDateFormat("M 月 d 日 HH:mm", java.util.Locale.ROOT).format(new java.util.Date(ms));
    }

    String updSeenText() {
        String seen = UpdateCheck.seenVer(this);
        if (seen == null || seen.length() == 0) return Words.UPD_STATE_NOBUB;
        // 记下的版本若已不比本机新（早就装上了），这条记录就没意义，别再摆在界面上
        try {
            if (UpdateCheck.cmp(UpdateCheck.parseVer(seen), UpdateCheck.parseVer(UpdateCheck.localVer(this))) <= 0)
                return Words.UPD_STATE_NOBUB;
        } catch (Throwable t) { }
        return seen;
    }

    /** 母标题右侧那一截（收起也看得见）：上次检查 15:31 */
    String updTagText() {
        long ms = UpdateCheck.lastMs(this);
        return (ms <= 0) ? Words.UPD_TAG_NEVER
                : String.format(java.util.Locale.ROOT, Words.UPD_TAG_FMT,
                        new java.text.SimpleDateFormat("HH:mm", java.util.Locale.ROOT).format(new java.util.Date(ms)));
    }


    /** 线上版本号去掉前缀 v（显示用）。 */
    static String stripV(String v) {
        if (v == null) return "";
        String s = v.trim();
        if (s.length() > 0 && (s.charAt(0) == 'v' || s.charAt(0) == 'V')) s = s.substring(1);
        return s;
    }

    /** 96 号单 D：复制下载地址 —— 写完读回剪贴板，读回一致才算成。 */
    void copyUpdUrl() {
        String u = UpdateCheck.infoUrl(this);
        if (u == null || u.length() == 0) { toast(Words.UPD_COPY_NONE); return; }
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("reticle-update-url", u));
            String back = "";
            try {
                ClipData cd = cm.getPrimaryClip();
                if (cd != null && cd.getItemCount() > 0) back = String.valueOf(cd.getItemAt(0).coerceToText(this));
            } catch (Throwable t) { }
            if (back != null && back.equals(u)) { toast(Words.UPD_COPY_OK); }
            else { toast(Words.UPD_COPY_FAIL); UpdateCheck.log(this, "复制地址后读回不一致"); }
        } catch (Throwable t) {
            toast(Words.UPD_COPY_FAIL);
        }
    }

    /** 96 号单 E：副包 app.reticle.b 点更新会下主包（包名冲突）⇒ 只给地址，不在这里装。 */
    boolean subPkg() {
        try { return getPackageName().endsWith(".b"); } catch (Throwable t) { return false; }
    }

    /** ★137／★138（2026-10-23）：是不是「岛包」（包名＝PKG_ISLAND，伪装成地图的本地自用包）。
     *  原子岛／实况通知／空闲小工具只对它成立；主包与副包一律 false。 */
    boolean isIsland() {
        try { return PKG_ISLAND.equals(getPackageName()); } catch (Throwable t) { return false; }
    }

    /** 改更新源（镜像／内网／验收用假源）；留空＝官方。只换检查地址，不换下载地址。 */
    void askUpdApi() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(true);
        et.setText(UpdateCheck.apiOverride(this));
        et.setHint(UpdateCheck.DEFAULT_API);
        reticleDialog(Words.UPD_API_DLG_T, Words.UPD_API_DLG_A, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                String v = et.getText().toString().trim();
                if (v.length() > 0 && !(v.startsWith("http://") || v.startsWith("https://"))) { toast(Words.UPD_API_BAD); return; }
                UpdateCheck.setApiOverride(MainActivity.this, v);
                toast(Words.UPD_API_SET);
                rebuildConfUi();
            }
        });
    }

    static String mb(long b) {
        if (b <= 0) return "";
        if (b >= 1048576L) return String.format(java.util.Locale.ROOT, "%.1f MB", b / 1048576.0);
        return String.format(java.util.Locale.ROOT, "%.0f KB", b / 1024.0);
    }

    // ==== ★139（2026-10-23）· 安卓实况通知（界面） ====

    interface NotifierIntCB { void onValue(int v); }




    /** 通用整数输入框：越界夹到边界再存。 */
    void askInt(String title, String msg, final int cur, final int lo, final int hi, final NotifierIntCB cb) {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setText("" + cur);
        try { et.setSelection(et.getText().length()); } catch (Throwable t) { }
        final NotifierIntCB fcb = cb;
        reticleDialog(title, msg, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                int v = cur;
                try { v = Integer.parseInt(et.getText().toString().trim()); } catch (Throwable t) { return; }
                if (v < lo) v = lo;
                if (v > hi) v = hi;
                fcb.onValue(v);
                rebuildConfUi();
            }
        });
    }

    /** 功耗更新间隔：支持 0.5 秒，存毫秒。 */
    void askPowerSec() {
        final android.widget.EditText et = new android.widget.EditText(this);
        et.setSingleLine(true);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        et.setText(String.format(java.util.Locale.US, "%.1f", Notifier.powerMs(this) / 1000f));
        try { et.setSelection(et.getText().length()); } catch (Throwable t) { }
        reticleDialog(Words.LV_POWER_SEC_T, Words.LV_POWER_SEC_D, et, Words.CF_DLG_CANCEL, Words.CF_DLG_OK, new Runnable() {
            public void run() {
                float s = 1f;
                try { s = Float.parseFloat(et.getText().toString().trim()); } catch (Throwable t) { return; }
                if (s < 0.5f) s = 0.5f;
                if (s > 60f) s = 60f;
                Notifier.setPowerMs(MainActivity.this, Math.round(s * 1000f));
                rebuildConfUi();
            }
        });
    }

    String textLinesDesc() {
        try {
            String[] seg = Notifier.widgetSegs(this);
            if (seg.length == 0) return Words.CF_WIDGET_UNSET;
            String first = seg[0].length() > 10 ? seg[0].substring(0, 10) + "…" : seg[0];
            return String.format(java.util.Locale.ROOT, Words.CF_LIVE_LINE_FMT, seg.length, first);
        } catch (Throwable t) { return Words.CF_WIDGET_UNSET; }
    }

}

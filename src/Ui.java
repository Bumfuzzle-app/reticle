package app.reticle;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 1.1.52 · 「鹈鹕玻璃」设计系统（全应用唯一视觉源）
 *
 * 三层结构，谁都不许在界面里另写一套：
 *   ① 底：Mesh 背景，网格光晕 ＋ 一枚淡淡的瞄准环（它必须留在底上，玻璃才有东西可糊）
 *   ② 玻璃：GlassCard 自绘，先铺背景的模糊片，再叠白雾／黑雾 ＋ 顶部高光 ＋ 发丝描边 ＋ 投影
 *   ③ 字：追踪字号与三档墨色，越大越淡
 *
 * 层级模糊：level 0 不糊（纯色小片）／1 轻（按钮、chip）／2 中（卡片）／3 重（对话框、导航）
 * 所有动效只用 ViewPropertyAnimator 走变换（平移／缩放／透明度），不碰 layout，滚动不掉帧
 */
public class Ui {

    public final static int LIGHT = 0, DARK = 1, BLACK = 2;

    public final static Interpolator EASE = new PathInterpolator(0.2f, 0.0f, 0.0f, 1f);
    public final static Interpolator EASE_OUT = new PathInterpolator(0.16f, 1.0f, 0.3f, 1f);
    public final static Interpolator SPRING = new PathInterpolator(0.22f, 1.12f, 0.36f, 1f);

    // ───────── 色板，浅 / 深 / 极夜，三档一次到位 ─────────
    static final int[] PAGE   = {0xFFEFF1F6, 0xFF0A0C10, 0xFF000000};
    static final int[] INK    = {0xFF11141A, 0xFFF2F4F8, 0xFFEDF0F5};
    static final int[] INK2   = {0xFF5B6470, 0xFF9CA5B3, 0xFF98A1AD};
    static final int[] INK3   = {0xFF888F9C, 0xFF6B7380, 0xFF69717D};
    static final int[] AMBER  = {0xFFB97413, 0xFFE3A657, 0xFFE3A657};
    static final int[] GOOD   = {0xFF0E835B, 0xFF57D5A5, 0xFF57D5A5};
    static final int[] BAD    = {0xFFC8443C, 0xFFFF8B80, 0xFFFF8B80};

    // 玻璃面：白雾浓度、上沿高光、下沿衬线
    static final int[] G_FILL = {0xD6FFFFFF, 0x24FFFFFF, 0x1EFFFFFF};
    static final int[] G_LINE = {0x14000000, 0x24FFFFFF, 0x1CFFFFFF};
    static final int[] G_HI   = {0xB3FFFFFF, 0x33FFFFFF, 0x2BFFFFFF};
    // 淡底块（按钮／chip／胶囊）
    static final int[] G_SOFT = {0x120F1218, 0x1AFFFFFF, 0x17FFFFFF};
    // 选中态（深色药丸，浅色主题里最重的一块）
    static final int[] G_ON   = {0xFF14171D, 0xFFF0F2F7, 0xFFF0F2F7};

    // ───────── 档位 ─────────
    public static int tone(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences("settings", Context.MODE_PRIVATE);
            int mode = sp.getInt("theme_mode", 0);
            boolean night;
            if (mode == 2) night = true;
            else if (mode == 1) night = false;
            else night = (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            if (!night) return LIGHT;
            return sp.getBoolean("black_night", false) ? BLACK : DARK;
        } catch (Throwable t) { return LIGHT; }
    }

    public static int c(Context c, int[] tri) {
        int t = tone(c);
        if (t < 0 || t > 2) t = 0;
        return tri[t];
    }

    public static int ink(Context c)  { return c(c, INK); }
    public static int ink2(Context c) { return c(c, INK2); }
    public static int ink3(Context c) { return c(c, INK3); }
    public static int amber(Context c) { return c(c, AMBER); }
    public static int good(Context c) { return c(c, GOOD); }
    public static int bad(Context c)  { return c(c, BAD); }
    public static int page(Context c) { return c(c, PAGE); }
    public static int soft(Context c) { return c(c, G_SOFT); }

    public static float dpf(Context c, float v) { return v * c.getResources().getDisplayMetrics().density; }
    public static int dp(Context c, float v) { return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f); }

    // ═══════════════ ① 底面 ═══════════════

    /** 给任意根视图铺底：网格光晕 ＋ 瞄准环。必须在 setContentView 之前后都行，随用随调。 */
    public static void paint(View root) {
        try { root.setBackground(new Mesh(root.getContext(), tone(root.getContext()))); }
        catch (Throwable t) { }
    }

    /** 网格背景：底色 ＋ 三团光 ＋ 一枚环。环是玻璃的"证据"，被卡片盖住时会被糊掉。 */
    public static class Mesh extends Drawable {
        final int tone;
        final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF box = new RectF();
        Shader s1, s2, s3;
        Path ring, ring2;

        public Mesh(Context ctx, int t) { tone = t; dens = ctx.getResources().getDisplayMetrics().density; }

        @Override protected void onBoundsChange(Rect b) {
            box.set(b);
            float w = b.width(), h = b.height();
            int t = tone;
            if (t == LIGHT) {
                s1 = new RadialGradient(b.left + w * 0.92f, b.top + h * 0.045f, w * 0.72f,
                        0x33F2B267, 0x00F2B267, Shader.TileMode.CLAMP);
                s2 = new RadialGradient(b.left + w * 0.02f, b.top + h * 0.58f, w * 0.80f,
                        0x227C9CFF, 0x007C9CFF, Shader.TileMode.CLAMP);
                s3 = new RadialGradient(b.left + w * 0.86f, b.top + h * 0.95f, w * 0.55f,
                        0x14FFB6A0, 0x00FFB6A0, Shader.TileMode.CLAMP);
            } else if (t == DARK) {
                s1 = new RadialGradient(b.left + w * 0.92f, b.top + h * 0.03f, w * 0.70f,
                        0x22E0A45E, 0x00E0A45E, Shader.TileMode.CLAMP);
                s2 = new RadialGradient(b.left + w * 0.00f, b.top + h * 0.62f, w * 0.82f,
                        0x2A6D7DFF, 0x006D7DFF, Shader.TileMode.CLAMP);
                s3 = null;
            } else {
                s1 = new RadialGradient(b.left + w * 0.92f, b.top + h * 0.03f, w * 0.62f,
                        0x16E0A45E, 0x00E0A45E, Shader.TileMode.CLAMP);
                s2 = new RadialGradient(b.left + w * 0.00f, b.top + h * 0.62f, w * 0.78f,
                        0x1C6D7DFF, 0x006D7DFF, Shader.TileMode.CLAMP);
                s3 = null;
            }
            // 瞄准环：外环 ＋ 内环 ＋ 四枚刻度
            ring = new Path();
            float cx = b.left + w * 0.80f, cy = b.top + h * 0.135f, r = w * 0.40f;
            ring.addCircle(cx, cy, r, Path.Direction.CW);
            ring2 = new Path();
            ring2.addCircle(cx, cy, r * 0.66f, Path.Direction.CW);
        }

        @Override public void draw(Canvas cv) {
            Rect b = getBounds();
            cv.drawColor(PAGE[tone]);
            if (s1 != null) { glow.setShader(s1); cv.drawRect(b, glow); }
            if (s2 != null) { glow.setShader(s2); cv.drawRect(b, glow); }
            if (s3 != null) { glow.setShader(s3); cv.drawRect(b, glow); }
            glow.setShader(null);
            if (ring != null) {
                line.setStyle(Paint.Style.STROKE);
                line.setStrokeWidth(Math.max(1f, dpfFrom(cv) * 1.1f));
                line.setColor(tone == LIGHT ? 0x1411141A : 0x18FFFFFF);
                cv.drawPath(ring, line);
                line.setColor(tone == LIGHT ? 0x0A11141A : 0x0EFFFFFF);
                cv.drawPath(ring2, line);
            }
        }

        float dens = 1f;
        float dpfFrom(Canvas cv) { return dens; }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.OPAQUE; }
    }

    // ═══════════════ ② 玻璃 ═══════════════

    /** 全屏背景的模糊拷贝，只造一次；玻璃卡片按自己位置取一块贴上去。 */
    public static class Backdrop {
        static final float SCALE = 0.17f;
        static Bitmap bmp;
        static int bTone = -1, bW = 0, bH = 0;
        static final Rect src = new Rect();

        public static Bitmap of(Context c, int tone) {
            try {
                int w = c.getResources().getDisplayMetrics().widthPixels;
                int h = c.getResources().getDisplayMetrics().heightPixels;
                if (bmp != null && bTone == tone && bW == w && bH == h) return bmp;
                int bw = Math.max(24, (int) (w * SCALE)), bh = Math.max(24, (int) (h * SCALE));
                Bitmap b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(b);
                cv.scale(bw / (float) w, bh / (float) h);
                Mesh m = new Mesh(c, tone);
                m.setBounds(0, 0, w, h);
                m.draw(cv);
                bmp = b; bTone = tone; bW = w; bH = h;
                return b;
            } catch (Throwable t) { return null; }
        }
    }

    /** 真背景：把窗口内容按 10% 画进一张小图，玻璃卡从中取自己那一块当底。
     *  比"重画一遍网格"真 —— 卡片后面滚过去的是什么，它就糊什么；滚动停下会重拍。 */
    public static class Shot {
        static final float SCALE = 0.06f;
        static Bitmap bmp;
        static int tw = -1, th = -1, bw = 0, bh = 0;
        static boolean busy = false, dirty = true;
        public static boolean capturing = false;   // 截图期间玻璃只画雾，别把自己上一帧的亮边采回去
        static View root;

        static final Runnable REFRESH = new Runnable() {
            public void run() {
                dirty = true;
                if (root != null) root.invalidate();
            }
        };

        /** 画面变了（切页、换主题、刷新）就调它，下一个绘制周期重拍 */
        public static void stale() { dirty = true; }

        /** 滚动中别每帧截，停下 110ms 再重拍 */
        public static void poke() {
            if (root == null) { dirty = true; return; }
            root.removeCallbacks(REFRESH);
            root.postDelayed(REFRESH, 110L);
        }

        public static Bitmap of(View host) {
            try {
                if (!dirty && bmp != null) return bmp;
                if (busy) return bmp;
                View deco = host;
                while (deco.getParent() instanceof View) deco = (View) deco.getParent();
                int W = deco.getWidth(), H = deco.getHeight();
                if (W <= 0 || H <= 0) return bmp;
                root = deco;
                busy = true;
                capturing = true;
                Bitmap b = null;
                try {
                    bw = Math.max(24, (int) (W * SCALE));
                    bh = Math.max(24, (int) (H * SCALE));
                    b = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
                    Canvas cv = new Canvas(b);
                    cv.scale(bw / (float) W, bh / (float) H);
                    deco.draw(cv);
                } catch (Throwable t) {
                    if (b != null) b.recycle();
                    b = null;
                } finally {
                    busy = false;
                    capturing = false;
                }
                if (b != null) { bmp = b; tw = W; th = H; dirty = false; }
                return bmp;
            } catch (Throwable t) { return bmp; }
        }

        /** 窗口像素 → 小图像素 */
        public static float kx() { return tw > 0 ? bw / (float) tw : SCALE; }
        public static float ky() { return th > 0 ? bh / (float) th : SCALE; }
    }

    /** 玻璃底：模糊背景片 ＋ 雾 ＋ 上沿高光 ＋ 发丝描边。 */
    public static class GlassBg extends Drawable {
        final View host;
        final int tone, level;
        int radiusPx;
        boolean on = false;
        final Paint bmpP = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
        final Paint fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint sheenP = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path clip = new Path();
        final RectF rf = new RectF();
        final Rect srcR = new Rect();
        final int[] loc = new int[2];
        Shader lineS, sheenS;

        public GlassBg(View host, int level, int cornerDp) {
            this.host = host;
            this.level = level;
            this.tone = tone(host.getContext());
            this.radiusPx = dp(host.getContext(), cornerDp);
        }

        public void setCorner(int dp) { radiusPx = dp(host.getContext(), dp); invalidateSelf(); }
        public void setOn(boolean v) { on = v; invalidateSelf(); }

        @Override protected void onBoundsChange(Rect b) {
            rf.set(b);
            clip.reset();
            clip.addRoundRect(rf, radiusPx, radiusPx, Path.Direction.CW);
            lineS = new LinearGradient(0, b.top, 0, b.bottom,
                    on ? (tone == LIGHT ? 0xFFC08A2E : 0xFFE3A657) : G_HI[tone],
                    on ? (tone == LIGHT ? 0x66B97413 : 0x66E3A657) : G_LINE[tone],
                    Shader.TileMode.CLAMP);
            sheenS = new LinearGradient(0, b.top, 0, b.top + b.height() * 0.52f,
                    tone == LIGHT ? 0x66FFFFFF : 0x14FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP);
        }

        @Override public void draw(Canvas cv) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            int save = cv.save();
            cv.clipPath(clip);

            // ① 雾：一层匀质白纱。不采样屏幕 —— 采样会把邻近卡片的字糊进来，看着脏
            int a = level >= 4 ? 0xFF : (level >= 3 ? 0xF0 : (level == 2 ? 0xE6 : 0xCC));
            int base = G_FILL[tone];
            int col = (base & 0x00FFFFFF) | ((base >>> 24) * a / 0xE8 << 24);
            fillP.setStyle(Paint.Style.FILL);
            fillP.setShader(null);
            fillP.setColor(col);
            cv.drawRect(b, fillP);

            // ② 上沿一抹光：玻璃的厚度
            sheenP.setShader(sheenS);
            cv.drawRect(b, sheenP);
            sheenP.setShader(null);
            cv.restoreToCount(save);

            // ③ 发丝描边（半个像素，压在轮廓上）
            lineP.setStyle(Paint.Style.STROKE);
            lineP.setStrokeWidth(Math.max(1f, dpf(host.getContext(), 0.9f)));
            lineP.setShader(lineS);
            float inset = lineP.getStrokeWidth() / 2f;
            rf.inset(inset, inset);
            cv.drawRoundRect(rf, radiusPx, radiusPx, lineP);
            lineP.setShader(null);
            rf.inset(-inset, -inset);
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** 玻璃卡：大圆角 ＋ 投影 ＋ 可按压。子视图自己往里加，内边距由调用方定。 */
    public static class GlassCard extends FrameLayout {
        public final GlassBg glass;
        public int cornerDp = 32;
        float elevDp = 9f;

        public GlassCard(Context c) { this(c, 32, 2); }

        public GlassCard(Context c, int corner, int level) {
            super(c);
            cornerDp = corner;
            glass = new GlassBg(this, level, corner);
            setBackground(glass);
            setClipToOutline(true);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override public void getOutline(View v, android.graphics.Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(getContext(), cornerDp));
                }
            });
            setElevation(dpf(c, elevDp));
            try {
                if (Build.VERSION.SDK_INT >= 28) {
                    setOutlineSpotShadowColor(tone(c) == LIGHT ? 0x24000000 : 0x66000000);
                    setOutlineAmbientShadowColor(tone(c) == LIGHT ? 0x0E000000 : 0x33000000);
                }
            } catch (Throwable t) { }
        }

        public void setShadow(float dpv) {
            elevDp = dpv;
            setElevation(dpf(getContext(), dpv));
        }

        public void setOn(boolean v) { glass.setOn(v); }

        @Override protected void dispatchDraw(Canvas c) {
            if (Shot.capturing) return;   // 截底图时不画卡片内容，免得照镜子
            super.dispatchDraw(c);
        }

        public GlassCard pressable() {
            setClickable(true);
            setFocusable(true);
            press(this);
            return this;
        }
    }

    /** 把 MaterialButton 统一成白玻璃药丸：primary 是实心白＋发丝边，次级只留字 */
    public static void pill(com.google.android.material.button.MaterialButton b, boolean primary) {
        if (b == null) return;
        Context ctx = b.getContext();
        try {
            b.setAllCaps(false);
            b.setElevation(0f);
            b.setCornerRadius(dp(ctx, 999));
            b.setInsetTop(0);
            b.setInsetBottom(0);
            b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    primary ? (tone(ctx) == LIGHT ? 0xF2FFFFFF : 0x1FFFFFFF) : 0x00000000));
            b.setTextColor(primary ? ink(ctx) : ink2(ctx));
            b.setTypeface(MED);
            b.setStrokeWidth(primary ? Math.max(1, dp(ctx, 1)) : 0);
            b.setStrokeColor(android.content.res.ColorStateList.valueOf(c(ctx, G_LINE)));
            int ph = dp(ctx, 22), pv = dp(ctx, 8);
            b.setPadding(ph, pv, ph, pv);
        } catch (Throwable t) { }
    }

    /** 通用按压缩放：只动变换，不走 layout，不加层。 */
    /** 上下边缘渐隐：滚到边界时内容柔和化掉，不留硬切 */
    public static void fade(View v, int dpLen) {
        try {
            v.setVerticalFadingEdgeEnabled(true);
            v.setFadingEdgeLength(dp(v.getContext(), dpLen));
        } catch (Throwable t) { }
    }

    public static void press(final View v) {
        if (v == null) return;
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View view, MotionEvent e) {
                try {
                    switch (e.getActionMasked()) {
                        case MotionEvent.ACTION_DOWN:
                            view.animate().cancel();
                            view.animate().scaleX(0.972f).scaleY(0.972f).setDuration(110).setInterpolator(EASE_OUT).start();
                            break;
                        case MotionEvent.ACTION_UP:
                        case MotionEvent.ACTION_CANCEL:
                            view.animate().cancel();
                            view.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(SPRING).start();
                            break;
                    }
                } catch (Throwable t) { }
                return false;
            }
        });
    }

    /** 涟漪：圆角形状的 RippleDrawable（比系统 selectableItemBackground 更贴形状）。 */
    public static void ripple(View v) {
        try {
            Context c = v.getContext();
            GradientDrawable mask = new GradientDrawable();
            mask.setShape(GradientDrawable.RECTANGLE);
            mask.setCornerRadius(dp(c, 26));
            int col = tone(c) == LIGHT ? 0x14000000 : 0x0CFFFFFF;
            if (Build.VERSION.SDK_INT >= 21) {
                v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(col), null, mask));
            }
        } catch (Throwable t) { }
    }

    /** 淡底块 ＋ 发丝边的小片（chip／按钮／胶囊）：不糊，level=1。 */
    public static class ChipBg extends Drawable {
        final int tone;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF rf = new RectF();
        int radiusPx;
        boolean filled = false, on = false;
        int fillColor = 0;
        Shader sheen;

        public ChipBg(Context c, int cornerDp) {
            tone = tone(c);
            radiusPx = dp(c, cornerDp);
        }
        public ChipBg fill(int color) { filled = true; fillColor = color; return this; }
        public ChipBg on(boolean v) { on = v; return this; }

        @Override protected void onBoundsChange(Rect b) {
            rf.set(b);
            sheen = new LinearGradient(0, b.top, 0, b.top + Math.max(1f, b.height() * 0.62f),
                    (on || filled) ? 0x33FFFFFF : (tone == LIGHT ? 0x7AFFFFFF : 0x26FFFFFF),
                    0x00FFFFFF, Shader.TileMode.CLAMP);
        }

        @Override public void draw(Canvas cv) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            float r = Math.min(radiusPx, Math.min(b.width(), b.height()) / 2f);
            if (on) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(G_ON[tone]);
                cv.drawRoundRect(rf, r, r, p);
            } else if (filled) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(fillColor);
                cv.drawRoundRect(rf, r, r, p);
            } else {
                p.setStyle(Paint.Style.FILL);
                p.setColor(G_SOFT[tone]);
                cv.drawRoundRect(rf, r, r, p);
            }
            // 上沿高光：浅色下一层薄白渐变，玻璃的硬信号；实心时只留一点点
            if (sheen != null) {
                p.setStyle(Paint.Style.FILL);
                p.setShader(sheen);
                cv.drawRoundRect(rf, r, r, p);
                p.setShader(null);
            }
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(tone == LIGHT ? 1.1f : 1f);
            p.setColor(on ? 0x00000000 : G_LINE[tone]);
            cv.drawRoundRect(rf, r, r, p);
        }
        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    /** 只在底边画一根发丝线：折叠块里的「行」用它，卡片表面只留一层玻璃，不再叠第二层。 */
    public static class Hair extends Drawable {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float w;

        public Hair(Context c) {
            w = Math.max(1f, dpf(c, 0.9f));
            p.setColor(tone(c) == LIGHT ? 0x14000000 : 0x1FFFFFFF);
        }

        @Override public void draw(Canvas cv) {
            Rect b = getBounds();
            if (b.isEmpty()) return;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(w);
            float y = b.bottom - w / 2f;
            cv.drawLine(b.left, y, b.right, y, p);
        }

        @Override public void setAlpha(int a) { }
        @Override public void setColorFilter(android.graphics.ColorFilter cf) { }
        @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    }

    // ═══════════════ ③ 字 ═══════════════

    public final static Typeface MED = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public final static Typeface BOLD = Typeface.create("sans-serif", Typeface.BOLD);

    public static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    public static TextView medium(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color);
        t.setTypeface(MED);
        return t;
    }

    /** 小节标签：小字号 ＋ 大字距 ＋ 一粒琥珀点。 */
    public static View sectionLabel(Context c, String s) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(c, 8), dp(c, 26), dp(c, 8), dp(c, 12));

        View dot = new View(c);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor((amber(c) & 0x00FFFFFF) | 0xB0000000);
        dot.setBackground(g);
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(c, 5), dp(c, 5));
        dlp.rightMargin = dp(c, 9);
        row.addView(dot, dlp);

        TextView t = text(c, s, 11.5f, ink3(c));
        t.setTypeface(MED);
        t.setLetterSpacing(0.14f);
        t.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(t);
        return row;
    }

    /** 图标 chip：方底圆角 ＋ 居中图标，tile 与 statTile 共用。 */
    public static FrameLayout iconChip(Context c, int iconRes, int sizeDp, int tint) {
        FrameLayout f = new FrameLayout(c);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.RECTANGLE);
        g.setCornerRadius(dpf(c, sizeDp * 0.34f));
        g.setColor(soft(c));
        f.setBackground(g);
        android.widget.ImageView iv = new android.widget.ImageView(c);
        iv.setImageResource(iconRes);
        iv.setImageTintList(android.content.res.ColorStateList.valueOf(tint));
        int pad = dp(c, sizeDp * 0.26f);
        iv.setPadding(pad, pad, pad, pad);
        f.addView(iv, new FrameLayout.LayoutParams(-1, -1));
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return f;
    }

    /** 状态胶囊：选中态深色药丸，未选中淡底。 */
    public static TextView pill(Context c, String s, boolean on) {
        TextView t = text(c, s, 11f, on ? (tone(c) == LIGHT ? 0xFFFFFFFF : 0xFF11141A) : ink2(c));
        t.setTypeface(MED);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 10), dp(c, 5), dp(c, 10), dp(c, 5));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dpf(c, 999));
        g.setColor(on ? G_ON[tone(c)] : G_SOFT[tone(c)]);
        t.setBackground(g);
        return t;
    }

    // ═══════════════ ④ 动效 ═══════════════

    /** 页面进场：淡入 ＋ 抬起 12dp ＋ 由 0.988 归位。只走变换。 */
    public static void pageIn(View page, int dir, boolean saveState) {
        if (page == null) return;
        page.animate().cancel();
        page.setAlpha(0f);
        page.setTranslationY(dpf(page.getContext(), 14f));
        page.setTranslationX(dpf(page.getContext(), dir == 0 ? 0f : 10f * dir));
        page.setScaleX(0.985f);
        page.setScaleY(0.985f);
        page.animate().alpha(1f).translationY(0f).translationX(0f).scaleX(1f).scaleY(1f)
                .setDuration(300).setInterpolator(EASE_OUT).start();
    }

    /** 页面出场：淡出 ＋ 上浮，交叠在新页之下。 */
    public static void pageOut(final View page) {
        if (page == null) return;
        page.animate().cancel();
        page.animate().alpha(0f).translationY(-dpf(page.getContext(), 10f))
                .scaleX(0.992f).scaleY(0.992f)
                .setDuration(180).setInterpolator(EASE).start();
    }

    /** 首屏逐条落位：只给一页里的直接子视图排队，最多 9 个，超出的一起淡入。 */
    public static void stagger(ViewGroup box) {
        if (box == null) return;
        int n = box.getChildCount();
        int shown = 0;
        for (int i = 0; i < n; i++) {
            final View ch = box.getChildAt(i);
            if (ch == null || ch.getVisibility() != View.VISIBLE) continue;
            ch.animate().cancel();
            boolean tall = ch.getHeight() > dpf(ch.getContext(), 200f);
            int cap = shown < 9 ? shown : 9;
            long d = cap * 26L;
            ch.setAlpha(0f);
            ch.setTranslationY(dpf(ch.getContext(), 16f));
            ch.animate().alpha(1f).translationY(0f)
                    .setStartDelay(d).setDuration(320).setInterpolator(EASE_OUT).start();
            if (tall) shown += 2; else shown++;
        }
    }

    /** 配置页入场：胶囊一块一块浮上来。只做透明度与位移，错峰按块数算，结尾不拖尾。 */
    public static void confIn(ViewGroup box) {
        if (box == null) return;
        int n = box.getChildCount();
        int shown = 0;
        for (int i = 0; i < n; i++) {
            final View ch = box.getChildAt(i);
            if (ch == null || ch.getVisibility() != View.VISIBLE) continue;
            ch.animate().cancel();
            int cap = shown < 10 ? shown : 10;
            long d = 40L + cap * 30L;
            ch.setAlpha(0f);
            ch.setTranslationY(dpf(ch.getContext(), 12f));
            ch.animate().alpha(1f).translationY(0f)
                    .setStartDelay(d).setDuration(340).setInterpolator(EASE_OUT).start();
            if (ch.getHeight() > dpf(ch.getContext(), 240f)) shown += 2; else shown++;
        }
    }

    /** 把页面里所有正在动的子视图复位（切页／销毁前必须调，防半透明残影）。 */
    public static void resetAnim(ViewGroup box) {
        if (box == null) return;
        for (int i = 0; i < box.getChildCount(); i++) {
            View ch = box.getChildAt(i);
            if (ch == null) continue;
            try {
                ch.animate().cancel();
                ch.setAlpha(1f);
                ch.setTranslationY(0f);
            } catch (Throwable t) { }
        }
    }

    /** 对话框：透明底 ＋（Android 12 起）窗后模糊 ＋ 进场弹起。 */
    public static void dialogWindow(Dialog d, View panel) {
        try {
            android.view.Window w = d.getWindow();
            if (w == null) return;
            w.setBackgroundDrawable(new ColorDrawable(0));
            w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            android.view.WindowManager.LayoutParams wp = w.getAttributes();
            wp.dimAmount = 0.42f;
            w.setAttributes(wp);
            if (Build.VERSION.SDK_INT >= 31) {
                try {
                    w.addFlags(android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
                    w.getAttributes().setBlurBehindRadius(dp(panel.getContext(), 26));
                    w.setAttributes(w.getAttributes());
                } catch (Throwable t) { }
            }
        } catch (Throwable t) { }
    }

    public static void dialogIn(View panel) {
        if (panel == null) return;
        panel.setAlpha(0f);
        panel.setScaleX(0.94f);
        panel.setScaleY(0.94f);
        panel.setTranslationY(dpf(panel.getContext(), 18f));
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                .setDuration(260).setInterpolator(SPRING).start();
    }
    /** 药丸／控件底色：浅色是实心白，深色与极夜是极淡的白纱 */
    public static int pillFill(Context c) {
        int t = tone(c);
        return t == LIGHT ? 0xF2FFFFFF : (t == DARK ? 0x1FFFFFFF : 0x1AFFFFFF);
    }

    public static int onFill(Context c) { return c(c, G_ON); }
    public static int onFillText(Context c) { return tone(c) == LIGHT ? 0xFFFFFFFF : 0xFF11141A; }

    /** 开关：开＝墨色轨道＋反色圆点，关＝淡灰轨道。 */
    public static void switchColors(com.google.android.material.materialswitch.MaterialSwitch sw) {
        try {
            Context c = sw.getContext();
            boolean light = tone(c) == LIGHT;
            int on = light ? 0xFFB97413 : 0xFFE3A657;
            int onDot = light ? 0xFFFFFFFF : 0xFF1A1206;
            int off = light ? 0x1A0F1218 : 0x26FFFFFF;
            int offDot = light ? 0xFFFFFFFF : 0xFF6E7684;
            android.content.res.ColorStateList track = new android.content.res.ColorStateList(
                    new int[][]{ {android.R.attr.state_checked}, new int[]{} },
                    new int[]{ on, off });
            android.content.res.ColorStateList thumb = new android.content.res.ColorStateList(
                    new int[][]{ {android.R.attr.state_checked}, new int[]{} },
                    new int[]{ onDot, offDot });
            sw.setTrackTintList(track);
            sw.setThumbTintList(thumb);
        } catch (Throwable t) { }
    }
}

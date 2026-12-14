package app.reticle;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import java.io.InputStream;

/**
 * 12-04 · 「关于作者」页顶部那张立绘卡（1080×675 设计坐标，宽高比 8:5）。
 *
 * 一幕：Smile / DeepSeek 从左边弹进来 → 剪影与两团光晕一起淡到低透明 →
 * 闪一下（白闪 ＋ 整屏负片）→ 彩版立绘接上。
 *
 * 三条约定：
 * · 全按 1080×675 画，只按宽度等比缩，换机型不改数。
 * · 剪影与彩版是同一张位图、同一个 dst，SRC_IN 压成单色，衔接时不许位移。
 * · 播完停帧，不留常驻动画。
 */
public class AuthorHero extends View {

    static final float DW = 1080f, DH = 675f;
    static final float R = 74f;   // 卡片圆角（12-05 44→64→74）
    static final long TOTAL = 1640L;

    static final long T_TITLE = 0,    D_TITLE = 620;
    static final long T_SUB = 90,     D_SUB = 560;
    static final long T_SIL = 800,    D_SIL = 350;
    static final long T_FLASH = 1200, D_FLASH = 180;
    static final long T_COLOR = 1260, D_COLOR = 380;

    /** 源图里人物实际占的范围（1400×788 那张，去掉两侧空白） */
    static final float SRC_L = 0.308f, SRC_R = 0.985f;

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    final Paint pf = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint mask = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Rect dst = new Rect();
    final Rect src = new Rect();
    final Path round = new Path();
    final RectF card = new RectF();

    final boolean light;
    final int cInk, cWashTop, cWashBot, cSil, cGlowA, cGlowB, cEdge;

    Bitmap fig;
    float t = 0f;
    static final long GLOW_CYCLE = 12000L;   // 两团光晕转一圈的时长（12-05 20s→12s，转得更快）
    float phase = 0f;
    boolean started = false;
    boolean frozen = false;   // 12-15：作者页改静态，入场与光晕都不再跑
    ValueAnimator anim;
    final Paint negPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    static final long NEG_MS = 170;   // 负片窗口（12-05 130→170，闪得久一点）

    /** 播完之后光晕继续转，20fps 就够，慢光看不出帧 */
    final Runnable tick = new Runnable() {
        public void run() {
            if (frozen) return;
            phase = (SystemClock.uptimeMillis() % GLOW_CYCLE) / (float) GLOW_CYCLE;
            if (t >= TOTAL) invalidate();
            postDelayed(this, 50);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        removeCallbacks(tick);
        postDelayed(tick, 50);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        final float r = w * R / DW;
        setOutlineProvider(new android.view.ViewOutlineProvider() {
            public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r);
            }
        });
        setClipToOutline(true);
    }

    static final OvershootInterpolator POP = new OvershootInterpolator(1.35f);
    static final DecelerateInterpolator DEC = new DecelerateInterpolator();

    public AuthorHero(Context c) {
        super(c);
        light = Ui.tone(c) == Ui.LIGHT;
        cInk = light ? 0xFF14161C : 0xFFF3F5FB;
        cWashTop = light ? 0xFFFFFFFF : 0xFF151922;
        cWashBot = light ? 0xFFEDEFF6 : 0xFF090B10;
        cSil = light ? 0xFF07080B : 0xFFDFE4F0;   // 深色底上纯黑看不见，换亮剪影
        cGlowA = light ? 0xFFF2B267 : 0xFFE0A45E;
        cGlowB = light ? 0xFF7C9CFF : 0xFF6D7DFF;
        cEdge = light ? 0x14101018 : 0x1FFFFFFF;
        pt.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        pf.setFilterBitmap(true);
        sil().setColorFilter(new PorterDuffColorFilter(cSil, PorterDuff.Mode.SRC_IN));
        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(2f);
        border.setColor(cEdge);
        negPaint.setColorFilter(new android.graphics.ColorMatrixColorFilter(new float[]{
                -1, 0, 0, 0, 255,
                0, -1, 0, 0, 255,
                0, 0, -1, 0, 255,
                0, 0, 0, 1, 0}));
        setClickable(true);
        load();
    }

    Paint silPaint;
    Paint sil() { if (silPaint == null) silPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG); return silPaint; }

    void load() {
        try (InputStream in = getContext().getAssets().open("author-hero.png")) {
            Bitmap b = BitmapFactory.decodeStream(in);
            if (b == null) return;
            fig = b;
            int w = b.getWidth(), h = b.getHeight();
            src.set(Math.round(w * SRC_L), 0, Math.round(w * SRC_R), h);
            // dst 与 src 同比：人物正常比例，底端贴卡片底，整体右偏中
            RectF c2 = new RectF();
            float aspect = (src.width()) / (float) src.height();
            float fh = DH - 24f;                 // 上方只留一点点
            float fw = fh * aspect;
            float right = 1068f;             // 12-05 1024→1048→1068，人物再往右挪
            c2.set(right - fw, DH - fh, right, DH);
            dst.set(Math.round(c2.left), Math.round(c2.top), Math.round(c2.right), Math.round(c2.bottom));
            round.reset();
            round.moveTo(R, 0);
            round.lineTo(DW - R, 0);
            round.arcTo(DW - 2 * R, 0, DW, 2 * R, -90, 90, false);
            round.lineTo(DW, DH - R);
            round.arcTo(DW - 2 * R, DH - 2 * R, DW, DH, 0, 90, false);
            round.lineTo(R, DH);
            round.arcTo(0, DH - 2 * R, 2 * R, DH, 90, 90, false);
            round.lineTo(0, R);
            round.arcTo(0, 0, 2 * R, 2 * R, 180, 90, false);
            round.close();
        } catch (Throwable ignored) { }
    }

    public void play() {
        if (started) return;
        started = true;
        float scale = 1f;
        try {
            scale = Settings.Global.getFloat(getContext().getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f);
        } catch (Throwable ignored) { }
        if (scale <= 0f) { t = TOTAL; invalidate(); return; }
        anim = ValueAnimator.ofFloat(0f, TOTAL);
        anim.setDuration(TOTAL);
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator a) {
                t = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    /** 12-15：进去就是成图——不播入场，光晕停在固定相位，之后不再重绘 */
    public void still() {
        started = true;
        frozen = true;
        removeCallbacks(tick);
        t = TOTAL;
        phase = 0.35f;
        invalidate();
    }

    @Override public boolean performClick() {
        if (anim != null) anim.end();
        t = TOTAL; invalidate();
        return true;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        setMeasuredDimension(w, Math.round(w * DH / DW));
    }

    @Override protected void onDraw(Canvas c) {
        int vw = getWidth();
        if (vw == 0) return;
        float s = vw / DW;
        c.save();
        c.scale(s, s);

        card.set(0, 0, DW, DH);

        boolean neg = t >= T_FLASH && t < T_FLASH + NEG_MS;
        if (neg) c.saveLayer(null, negPaint);

        p.setShader(new LinearGradient(0, 0, 0, DH, cWashTop, cWashBot, Shader.TileMode.CLAMP));
        c.drawPath(round, p);
        p.setShader(null);

        drawGlow(c);
        drawFigure(c);
        drawScrim(c);
        drawText(c);
        c.drawPath(round, border);

        drawFlash(c);

        if (neg) c.restore();
        c.restore();
    }

    void drawGlow(Canvas c) {
        float ap = DEC.getInterpolation(seg(t, T_SIL, D_SIL));
        float base = 0.18f + 0.82f * ap;
        float ph = phase * 6.2831855f;
        float x1 = DW * 0.5f + DW * 0.34f * (float) Math.cos(ph - 0.785f);
        float y1 = DH * 0.5f + DH * 0.40f * (float) Math.sin(ph - 0.785f);
        float x2 = DW * 0.5f + DW * 0.34f * (float) Math.cos(ph + 2.356f);
        float y2 = DH * 0.5f + DH * 0.40f * (float) Math.sin(ph + 2.356f);
        spot(c, x1, y1, DW * 0.80f, cGlowA, (light ? 0.30f : 0.26f) * base);
        spot(c, x2, y2, DW * 0.86f, cGlowB, (light ? 0.24f : 0.30f) * base);
    }

    void spot(Canvas c, float x, float y, float r, int col, float a) {
        int base = col & 0x00FFFFFF;
        p.setShader(new RadialGradient(x, y, r, (Math.round(a * 255) << 24) | base,
                base, Shader.TileMode.CLAMP));
        c.drawPath(round, p);
        p.setShader(null);
    }

    void drawFigure(Canvas c) {
        if (fig == null) return;
        float ap = DEC.getInterpolation(seg(t, T_SIL, D_SIL));
        if (ap <= 0f) return;
        sil().setAlpha(Math.round(ap * 0.38f * 255f));
        c.drawBitmap(fig, src, dst, silPaint);

        float cp = DEC.getInterpolation(seg(t, T_COLOR, D_COLOR));
        if (cp > 0f) {
            pf.setAlpha(Math.round(cp * 255f));
            c.drawBitmap(fig, src, dst, pf);
        }
    }

    /** 左侧压一层横向淡幕，让字压在人物上也读得清 */
    void drawScrim(Canvas c) {
        int col = (light ? 0xFFFFFF : 0x0B0E14) & 0x00FFFFFF;
        p.setShader(new LinearGradient(0, 0, DW * 0.66f, 0,
                (0xB4 << 24) | col, col, Shader.TileMode.CLAMP));
        c.drawPath(round, p);
        p.setShader(null);
    }

    void drawText(Canvas c) {
        float e = seg(t, T_TITLE, D_TITLE);
        float ee = POP.getInterpolation(e);
        pt.setColor(cInk);
        pt.setAlpha(Math.round(Math.min(1f, e * 2.2f) * 255f));
        pt.setLetterSpacing(-0.02f);
        pt.setTextSize(185f);
        c.drawText("Smile", 56f - 280f * (1f - ee), 402f, pt);

        e = seg(t, T_SUB, D_SUB); ee = POP.getInterpolation(e);
        pt.setAlpha(Math.round(Math.min(1f, e * 2.2f) * 255f));
        pt.setLetterSpacing(0.01f);
        pt.setTextSize(78f);
        c.drawText("DeepSeek", 62f - 220f * (1f - ee), 500f, pt);
    }

    void drawFlash(Canvas c) {
        float f = seg(t, T_FLASH, D_FLASH);
        if (f <= 0f || f >= 1f) return;
        float a = f < 0.35f ? f / 0.35f : 1f - (f - 0.35f) / 0.65f;
        boolean neg = t >= T_FLASH && t < T_FLASH + NEG_MS;
        p.setShader(new RadialGradient(dst.centerX(), dst.centerY(), DW * 0.95f,
                neg ? 0xFF000000 : 0xFFFFFFFF, neg ? 0x00000000 : 0x00FFFFFF, Shader.TileMode.CLAMP));
        p.setAlpha(Math.round(a * 0.62f * 255f));
        c.drawPath(round, p);
        p.setAlpha(255);
        p.setShader(null);
    }

    static float seg(float t, long start, long dur) {
        float f = (t - start) / (float) dur;
        return f <= 0f ? 0f : (f >= 1f ? 1f : f);
    }
}

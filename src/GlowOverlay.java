package app.reticle;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

/**
 * 下巴那层光。一个 View，一层位图，一条自己走的帧循环。
 *
 * 为什么不是每个界面各画一层：光要「接得上」。三页、手册、渲染页各画一层，
 * 切一次页就断一次，除非把相位一路传过去。挂在 window 上就只有一层，
 * 界面换掉它也不换，请求来去它只改亮度。
 *
 * 画法：整片光烘在一张 132×96 的位图里（纵向衰减、横向两道整周期波、底部一道热线），
 * 每帧只做一次贴图＋改 alpha，没有逐像素循环，没有分配。
 */
public class GlowOverlay extends View {

    /** 与 GlowSpec.L_MAIN／D_MAIN 同色：引导页浅色用暗一档，深色提亮一档 */
    private static final int C_LIGHT = 0xFFE8A24C;
    private static final int C_DARK = 0xFFF2B15A;

    private static final int BW = 132;
    private static final int BH = 96;

    private final Paint fieldPaint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
    private final Paint ringPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Matrix fm = new Matrix();
    private final RectF rDst = new RectF();

    private Bitmap field;
    private Bitmap ring;
    private int bmpTone = -1;
    private int bmpW = 0;

    private float level = GlowPulse.IDLE;
    private long lastDraw = 0L;
    private long lastRingAt = 0L;
    private long lastToneAt = 0L;
    private long seenSeq = -1L;
    private final long[] ringAt = {-1L, -1L, -1L, -1L};
    private int ringSlot = 0;
    private boolean live = false;

    public GlowOverlay(Context c) {
        super(c);
        setClickable(false);
        setFocusable(false);
        setLongClickable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        fieldPaint.setDither(true);
        ringPaint.setDither(true);
    }

    // ───────── 循环 ─────────

    private final Runnable tick = new Runnable() {
        public void run() {
            if (!live) return;
            if (getWindowVisibility() != VISIBLE) { live = false; return; }
            long now = SystemClock.uptimeMillis();
            float target = GlowPulse.level();
            boolean hot = GlowPulse.inFlight() > 0 || level > 0.30f || anyRing(now);
            if (hot) {
                invalidate();
                postDelayed(this, 16L);
            } else if (Math.abs(target - level) > 0.004f) {
                // 还在落尾巴：10fps 够看，别上满帧
                invalidate();
                postDelayed(this, 110L);
            } else {
                // 静息：一次都不画。这一口气停住，等有请求再醒——
                // 全屏重绘会连累玻璃条重采背景，闲时 12fps 也是白烧电
                postDelayed(this, 400L);
            }
        }
    };

    private boolean anyRing(long now) {
        for (int i = 0; i < ringAt.length; i++) {
            if (ringAt[i] > 0L && now - ringAt[i] < 950L) return true;
        }
        return false;
    }

    private void start() {
        if (live) return;
        live = true;
        lastDraw = 0L;
        removeCallbacks(tick);
        post(tick);
    }

    private void stop() {
        live = false;
        removeCallbacks(tick);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        setWillNotDraw(false);
        if (getWindowVisibility() == VISIBLE) start();
    }

    @Override protected void onDetachedFromWindow() {
        stop();
        super.onDetachedFromWindow();
    }

    @Override protected void onWindowVisibilityChanged(int v) {
        super.onWindowVisibilityChanged(v);
        if (v == VISIBLE) start(); else stop();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        bmpW = 0;
        lastDraw = 0L;
    }

    // ───────── 位图 ─────────

    private void buildField(int tone, int w) {
        int main = (tone == Ui.LIGHT) ? C_LIGHT : C_DARK;
        int cr = Color.red(main), cg = Color.green(main), cb = Color.blue(main);
        int[] px = new int[BW * BH];
        for (int jy = 0; jy < BH; jy++) {
            float y = jy / (BH - 1f);          // 0 顶、1 底
            float dy = 1f - y;
            for (int jx = 0; jx < BW; jx++) {
                float x = jx / (BW - 1f);      // 0～1，位图比屏宽，两侧落屏外
                float ed = Math.min(x, 1f - x);
                float centerK = smooth01((ed - 0.02f) / 0.22f);
                float sigma = 0.55f + 0.07f * (1f - centerK);
                float a = (float) Math.exp(-(dy / sigma) * (dy / sigma) * 3f);
                // 横向两道整周期波，相位回绕不会瞬移（空间频率取整）
                a *= 1f + 0.075f * (float) Math.sin(x * 6.2831855f - 0.8f)
                        + 0.030f * (float) Math.sin(x * 12.566371f + 1.9f);
                // 底部一道热线：只在最下 3.5%，横向收在正中
                float band = (float) Math.exp(-((1f - y) / 0.035f) * ((1f - y) / 0.035f));
                float hot = (float) Math.exp(-((x - 0.5f) / 0.17f) * ((x - 0.5f) / 0.17f));
                a = Math.min(1f, a + band * hot * 0.95f);
                a *= centerK;
                px[jy * BW + jx] = Color.argb((int) (a * 255f), cr, cg, cb);
            }
        }
        if (field != null) field.recycle();
        field = Bitmap.createBitmap(BW, BH, Bitmap.Config.ARGB_8888);
        field.setPixels(px, 0, BW, 0, 0, BW, BH);
        bmpTone = tone;
        bmpW = w;
    }

    private void buildRing() {
        int n = 96;
        int[] px = new int[n * n];
        for (int jy = 0; jy < n; jy++) {
            for (int jx = 0; jx < n; jx++) {
                float dx = (jx + 0.5f) / n - 0.5f;
                float dy = (jy + 0.5f) / n - 0.5f;
                float d = (float) Math.sqrt(dx * dx + dy * dy) / 0.5f;
                float a = (float) Math.exp(-((d - 0.80f) / 0.11f) * ((d - 0.80f) / 0.11f));
                px[jy * n + jx] = Color.argb((int) (a * 255f), 255, 255, 255);
            }
        }
        ring = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
        ring.setPixels(px, 0, n, 0, 0, n, n);
    }

    private static float smooth01(float x) {
        float t = x < 0f ? 0f : (x > 1f ? 1f : x);
        return t * t * (3f - 2f * t);
    }

    // ───────── 画 ─────────

    @SuppressLint("DrawAllocation")
    @Override protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;

        long now = SystemClock.uptimeMillis();
        if (now - lastToneAt > 800L) {
            lastToneAt = now;
            int tone = Ui.tone(getContext());
            if (field == null || tone != bmpTone || w != bmpW) buildField(tone, w);
        }
        if (field == null) return;
        if (ring == null) buildRing();

        if (lastDraw == 0L) lastDraw = now;
        float dt = (now - lastDraw) / 1000f;
        if (dt > 0.06f) dt = 0.06f;
        lastDraw = now;

        // 包络：抬得快、落得慢；新请求在尾巴上抬起来，不会先归零
        float target = GlowPulse.level();
        float tau = target > level ? 0.075f : 0.17f;
        level += (target - level) * (1f - (float) Math.exp(-dt / tau));
        if (level < 0.002f) level = 0f;
        if (level <= 0.001f) return;

        // 每来一条请求推一圈波前，最短间隔 230ms，密了不叠成一片
        long sq = GlowPulse.seq();
        if (seenSeq < 0L) {
            seenSeq = sq;
        } else if (sq != seenSeq) {
            seenSeq = sq;
            if (now - lastRingAt > 230L) {
                lastRingAt = now;
                ringSlot = (ringSlot + 1) % ringAt.length;
                ringAt[ringSlot] = now;
            }
        }

        float breath = 1f + 0.10f * (float) Math.sin(now / 2700f * 6.2831855f)
                + 0.028f * (float) Math.sin(now / 900f * 6.2831855f + 1.1f);
        float lit = level * breath;
        if (lit > 1f) lit = 1f;

        float turb = (level - GlowPulse.IDLE) / (1f - GlowPulse.IDLE);
        if (turb < 0f) turb = 0f;
        float fh = h * 0.55f * (1f + 0.09f * turb);
        float drift = (float) Math.sin(now / 4200f * 6.2831855f) * 0.05f * w;

        fm.reset();
        fm.setScale(w * 1.30f / BW, fh / BH);
        fm.postTranslate(-0.15f * w + drift, h - fh);
        fieldPaint.setAlpha((int) (255f * lit * 0.98f));
        c.drawBitmap(field, fm, fieldPaint);

        // 波前：从下巴正中往外扩，出屏就没了
        for (int i = 0; i < ringAt.length; i++) {
            long t0 = ringAt[i];
            if (t0 <= 0L) continue;
            float age = (now - t0) / 1000f;
            if (age > 0.95f) { ringAt[i] = -1L; continue; }
            float p = age / 0.95f;
            float r = (0.10f + 1.15f * p) * h * 0.55f;
            int a = (int) (255f * 0.30f * (1f - p) * (1f - p) * Math.min(1f, level * 1.6f));
            if (a <= 0) continue;
            ringPaint.setAlpha(a);
            rDst.set(w / 2f - r, h - r, w / 2f + r, h + r);
            c.drawBitmap(ring, null, rDst, ringPaint);
        }
    }
}

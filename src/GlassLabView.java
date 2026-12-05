package app.reticle;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.RuntimeShader;
import android.graphics.Shader;
import android.os.Build;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

/**
 * 液态玻璃实验条 v3，只给 GlassLabActivity 用，不进主界面。
 *
 * 观感来源＝vivo SystemUIPlugin 的液态玻璃（专有组件），这里只照它的光学结构自己写一遍：
 *   一，条身与液滴在同一个距离场里做平滑并集，不是两层视图。所以按住拖出来的液滴与条身真连通，
 *      没有接缝、没有暗圈、没有叠影，这是旧版（两层各自 RenderEffect）所有毛病的根；
 *   二，折射只发生在贴边一圈，剖面用圆映射，越往中心越不偏折，中心保持透明；
 *   三，边缘光是两个相隔 180 度的光源在边上跑，并且高光区要去饱和，才有水感；
 *   四，几何全部走 uniform，视图尺寸与布局不动。
 * 取底＝把本页背后的内容画进一张半尺寸位图，喂进 uBack。跨 App 取底是系统特权，这里不做。
 */
public class GlassLabView extends View {

    private static final String TAG = "GlassLab";

    // 折射带的剖面：1 - sqrt(1 - x^2)，靠边的斜率最大，所以边上一圈最厚的偏折，中心趋于零
    private static final String AGSL = String.join("\n",
            "uniform shader uBack;",
            "uniform float2 uBarC;",
            "uniform float2 uBarH;",
            "uniform float uBarR;",
            "uniform float2 uDotC;",
            "uniform float uDotR;",
            "uniform float uDotOn;",
            "uniform float uK;",
            "uniform float uRefW;",
            "uniform float uRefS;",
            "uniform float uRimW;",
            "uniform float uRimG;",
            "uniform float uAngle;",
            "uniform float4 uTint;",
            "uniform float4 uSheen;",
            "uniform float uLift;",
            "",
            "float sdBox(float2 p, float2 b, float r) {",
            "    float2 q = abs(p) - b + float2(r);",
            "    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - r;",
            "}",
            "",
            "float scene(float2 p) {",
            "    float dBar = sdBox(p - uBarC, uBarH, uBarR);",
            "    float dDot = length(p - uDotC) - uDotR;",
            "    float k = uK * uDotOn;",
            "    float kk = max(k, 0.001);",
            "    float h = clamp(0.5 + 0.5 * (dDot - dBar) / kk, 0.0, 1.0);",
            "    float sm = kk * h * (1.0 - h);",
            "    return mix(dDot, dBar, h) - sm * step(0.001, k);",
            "}",
            "",
            "half4 main(float2 p) {",
            "    float d = scene(p);",
            "    float cov = clamp(0.5 - d, 0.0, 1.0);",
            "    if (cov <= 0.002) return half4(0.0);",
            "    float e = 1.0;",
            "    float2 g = float2(scene(p + float2(e, 0.0)) - scene(p - float2(e, 0.0)),",
            "                      scene(p + float2(0.0, e)) - scene(p - float2(0.0, e))) / (2.0 * e);",
            "    float gl = length(g);",
            "    float2 n = g / max(gl, 1e-4);",
            "    float inside = -d;",
            "",
            "    float t = clamp(1.0 - inside / max(uRefW, 0.001), 0.0, 1.0);",
            "    float bend = (1.0 - sqrt(max(1.0 - t * t, 0.0))) * uRefS * smoothstep(0.0, 1.0, gl);",
            "    float4 back = float4(uBack.eval(p + n * bend));",
            "    float3 col = back.rgb;",
            "",
            "    float top = clamp(0.5 - n.y * 0.5, 0.0, 1.0);",
            "    col = mix(col, uTint.rgb, uTint.a);",
            "    col = col * (1.0 + uLift * top) + float3(uLift * 0.05 * top);",
            "",
            "    float bw = clamp((uRimW - abs(d)) / max(uRimW, 0.001), 0.0, 1.0);",
            "    if (bw > 0.002) {",
            "        float arm = length(uBarH) * 2.6;",
            "        float2 d1 = uBarC + float2(sin(uAngle), -cos(uAngle)) * arm - p;",
            "        float a2 = uAngle + 3.1415927;",
            "        float2 d2 = uBarC + float2(sin(a2), -cos(a2)) * arm - p;",
            "        float i1 = max(dot(n, normalize(d1)), 0.0);",
            "        float i2 = max(dot(n, normalize(d2)), 0.0);",
            "        float inten = clamp(i1 + i2, 0.0, 1.0);",
            "        float lum = dot(col, float3(0.299, 0.587, 0.114));",
            "        float3 desat = mix(col, float3(lum), 0.9);",
            "        float3 lit = desat + uSheen.rgb * uSheen.a;",
            "        col = mix(col, lit, clamp(bw * inten * uRimG, 0.0, 1.0));",
            "    }",
            "",
            "    float hair = clamp((1.6 - abs(d + 1.3)) / 1.6, 0.0, 1.0);",
            "    col = col + uSheen.rgb * (hair * 0.05);",
            "",
            "    return half4(col * cov, cov);",
            "}");

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private final Matrix capMat = new Matrix();

    private RuntimeShader sh;
    private boolean shaderOk;

    private View backSrc;
    private Bitmap cap;
    private BitmapShader capSh;

    private float barCx, barCy, barHw, barHh, barR;
    private float dotCx, dotR;
    private float press;        // 0..1，按住时液滴长出来
    private float pressTarget;
    private float angle = 0.6f;

    public GlassLabView(Context c) {
        super(c);
        setWillNotDraw(false);
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                sh = new RuntimeShader(AGSL);
                shaderOk = true;
            } catch (Throwable t) {
                Log.e(TAG, "shader 编译失败: " + t);
            }
        }
    }

    public void setBackdrop(View v) {
        backSrc = v;
        capDirty = true;
    }

    private boolean capDirty = true;

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        float m = dp(16);
        barHw = Math.max(dp(60), (w - 2 * m) / 2f);
        barHh = dp(30);
        barCx = w / 2f;
        barCy = h - dp(96) - barHh;
        barR = barHh - dp(1.5f);
        dotCx = barCx;
        dotR = barHh * 0.55f;
        bar.set(barCx - barHw - barHh, barCy - barHh * 2f, barCx + barHw + barHh, barCy + barHh * 2f);
        capDirty = true;
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (!shaderOk || Build.VERSION.SDK_INT < 33) { drawFallback(c); return; }
        if (capDirty || capSh == null) capture();
        if (capSh == null) { drawFallback(c); return; }

        float rw = dp(13) + dp(7) * press;
        sh.setInputShader("uBack", capSh);
        sh.setFloatUniform("uBarC", barCx, barCy);
        sh.setFloatUniform("uBarH", barHw, barHh);
        sh.setFloatUniform("uBarR", barR);
        sh.setFloatUniform("uDotC", dotCx, barCy);
        sh.setFloatUniform("uDotR", dotR);
        sh.setFloatUniform("uDotOn", press);
        sh.setFloatUniform("uK", dp(20));
        sh.setFloatUniform("uRefW", rw);
        sh.setFloatUniform("uRefS", dp(11) * (0.6f + 0.4f * press));
        sh.setFloatUniform("uRimW", dp(1.6f));
        sh.setFloatUniform("uRimG", 1.15f);
        sh.setFloatUniform("uAngle", angle);
        sh.setFloatUniform("uTint", 1f, 1f, 1f, 0.055f);
        sh.setFloatUniform("uSheen", 1f, 1f, 1f, 0.92f);
        sh.setFloatUniform("uLift", 0.07f);
        paint.setShader(sh);
        c.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setShader(null);
    }

    private void drawFallback(Canvas c) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0x22FFFFFF);
        c.drawRoundRect(barCx - barHw, barCy - barHh, barCx + barHw, barCy + barHh, barR, barR, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.5f));
        p.setColor(0x66FFFFFF);
        c.drawRoundRect(barCx - barHw, barCy - barHh, barCx + barHw, barCy + barHh, barR, barR, p);
    }

    private void capture() {
        int w = getWidth(), h = getHeight();
        View src = backSrc;
        if (src == null || w <= 0 || h <= 0) return;
        int bw = Math.max(1, w / 2), bh = Math.max(1, h / 2);
        try {
            if (cap == null || cap.getWidth() != bw || cap.getHeight() != bh) {
                if (cap != null) cap.recycle();
                cap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            }
            Canvas c = new Canvas(cap);
            c.scale(bw / (float) w, bh / (float) h);
            src.draw(c);
            if (capSh == null) {
                capSh = new BitmapShader(cap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            }
            capMat.reset();
            capMat.setScale(bw / (float) w, bh / (float) h);
            capSh.setLocalMatrix(capMat);
            Log.i(TAG, "capture " + bw + "x" + bh + " src=" + src.getWidth() + "x" + src.getHeight() + " px=" + Integer.toHexString(cap.getPixel(bw / 2, bh / 2)) + " sh=" + (capSh != null));
            capDirty = false;
        } catch (Throwable t) {
            Log.w(TAG, "取底失败: " + t);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent ev) {
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                if (!bar.contains(ev.getX(), ev.getY())) return false;
                getParent().requestDisallowInterceptTouchEvent(true);
                pressTarget = 1f;
                dotCx = clampDot(ev.getX());
                return true;
            }
            case MotionEvent.ACTION_MOVE:
                dotCx = clampDot(ev.getX());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                pressTarget = 0f;
                return true;
        }
        return super.onTouchEvent(ev);
    }

    private float clampDot(float x) {
        float lo = barCx - barHw + barHh * 0.6f, hi = barCx + barHw - barHh * 0.6f;
        return Math.max(lo, Math.min(hi, x));
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            boolean moving = Math.abs(press - pressTarget) > 0.004f;
            press += (pressTarget - press) * (moving ? 0.28f : 0.14f);
            if (!moving) press = pressTarget;
            angle += 0.0045f;
            if (angle > 6.2831853f) angle -= 6.2831853f;
            dotR = barHh * 0.55f + barHh * 0.62f * press;
            invalidate();
            postOnAnimation(this);
        }
    };

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        postOnAnimation(tick);
    }

    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        if (cap != null) { cap.recycle(); cap = null; }
        capSh = null;
        super.onDetachedFromWindow();
    }
}

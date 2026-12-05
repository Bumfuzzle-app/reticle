package app.reticle;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.View;

/** 位图素材试版：去白底、裁边，再排几种占比与小尺寸样 */
public class IconSrcView extends View {

    static final int CREAM = 0xFFF7F8FB;
    static final int AMBER = 0xFFE3A657;
    static final int INK = 0xFF14171D;

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
    Bitmap art;
    Rect crop;
    String err;

    public IconSrcView(Context c, String path) {
        super(c);
        setBackgroundColor(0xFF0F1013);
        tx.setTextAlign(Paint.Align.CENTER);
        try {
            Bitmap raw = BitmapFactory.decodeFile(path);
            if (raw == null) { err = "decode null"; return; }
            int w = raw.getWidth(), h = raw.getHeight();
            int[] px = new int[w * h];
            raw.getPixels(px, 0, w, 0, 0, w, h);
            int minx = w, miny = h, maxx = 0, maxy = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int i = y * w + x;
                    int c0 = px[i];
                    int r = (c0 >> 16) & 255, g = (c0 >> 8) & 255, b = c0 & 255;
                    int mn = Math.min(r, Math.min(g, b));
                    if (mn > 244) { px[i] = 0; continue; }
                    if (mn > 230) {
                        int a = 255 - (mn - 230) * 255 / 14;
                        px[i] = (c0 & 0x00FFFFFF) | (a << 24);
                    }
                    if (x < minx) minx = x;
                    if (x > maxx) maxx = x;
                    if (y < miny) miny = y;
                    if (y > maxy) maxy = y;
                }
            }
            art = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
            int side = Math.max(maxx - minx, maxy - miny) + 1;
            int cx = (minx + maxx) / 2, cy = (miny + maxy) / 2;
            int l = Math.max(0, Math.min(w - side, cx - side / 2));
            int t = Math.max(0, Math.min(h - side, cy - side / 2));
            crop = new Rect(l, t, Math.min(w, l + side), Math.min(h, t + side));
        } catch (Throwable e) {
            err = String.valueOf(e);
        }
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        if (err != null) {
            tx.setColor(0xFFFF6B6B);
            tx.setTextSize(40);
            cv.drawText(err, w / 2f, h / 2f, tx);
            return;
        }
        tx.setColor(0xFF757A85);
        tx.setTextSize(w * 0.030f);
        cv.drawText("素材试版 · 掩膜与占比", w / 2f, h * 0.045f, tx);

        float bw = w * 0.30f;
        float y1 = h * 0.075f + bw / 2;
        drawTile(cv, w * 0.18f, y1, bw, CREAM, 0.86f, true, 0);
        drawTile(cv, w * 0.50f, y1, bw, CREAM, 0.86f, true, 1);
        drawTile(cv, w * 0.82f, y1, bw, CREAM, 1.0f, true, 1);
        tx.setColor(0xFFD8DBE2);
        tx.setTextSize(w * 0.026f);
        cv.drawText("0.86 · 方", w * 0.18f, y1 + bw * 0.60f, tx);
        cv.drawText("0.86 · 圆", w * 0.50f, y1 + bw * 0.60f, tx);
        cv.drawText("1.0 · 圆", w * 0.82f, y1 + bw * 0.60f, tx);

        float y2 = h * 0.36f + bw / 2;
        drawTile(cv, w * 0.18f, y2, bw, AMBER, 0.86f, true, 1);
        drawTile(cv, w * 0.50f, y2, bw, INK, 0.86f, true, 1);
        drawTile(cv, w * 0.82f, y2, bw, INK, 1.0f, true, 1);
        tx.setColor(0xFFD8DBE2);
        cv.drawText("0.86 · 琥珀", w * 0.18f, y2 + bw * 0.60f, tx);
        cv.drawText("0.86 · 深底", w * 0.50f, y2 + bw * 0.60f, tx);
        cv.drawText("1.0 · 深底", w * 0.82f, y2 + bw * 0.60f, tx);

        float y3 = h * 0.60f;
        float[] sz = {w * 0.19f, w * 0.13f, w * 0.095f, w * 0.065f};
        String[] nm = {"192", "134", "96", "48dp"};
        for (int i = 0; i < sz.length; i++) {
            float cx = w * (0.15f + i * 0.235f);
            drawTile(cv, cx, y3 + w * 0.095f, sz[i], CREAM, 0.86f, true, 1);
            tx.setColor(0xFF9AA0AB);
            tx.setTextSize(w * 0.024f);
            cv.drawText(nm[i], cx, y3 + w * 0.225f, tx);
        }
    }

    void drawTile(Canvas cv, float cx, float cy, float size, int bg, float fill, boolean mirror, int mask) {
        RectF r = new RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
        Path clip = new Path();
        if (mask == 1) clip.addCircle(cx, cy, size / 2, Path.Direction.CW);
        else clip.addRoundRect(r, size * 0.225f, size * 0.225f, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        cv.drawRect(r, p);

        float inner = size * fill;
        RectF dst = new RectF(cx - inner / 2, cy - inner / 2, cx + inner / 2, cy + inner / 2);

        cv.save();
        if (mirror) {
            cv.translate(cx, cy);
            cv.scale(-1f, 1f);
            cv.translate(-cx, -cy);
        }
        p.setFilterBitmap(true);
        cv.drawBitmap(art, crop, dst, p);
        cv.restore();
        cv.restore();
    }
}

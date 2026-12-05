package app.reticle;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import java.io.File;
import java.io.FileOutputStream;

/** 从位图素材出正式图标：底色＋前景＋单色三层，五档密度，另出旧版方形 ic_launcher */
public class IconProd {

    static final int[] DENS = {108, 162, 216, 324, 432};
    static final int[] LEG = {48, 72, 96, 144, 192};
    static final String[] DN = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};

    /** 图案占画布的比例 */
    static float FILL = 0.72f;
    static float FILL2 = 0.72f;

    public static String run(Context ctx, String srcPath, String outDir) throws Throwable {
        Bitmap raw = BitmapFactory.decodeFile(srcPath);
        if (raw == null) return "decode null";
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
                if (mn > 230) px[i] = (c0 & 0x00FFFFFF) | ((255 - (mn - 230) * 255 / 14) << 24);
                if (x < minx) minx = x;
                if (x > maxx) maxx = x;
                if (y < miny) miny = y;
                if (y > maxy) maxy = y;
            }
        }
        Bitmap art = Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888);
        int side = Math.max(maxx - minx, maxy - miny) + 1;
        int ccx = (minx + maxx) / 2, ccy = (miny + maxy) / 2;
        int l = Math.max(0, Math.min(w - side, ccx - side / 2));
        int t = Math.max(0, Math.min(h - side, ccy - side / 2));
        Rect crop = new Rect(l, t, Math.min(w, l + side), Math.min(h, t + side));

        File base = new File(outDir);
        for (int i = 0; i < DENS.length; i++) {
            File d = new File(base, "mipmap-" + DN[i]);
            d.mkdirs();
            int s = DENS[i];
            write(d, "ic_launcher_bg_pel.png", bg(s));
            Bitmap fg = bird(s, art, crop, false, FILL);
            write(d, "ic_launcher_fg_pel.png", fg);
            write(d, "ic_launcher_mono_pel.png", bird(s, art, crop, true, FILL));
            write(d, "ic_launcher_fg_pel2.png", bird(s, art, crop, false, FILL2));
            write(d, "ic_launcher_mono_pel2.png", bird(s, art, crop, true, FILL2));
            Bitmap leg = bg(s);
            Canvas c = new Canvas(leg);
            c.drawBitmap(fg, 0, 0, null);
            write(d, "ic_launcher.png", scale(leg, LEG[i], LEG[i]));
            fg.recycle();
            leg.recycle();
        }
        art.recycle();
        return "OK " + base.getAbsolutePath();
    }

    static void write(File dir, String name, Bitmap bm) throws Throwable {
        FileOutputStream o = new FileOutputStream(new File(dir, name));
        try { bm.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
    }

    static Bitmap scale(Bitmap src, int w, int h) {
        Bitmap o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas g = new Canvas(o);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setFilterBitmap(true);
        g.drawBitmap(src, new Rect(0, 0, src.getWidth(), src.getHeight()), new RectF(0, 0, w, h), p);
        return o;
    }

    /** 暖白底 ＋ 右上琥珀、左下冷蓝两团淡光 */
    static Bitmap bg(int size) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        float s = size / 108f;
        cv.scale(s, s);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFF7F8FB);
        cv.drawRect(0, 0, 108, 108, p);
        p.setShader(new RadialGradient(92, 10, 78, 0x33E3A657, 0x00E3A657, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, 108, 108, p);
        p.setShader(new RadialGradient(10, 104, 72, 0x1F5B7BD5, 0x005B7BD5, Shader.TileMode.CLAMP));
        cv.drawRect(0, 0, 108, 108, p);
        p.setShader(null);
        return bm;
    }

    /** 前景：透明底，图案居中 0.86，水平镜像（原图喙朝左） */
    static Bitmap bird(int size, Bitmap art, Rect crop, boolean mono, float fill) {
        Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        float s = size / 108f;
        cv.scale(s, s);
        float inner = 108 * fill;
        float l = (108 - inner) / 2f;
        RectF dst = new RectF(l, l, l + inner, l + inner);
        cv.save();
        cv.translate(54, 54);
        cv.scale(-1f, 1f);
        cv.translate(-54, -54);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setFilterBitmap(true);
        if (mono) {
            Bitmap m = art.copy(Bitmap.Config.ARGB_8888, true);
            int[] px = new int[m.getWidth() * m.getHeight()];
            m.getPixels(px, 0, m.getWidth(), 0, 0, m.getWidth(), m.getHeight());
            for (int i = 0; i < px.length; i++) {
                int c0 = px[i];
                int a = c0 >>> 24;
                int r = (c0 >> 16) & 255, g = (c0 >> 8) & 255, b = c0 & 255;
                int lum = (r * 299 + g * 587 + b * 114) / 1000;
                px[i] = (a > 128 && lum < 205) ? 0xFFFFFFFF : 0;
            }
            m.setPixels(px, 0, m.getWidth(), 0, 0, m.getWidth(), m.getHeight());
            cv.drawBitmap(m, crop, dst, p);
        } else {
            cv.drawBitmap(art, crop, dst, p);
        }
        cv.restore();
        return bm;
    }
}

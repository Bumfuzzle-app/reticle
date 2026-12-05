package app.reticle;

import android.app.Activity;
import android.content.ComponentName;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;

/**
 * ★177 离屏画图标：把鹈鹕剪影按 108dp 网格画成 PNG，落到 运行目录/iconout/。
 * 只用来出图，不出现在用户路径上（配置页没有入口），跑完自己 finish。
 * 画法：底面＝暖白 ＋ 两团极淡光晕；前景＝墨色剪影（头、颈、身、上喙、喉囊）＋ 挖空一只眼。
 */
public class IconArtActivity extends Activity {

    static final int INK = 0xFF14171D;
    static final int[] DENS = {108, 162, 216, 324, 432};        // 108dp 的 5 档
    static final String[] DN = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (getIntent().getBooleanExtra("lab", false)) { setContentView(new IconLabView(this)); return; }
        String src = getIntent().getStringExtra("src");
        if (src != null) { setContentView(new IconSrcView(this, src)); return; }
        String prod = getIntent().getStringExtra("prod");
        if (prod != null) { prod(prod, getIntent().getStringExtra("out")); return; }
        if (getIntent().hasExtra("icon")) { setIcon(getIntent().getStringExtra("icon")); return; }
        final File out = new File(Home.sub(this, "iconout"), "");
        new Thread(new Runnable() {
            public void run() {
                String msg;
                try {
                    if (!out.exists()) out.mkdirs();
                    for (int i = 0; i < DENS.length; i++) {
                        write(out, "bg_" + DN[i] + ".png", drawBg(DENS[i]));
                        write(out, "fg_" + DN[i] + ".png", drawFg(DENS[i]));
                        write(out, "mono_" + DN[i] + ".png", drawMono(DENS[i]));
                    }
                    write(out, "preview_512.png", drawPreview(512));
                    msg = "OK " + out.getAbsolutePath();
                } catch (Throwable t) {
                    msg = "FAIL " + t;
                }
                final String m = msg;
                runOnUiThread(new Runnable() { public void run() {
                    Toast.makeText(IconArtActivity.this, m, Toast.LENGTH_LONG).show();
                    finish();
                }});
            }
        }).start();
    }

    static void write(File dir, String name, Bitmap bm) throws Throwable {
        FileOutputStream o = new FileOutputStream(new File(dir, name));
        try { bm.compress(Bitmap.CompressFormat.PNG, 100, o); } finally { o.close(); }
        bm.recycle();
    }

    static Bitmap bmp(int size) { return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888); }

    /** 底面：暖白 ＋ 右上琥珀、左下冷蓝两团，浓度极低，纯色底也能被系统取色 */
    static Bitmap drawBg(int size) {
        Bitmap bm = bmp(size);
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

    /** 前景：透明底 ＋ 墨色剪影（安全区 72dp 内，缩到 0.88 再居中） */
    static Bitmap drawFg(int size) { return drawBird(size, INK); }

    /** 单色层：白色剪影，系统按主题染色 */
    static Bitmap drawMono(int size) { return drawBird(size, 0xFFFFFFFF); }

    /** 预览：圆角方块 ＋ 剪影，一张图看懂 */
    static Bitmap drawPreview(int size) {
        Bitmap bm = bmp(size);
        Canvas cv = new Canvas(bm);
        float s = size / 108f;
        cv.scale(s, s);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFF7F8FB);
        RectF r = new RectF(0, 0, 108, 108);
        cv.drawRoundRect(r, 26, 26, p);
        p.setShader(new RadialGradient(92, 10, 78, 0x33E3A657, 0x00E3A657, Shader.TileMode.CLAMP));
        cv.drawRoundRect(r, 26, 26, p);
        p.setShader(null);
        cv.save();
        cv.clipPath(roundPath(r, 26));
        cv.scale(1f, 1f);
        drawBirdInto(cv, INK);
        cv.restore();
        return bm;
    }

    static Path roundPath(RectF r, float rad) {
        Path p = new Path();
        p.addRoundRect(r, rad, rad, Path.Direction.CW);
        return p;
    }

    static Bitmap drawBird(int size, int color) {
        Bitmap bm = bmp(size);
        Canvas cv = new Canvas(bm);
        float s = size / 108f;
        cv.scale(s, s);
        drawBirdInto(cv, color);
        return bm;
    }

    /** 108 网格里的鹈鹕：椭圆身 ＋ 尾羽 ＋ 一道翅线，头喙囊照旧，全身没有硬边 */
    static void drawBirdInto(Canvas cv, int color) {
        cv.save();
        cv.translate(54f, 54f);
        cv.scale(0.88f, 0.88f);
        cv.translate(-46f, -52f);

        cv.saveLayer(0, 0, 108f, 108f, null);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        p.setStrokeJoin(Paint.Join.ROUND);
        p.setStrokeCap(Paint.Cap.ROUND);

        // 尾羽：左后方翘出的一撮，和身重叠，不留缝
        Path tail = new Path();
        tail.moveTo(30f, 62f);
        tail.cubicTo(22f, 57f, 15f, 57f, 12.5f, 61f);
        tail.cubicTo(10f, 65f, 17f, 71f, 26f, 74f);
        tail.close();
        cv.drawPath(tail, p);

        // 身：横向椭圆，比正圆更稳，也不像球
        cv.drawOval(new RectF(19f, 49f, 66f, 85f), p);

        // 颈：圆头粗笔画，从下巴落到胸口
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setColor(color);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeWidth(14.5f);
        sp.setStrokeCap(Paint.Cap.ROUND);
        Path neck = new Path();
        neck.moveTo(42f, 35f);
        neck.cubicTo(43f, 41f, 45f, 46f, 46f, 52f);
        cv.drawPath(neck, sp);

        // 头
        cv.drawCircle(42f, 27f, 10.5f, p);

        // 喙 ＋ 喉囊：一整块
        Path bill = new Path();
        bill.moveTo(49.5f, 20.5f);
        bill.cubicTo(62f, 22.5f, 72f, 27f, 79f, 32.5f);
        bill.cubicTo(81f, 34.5f, 80f, 37.5f, 77f, 38f);
        bill.cubicTo(72f, 42f, 66f, 48f, 60f, 50f);
        bill.cubicTo(52f, 52f, 46f, 45f, 46f, 37f);
        bill.cubicTo(46f, 31f, 47f, 24f, 49.5f, 20.5f);
        bill.close();
        cv.drawPath(bill, p);

        // 翅线：一道 2.4 宽的弧形缺口，把翅从身上"划"出来
        Paint wingP = new Paint(Paint.ANTI_ALIAS_FLAG);
        wingP.setStyle(Paint.Style.STROKE);
        wingP.setStrokeWidth(2.4f);
        wingP.setStrokeCap(Paint.Cap.ROUND);
        wingP.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        Path wing = new Path();
        wing.moveTo(31f, 60f);
        wing.cubicTo(37f, 57f, 46f, 60f, 52f, 67f);
        cv.drawPath(wing, wingP);

        // 喙缝
        Paint seam = new Paint(Paint.ANTI_ALIAS_FLAG);
        seam.setStyle(Paint.Style.STROKE);
        seam.setStrokeWidth(1.1f);
        seam.setStrokeCap(Paint.Cap.ROUND);
        seam.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        Path cut = new Path();
        cut.moveTo(48.5f, 31.5f);
        cut.cubicTo(58f, 34.5f, 70f, 34.5f, 78f, 34.5f);
        cv.drawPath(cut, seam);

        // 眼
        Paint clear = new Paint(Paint.ANTI_ALIAS_FLAG);
        clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        cv.drawCircle(46f, 25f, 2.2f, clear);
        cv.restore();
        cv.restore();
    }

    /** 后台出正式图标资产：底色＋前景＋单色，五档 */
    void prod(final String src, final String out) {
        new Thread(new Runnable() {
            public void run() {
                String msg;
                try {
                    msg = IconProd.run(IconArtActivity.this, src,
                            out == null ? Home.sub(IconArtActivity.this, "iconout").getAbsolutePath() : out);
                } catch (Throwable t) { msg = "FAIL " + t; }
                final String m = msg;
                runOnUiThread(new Runnable() { public void run() {
                    Toast.makeText(IconArtActivity.this, m, Toast.LENGTH_LONG).show();
                    finish();
                }});
            }
        }).start();
    }

    /** 后门：切桌面入口别名，逼 launcher 重读图标。参数 flip 或别名名 */
    void setIcon(String which) {
        String pkg = getPackageName();
        String[] all = {"IconDefault", "IconCyan", "IconMin", "IconWarm"};
        PackageManager pm = getPackageManager();
        String target = which;
        if (target == null || "flip".equals(target)) {
            int st = pm.getComponentEnabledSetting(new ComponentName(pkg, pkg + ".IconDefault"));
            target = st == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ? "IconDefault" : "IconCyan";
        }
        for (String a : all) {
            int st = a.equals(target)
                    ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    : PackageManager.COMPONENT_ENABLED_STATE_DISABLED;
            pm.setComponentEnabledSetting(new ComponentName(pkg, pkg + "." + a), st, PackageManager.DONT_KILL_APP);
        }
        Toast.makeText(this, "icon -> " + target, Toast.LENGTH_LONG).show();
        finish();
    }
}

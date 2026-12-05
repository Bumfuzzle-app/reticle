package app.reticle;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * 液态玻璃实验页，独立入口，不改主界面。
 * 背景是自绘的（渐变 ＋ 三团色斑 ＋ 一列假内容），为的是让折射有东西可折；
 * 玻璃条浮在底部，按住左右拖，液滴从条身里长出来并与条身连成一片。
 */
public class GlassLabActivity extends Activity {

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        FrameLayout root = new FrameLayout(this);
        Backdrop back = new Backdrop(this);
        root.addView(back, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        GlassLabView glass = new GlassLabView(this);
        glass.setBackdrop(back);
        root.addView(glass, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView t = new TextView(this);
        t.setText(Words.GL_HINT);
        t.setTextColor(0xCCFFFFFF);
        t.setTextSize(13);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.TOP;
        lp.topMargin = (int) (getResources().getDisplayMetrics().density * 72);
        root.addView(t, lp);

        setContentView(root);
    }

    /** 假背景：一条竖渐变、三团色斑、一列带横线的假列表，折射才看得出来。 */
    static class Backdrop extends View {
        private final Paint bg = new Paint();
        private final Paint blob = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint txt = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint head = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String[] rows = Words.GL_ROWS;

        Backdrop(Context c) {
            super(c);
            setWillNotDraw(false);
            float d = c.getResources().getDisplayMetrics().density;
            line.setStrokeWidth(d);
            line.setColor(0x14FFFFFF);
            txt.setTextSize(d * 15);
            txt.setColor(0xE6FFFFFF);
            head.setTextSize(d * 22);
            head.setColor(0xFFFFFFFF);
            head.setFakeBoldText(true);
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            super.onSizeChanged(w, h, ow, oh);
            bg.setShader(new LinearGradient(0, 0, w * 0.4f, h,
                    new int[]{0xFF14243A, 0xFF241A33, 0xFF0C1620}, null, Shader.TileMode.CLAMP));
        }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            c.drawRect(0, 0, w, h, bg);
            float d = getResources().getDisplayMetrics().density;

            blob.setShader(new RadialGradient(w * 0.22f, h * 0.30f, d * 220,
                    0xCC3E8EFF, 0x003E8EFF, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.22f, h * 0.30f, d * 220, blob);

            blob.setShader(new RadialGradient(w * 0.86f, h * 0.46f, d * 200,
                    0xCCFF7A3E, 0x00FF7A3E, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.86f, h * 0.46f, d * 200, blob);

            blob.setShader(new RadialGradient(w * 0.55f, h * 0.82f, d * 180,
                    0xBB33E0A1, 0x0033E0A1, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.55f, h * 0.82f, d * 180, blob);

            c.drawText(Words.GL_TITLE, d * 22, d * 44, head);

            float y = d * 150;
            for (String r : rows) {
                c.drawLine(d * 20, y, w - d * 20, y, line);
                c.drawText(r, d * 26, y + d * 34, txt);
                y += d * 58;
            }
        }
    }
}

package app.reticle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** 图标候选试验板：八种风格与版式 */
public class IconLabView extends View {

    static final int INK = 0xFF14171D;
    static final int CREAM = 0xFFF7F8FB;
    static final int AMBER = 0xFFE3A657;

    static final String[] NAME = {
        "1 全身 · 墨鸟暖白", "2 全身 · 白鸟琥珀",
        "3 全身 · 双色喙", "4 头 · 缺口 · 墨",
        "5 头 · 缺口 · 白鸟琥珀", "6 头 · 融合 · 墨",
        "7 头 · 圆徽", "8 全身 · 单线描边"
    };

    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Shape body, headA, headB;

    static class Shape { Path all, parts, bill; float ex, ey, er, hx, hy, hr; }

    public IconLabView(Context c) {
        super(c);
        setBackgroundColor(0xFF0F1013);
        body = full();
        headA = crop(true);
        headB = crop(false);
        tx.setTextAlign(Paint.Align.CENTER);
    }

    static Path oval(float l, float t, float r, float b) {
        Path q = new Path();
        q.addOval(new RectF(l, t, r, b), Path.Direction.CW);
        return q;
    }

    static Path circle(float x, float y, float r) {
        Path q = new Path();
        q.addCircle(x, y, r, Path.Direction.CW);
        return q;
    }

    static Path tube(float x1, float y1, float cx, float cy, float x2, float y2, float w) {
        Path src = new Path();
        src.moveTo(x1, y1);
        src.cubicTo(cx, cy, (cx + x2) / 2, (cy + y2) / 2, x2, y2);
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG);
        sp.setStyle(Paint.Style.STROKE);
        sp.setStrokeWidth(w);
        sp.setStrokeCap(Paint.Cap.ROUND);
        sp.setStrokeJoin(Paint.Join.ROUND);
        Path out = new Path();
        sp.getFillPath(src, out);
        return out;
    }

    static Shape full() {
        Shape s = new Shape();
        s.bill = new Path();
        s.bill.moveTo(62, 26);
        s.bill.cubicTo(74, 28, 86, 34, 96, 40);
        s.bill.cubicTo(98, 41.5f, 97, 44, 94, 44);
        s.bill.cubicTo(89, 56, 78, 60, 70, 55);
        s.bill.cubicTo(63, 51, 59, 34, 62, 26);
        s.bill.close();
        Path tail = new Path();
        tail.moveTo(22, 62);
        tail.cubicTo(14, 59, 8, 60, 6.5f, 64);
        tail.cubicTo(5, 68, 13, 75, 22, 78);
        tail.close();
        s.parts = new Path(oval(14, 54, 64, 92));
        s.parts.op(tail, Path.Op.UNION);
        s.parts.op(tube(38, 66, 41, 56, 50, 44, 14), Path.Op.UNION);
        s.parts.op(circle(52, 32, 12), Path.Op.UNION);
        s.all = new Path(s.parts);
        s.all.op(s.bill, Path.Op.UNION);
        s.ex = 60; s.ey = 29; s.er = 2.5f;
        s.hx = 52; s.hy = 32; s.hr = 12;
        return s;
    }

    static Shape crop(boolean gap) {
        Shape s = new Shape();
        s.bill = new Path();
        s.bill.moveTo(64, 36);
        s.bill.cubicTo(80, 38, 96, 42, 106, 48);
        s.bill.cubicTo(108.5f, 49.5f, 107, 53, 103, 52.5f);
        if (gap) {
            s.bill.cubicTo(96, 68, 86, 74, 78, 70);
            s.bill.cubicTo(68, 65, 60, 40, 64, 36);
        } else {
            s.bill.cubicTo(94, 70, 78, 76, 70, 70);
            s.bill.cubicTo(60, 62, 58, 40, 64, 36);
        }
        s.bill.close();
        s.parts = new Path(circle(40, 50, 28));
        s.all = new Path(s.parts);
        s.all.op(s.bill, Path.Op.UNION);
        s.ex = 56; s.ey = 40; s.er = 5;
        s.hx = 40; s.hy = 50; s.hr = 28;
        return s;
    }

    @Override protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        float header = h * 0.055f;
        float cw = w / 2f, ch = (h - header - h * 0.01f) / 4f;
        float size = Math.min(cw * 0.80f, ch * 0.74f);

        tx.setColor(0xFF757A85);
        tx.setTextSize(w * 0.030f);
        cv.drawText("RETICLE 图标 · 鹈鹕 八版", w / 2f, header * 0.62f, tx);

        for (int i = 0; i < 8; i++) {
            int col = i % 2, row = i / 2;
            float cx = cw * (col + 0.5f);
            float cy = header + ch * row + ch * 0.45f;
            drawIcon(cv, cx, cy, size, i);
            tx.setColor(0xFFD8DBE2);
            tx.setTextSize(w * 0.028f);
            cv.drawText(NAME[i], cx, cy + size * 0.5f + w * 0.044f, tx);
        }
    }

    void drawIcon(Canvas cv, float cx, float cy, float size, int v) {
        RectF r = new RectF(cx - size / 2, cy - size / 2, cx + size / 2, cy + size / 2);
        Path clip = new Path();
        clip.addRoundRect(r, size * 0.225f, size * 0.225f, Path.Direction.CW);
        cv.save();
        cv.clipPath(clip);
        cv.translate(r.left, r.top);
        float k = size / 108f;
        cv.scale(k, k);

        int bg = CREAM, fg = INK;
        if (v == 1 || v == 4) { bg = AMBER; fg = CREAM; }
        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        cv.drawRect(0, 0, 108, 108, p);

        Shape s = body;
        if (v == 3 || v == 4) s = headA;
        else if (v == 5 || v == 6) s = headB;

        if (v == 2) {
            p.setColor(INK);
            cv.drawPath(s.parts, p);
            p.setColor(AMBER);
            cv.drawPath(s.bill, p);
            p.setColor(INK);
            cv.drawCircle(s.hx, s.hy, s.hr, p);
            p.setColor(bg);
            cv.drawCircle(s.ex, s.ey, s.er, p);
        } else if (v == 6) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.8f);
            p.setColor(INK);
            cv.drawCircle(54, 54, 38, p);
            p.setStyle(Paint.Style.FILL);
            cv.save();
            cv.translate(54, 56);
            cv.scale(0.62f, 0.62f);
            cv.translate(-54, -54);
            p.setColor(INK);
            cv.drawPath(s.all, p);
            p.setColor(bg);
            cv.drawCircle(s.ex, s.ey, s.er, p);
            cv.restore();
        } else if (v == 7) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(4.6f);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(INK);
            cv.drawPath(body.all, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(INK);
            cv.drawCircle(body.ex, body.ey, 4, p);
        } else {
            p.setColor(fg);
            cv.drawPath(s.all, p);
            p.setColor(bg);
            cv.drawCircle(s.ex, s.ey, s.er, p);
        }
        cv.restore();
    }
}

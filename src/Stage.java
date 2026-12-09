package app.reticle;

import android.app.Activity;
import android.app.Presentation;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.ImageReader;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.View;
import android.widget.FrameLayout;

/**
 * 网页舞台：一块虚拟屏 + 一个 Presentation，给 WebView 一个「永远可见」的窗口。
 *
 * 为什么要有它：物理屏上的 WebView 不可见就不交帧，后台与息屏都拍不动。
 * 把 WebView 挂到虚拟屏上，它就一直"可见"，这是 film 12-08 验出来的正路
 * （见 ../../记忆链/文档/代码生成视频-流程与边界.md §九）。
 *
 * token 只有 Activity 给得起：Service 与无障碍浮层都试过，死在 BadTokenException。
 * 所以本类只是「建屏与窗口」的共用件，Activity 仍是宿主；待命时别拆，拆了成空壳会被回收。
 */
public class Stage {

    /** 舞台固定的虚拟屏规格。WebView 自己的尺寸不受它限制（wv.draw 画的是 View 完整内容）。 */
    public static final int DW = 1280;
    public static final int DH = 720;
    public static final int DPI = 160;   // density=1，CSS 像素＝物理像素

    public interface Log { void log(String m); }

    private final Activity act;
    private final String name;
    private final Log lg;
    private final Handler ui = new Handler(Looper.getMainLooper());

    public VirtualDisplay vd;
    public Presentation pres;
    public ImageReader ir;

    public Stage(Activity a, String name, Log l) {
        this.act = a; this.name = name; this.lg = l;
    }

    public boolean alive() { return vd != null && pres != null && ir != null; }

    /** 建虚拟屏与 Presentation。已活就跳过（复用）。失败抛出，调用方决定是否退到物理屏。 */
    public void open() {
        if (alive()) { log("stage: reuse vd + presentation"); return; }
        DisplayManager dm = (DisplayManager) act.getSystemService(Activity.DISPLAY_SERVICE);
        ir = ImageReader.newInstance(DW, DH, PixelFormat.RGBA_8888, 2);
        vd = dm.createVirtualDisplay(name, DW, DH, DPI, ir.getSurface(),
                DisplayManager.VIRTUAL_DISPLAY_FLAG_PRESENTATION);
        Display d = vd.getDisplay();
        log("stage: vd id=" + d.getDisplayId() + " " + DW + "x" + DH + "@" + DPI);
        pres = new Presentation(act, d);
    }

    /** 把内容挂上窗口并显出来。调用前必须先 open()。 */
    public void attach(View v, int w, int h) {
        pres.setContentView(v);
        pres.getWindow().setLayout(DW, DH);
        pres.show();
        log("stage: presentation shown");
        size(v, w, h);
    }

    /** 只改 View 自己的尺寸，不动窗口。WebView 可以比窗口大。 */
    public static void size(View v, int w, int h) {
        v.setLayoutParams(new FrameLayout.LayoutParams(w, h));
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                  View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
    }

    /** 失明 + 退后台：film 验过的 60 / 160 ms，肉眼无感。 */
    public void sneakAway() { sneakAway(60, 160); }

    public void sneakAway(long visMs, long backMs) {
        ui.postDelayed(new Runnable() {
            public void run() {
                try { act.setVisible(false); log("stage: setVisible false"); } catch (Throwable t) {}
            }
        }, visMs);
        ui.postDelayed(new Runnable() {
            public void run() {
                try { act.moveTaskToBack(true); log("stage: moved to back"); } catch (Throwable t) {}
            }
        }, backMs);
    }

    /** 真正销毁时才调。待命状态不要拆：手里有活 WebView，系统才不当空壳回收。 */
    public void close() {
        try { if (pres != null) pres.dismiss(); } catch (Throwable t) {}
        try { if (vd != null) vd.release(); } catch (Throwable t) {}
        try { if (ir != null) ir.close(); } catch (Throwable t) {}
        pres = null; vd = null; ir = null;
    }

    private void log(String m) { if (lg != null) lg.log(m); }
}

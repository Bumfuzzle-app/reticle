package app.reticle;

import android.content.Context;

import java.io.File;

/**
 * film 与 render 的固定落点（12-09 定案，砍掉私有／公有两种状态的开关）。
 *
 *   film   → <Home>/film
 *   render → <Home>/render
 *
 * Home 是运行目录（默认 /sdcard/Reticle）。没拿到「所有文件访问」时 Home.get 会回退
 * App 私有外部目录，这里只跟着走，不另做一套——工具不能因为没权限就挂。
 *
 * out 参数只收文件名，绝对路径一律拒：统计与清理都按「一个目录、按单号成组」来做，
 * 模型想把成品搬到别处，用 shell 或 file 的 save，不走 out。
 */
public class Out {

    public static File filmDir(Context c) { return sub(c, "film"); }

    public static File renderDir(Context c) { return sub(c, "render"); }

    static File sub(Context c, String name) {
        File d = new File(Home.get(c), name);
        try { if (!d.exists()) d.mkdirs(); } catch (Throwable t) { }
        return d;
    }

    /** 目录里现有文件数（给高级页的卡片用，不扫子目录）。 */
    public static int count(File d) {
        try {
            File[] fs = d.listFiles();
            return fs == null ? 0 : fs.length;
        } catch (Throwable t) { return 0; }
    }
}

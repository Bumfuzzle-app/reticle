package app.reticle;

import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * file(action=save)：把成品复制进系统相册（MediaStore），原文件留着。
 * 12-08 第七轮：Android 10+ 走 MediaStore 插入，不需要存储权限；视频落 Movies/Reticle，图片落 Pictures/Reticle。
 * 复制不移动——工作区里的中间产物还要给下一单复用。
 */
public class MediaSave {

    static ToolRes save(Context ctx, String path, String name) {
        String p = path == null ? "" : path.trim();
        if (p.length() == 0) return ToolRes.err(Words.RP_FILE_SAVE_NOPATH);
        File f = new File(p);
        if (!f.isFile()) return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILE_SAVE_NOFILE, p));
        String n = f.getName();
        String outName = pickName(n, name);   // 12-09：换名存，不用「先存原名再存一次再删」
        boolean video = has(n, ".mp4", ".m4v", ".mov", ".webm", ".mkv");
        boolean image = has(n, ".png", ".jpg", ".jpeg", ".webp", ".gif");
        if (!video && !image)
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILE_SAVE_KIND, n));

        String mime = video ? guessVideo(n) : guessImage(n);
        String rel = (video ? Environment.DIRECTORY_MOVIES : Environment.DIRECTORY_PICTURES) + "/Reticle";
        Uri coll = video ? MediaStore.Video.Media.EXTERNAL_CONTENT_URI : MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

        ContentValues cv = new ContentValues();
        cv.put(MediaStore.MediaColumns.DISPLAY_NAME, outName);
        cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        cv.put(MediaStore.MediaColumns.RELATIVE_PATH, rel);
        cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
        Uri u = null;
        try {
            u = ctx.getContentResolver().insert(coll, cv);
            if (u == null) return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILE_SAVE_FAIL, "insert 返回 null"));
            FileInputStream in = new FileInputStream(f);
            OutputStream os = ctx.getContentResolver().openOutputStream(u, "w");
            byte[] buf = new byte[65536];
            int r;
            long total = 0;
            while ((r = in.read(buf)) > 0) { os.write(buf, 0, r); total += r; }
            os.flush(); os.close(); in.close();
            ContentValues done = new ContentValues();
            done.put(MediaStore.MediaColumns.IS_PENDING, 0);
            ctx.getContentResolver().update(u, done, null, null);
            return ToolRes.ok(String.format(Locale.ROOT, Words.RP_FILE_SAVE_OK, rel + "/" + outName, total / 1024, p));
        } catch (Throwable t) {
            try { if (u != null) ctx.getContentResolver().delete(u, null, null); } catch (Throwable t2) { }
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_FILE_SAVE_FAIL, String.valueOf(t)));
        }
    }

    /**
     * 换名规则：name 空就沿用原名；没带扩展名（或带的不是同类扩展名）补原扩展名。
     * 一律按原文件的类型走 MIME 与相册目录，name 只换显示名。
     */
    static String pickName(String src, String want) {
        String w = want == null ? "" : want.trim().replace('/', '_').replace('\\', '_');
        if (w.length() == 0) return src;
        int d = src.lastIndexOf('.');
        String ext = d >= 0 ? src.substring(d) : "";
        if (ext.length() == 0) return w;
        if (w.toLowerCase(Locale.ROOT).endsWith(ext.toLowerCase(Locale.ROOT))) return w;
        int wd = w.lastIndexOf('.');
        if (wd > 0) w = w.substring(0, wd);
        if (w.length() == 0) return src;
        return w + ext;
    }

    static boolean has(String n, String... exts) {
        String s = n.toLowerCase(Locale.ROOT);
        for (String e : exts) if (s.endsWith(e)) return true;
        return false;
    }

    static String guessVideo(String n) {
        if (has(n, ".webm")) return "video/webm";
        if (has(n, ".mkv")) return "video/x-matroska";
        if (has(n, ".mov")) return "video/quicktime";
        return "video/mp4";
    }

    static String guessImage(String n) {
        if (has(n, ".jpg", ".jpeg")) return "image/jpeg";
        if (has(n, ".webp")) return "image/webp";
        if (has(n, ".gif")) return "image/gif";
        return "image/png";
    }
}

package app.reticle;

import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.util.HashMap;
import java.util.Locale;

/**
 * 下载通知（独立一条，带进度条）。
 *
 * 两条下载各走各的编号：通用 file download 一个任务一个号（1601 起），构建环境固定 1700。
 * 12-11：刷新间隔 900ms → 1.5 秒；<10MiB 的任务由调用方干脆不 begin（nt 为 null，全部方法空转）；
 *        停滞／过慢另发一条 CH_TEST（会响）提醒用户，恢复后撤掉。
 */
class DlNotif {

    static final int ID_ENV = 1700;
    private static final int ID_FILE_BASE = 1600;
    private static final int WARN_OFFSET = 1000;
    private static final long GAP = 1500L;

    static final class S {
        int id;
        String name = "";
        String path = "";
        String label = "";
        long total = 0L;
        long done = 0L;
        long lastAt = 0L;
        long lastDone = 0L;
        double speed = 0;
        boolean over = false;
    }

    private static final HashMap<Integer, S> MAP = new HashMap<Integer, S>();
    private static int sSeq = ID_FILE_BASE;
    private static Bitmap sCheck;

    static synchronized int fileId() {
        sSeq++;
        if (sSeq > ID_FILE_BASE + 60) sSeq = ID_FILE_BASE + 1;
        return sSeq;
    }

    private static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    /** 任务一开始就发，别等第一块数据。 */
    static S begin(Context c, int id, String name, long total, String path) {
        S s = new S();
        s.id = id;
        s.name = name == null ? "" : name;
        s.total = Math.max(0L, total);
        s.path = path == null ? "" : path;
        s.lastAt = System.currentTimeMillis();
        synchronized (MAP) { MAP.put(Integer.valueOf(id), s); }
        try { post(c, s); } catch (Throwable t) { Notifier.nlog(c, "dl begin err " + t); }
        return s;
    }

    static void tick(Context c, S s, long done, long total, String label) {
        if (s == null || s.over) return;
        try {
            if (done >= 0) s.done = done;
            if (total > 0) s.total = total;
            if (label != null && label.length() > 0) s.label = label;
            long now = System.currentTimeMillis();
            long dt = now - s.lastAt;
            if (dt < GAP) return;
            long dd = s.done - s.lastDone;
            if (dd > 0) {
                double v = dd * 1000.0 / dt;
                s.speed = s.speed <= 0 ? v : (s.speed * 0.55 + v * 0.45);
            }
            s.lastAt = now;
            s.lastDone = s.done;
            post(c, s);
        } catch (Throwable t) { Notifier.nlog(c, "dl tick err " + t); }
    }

    /**
     * 停滞／过慢告警：单独一条会响的（CH_TEST），编号＝任务号＋1000。
     * kind＝stall／slow；sec＝阈值秒数。
     */
    static void warn(Context c, S s, String id, String kind, int sec, String name, long done, long total, long speed) {
        if (s == null) return;
        try {
            int pct = total > 0 ? (int) Math.min(100L, done * 100L / total) : 0;
            String title = "stall".equals(kind)
                    ? String.format(Locale.ROOT, Words.NT_DL_WARN_STALL_FMT, sec, name)
                    : String.format(Locale.ROOT, Words.NT_DL_WARN_SLOW_FMT, sec, name);
            StringBuilder body = new StringBuilder();
            if (total > 0) body.append(pct).append("%").append(Words.NT_JOIN);
            body.append(String.format(Locale.ROOT, Words.NT_DL_SIZE_FMT, Downloader.human(done),
                    total > 0 ? Downloader.human(total) : Words.RP_DL_SIZE_UNKNOWN));
            if (speed > 0) body.append(Words.NT_JOIN).append(String.format(Locale.ROOT, Words.NT_DL_SPEED_FMT, Downloader.human(speed)));
            body.append("\n").append(Words.NT_DL_WARN_TAIL).append(id);

            Notifier.mkChannels(c);
            Notification.Builder b = Notifier.mkBase(c, Notifier.CH_TEST);
            b.setContentTitle(title);
            b.setContentText(body.toString().replace("\n", " "));
            b.setStyle(new Notification.BigTextStyle().bigText(body.toString()));
            b.setContentIntent(Notifier.mkOpen(c));
            b.setOngoing(false);
            b.setAutoCancel(true);
            b.setOnlyAlertOnce(false);
            b.setShowWhen(false);
            b.setSmallIcon(R.drawable.ic_act_down);
            nm(c).notify(s.id + WARN_OFFSET, b.build());
        } catch (Throwable t) { Notifier.nlog(c, "dl warn err " + t); }
    }

    /** 速度恢复：撤掉告警那条。 */
    static void unwarn(Context c, S s) {
        if (s == null) return;
        try { nm(c).cancel(s.id + WARN_OFFSET); } catch (Throwable t) { }
    }

    static void end(Context c, S s, boolean ok, String detail) {
        if (s == null || s.over) return;
        s.over = true;
        synchronized (MAP) { MAP.remove(Integer.valueOf(s.id)); }
        try {
            boolean env = (s.id == ID_ENV);
            String title, text;
            if (env) {
                title = ok ? Words.NT_ENV_DONE_T : Words.NT_ENV_FAIL_T;
                text = detail == null ? "" : detail;
            } else {
                title = String.format(Locale.ROOT, ok ? Words.NT_DL_DONE_FMT : Words.NT_DL_FAIL_FMT, s.name);
                text = ok ? String.format(Locale.ROOT, Words.NT_DL_DONE_LINE_FMT,
                        Downloader.human(s.done), Downloader.pretty(s.path)) : (detail == null ? "" : detail);
            }
            Notifier.mkChannels(c);
            Notification.Builder b = Notifier.mkBase(c, Notifier.CH_STAT);
            b.setGroup("app.reticle.dl" + s.id);
            b.setContentTitle(title);
            if (text.length() > 0) b.setContentText(text);
            if (text.length() > 0) b.setStyle(new Notification.BigTextStyle().bigText(text));
            b.setContentIntent(Notifier.mkOpen(c));
            b.setOngoing(false);
            b.setAutoCancel(true);
            b.setOnlyAlertOnce(true);
            b.setShowWhen(false);
            b.setProgress(0, 0, false);
            if (ok) b.setLargeIcon(check(c));
            nm(c).notify(s.id, b.build());
            try { nm(c).cancel(s.id + WARN_OFFSET); } catch (Throwable t2) { }
        } catch (Throwable t) { Notifier.nlog(c, "dl end err " + t); }
    }

    private static void post(Context c, S s) {
        boolean env = (s.id == ID_ENV);
        String title = env ? Words.NT_ENV_T : String.format(Locale.ROOT, Words.NT_DL_T_FMT, s.name);
        String line = line(s, env);
        String big = env
                ? (s.label.length() > 0 ? line + "\n" + String.format(Locale.ROOT, Words.NT_ENV_ITEM_FMT, s.label) : line)
                : (s.path.length() > 0 ? line + "\n" + String.format(Locale.ROOT, Words.NT_DL_SAVE_FMT, Downloader.pretty(s.path)) : line);
        Notifier.mkChannels(c);
        Notification.Builder b = Notifier.mkBase(c, Notifier.CH_STAT);
        b.setGroup("app.reticle.dl" + s.id);
        b.setContentTitle(title);
        b.setContentText(line);
        b.setStyle(new Notification.BigTextStyle().bigText(big));
        b.setContentIntent(Notifier.mkOpen(c));
        b.setOngoing(true);
        b.setOnlyAlertOnce(true);
        b.setAutoCancel(false);
        b.setShowWhen(false);
        b.setSmallIcon(R.drawable.ic_act_down);
        b.setCategory(Notification.CATEGORY_PROGRESS);
        if (s.total > 0) b.setProgress(100, (int) Math.min(100L, s.done * 100L / s.total), false);
        else b.setProgress(0, 0, true);
        nm(c).notify(s.id, b.build());
    }

    private static String line(S s, boolean env) {
        StringBuilder sb = new StringBuilder();
        if (s.total > 0) sb.append(String.format(Locale.ROOT, Words.NT_DL_PCT_FMT, (int) Math.min(100L, s.done * 100L / s.total)));
        String size = s.total > 0
                ? String.format(Locale.ROOT, Words.NT_DL_SIZE_FMT, Downloader.human(s.done), Downloader.human(s.total))
                : Downloader.human(s.done);
        if (sb.length() > 0) sb.append(Words.NT_JOIN);
        sb.append(size);
        if (s.speed > 0) sb.append(Words.NT_JOIN).append(String.format(Locale.ROOT, Words.NT_DL_SPEED_FMT, Downloader.human((long) s.speed)));
        if (s.total > 0 && s.speed > 0 && s.done < s.total) {
            long eta = (long) Math.ceil((s.total - s.done) / s.speed);
            sb.append(Words.NT_JOIN).append(String.format(Locale.ROOT, Words.NT_DL_ETA_FMT, eta(eta)));
        }
        if (env && s.label.length() > 0) sb.insert(0, s.label + Words.NT_JOIN);
        return sb.toString();
    }

    private static String eta(long sec) {
        if (sec < 60) return sec + " " + Words.NT_T_SEC;
        long m = sec / 60L, h = m / 60L;
        if (h > 0) return h + " " + Words.NT_T_HOUR + " " + (m % 60L) + " " + Words.NT_T_MIN;
        return m + " " + Words.NT_T_MIN + " " + (sec % 60L) + " " + Words.NT_T_SEC;
    }

    /** 完成标记：白圆＋深色勾，粗一点。矢量在 res，这里栅一格给通知用。 */
    private static Bitmap check(Context c) {
        if (sCheck != null) return sCheck;
        try {
            int n = 128;
            Bitmap bm = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(bm);
            Drawable d = c.getDrawable(R.drawable.ic_dl_done);
            if (d != null) {
                d.setBounds(0, 0, n, n);
                d.draw(cv);
            }
            sCheck = bm;
            return bm;
        } catch (Throwable t) { return null; }
    }
}

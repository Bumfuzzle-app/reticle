package app.reticle;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.io.File;
import java.io.FileOutputStream;

/**
 * 通知（眼手包的"嘴"）：普通通知的创建／更新／清除，助手状态、工具记录、汇报都走这一条。
 * 12-14 岛链摘除：原子岛 superx 字段、实况型通知、空闲小工具都不再维护。
 */
public class Notifier {
    public static final String CH_STAT = "yitong_stat";
    public static final String CH_TEST = "yitong_test";
    public static final String CH_WD = "yitong_wd";         // 12-03：看门狗那条常驻（从大通知里拆出来）
    public static final String CH_HOLD = "yitong_hold";     // 12-03：两条常驻都关掉时的占位（NONE，系统不画）

    /** ★87（86 遗留）：主通知显式成组——别让系统把「主通知＋工具通知」自动折成「Reticle 2」。 */
    static final String GROUP_MAIN = "app.reticle.main";

    private static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager m = nm(c);
        if (m == null) return;
        NotificationChannel a = new NotificationChannel(CH_STAT, Words.NT_CH_STAT, NotificationManager.IMPORTANCE_LOW);
        a.setDescription(Words.NT_CH_STAT_D);
        m.createNotificationChannel(a);
        NotificationChannel w = new NotificationChannel(CH_WD, Words.NT_CH_WD, NotificationManager.IMPORTANCE_LOW);
        w.setDescription(Words.NT_CH_WD_D);
        w.setShowBadge(false);
        m.createNotificationChannel(w);
        NotificationChannel hd = new NotificationChannel(CH_HOLD, Words.NT_CH_HOLD, NotificationManager.IMPORTANCE_NONE);
        hd.setDescription(Words.NT_CH_HOLD_D);
        hd.setShowBadge(false);
        m.createNotificationChannel(hd);
        NotificationChannel b = new NotificationChannel(CH_TEST, Words.NT_CH_TEST, NotificationManager.IMPORTANCE_HIGH);
        b.setDescription(Words.NT_CH_TEST_D);
        m.createNotificationChannel(b);
        try { m.deleteNotificationChannel("yitong_media"); } catch (Throwable t) { }
        // 12-14 岛链摘除：旧版两条实况渠道一并收掉，别在系统设置里留空壳
        try { m.deleteNotificationChannel("yitong_live"); } catch (Throwable t) { }
        try { m.deleteNotificationChannel("yitong_live2"); } catch (Throwable t) { }
    }

    /** 12-03：给下载通知留的两个口，渠道与 Builder 只在这份文件里建。 */
    static Notification.Builder mkBase(Context c, String ch) { return base(c, ch); }
    static void mkChannels(Context c) { channels(c); }
    static PendingIntent mkOpen(Context c) { return openApp(c); }

    private static Notification.Builder base(Context c, String ch) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, ch) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_act_eye);   // ★133：默认图标（单色 alpha，系统着色；各工具另按命令分派）
        return b;
    }

    private static PendingIntent openApp(Context c) {
        Intent it = new Intent(c, MainActivity.class);
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) fl |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getActivity(c, 0, it, fl);
    }

    static void nlog(Context c, String s) {
        try {
            File d = Home.sub(c, "logs");
            if (d == null) return;
            File f = new File(d, "notifier.log");
            if (f.length() > 100000) f.delete();
            FileOutputStream o = new FileOutputStream(f, true);
            o.write((System.currentTimeMillis() + " " + s + "\n").getBytes("UTF-8"));
            o.close();
        } catch (Throwable t) { }
    }

    /** 普通通知：创建或更新（同 id）。返回 "ok" 或 "err:…"。 */
    public static String send(Context c, int id, String title, String content, boolean ongoing) {
        if (id == EYE_ID) return setNote(c, title, content);   // 86：默认 id／9 ⇒ 并进大通知，不单发第二条
        try {
            channels(c);
            Notification.Builder b = base(c, CH_STAT);
            b.setGroup("app.reticle.n" + id);   // ★87：显式成组，不留"自动摘要"
            b.setContentTitle(safe(title, Words.NT_DEF_TITLE));
            b.setContentText(safe(content, ""));
            b.setContentIntent(openApp(c));
            b.setOngoing(ongoing);
            b.setOnlyAlertOnce(true);
            b.setAutoCancel(!ongoing);
            nm(c).notify(id, b.build());
            nlog(c, "send ok id=" + id + " title=" + safe(title, Words.NT_DEF_TITLE));
            return "ok";
        } catch (Throwable t) { nlog(c, "send err " + t); return "err: " + t; }
    }

    /** 清除通知。 */
    public static String cancel(Context c, int id) {
        try {
        if (id == EYE_ID) { sReport = ""; sNote = ""; refresh(c, true); nlog(c, "cancel slot #" + id); return "ok"; }   // 86：clear 只清槽，不动整条
            nm(c).cancel(id);
            nlog(c, "cancel id=" + id);
            return "ok";
        } catch (Throwable t) { return "err: " + t; }
    }

    // ==== 72 号单（2026-10-16）· 媒体路线整体砍除 ====
    // 原来这里是一套「MediaSession ＋ MediaStyle ＋ 2.5 秒 ticker」，目的是借「原子随身听」把助手状态送上岛；
    // 首条真实外部反馈（B 站用户）：它在后台一直占着音频播放器通道、岛上一直显示在放音乐，观感不好 ⇒ 用户拍「直接砍」。
    // 从 0.28.23 起：ticker／心跳／MediaSession／MediaStyle 全没了（`dumpsys media_session` 里连会话都不该剩）。
    // 助手状态的出口改成「眼线那条」＝**普通通知**（渠道 CH_STAT、id 9）＋ 小形象气泡（Mascot 那条，另有）。
    // ★本文件从此不许再出现 MediaSession／MediaStyle／USAGE_MEDIA。

    // ==== 86 号单（2026-10-18）· 三条并一条 ====
    // 之前通知栏里有三条：眼线那条（id 9）／notify 工具默认那条（id 1）／看门狗前台服务那条（id 2）。
    // 现在只有一条：id＝9、渠道 CH_STAT（LOW，静默），前台服务也绑它；折叠一行是最近结果，展开是列表。
    private static final android.os.Handler sMT = new android.os.Handler(android.os.Looper.getMainLooper());
    /** 「眼线那条」＝大通知：助手状态、工具记录、汇报全在这一条。 */
    public static final int EYE_ID = 9;
    /** 12-03：看门狗那条常驻通知（id 14；9＝大通知、11＝告警、12＝构建、13＝装包、101＝通道桥，别撞）。 */
    public static final int WD_ID = 14;
    /** 12-03：两条常驻都关掉时占位用的前台通知 id。 */
    static final int HOLD_ID = 15;
    private static volatile int sFrontId = -1;

    // ───────── 12-03：两条常驻通知各自的开关 ─────────
    static final String K_KEEP_ONLINE = "nt_keep_online";
    static final String K_KEEP_WD = "nt_keep_wd";

    /** 常驻「助手在线」：默认开（与旧版一条常驻的观感一致）。 */
    public static boolean keepOnline(Context c) {
        try { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_KEEP_ONLINE, true); }
        catch (Throwable t) { return true; }
    }

    public static void setKeepOnline(Context c, boolean v) {
        try { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_KEEP_ONLINE, v).apply(); } catch (Throwable t) { }
        nlog(c, "keepOnline=" + v);
        showNow(c);
    }

    /** 常驻「看门狗」：默认关（不多占一条）。 */
    public static boolean keepWd(Context c) {
        try { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(K_KEEP_WD, false); }
        catch (Throwable t) { return false; }
    }

    public static void setKeepWd(Context c, boolean v) {
        try { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(K_KEEP_WD, v).apply(); } catch (Throwable t) { }
        nlog(c, "keepWd=" + v);
        showNow(c);
    }
    /** notify 不带 id／用默认 id ⇒ 并进大通知（不再单发第二条）。 */

    /** 52 号单 · 内存让路：暂停非必要的刷新（眼线那条），恢复后自己接着刷。 */
    private static volatile boolean sQuiet = false;
    public static void setQuiet(boolean q) { sQuiet = q; }

    private static volatile boolean sMtBusy = false;
    private static volatile long sMtLast = 0L;
    private static volatile String sMtLastTool = "";
    private static int sMtSeq = 0;

    /** 86：一行工具记录。st：-1 进行中／1 完成／0 没成／2 超时没成。 */
    private static final class Line {
        String tool = "";
        String zh = "";
        String note = "";   // 12-05：note 参数原话，展开时跟在调用行下面
        int st = -1;
        int times = 1;
        long at = 0L;
    }

    private static final int MAX_LINES = 5;
    /** 12-05：展开视图一条调用占两行（调用＋note），最多铺三组，再多就挤。 */
    private static final int MAX_SHOW = 3;
    /** 12-05：note 截断——一句话，通知里一行放得下。 */
    private static final int NOTE_MAX = 44;
    private static final java.util.ArrayDeque<Line> LINES = new java.util.ArrayDeque<Line>();

    private static volatile String sReport = "";
    private static volatile long sReportAt = 0L;
    private static final long REPORT_KEEP_MS = 1800000L;

    /** 86：notify（默认 id）的正文槽。与汇报槽各占一位，互不顶掉。 */
    private static volatile String sNote = "";

    /** 86：守护行是否被用户收起（SP ⇒ 重启后仍隐藏）。 */
    private static final String PREFS = "settings";
    private static final String KEY_HIDE_GUARD = "guard_hidden";

    private static volatile boolean sAlertOn = false;   // 掉线告警条在不在
    private static long sLastFlush = 0L;
    private static volatile boolean sFlushPending = false;

    /** 86：刷新的两道刹车——静默去抖（一条链刷完只落一次）＋ 最小间隔 1 秒。 */
    private static final long DEBOUNCE_MS = 1200L;
    private static final long FLUSH_GAP_MS = 1000L;

    private static synchronized void push(String tool, int st) { push(tool, null, st, 0L); }

    private static synchronized void push(String tool, org.json.JSONObject args, int st, long at) {
        long now = at > 0 ? at : System.currentTimeMillis();
        String zh = tool == null ? "" : ToolTags.display(tool, args);
        if (zh == null) zh = tool == null ? "" : tool;
        Line top = LINES.peekFirst();
        if (st == -1 && top != null && top.st == -1 && tool != null && tool.equals(top.tool)
                && (now - top.at) < 800L) {
            top.times = top.times + 1;      // 同一工具 800ms 内重复 ⇒ 只留一条，记次数
            top.at = now;
            return;
        }
        Line l = new Line();
        l.tool = tool == null ? "" : tool;
        l.zh = zh;
        l.note = noteOf(args);
        l.st = st;
        l.at = now;
        LINES.addFirst(l);
        while (LINES.size() > MAX_LINES) LINES.removeLast();
    }

    /** 86：把某一工具的「进行中」行收成结果行。ok=false 时按 timedOut 分「没成／超时没成」。 */
    private static synchronized void settle(String tool, boolean ok, boolean timedOut) {
        Line hit = null;
        for (Line l : LINES) {
            if (l.st < 0 && l.tool != null && l.tool.equals(tool)) { hit = l; break; }
        }
        if (hit == null) {
            Line l = new Line();
            l.tool = tool == null ? "" : tool;
            l.zh = ToolTags.label(l.tool);
            hit = l;
            LINES.addFirst(hit);
            while (LINES.size() > MAX_LINES) LINES.removeLast();
        }
        hit.st = ok ? 1 : (timedOut ? 2 : 0);
        hit.at = System.currentTimeMillis();
    }

    /** 86：折叠那一行——最近一条有结果的行；还没结果就显示「正在 X」；从没调过＝助手在线。 */
    private static String foldText() {
        Line busy = null;
        synchronized (Notifier.class) {
            for (Line l : LINES) {
                if (l.st >= 0) return l.zh + " " + stText(l.st) + " · " + hhmm(l.at);
                if (busy == null) busy = l;
            }
        }
        if (busy != null) return busy.zh + " " + Words.NT_R_BUSY;
        return Words.NT_BODY_ONLINE;
    }

    /** 12-03：折叠态那行正文——最近一次工具的全名与结果；一条都没有就空。 */
    private static String lastLineText() {
        synchronized (Notifier.class) {
            for (Line l : LINES) return lineText(l);
        }
        return "";
    }

    private static String stText(int st) {
        if (st == 1) return Words.NT_R_DONE;
        if (st == 0) return Words.NT_R_FAIL;
        if (st == 2) return Words.NT_R_TIMEOUT;
        return Words.NT_R_BUSY;
    }

    /** 12-05：note 参数原话，压成一行并截断（通知里只放得下一行）。 */
    private static String noteOf(org.json.JSONObject args) {
        if (args == null) return "";
        String s = args.optString("note", "");
        if (s == null) return "";
        s = s.trim().replace('\n', ' ').replace('\r', ' ');
        while (s.indexOf("  ") >= 0) s = s.replace("  ", " ");
        if (s.length() > NOTE_MAX) s = s.substring(0, NOTE_MAX) + "…";
        return s;
    }

    /** 12-05：展开视图里跟在调用行下面的那行说明。 */
    private static String noteText(Line l) {
        if (l == null || l.note == null || l.note.length() == 0) return "";
        return String.format(java.util.Locale.ROOT, Words.NT_NOTE_ROW, l.note);
    }

    /** 12-05：最近一条带 note 的调用——折叠态正文用它。 */
    private static String lastNoteText() {
        synchronized (Notifier.class) {
            for (Line l : LINES) if (l.note != null && l.note.length() > 0) return l.note;
        }
        return "";
    }

    private static String lineText(Line l) {
        String n = l.times > 1 ? ("×" + l.times) : "";
        return l.zh + "（" + l.tool + "）" + n + " " + stText(l.st);
    }

    /** 86：汇报槽——30 分钟内有效，没有就空。 */
    private static String reportText() {
        if (sReport != null && sReport.length() > 0 && (System.currentTimeMillis() - sReportAt) < REPORT_KEEP_MS) {
            return cut90(sReport);
        }
        return "";
    }

    /** 86：正文槽——汇报优先（用户钉的那句），其次最近一次 note，再次 notify 写进来的正文。
     *  12-05：note 插到第二位，折叠态那一行就是 AI 这一步干了什么。 */
    private static String bodyText() {
        String r = reportText();
        if (r.length() > 0) return r;
        String n = lastNoteText();
        if (n.length() > 0) return n;
        return cut90(sNote);
    }

    /** 12-05：展开视图的尾行——汇报与 notify 正文，不含 note（note 已跟在各自调用下面）。 */
    private static String tailText() {
        String r = reportText();
        if (r.length() > 0) return r;
        return cut90(sNote);
    }

    static boolean guardHidden(Context c) {
        try { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_HIDE_GUARD, false); }
        catch (Throwable t) { return false; }
    }

    /** 守护那一行收起／放开；记住（SP ⇒ 重启后仍生效）。 */
    static void setGuardHidden(Context c, boolean v) {
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_HIDE_GUARD, v).apply();
            nlog(c, "guardHidden=" + v);
        } catch (Throwable t) { }
        refresh(c, true);
    }

    /** 大通知本体（前台服务与普通更新共用同一条）。 */
    static Notification buildMain(Context c) {
        channels(c);
        Notification.Builder b = base(c, CH_STAT);
        String fold = foldText();
        b.setGroup(GROUP_MAIN);   // ★87：主通知显式成组
        // 12-03：折叠态也要有信息。标题给最近一次工具行，正文给汇报／正文槽，都空就退第二条工具行。
        b.setContentTitle(fold);
        String body = bodyText();
        if (body.length() == 0) body = lastLineText();
        if (body.length() > 0) b.setContentText(body);
        b.setContentIntent(openApp(c));
        b.setOngoing(true);
        b.setAutoCancel(false);
        b.setOnlyAlertOnce(true);
        b.setShowWhen(false);
        try {
            Notification.InboxStyle st = new Notification.InboxStyle();
            st.setBigContentTitle(Words.NT_BIG_TITLE);
            java.util.ArrayList<Line> snap;
            synchronized (Notifier.class) { snap = new java.util.ArrayList<Line>(LINES); }
            int n = 0;
            for (Line l : snap) {
                if (n++ >= MAX_SHOW) break;
                st.addLine(lineText(l));
                String nl = noteText(l);   // 12-05：一条调用下面带一行说明
                if (nl.length() > 0) st.addLine(nl);
            }
            String tail = tailText();
            if (tail.length() > 0) st.addLine(tail);
            b.setStyle(st);
        } catch (Throwable t) { nlog(c, "inbox err " + t); }
        return b.build();
    }

    /** 12-03：看门狗那条——只有一句「正常运行」，内存档位跟着拼在后面（原来是挂在大通知的守护行上）。 */
    static Notification buildWd(Context c) {
        channels(c);
        Notification.Builder b = base(c, CH_WD);
        String suf = guardSuffix();
        b.setContentTitle(Words.NT_WD_TITLE);
        b.setContentText(Words.NT_WD_TEXT + (suf.length() > 0 ? " · " + suf : ""));
        b.setContentIntent(openApp(c));
        b.setOngoing(true);
        b.setAutoCancel(false);
        b.setOnlyAlertOnce(true);
        b.setShowWhen(false);
        return b.build();
    }

    /** 12-03：两条常驻都关掉时的占位。渠道 importance＝NONE，系统不画，只为让前台服务成立。 */
    static Notification buildHold(Context c) {
        channels(c);
        Notification.Builder b = base(c, CH_HOLD);
        b.setContentTitle(Words.NT_HOLD_TITLE);
        b.setContentText(Words.NT_HOLD_TEXT);
        b.setContentIntent(openApp(c));
        b.setOngoing(true);
        b.setAutoCancel(false);
        b.setOnlyAlertOnce(true);
        b.setShowWhen(false);
        return b.build();
    }

    /** 前台服务绑哪条：在线 ＞ 看门狗 ＞ 占位。返回通知 id（失败 -1）。 */
    public static int upForeground(Context c) {
        try {
            channels(c);
            boolean on = keepOnline(c), wd = keepWd(c);
            WatchdogService sv = WatchdogService.INSTANCE;
            // 两条都关：一条都不留。给系统一个「已进前台」的交代后立刻撤掉，
            // 服务降为普通后台（系统会更早回收，这是选这一档的代价，界面文案已写明）。
            if (!on && !wd) {
                // 只在「原本还挂着前台」时做一次交接，之后维持普通服务——别每次工具调用都闪一下
                if (sv != null && sFrontId != 0) {
                    try {
                        sv.startForeground(HOLD_ID, buildHold(c));
                        sv.stopForeground(true);
                        sFrontId = 0;
                    } catch (Throwable t) { nlog(c, "detach fg err " + t); }
                }
                return 0;
            }
            Notification nOn = on ? buildMain(c) : null;
            Notification nWd = wd ? buildWd(c) : null;
            int id;
            Notification n;
            if (nOn != null) { id = EYE_ID; n = nOn; }
            else { id = WD_ID; n = nWd; }
            if (sv == null) return -1;
            sv.startForeground(id, n);
            sFrontId = id;
            NotificationManager m = nm(c);
            if (m != null) {
                if (nWd != null && id != WD_ID) m.notify(WD_ID, nWd);
                if (nWd == null) m.cancel(WD_ID);
                if (nOn != null && id != EYE_ID) m.notify(EYE_ID, nOn);
                if (nOn == null) m.cancel(EYE_ID);
            }
            sLastFlush = System.currentTimeMillis();
            return id;
        } catch (Throwable t) { nlog(c, "upForeground err " + t); return -1; }
    }

    /** 立刻把常驻通知重画一遍（走前台服务那条路，保证前台标记不掉）。 */
    static void showNow(Context c) {
        try {
            if (upForeground(c) > 0) return;
            channels(c);
            NotificationManager m = nm(c);
            if (m == null) return;
            if (keepOnline(c)) m.notify(EYE_ID, buildMain(c)); else m.cancel(EYE_ID);
            if (keepWd(c)) m.notify(WD_ID, buildWd(c)); else m.cancel(WD_ID);
            if (!keepOnline(c) && !keepWd(c)) m.cancel(HOLD_ID);
            sLastFlush = System.currentTimeMillis();
        } catch (Throwable t) { nlog(c, "showNow err " + t); }
    }

    /** 刷新：force＝坏消息／汇报，立刻刷；否则等链路静默 1.2 秒再刷（攒着一起刷）。 */
    private static void refresh(final Context c, boolean force) {
        try {
            if (sQuiet) return;
            final Context app = c.getApplicationContext() == null ? c : c.getApplicationContext();
            if (force) { showNow(app); return; }
            if (sFlushPending) return;
            sFlushPending = true;
            sMT.postDelayed(new Runnable() {
                public void run() {
                    sFlushPending = false;
                    long now = System.currentTimeMillis();
                    long wait = FLUSH_GAP_MS - (now - sLastFlush);
                    if (wait > 0) {
                        sFlushPending = true;
                        sMT.postDelayed(this, wait);
                        return;
                    }
                    showNow(app);
                }
            }, DEBOUNCE_MS);
        } catch (Throwable t) { }
    }

    /** 刷新（外部用：内存档位变了等）。 */
    public static void refreshNow(Context c) { refresh(c, true); }

    /** 86：工具调用开始——只记一行，画面上不急着刷（等这一轮做完一起刷）。 */

    /** ★86：/selfcheck 自己的内部调用不进列表（否则每次 status 都塞进「回铃／震动」两行）。 */
    private static final ThreadLocal<Boolean> SELF = new ThreadLocal<Boolean>();
    public static void selfMode(boolean on) {
        try { if (on) SELF.set(Boolean.TRUE); else SELF.remove(); } catch (Throwable t) { }
    }
    private static boolean selfNow() { try { return Boolean.TRUE.equals(SELF.get()); } catch (Throwable t) { return false; } }
    public static void toolTouch(final Context c, final String tool) { toolTouch(c, tool, null); }

    public static void toolTouch(final Context c, final String tool, final org.json.JSONObject args) {
            if (selfNow()) return;
        try {
            if (tool == null || tool.length() == 0) return;
            long now = System.currentTimeMillis();
            sMtLast = now; sMtLastTool = tool; sMtBusy = true;
            push(tool, args, -1, now);
            final int seq = ++sMtSeq;
            boolean first = false;
            synchronized (Notifier.class) { first = LINES.size() == 1; }
            if (first) showNow(c); else refresh(c, false);
            sMT.postDelayed(new Runnable() {
                public void run() {
                    if (sMtSeq == seq && sMtBusy) toolDone(c, tool, false, true);
                }
            }, 60000L);
        } catch (Throwable t) { }
    }

    /** 86：工具调用收尾（成败都报；坏消息立刻刷，不节流）。 */
    public static void toolDone(final Context c, String tool, boolean ok, boolean timedOut) {
        try {
            if (selfNow()) return;
            if (tool == null || tool.length() == 0) return;
            settle(tool, ok, timedOut);
            nlog(c, "line " + tool + (ok ? " 完成" : (timedOut ? " 超时没成" : " 没成")));
            sMtBusy = false;
            ++sMtSeq;
            refresh(c, !ok);
        } catch (Throwable t) { }
    }

    /** 兼容旧调用：没有结果信息的收尾（当成完成，别把话憋在通知里）。 */
    public static void toolIdle(final Context c) {
        try {
            if (!sMtBusy) return;
            sMtBusy = false;
            refresh(c, false);
        } catch (Throwable t) { }
    }

    /** 19.5 追加 · 72 号单改路／86 号单并条：汇报写进大通知正文。 */
    public static String setReport(final Context c, String text) {
        try {
            sReport = text == null ? "" : text.trim();
            sReportAt = System.currentTimeMillis();
            refresh(c, true);
            return "ok";
        } catch (Throwable t) { return "err: " + t; }
    }

    /** 86：notify（不带 id／默认 id）⇒ 写正文槽，并进大通知，不新建第二条。 */
    public static String setNote(Context c, String title, String content) {
        try {
            String t = title == null ? "" : title.trim();
            String s = content == null ? "" : content.trim();
            if (t.length() > 0 && !t.equals(Words.NT_DEF_TITLE)) {
                sNote = s.length() > 0 ? (t + "：" + s) : t;
            } else {
                sNote = s;
            }
            refresh(c, true);
            nlog(c, "setNote ok");
            return "ok";
        } catch (Throwable x) { return "err: " + x; }
    }

    /** 86：掉线告警条（唯一允许会响的一条：CH_TEST／HIGH）。掉线发，恢复撤。 */
    public static void guardState(Context c, boolean connected) {
        try {
            if (connected) {
                if (sAlertOn) { sAlertOn = false; nm(c).cancel(ALERT_ID); nlog(c, "alert clear"); }
                return;
            }
            if (sAlertOn) return;
            // ★127（2026-10-22）：三道防误报。以前只有 sAlertOn 这一道，所以状态一抖就响：
            //   ① 进程刚起来 20 秒内不报——装包/开机/强停后无障碍还没被系统接上，属正常过渡
            //   ② 同进程内不重复（sAlertOn）
            //   ③ 跨进程最小间隔 60 秒（存 SP，进程重启也生效）
            long now = System.currentTimeMillis();
            if (now - sProcStart < PROC_GRACE_MS) { nlog(c, "alert skip：启动宽限"); return; }
            long lastAt = 0L;
            try { lastAt = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_ALERT_AT, 0L); } catch (Throwable t) { }
            if (lastAt > 0L && now - lastAt < ALERT_MIN_GAP_MS) { sAlertOn = true; nlog(c, "alert skip：距上次报警不足 60 秒"); return; }
            try { c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_ALERT_AT, now).apply(); } catch (Throwable t) { }
            sAlertOn = true;
            channels(c);
            Notification.Builder b = base(c, CH_TEST);
            b.setGroup("app.reticle.alert");   // ★87：显式成组，不留"自动摘要"
            b.setContentTitle(Words.NT_A11Y_LOST);
            b.setContentText(Words.NT_A11Y_LOST_SUB);
            b.setContentIntent(openApp(c));
            b.setOngoing(false);
            b.setAutoCancel(true);
            b.setOnlyAlertOnce(true);
            nm(c).notify(ALERT_ID, b.build());
            nlog(c, "alert up");
        } catch (Throwable t) { nlog(c, "alert err " + t); }
    }
    private static final int ALERT_ID = 11;   // ★127：以前是 10，与旧实况那条撞号
    /** ★127：告警防抖参数。sProcStart 在类加载时取值，等价于「进程起来那一刻」。 */
    private static final long sProcStart = System.currentTimeMillis();
    private static final long PROC_GRACE_MS = 20000L;
    private static final long ALERT_MIN_GAP_MS = 60000L;
    private static final String KEY_ALERT_AT = "alert_at";

    /** 72 号单 · 启动清理：撤掉旧版残留的媒体通知（id=9）＋删掉旧通知渠道 yitong_media。
     *  不然通知栏里那条划不掉、系统设置里还挂着「助手状态·媒体」＝等于砍一半。 */
    public static void purgeLegacyMedia(Context c) {
        // ★86.5 号单 · 这里**只删旧渠道 yitong_media，绝不许 cancel 任何 id**。
        //   86 号单起主通知（前端服务那条）＝id 9（Notifier.EYE_ID），这条 purge 在 WatchdogService.onCreate
        //   里每进程跑一次——如果哪天真有人写回 m.cancel(9) 或 m.cancelAll()，前台服务会被自己撤掉，
        //   装完/开机就"服务在跑、通知没了、系统随时能杀"。要清理旧通知请按 id 精确点名，且先确认那不是 EYE_ID。
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationManager m = nm(c);
                if (m != null) {
                    m.deleteNotificationChannel("yitong_media");
                    // 12-14 岛链摘除：升级前那条空白实况（id 10）与它的两条渠道一起收掉
                    m.cancel(10);
                    m.deleteNotificationChannel("yitong_live");
                    m.deleteNotificationChannel("yitong_live2");
                }
            }
        } catch (Throwable t) { }
        nlog(c, "purgeLegacyMedia: delete channel yitong_media（id 9 已是大通知，不再 cancel）");
    }

    private static String hhmm(long t) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(t);
        int h = c.get(java.util.Calendar.HOUR_OF_DAY), m = c.get(java.util.Calendar.MINUTE);
        return (h < 10 ? "0" : "") + h + ":" + (m < 10 ? "0" : "") + m;
    }

    private static String cut90(String s) {
        if (s == null) return "";
        return s.length() <= 90 ? s : (s.substring(0, 90) + "…");
    }


    /** 86：守护行尾随的内存档位那句（MemGuard 的让路提示，别丢）。 */
    private static String guardSuffix() {
        try { String s = MemGuard.noteSuffix(); return s == null ? "" : s; } catch (Throwable t) { return ""; }
    }
    private static String safe(String s, String dft) {
        return (s == null || s.length() == 0) ? dft : s;
    }

}

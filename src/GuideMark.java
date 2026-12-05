package app.reticle;

import android.content.Context;

/**
 * 引导页 · 「第一次真的连上」的打点（2026-11-27 引导三页）。
 *
 * 为什么要它：配置页要能自己发现「客户端发了第一个请求」，不能靠用户口头确认。
 * 做法：进配置页时上弦（arm），McpServer 鉴权通过并给出响应后打一次点（hit），
 *      引导页每 800ms 读一次。只认上弦之后的请求——重跑引导时，以前的旧记录自动作废。
 *
 * ★只记时间与工具名，不碰服务状态，不写日志；任何异常都吞掉，绝不影响请求主流程。
 */
public class GuideMark {

    private static final String PREFS = "settings";
    private static final String K_ARM = "guide_arm_at";
    private static final String K_HIT = "guide_hit_at";
    private static final String K_TOOL = "guide_hit_tool";

    private static volatile long armAt = 0L;
    private static volatile long hitAt = 0L;
    private static volatile String hitTool = "";

    /** 进配置页：上弦。只认此刻之后的请求；已有命中不清，靠 hitAt >= armAt 过滤旧账。 */
    public static synchronized void arm(Context c) {
        long n = System.currentTimeMillis();
        armAt = n;
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(K_ARM, n).apply();
        } catch (Throwable t) { }
    }

    /** McpServer 用：鉴权通过、有正常响应时打一次。只记第一次。 */
    public static void hit(Context c, String tool) {
        long a = armAt > 0 ? armAt : prefLong(c, K_ARM);
        if (a <= 0L) return;               // 没上弦＝不在引导配置页，不记
        if (hitAt != 0L) return;
        long n = System.currentTimeMillis();
        if (n < a) return;
        synchronized (GuideMark.class) {
            if (hitAt != 0L) return;
            hitAt = n;
            hitTool = tool == null ? "" : tool;
            try {
                c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong(K_HIT, n).putString(K_TOOL, hitTool).apply();
            } catch (Throwable t) { }
        }
    }

    /** 本轮的命中时间；没有或早于上弦时刻，回 0。 */
    public static long hitAt(Context c) {
        long a = armAt > 0 ? armAt : prefLong(c, K_ARM);
        long h = hitAt > 0 ? hitAt : prefLong(c, K_HIT);
        if (a <= 0 || h < a) return 0L;
        return h;
    }

    /** 第一次请求是谁：initialize / tools/list 或某个工具名。 */
    public static String hitTool(Context c) {
        if (hitAt(c) == 0L) return "";
        if (hitTool.length() > 0) return hitTool;
        try {
            return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(K_TOOL, "");
        } catch (Throwable t) { return ""; }
    }

    /** 重跑引导：把这一轮的账清干净（Activity 每次 onCreate 调一次）。 */
    public static synchronized void reset(Context c) {
        armAt = 0L; hitAt = 0L; hitTool = "";
        try {
            c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putLong(K_ARM, 0L).putLong(K_HIT, 0L).putString(K_TOOL, "").apply();
        } catch (Throwable t) { }
    }

    private static long prefLong(Context c, String k) {
        try {
            return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(k, 0L);
        } catch (Throwable t) { return 0L; }
    }
}

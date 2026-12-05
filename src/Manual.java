package app.reticle;

/**
 * 12-05：旧「详细说明」手册（十章的 ManualDoc 原文＋解析）已经删了，那套内容早就对不上应用。
 * 这里只剩两样还在用的东西：引导最后一屏那 9 条，以及 markdown 表格切格工具 {@link #cells}。
 * 页面渲染在 ManualActivity，三页正文在 Docs。
 */
public class Manual {

    /** 引导最后一屏的标题（原手册 §1.2 的小节名） */
    public static final String MIN_TITLE = "使用前须知";
    /** 引导最后一屏的副标题 */
    public static final String MIN_SUB = "看到这里就够了；想看更多，去高级页「关于 Reticle」里的使用说明。";

    /** 引导最后一屏的 9 条（原文照抄，12-05 从旧手册 §1.2 抽出后固化在这里） */
    public static final String[] MIN = {
        "需要 Android 11 或更高版本",
        "首次使用完成三项授权",
        "在客户端里新增一条 MCP 记录",
        "工具变更后重进客户端或开新会话",
        "不暴露控件的应用只能截图识字 较慢",
        "屏幕内容会发给你选的模型",
        "从最近任务划掉 Reticle 功能全停",
        "显示在册未连接时点修一次",
        "连接异常先重进客户端再跑自检"
    };

    /** 切表格一行：{@code | a | b |} → ["a","b"]（markdown 渲染器用） */
    public static String[] cells(String s) {
        java.util.ArrayList<String> r = new java.util.ArrayList<String>();
        if (s == null) return new String[0];
        int i = s.startsWith("|") ? 1 : 0;
        StringBuilder cur = new StringBuilder();
        for (; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '|') { r.add(cur.toString().trim()); cur.setLength(0); }
            else cur.append(ch);
        }
        String last = cur.toString().trim();
        if (last.length() > 0) r.add(last);
        return r.toArray(new String[0]);
    }
}

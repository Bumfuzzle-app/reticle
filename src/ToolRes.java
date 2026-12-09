package app.reticle;

/**
 * 工具结果：成功／失败由类型自带，不再靠「文案前缀白名单」猜。
 *
 * 为什么要有它：12-08 之前 McpServer 用 startsWith("出片失败") 这类前缀判 isError，
 * 一改文案就漏判，失败会被当成成功回给模型（见交接 ② 的三条必修之一）。
 * 现在后端返回 ToolRes，MCP 侧只读 ok，文案随便改都不影响判定。
 */
public class ToolRes {

    public final boolean ok;
    public final String text;

    private ToolRes(boolean ok, String text) {
        this.ok = ok;
        this.text = text == null ? "" : text;
    }

    public static ToolRes ok(String text) { return new ToolRes(true, text); }

    public static ToolRes err(String text) { return new ToolRes(false, text); }
}

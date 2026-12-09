package app.reticle;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * render 工具后端：把「内容」变成「成品文件」。
 *   md/html  →  png（WebView 渲染，任意 CSS/SVG，见 RenderActivity）
 *   html     →  html（原样落盘）
 *   md       →  pdf （PdfDocument + StaticLayout + 自带 TrueType 字体，见 PdfMake）
 *
 * 12-08 第三轮：返回 ToolRes，成败由类型判；out 以 / 开头走绝对路径，与 film 同口径。
 */
public class Render {

    /** 最近一次产出的相对路径（相对 Home）或绝对路径，给 MCP 回传缩略图用（只有 png 有）。 */
    public static volatile String lastRel = null;

    /** 按 out 算目标文件：只收文件名，落在 Out.renderDir 下（12-09 起不收绝对路径）。 */
    static File target(File outDir, String out, String format) {
        String suf = "." + format;
        String b = out.length() == 0
            ? "render-" + new SimpleDateFormat("MMdd-HHmmss", Locale.ROOT).format(new Date())
            : out;
        b = b.replace("/", "_").replace("\\", "_");
        if (b.endsWith(".png") || b.endsWith(".html") || b.endsWith(".pdf"))
            b = b.substring(0, b.lastIndexOf('.'));
        return new File(outDir, b + suf);
    }

    public static ToolRes run(Context ctx, JSONObject a) {
        long t0 = System.currentTimeMillis();
        lastRel = null;
        String md = a.optString("md", "");
        String html = a.optString("html", "");
        String format = a.optString("format", "png").trim().toLowerCase(Locale.ROOT);
        int width = a.optInt("width", 794);
        int scale = a.optInt("scale", 2);
        String out = a.optString("out", "").trim();
        String theme = a.optString("theme", "default").trim();
        if (theme.length() == 0) theme = "default";
        if (PdfMake.Theme.of(theme) == null)
            return ToolRes.err("主题只认 default / poster / invoice（现在是 " + theme + "）");

        // crop：PNG 裁切。none 不裁（默认）／auto 四边扫背景色／x,y,w,h 按物理像素裁一块
        // 校验放在这里，Activity 只执行；范围校验要等出图后拿到实际尺寸，在 finishShot 里
        String crop = a.optString("crop", "").trim().toLowerCase(Locale.ROOT);
        if (crop.length() == 0) crop = "none";
        int[] cropBox = null;
        boolean cropAuto = false;
        if (!crop.equals("none")) {
            if (!format.equals("png"))
                return ToolRes.err("裁切参数有误：crop 只对 format=png 生效，现在是 " + format);
            if (crop.equals("auto")) {
                cropAuto = true;
            } else {
                String[] pp = crop.split(",");
                if (pp.length != 4)
                    return ToolRes.err("裁切参数有误：crop 写 auto，或 x,y,w,h 四个整数，现在是 " + crop);
                cropBox = new int[4];
                for (int k = 0; k < 4; k++) {
                    try {
                        cropBox[k] = Integer.parseInt(pp[k].trim());
                    } catch (Throwable t) {
                        return ToolRes.err("裁切参数有误：crop 第 " + (k + 1) + " 个不是整数，现在是 " + pp[k].trim());
                    }
                    if (cropBox[k] < 0)
                        return ToolRes.err("裁切参数有误：crop 的四个数不能为负，现在是 " + crop);
                }
                if (cropBox[2] <= 0 || cropBox[3] <= 0)
                    return ToolRes.err("裁切参数有误：crop 的宽和高要大于 0，现在是 " + crop);
            }
        }

        // style：PDF 版式逐项覆盖，键名见 PdfMake.Theme.apply。写成 JSON 字符串也收，省得模型把对象写成串
        JSONObject style = null;
        Object rawStyle = a.opt("style");
        if (rawStyle instanceof JSONObject) {
            style = (JSONObject) rawStyle;
        } else if (rawStyle instanceof String) {
            String ss = ((String) rawStyle).trim();
            if (ss.length() > 0) {
                try { style = new JSONObject(ss); }
                catch (Throwable t) { return ToolRes.err("风格参数有误：style 不是合法的 JSON 对象，" + ss); }
            }
        }
        boolean hasStyle = style != null && style.length() > 0;

        if (md.length() == 0 && html.length() == 0)
            return ToolRes.err("缺内容：md（Markdown 原文）和 html（完整页面）至少给一个");
        if (hasStyle && !format.equals("pdf"))
            return ToolRes.err("风格参数有误：style 只对 format=pdf 生效，png 的版式请换 CSS 主题，html 原样落盘");
        if (width < 120) width = 794;
        if (width > 2000) width = 2000;
        if (scale < 1) scale = 2;
        if (scale > 4) scale = 4;

        File dir = Home.get(ctx);
        // 12-09：out 只收文件名。统计与清理按「一个目录、按单号成组」做，绝对路径会把两头都拆散。
        if (out.indexOf('/') >= 0 || out.indexOf('\\') >= 0)
            return ToolRes.err(String.format(Locale.ROOT, Words.RP_OUT_NO_PATH,
                    out, Out.renderDir(ctx).getAbsolutePath()));
        File outDir = Out.renderDir(ctx);

        if (format.equals("html")) {
            if (html.length() == 0)
                return ToolRes.err("format=html 需要给完整 html（要 Markdown 请用 format=png，或先自己转成 HTML）");
            File f = target(outDir, out, "html");
            try {
                FileOutputStream fo = new FileOutputStream(f);
                fo.write(html.getBytes("UTF-8"));
                fo.close();
            } catch (Throwable t) {
                return ToolRes.err("失败：写 HTML 出错 " + t);
            }
            return ToolRes.ok("已写出 HTML\n路径：" + f.getAbsolutePath() + "\n大小：" + f.length() + " B");
        }

        if (format.equals("pdf")) {
            if (md.length() == 0)
                return ToolRes.err("format=pdf 只吃 md（Markdown）；html 请先自己转成 md，或改用 format=png 出图");
            File f = target(outDir, out, "pdf");
            lastRel = null;
            String err = PdfMake.build(ctx, md, width, f, theme, style);
            long ms = System.currentTimeMillis() - t0;
            if (err != null) return ToolRes.err("生成 PDF 失败：" + err);
            StringBuilder sb = new StringBuilder();
            sb.append("已生成 PDF\n");
            sb.append("路径：").append(f.getAbsolutePath()).append("\n");
            sb.append("页数：").append(PdfMake.lastPages)
              .append("（A4 竖版，").append(Math.round(width * 0.75f)).append("×842 pt）\n");
            sb.append("大小：").append(f.length() / 1024).append(" KB\n");
            sb.append("主题：").append(PdfMake.lastTheme);
            if (PdfMake.lastStyleKeys > 0)
                sb.append(" ＋ style ").append(PdfMake.lastStyleKeys).append(" 项");
            sb.append("\n");
            sb.append("字体：").append(PdfMake.lastFont).append("\n");
            sb.append("粗体：").append(PdfMake.lastBold).append("\n");
            sb.append(Fonts.installedLine(ctx)).append("\n");
            if (PdfMake.lastLinks > 0)
                sb.append("链接：").append(PdfMake.lastLinks).append(" 个（可点击）\n");
            sb.append("耗时：").append(ms).append(" ms");
            return ToolRes.ok(sb.toString());
        }

        if (!format.equals("png")) {
            return ToolRes.err("format 只认 png / html / pdf（现在是 " + format + "）");
        }

        File png = target(outDir, out, "png");
        String err = RenderActivity.renderHot(ctx, md, html, width, scale, png.getAbsolutePath(), theme, cropBox, cropAuto);
        long ms = System.currentTimeMillis() - t0;
        if (err != null) {
            // 这几种是「窗口没就位」，不是渲染失败，别在前面糊一层「渲染失败：」把人带偏
            if (err.startsWith(Words.RP_RENDER_NOSTART) || err.startsWith(Words.RP_RENDER_NOHOT)
                    || err.startsWith(Words.RP_RENDER_WARM) || err.startsWith("裁切")) return ToolRes.err(err);
            return ToolRes.err("渲染失败：" + err);
        }
        if (!png.exists()) return ToolRes.err("渲染失败：没有产出文件");

        String d = dir.getAbsolutePath() + "/";
        lastRel = png.getAbsolutePath().startsWith(d) ? png.getAbsolutePath().substring(d.length()) : png.getAbsolutePath();

        StringBuilder sb = new StringBuilder();
        sb.append("已渲染 PNG\n");
        sb.append("路径：").append(png.getAbsolutePath()).append("\n");
        sb.append("主题：").append(theme).append("\n");
        sb.append("尺寸：").append(RenderActivity.sOutW).append("×").append(RenderActivity.sOutH);
        boolean cut = RenderActivity.sFromW > 0
                && (RenderActivity.sFromW != RenderActivity.sOutW || RenderActivity.sFromH != RenderActivity.sOutH);
        if (cut)
            sb.append("（裁切自 ").append(RenderActivity.sFromW).append("×").append(RenderActivity.sFromH)
              .append("，crop=").append(crop).append("）");
        else
            sb.append("（").append(width).append(" CSS px × scale ").append(scale).append("）");
        sb.append("\n");
        sb.append("大小：").append(png.length() / 1024).append(" KB\n");
        sb.append("耗时：").append(ms).append(" ms");
        if (RenderActivity.sNote != null) sb.append("\n提示：").append(RenderActivity.sNote);

        return ToolRes.ok(sb.toString());
    }
}

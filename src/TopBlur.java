package app.reticle;

import android.graphics.RuntimeShader;
import android.os.Build;

/**
 * 12-17 · 滚动渐进模糊（顶部模糊带）：照 记忆链/文档/Compose-原地渐进模糊.md 的 AGSL。
 * 挂在整个页面根（root）的 RenderEffect 上，直接糊原件：半径随 layer 本地 y 变，
 * 顶部满半径，到 fadeEnd 收成 0。API<33 返回 null，调用方退回旧的判定线裁切＋渐隐带。
 */
final class TopBlur {

    static android.graphics.RenderEffect create(float radiusPx, float fadeStartPx, float fadeEndPx,
                                                float widthPx, float heightPx) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null;
        if (radiusPx <= 0f || widthPx <= 0f || heightPx <= 0f) return null;
        try {
            return Api33.create(radiusPx, fadeStartPx, fadeEndPx, widthPx, heightPx);
        } catch (Throwable t) {
            return null;
        }
    }

    private static final class Api33 {
        static android.graphics.RenderEffect create(float radiusPx, float fadeStartPx, float fadeEndPx,
                                                    float widthPx, float heightPx) {
            android.graphics.RenderEffect h = pass(radiusPx, fadeStartPx, fadeEndPx, widthPx, heightPx, 1f, 0f);
            android.graphics.RenderEffect v = pass(radiusPx, fadeStartPx, fadeEndPx, widthPx, heightPx, 0f, 1f);
            // createChainEffect(outer, inner)：先横向再纵向
            return android.graphics.RenderEffect.createChainEffect(v, h);
        }

        private static android.graphics.RenderEffect pass(float radiusPx, float fadeStartPx, float fadeEndPx,
                                                          float widthPx, float heightPx, float dx, float dy) {
            RuntimeShader sh = new RuntimeShader(SKSL);
            sh.setFloatUniform("dir", dx, dy);
            sh.setFloatUniform("blurRadius", radiusPx);
            sh.setFloatUniform("fadeStart", fadeStartPx);
            sh.setFloatUniform("fadeEnd", fadeEndPx);
            sh.setFloatUniform("bounds", widthPx, heightPx);
            return android.graphics.RenderEffect.createRuntimeShaderEffect(sh, "content");
        }
    }

    private static final String SKSL =
            "uniform shader content;\n" +
            "uniform vec2 dir;\n" +
            "uniform float blurRadius;\n" +
            "uniform float fadeStart;\n" +
            "uniform float fadeEnd;\n" +
            "uniform vec2 bounds;\n" +
            "\n" +
            "const half maxRadius = 150.0;\n" +
            "\n" +
            "float gaussian(float x, float sigma) {\n" +
            "  return exp(-(x * x) / (2.0 * sigma * sigma));\n" +
            "}\n" +
            "\n" +
            "vec4 blur(vec2 coord, float radius) {\n" +
            "  half r = floor(radius + 0.5);\n" +
            "  if (r < 1.0) { return content.eval(coord); }\n" +
            "  float sigma = max(radius / 2.0, 1.0);\n" +
            "  float weightSum = 1.0;\n" +
            "  vec4 result = content.eval(coord);\n" +
            "  for (half i = 1.0; i < maxRadius; i += 2.0) {\n" +
            "    if (i >= r) { break; }\n" +
            "    float weightL = gaussian(i, sigma);\n" +
            "    float weightH = gaussian(i + 1.0, sigma);\n" +
            "    float weight = weightL + weightH;\n" +
            "    vec2 offset = dir * (i + weightH / weight);\n" +
            "    vec2 c1 = coord - offset;\n" +
            "    if (c1.x >= 0.0 && c1.y >= 0.0 && c1.x <= bounds.x && c1.y <= bounds.y) {\n" +
            "      result += weight * content.eval(c1);\n" +
            "      weightSum += weight;\n" +
            "    }\n" +
            "    vec2 c2 = coord + offset;\n" +
            "    if (c2.x >= 0.0 && c2.y >= 0.0 && c2.x <= bounds.x && c2.y <= bounds.y) {\n" +
            "      result += weight * content.eval(c2);\n" +
            "      weightSum += weight;\n" +
            "    }\n" +
            "  }\n" +
            "  if (r < maxRadius && mod(r, 2.0) == 1.0) {\n" +
            "    float weight = gaussian(r, sigma);\n" +
            "    vec2 c1 = coord - dir * r;\n" +
            "    if (c1.x >= 0.0 && c1.y >= 0.0 && c1.x <= bounds.x && c1.y <= bounds.y) {\n" +
            "      result += weight * content.eval(c1);\n" +
            "      weightSum += weight;\n" +
            "    }\n" +
            "    vec2 c2 = coord + dir * r;\n" +
            "    if (c2.x >= 0.0 && c2.y >= 0.0 && c2.x <= bounds.x && c2.y <= bounds.y) {\n" +
            "      result += weight * content.eval(c2);\n" +
            "      weightSum += weight;\n" +
            "    }\n" +
            "  }\n" +
            "  return result / weightSum;\n" +
            "}\n" +
            "\n" +
            "vec4 main(vec2 coord) {\n" +
            "  float t = clamp((coord.y - fadeStart) / max(fadeEnd - fadeStart, 1.0), 0.0, 1.0);\n" +
            "  float s = t * t * (3.0 - 2.0 * t);\n" +
            "  float intensity = 1.0 - s;\n" +
            "  return blur(coord, blurRadius * intensity);\n" +
            "}\n";
}

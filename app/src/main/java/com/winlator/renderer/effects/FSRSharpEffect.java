package com.winlator.renderer.effects;

import com.winlator.renderer.material.ScreenMaterial;

/**
 * FSR / SGSR 边缘自适应重建 + 锐化。
 *
 * GLSL 移植自 nm (libwinlator.so) 内联的 window_sgsr/fsr1.frag，原注释标
 * bloc97 / MIT，权重已内联在 shader 里。适配点：去 #version（ShaderMaterial
 * 自己拼头）、outColor -> outFragColor、texSampler -> screenTexture、
 * uSrcW/uSrcH -> resolution（composer 注入）。
 *
 * 当前为同分辨率运行：EffectComposer 的缓冲与屏幕同尺寸，本效果只提供
 * 边缘重建与锐化收益。真正的超分要先做渲染分辨率缩放，见变更清单路线。
 */
public class FSRSharpEffect extends Effect {
    public static final int MODE_FSR = 2;
    public static final int MODE_SGSR = 3;

    private final int mode;
    private final float sharpness;
    private final int postFxId;

    public FSRSharpEffect() {
        this(MODE_FSR, 0.5f, 0);
    }

    /** mode: MODE_FSR / MODE_SGSR；sharpness 0..1；postFxId 0=无 1=DLS 2=CRT 3=HDR 4=Natural */
    public FSRSharpEffect(int mode, float sharpness, int postFxId) {
        this.mode = mode;
        this.sharpness = Math.max(0.0f, Math.min(1.0f, sharpness));
        this.postFxId = postFxId;
    }

    @Override
    protected ScreenMaterial createMaterial() {
        return new ScreenMaterial() {
            private final Uniform uMode = new Uniform("uMode");
            private final Uniform uEffectId = new Uniform("uEffectId");
            private final Uniform uSharpness = new Uniform("uSharpness");

            @Override
            public void use() {
                super.use();
                // uniform 默认为 0：uMode=0 会让 shader 走直通分支，必须每次注入
                setUniformInt(uMode, mode);
                setUniformInt(uEffectId, postFxId);
                setUniformFloat(uSharpness, sharpness);
            }

            @Override
            protected String getFragmentShader() {
                return String.join("\n",
                    "            precision highp float;",
                    "            precision highp int;",
                    "",
                    "            in vec2 vUV;",
                    "            layout(location = 0) out vec4 outFragColor;",
                    "",
                    "            uniform sampler2D screenTexture;",
                    "            uniform int   uMode;       // 0=关闭 2=FSR 3=SGSR",
                    "            uniform int   uEffectId;   // 0=无 1=DLS 2=CRT 3=HDR 4=Natural",
                    "            uniform float uSharpness;  // 0..1",
                    "            uniform vec2  resolution;  // 由 EffectComposer 注入：源纹理尺寸",
                    "            ",
                    "",
                    "            // textureGather(s, p, 1) 的 ES 3.00 等价实现：",
                    "            // 返回 2x2 邻域绿通道。分量序按 GL 规范组织：",
                    "            //   .x=(i0,j1)  .y=(i1,j1)  .z=(i1,j0)  .w=(i0,j0)",
                    "            // 必须与 Vulkan 侧 textureGather() 完全一致，否则下方 12 个 tap 的",
                    "            // (dx,dy) 距离会与取样纹素错配，FSR/SGSR 的重建核整体失效。",
                    "            vec4 gatherG(highp vec2 p) {",
                    "                highp vec2 sz  = vec2(textureSize(screenTexture, 0));",
                    "                highp vec2 i0  = floor(p * sz - vec2(0.5));",
                    "                highp vec2 uv0 = (i0 + vec2(0.5)) / sz;",
                    "                highp vec2 uv1 = (i0 + vec2(1.5)) / sz;",
                    "                return vec4(",
                    "                    textureLod(screenTexture, vec2(uv0.x, uv1.y), 0.0).g,   // (i0, j1)",
                    "                    textureLod(screenTexture, vec2(uv1.x, uv1.y), 0.0).g,   // (i1, j1)",
                    "                    textureLod(screenTexture, vec2(uv1.x, uv0.y), 0.0).g,   // (i1, j0)",
                    "                    textureLod(screenTexture, vec2(uv0.x, uv0.y), 0.0).g);  // (i0, j0)",
                    "            }",
                    "",
                    "            float fastLanczos2(float x) {",
                    "                float wA = x - 4.0;",
                    "                float wB = x * wA - wA;",
                    "                wA *= wA;",
                    "                return wB * wA;",
                    "            }",
                    "",
                    "            vec2 weightY(float dx, float dy, float c, float std, float spatialFactor) {",
                    "                float x = (dx * dx + dy * dy) * spatialFactor + clamp(abs(c) * std, 0.0, 1.0);",
                    "                float w = fastLanczos2(x);",
                    "                return vec2(w, w * c);",
                    "            }",
                    "",
                    "            // ---- 后处理（与 Vulkan 侧 window_sgsr/fsr1.frag 内联实现等价）----",
                    "            vec3 applyDLS(vec3 center, vec2 uv, float sharp) {",
                    "                vec2 texel  = 1.0 / max(resolution, vec2(1.0));",
                    "                float SAT   = 1.0 + sharp * 0.20;",
                    "                float CON   = 1.0 + sharp * 0.12;",
                    "                float SHARP = sharp * 1.2;",
                    "                vec3 c = clamp((center - 0.5) * CON + 0.5, 0.0, 1.0);",
                    "                float gray = dot(c, vec3(0.299, 0.587, 0.114));",
                    "                c = mix(vec3(gray), c, SAT);",
                    "",
                    "                vec3 blur = (texture(screenTexture, uv + vec2( 0.0,    -texel.y)).rgb",
                    "                           + texture(screenTexture, uv + vec2( 0.0,     texel.y)).rgb",
                    "                           + texture(screenTexture, uv + vec2(-texel.x,  0.0   )).rgb",
                    "                           + texture(screenTexture, uv + vec2( texel.x,  0.0   )).rgb) * 0.25;",
                    "                return clamp(c + (center - blur) * SHARP, 0.0, 1.0);",
                    "            }",
                    "",
                    "            vec3 applyCRT(vec3 center, vec2 uv) {",
                    "                const float CA = 1.0025;",
                    "                float r = texture(screenTexture, (uv - 0.5) * CA + 0.5).r;",
                    "                float b = texture(screenTexture, (uv - 0.5) / CA + 0.5).b;",
                    "                vec3 fc  = vec3(r, center.g, b);",
                    "                float sx = abs(sin(uv.x * 1024.0) * 0.5 * 0.125);",
                    "                float sy = abs(sin(uv.y * 1024.0) * 0.5 * 0.375);",
                    "                return mix(fc, vec3(0.0), sx + sy);",
                    "            }",
                    "",
                    "            vec3 applyHDR(vec3 center, vec2 uv) {",
                    "                vec2 texel = 1.0 / max(resolution, vec2(1.0));",
                    "                const float r1 = 0.793, r2 = 0.870;",
                    "                vec3 b1 = vec3(0.0), b2 = vec3(0.0);",
                    "                const vec2 offs[8] = vec2[8](",
                    "                    vec2( 1.5, -1.5), vec2(-1.5, -1.5), vec2( 1.5,  1.5), vec2(-1.5,  1.5),",
                    "                    vec2( 0.0, -2.5), vec2( 0.0,  2.5), vec2(-2.5,  0.0), vec2( 2.5,  0.0));",
                    "                for (int i = 0; i < 8; i++) {",
                    "                    b1 += texture(screenTexture, uv + offs[i] * r1 * texel).rgb;",
                    "                    b2 += texture(screenTexture, uv + offs[i] * r2 * texel).rgb;",
                    "                }",
                    "                b1 *= 0.005; b2 *= 0.010;",
                    "                vec3 hdr = (center + (b2 - b1)) * (r2 - r1);",
                    "                return clamp(pow(abs(hdr + center), vec3(1.30)) + hdr, 0.0, 1.0);",
                    "            }",
                    "",
                    "            vec3 applyNatural(vec3 c) {",
                    "                mat3 toYIQ = mat3( 0.299,  0.596,  0.212,",
                    "                                   0.587, -0.275, -0.523,",
                    "                                   0.114, -0.321,  0.311);",
                    "                mat3 toRGB = mat3( 1.0,         1.0,         1.0,",
                    "                                   0.95568806, -0.27158179, -1.10817732,",
                    "                                   0.61985809, -0.64687381,  1.70506455);",
                    "                vec3 t = c * toYIQ;",
                    "                t = vec3(pow(t.r, 1.12), t.g * 1.2, t.b * 1.2);",
                    "                return clamp(t * toRGB, 0.0, 1.0);",
                    "            }",
                    "",
                    "            vec3 applyPostFX(vec3 rgb, vec2 uv) {",
                    "                if      (uEffectId == 1) rgb = applyDLS(rgb, uv, clamp(uSharpness, 0.0, 1.0));",
                    "                else if (uEffectId == 2) rgb = applyCRT(rgb, uv);",
                    "                else if (uEffectId == 3) rgb = applyHDR(rgb, uv);",
                    "                else if (uEffectId == 4) rgb = applyNatural(rgb);",
                    "                return rgb;",
                    "            }",
                    "",
                    "            void main() {",
                    "                // 无超分（仅后处理）：双线性放大 + 效果",
                    "                if (uMode != 2 && uMode != 3) {",
                    "                    vec3 rgb = texture(screenTexture, vUV).rgb;",
                    "                    if (uEffectId != 0) rgb = applyPostFX(rgb, vUV);",
                    "                    outFragColor = vec4(rgb, 1.0);",
                    "                    return;",
                    "                }",
                    "",
                    "                bool  isFsr = (uMode == 2);",
                    "                float sharp = clamp(uSharpness, 0.0, 1.0);",
                    "",
                    "                highp vec2 srcSize = max(resolution, vec2(1.0));",
                    "                highp vec2 step    = 1.0 / srcSize;",
                    "",
                    "                vec4 center = textureLod(screenTexture, vUV, 0.0);",
                    "",
                    "                highp vec2 imgCoord      = vUV * srcSize + vec2(-0.5, 0.5);",
                    "                highp vec2 imgCoordFloor = floor(imgCoord);",
                    "                highp vec2 baseUV        = imgCoordFloor * step;",
                    "                vec2  pl                 = imgCoord - imgCoordFloor;",
                    "",
                    "                vec4 left = gatherG(baseUV);",
                    "                float centerG  = center.g;",
                    "                float edgeVote = abs(left.z - left.y) + abs(centerG - left.y) + abs(centerG - left.z);",
                    "",
                    "                float edgeThreshold = (isFsr ? 8.0 : 12.0) / 255.0;",
                    "                if (edgeVote <= edgeThreshold) {",
                    "                    vec3 rgb = center.rgb;",
                    "                    if (uEffectId != 0) rgb = applyPostFX(rgb, vUV);",
                    "                    outFragColor = vec4(rgb, center.a);",
                    "                    return;",
                    "                }",
                    "",
                    "                highp vec2 baseUV2 = baseUV + vec2(step.x, 0.0);",
                    "                vec4 right = gatherG(baseUV2 + vec2(step.x, 0.0));",
                    "",
                    "                vec4 upDown;",
                    "                upDown.xy = gatherG(baseUV + vec2(0.0, -step.y)).wz;",
                    "                upDown.zw = gatherG(baseUV + vec2(0.0,  step.y)).yx;",
                    "",
                    "                float mean = (left.y + left.z + right.x + right.w) * 0.25;",
                    "                left   -= vec4(mean);",
                    "                right  -= vec4(mean);",
                    "                upDown -= vec4(mean);",
                    "",
                    "                float sum = abs(left.x) + abs(left.y) + abs(left.z) + abs(left.w)",
                    "                          + abs(right.x) + abs(right.y) + abs(right.z) + abs(right.w)",
                    "                          + abs(upDown.x) + abs(upDown.y) + abs(upDown.z) + abs(upDown.w);",
                    "                float std = 2.181818 / max(sum, 1.0e-6);",
                    "",
                    "                float spatialFactor = isFsr ? mix(0.52, 0.86, sharp) : mix(0.40, 0.65, sharp);",
                    "",
                    "                vec2 aWY = weightY(pl.x,       pl.y + 1.0, upDown.x, std, spatialFactor);",
                    "                aWY += weightY(pl.x - 1.0, pl.y + 1.0, upDown.y, std, spatialFactor);",
                    "                aWY += weightY(pl.x - 1.0, pl.y - 2.0, upDown.z, std, spatialFactor);",
                    "                aWY += weightY(pl.x,       pl.y - 2.0, upDown.w, std, spatialFactor);",
                    "                aWY += weightY(pl.x + 1.0, pl.y - 1.0, left.x,   std, spatialFactor);",
                    "                aWY += weightY(pl.x,       pl.y - 1.0, left.y,   std, spatialFactor);",
                    "                aWY += weightY(pl.x,       pl.y,       left.z,   std, spatialFactor);",
                    "                aWY += weightY(pl.x + 1.0, pl.y,       left.w,   std, spatialFactor);",
                    "                aWY += weightY(pl.x - 1.0, pl.y - 1.0, right.x,  std, spatialFactor);",
                    "                aWY += weightY(pl.x - 2.0, pl.y - 1.0, right.y,  std, spatialFactor);",
                    "                aWY += weightY(pl.x - 2.0, pl.y,       right.z,  std, spatialFactor);",
                    "                aWY += weightY(pl.x - 1.0, pl.y,       right.w,  std, spatialFactor);",
                    "",
                    "                float finalY = aWY.y / max(aWY.x, 1.0e-6);",
                    "",
                    "                float maxY = max(max(left.y, left.z), max(right.x, right.w)) + mean;",
                    "                float minY = min(min(left.y, left.z), min(right.x, right.w)) + mean;",
                    "",
                    "                float edgeSharpness = isFsr ? mix(1.35, 2.75, sharp) : mix(1.0, 2.0, sharp);",
                    "                finalY = clamp(edgeSharpness * finalY + mean, minY, maxY);",
                    "",
                    "                float maxDelta = (isFsr ? mix(28.0, 64.0, sharp) : mix(16.0, 40.0, sharp)) / 255.0;",
                    "                float deltaY   = clamp(finalY - centerG, -maxDelta, maxDelta);",
                    "",
                    "                vec3 result = clamp(center.rgb + vec3(deltaY), 0.0, 1.0);",
                    "                if (uEffectId != 0) result = applyPostFX(result, vUV);",
                    "                outFragColor = vec4(result, center.a);",
                    "            }",
                );
            }
        };
    }
}

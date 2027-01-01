package com.mcphone.modernui.client.render;

import com.mcphone.modernui.ModernUiMod;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.render.ModernAppIconRegistry;
import com.mcphone.modernui.api.render.ModernAppIconSpec;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernIconStyle;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.mojang.blaze3d.platform.NativeImage;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.GuiUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * 桌面与文件夹 App 高清 SDF 图标样式引擎（全版本 1.20.1 – 26.4 通用）。
 *
 * <p>内置 18 套 64×64 抗锯齿有向距离场（SDF）矢量符号，涵盖 MCphone 全部 15 个内建 App，
 * 以及 {@code mcphone-online-reader}（在线阅读）、{@code mcphone-browser}（浏览器）、
 * {@code mcphone-modern-ui}（现代化 UI），并对任意第三方附属 App 提供自适应底板包裹。</p>
 *
 * <p>支持 4 套可实时切换的风格：{@link ModernIconStyle#MATERIAL_YOU}（莫奈统一）、
 * {@link ModernIconStyle#COLORFUL_MODERN}（多彩渐变现代）、{@link ModernIconStyle#GLASS_AERO}（液态毛玻璃）
 * 以及 {@link ModernIconStyle#VANILLA}（原版）。</p>
 */
public final class ModernAppIconRenderer {

    private static final int GLYPH_SIZE = 64;
    private static final double AA = 1.45;

    private static volatile boolean texturesInitialized;
    private static volatile boolean texturesAvailable;
    private static final Map<GlyphKind, Identifier> GLYPH_TEXTURES = new EnumMap<>(GlyphKind.class);
    private static final ThreadLocal<Integer> BYPASS_HOST_DRAW_APP_ICON = ThreadLocal.withInitial(() -> 0);

    private static volatile boolean hostDrawAppIconResolved;
    private static volatile Method hostDrawAppIconMethod;
    private static volatile boolean hostDrawTextureOpacityResolved;
    private static volatile Method hostDrawTextureOpacityMethod;

    private ModernAppIconRenderer() {}

    /**
     * 内置图标符号清单与多彩模式专属配色（topRgb -> bottomRgb）。
     */
    public enum GlyphKind {
        CAMERA(0x4E5B73, 0x262E3D, 0xFFFFFFFF),
        GALLERY(0xFF8368, 0xDF486B, 0xFFFFFFFF),
        MUSIC(0xF64791, 0xBA247A, 0xFFFFFFFF),
        CHAT(0x32CF84, 0x129860, 0xFFFFFFFF),
        CLOCK(0x468EF7, 0x1E4ED8, 0xFFFFFFFF),
        WEATHER(0x3EC4FA, 0x2467E8, 0xFFFFFFFF),
        NOTES(0xF8AD25, 0xD97706, 0xFFFFFFFF),
        ENDER_CHEST(0x8848F5, 0x421E88, 0xFFE9FFFA),
        WAYSTONE(0x1EC8B5, 0x0E7470, 0xFFFFFFFF),
        BROWSER(0x17BEDB, 0x2563EB, 0xFFFFFFFF),
        BROWSER_ADDON(0x2F7BF6, 0x0AA8E8, 0xFFFFFFFF),
        READER(0x18BA82, 0x087654, 0xFFFFFFFF),
        ONLINE_READER(0xFA7A2B, 0xD93025, 0xFFFFFFFF),
        QUESTS(0xEBB818, 0xC68306, 0xFFFFFFFF),
        TERMINAL(0x2E3748, 0x131924, 0xFF6EF5B5),
        APP_STORE(0x6B6FF5, 0x4338CA, 0xFFFFFFFF),
        SETTINGS(0x6F8098, 0x3A4659, 0xFFFFFFFF),
        MODERN_UI(0x8E60FA, 0x3B82F6, 0xFFFFFFFF);

        final int topRgb;
        final int bottomRgb;
        final int colorfulGlyphArgb;

        GlyphKind(int topRgb, int bottomRgb, int colorfulGlyphArgb) {
            this.topRgb = topRgb;
            this.bottomRgb = bottomRgb;
            this.colorfulGlyphArgb = colorfulGlyphArgb;
        }
    }

    /** 根据 App ID 解析对应的内置矢量符号；未知第三方 App 返回 {@code null}。 */
    public static GlyphKind resolveGlyph(String appId) {
        if (appId == null || appId.isEmpty()) return null;
        String lower = appId.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "mcphone:camera" -> GlyphKind.CAMERA;
            case "mcphone:gallery" -> GlyphKind.GALLERY;
            case "mcphone:music" -> GlyphKind.MUSIC;
            case "mcphone:chat" -> GlyphKind.CHAT;
            case "mcphone:clock" -> GlyphKind.CLOCK;
            case "mcphone:weather" -> GlyphKind.WEATHER;
            case "mcphone:notes" -> GlyphKind.NOTES;
            case "mcphone:ender_chest" -> GlyphKind.ENDER_CHEST;
            case "mcphone:waystone" -> GlyphKind.WAYSTONE;
            case "mcphone:browser" -> GlyphKind.BROWSER;
            case "mcphonebrowser:browser" -> GlyphKind.BROWSER_ADDON;
            case "mcphone:reader" -> GlyphKind.READER;
            case "mcphoneonlinereader:reader" -> GlyphKind.ONLINE_READER;
            case "mcphone:quests" -> GlyphKind.QUESTS;
            case "mcphone:terminal" -> GlyphKind.TERMINAL;
            case "mcphone:app_store" -> GlyphKind.APP_STORE;
            case "mcphone:settings" -> GlyphKind.SETTINGS;
            case "mcphonemodernui:showcase" -> GlyphKind.MODERN_UI;
            default -> resolveByPathFallback(lower);
        };
    }

    private static GlyphKind resolveByPathFallback(String fullId) {
        int colon = fullId.indexOf(':');
        String ns = colon > 0 ? fullId.substring(0, colon) : "";
        String path = colon >= 0 ? fullId.substring(colon + 1) : fullId;
        if (ns.contains("onlinereader") || path.equals("online_reader")) return GlyphKind.ONLINE_READER;
        if (ns.contains("browser") && path.equals("browser")) return GlyphKind.BROWSER_ADDON;
        if ("mcphone".equals(ns)) {
            return switch (path) {
                case "camera" -> GlyphKind.CAMERA;
                case "gallery" -> GlyphKind.GALLERY;
                case "music" -> GlyphKind.MUSIC;
                case "chat" -> GlyphKind.CHAT;
                case "clock" -> GlyphKind.CLOCK;
                case "weather" -> GlyphKind.WEATHER;
                case "notes" -> GlyphKind.NOTES;
                case "ender_chest" -> GlyphKind.ENDER_CHEST;
                case "waystone" -> GlyphKind.WAYSTONE;
                case "browser" -> GlyphKind.BROWSER;
                case "reader" -> GlyphKind.READER;
                case "quests" -> GlyphKind.QUESTS;
                case "terminal" -> GlyphKind.TERMINAL;
                case "app_store" -> GlyphKind.APP_STORE;
                case "settings" -> GlyphKind.SETTINGS;
                default -> null;
            };
        }
        return null;
    }

    /** 延迟生成并上传全部 18 张 64×64 线性过滤 SDF 矢量符号纹理（仅首次执行一次）。 */
    public static boolean ensureTexturesInitialized() {
        if (texturesInitialized) return texturesAvailable;
        synchronized (ModernAppIconRenderer.class) {
            if (texturesInitialized) return texturesAvailable;
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc == null || mc.getTextureManager() == null) {
                    return false;
                }
                for (GlyphKind kind : GlyphKind.values()) {
                    Identifier texId = ModernUiPlatform.id(
                            ModernUiMod.MODID, "hd_app_glyph_" + kind.name().toLowerCase(Locale.ROOT));
                    ModernUiPlatform.registerLinearTexture(mc, texId, buildGlyphImage(kind));
                    GLYPH_TEXTURES.put(kind, texId);
                }
                texturesAvailable = true;
            } catch (Throwable ignored) {
                texturesAvailable = false;
            }
            texturesInitialized = true;
            return texturesAvailable;
        }
    }

    /** 判断指定应用在当前配置下是否应直接使用其原本的 {@link IPhoneApp#renderIcon}。 */
    public static boolean shouldUseOriginalIcon(String appId) {
        return !ModernUiHostConfig.isHostAeroEnabled()
                || !ModernUiHostConfig.getIconStyle().isStyled()
                || ModernUiHostConfig.isOriginalIconApp(appId);
    }

    /** 当前线程是否正在跳过 {@code GuiUtil.drawAppIcon} 接管，避免自适应回退时递归拦截。 */
    public static boolean isBypassingHostDrawAppIcon() {
        Integer depth = BYPASS_HOST_DRAW_APP_ICON.get();
        return depth != null && depth > 0;
    }

    /** 将 ARGB 颜色的 Alpha 通道按 {@code [0, 1]} 透明度缩放（纯数学计算，无头/测试安全）。 */
    public static int scaleAlpha(int argb, float opacity) {
        float op = Math.max(0f, Math.min(1f, opacity));
        if (op >= 0.999f) return argb;
        int a = Math.round(((argb >>> 24) & 0xFF) * op);
        return (Math.max(0, Math.min(255, a)) << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * 统一渲染桌面/文件夹中的 App 图标；当用户选择 {@link ModernIconStyle#VANILLA}、关闭外观接管，
     * 或在设置中为该应用单独启用「使用原本图标」时，透明回退到 App 原本的 {@link IPhoneApp#renderIcon}。
     */
    public static void renderAppIcon(IPhoneApp app, GuiGraphicsExtractor g, int x, int y, int size, float partialTick) {
        renderAppIcon(app, g, x, y, size, partialTick, 1.0f);
    }

    /**
     * 带透明度参数渲染桌面/文件夹/拖动/开合动画中的 App 图标（完整兼容 MCphone 1.13.0+ {@code GuiUtil.drawAppIcon}）。
     */
    public static void renderAppIcon(IPhoneApp app, GuiGraphicsExtractor g, int x, int y, int size,
                                     float partialTick, float opacity) {
        if (app == null || g == null || size <= 0) return;
        float op = Math.max(0f, Math.min(1f, opacity));
        if (op <= 0.005f) return;
        Identifier id = app.getId();
        String appId = id == null ? null : id.toString();
        if (shouldUseOriginalIcon(appId)) {
            invokeOriginalIcon(g, app, x, y, size, partialTick, op);
            return;
        }

        ModernIconStyle style = ModernUiHostConfig.getIconStyle();
        ModernAppIconSpec registered = ModernAppIconRegistry.get(appId);
        if (registered != null) {
            renderSpec(g, registered, style, x, y, size, partialTick, op);
            return;
        }

        GlyphKind glyph = resolveGlyph(appId);
        if (glyph != null && ensureTexturesInitialized()) {
            renderGlyphIcon(g, glyph, style, x, y, size, op);
            return;
        }

        // 未知第三方附属 App：绘制风格统一底板，再将原图标柔和居中内嵌
        drawAdaptiveFallbackPlate(g, style, x, y, size, op);
        int inset = size >= 16 ? Math.max(2, size / 7) : 1;
        int inner = Math.max(4, size - inset * 2);
        invokeOriginalIcon(g, app, x + inset, y + inset, inner, partialTick, op);
    }

    /**
     * 以宿主原生透明度语义调用 App 原本的 {@link IPhoneApp#renderIcon}；
     * 在不透明时直接调用零反射，半透明且宿主支持 MCphone 1.13.0+ {@code GuiUtil.drawAppIcon} 时透传透明度。
     */
    public static void invokeOriginalIcon(GuiGraphicsExtractor g, IPhoneApp app,
                                          int x, int y, int size, float partialTick, float opacity) {
        if (app == null || g == null || size <= 0) return;
        float op = Math.max(0f, Math.min(1f, opacity));
        if (op <= 0.005f) return;
        if (op < 0.995f) {
            Method drawAppIcon = resolveHostDrawAppIconMethod();
            if (drawAppIcon != null) {
                int depth = BYPASS_HOST_DRAW_APP_ICON.get();
                BYPASS_HOST_DRAW_APP_ICON.set(depth + 1);
                try {
                    drawAppIcon.invoke(null, g, app, x, y, size, partialTick, op);
                    return;
                } catch (Throwable ignored) {
                    // 反射异常时回退直接绘制，保证不中断渲染帧
                } finally {
                    if (depth <= 0) {
                        BYPASS_HOST_DRAW_APP_ICON.remove();
                    } else {
                        BYPASS_HOST_DRAW_APP_ICON.set(depth);
                    }
                }
            }
        }
        app.renderIcon(g, x, y, size, partialTick);
    }

    /**
     * 兼容调用 MCphone 1.13.0+ 的 9 参 {@code GuiUtil.drawTexture(..., float opacity)}，
     * 供桌面文件夹底板在原版图标模式下无损透传。
     */
    public static void invokeHostDrawTexture(GuiGraphicsExtractor g, Identifier tex,
                                             int x, int y, int w, int h, int texW, int texH, float opacity) {
        if (g == null || tex == null || w <= 0 || h <= 0) return;
        Method m = resolveHostDrawTextureOpacityMethod();
        if (m != null) {
            try {
                m.invoke(null, g, tex, x, y, w, h, texW, texH, opacity);
                return;
            } catch (Throwable ignored) {
            }
        }
        GuiUtil.drawTexture(g, tex, x, y, w, h, texW, texH);
    }

    private static Method resolveHostDrawAppIconMethod() {
        if (!hostDrawAppIconResolved) {
            Method found = null;
            for (Method m : GuiUtil.class.getMethods()) {
                if ("drawAppIcon".equals(m.getName()) && m.getParameterCount() == 7
                        && m.getParameterTypes()[1] == IPhoneApp.class) {
                    found = m;
                    break;
                }
            }
            hostDrawAppIconMethod = found;
            hostDrawAppIconResolved = true;
        }
        return hostDrawAppIconMethod;
    }

    private static Method resolveHostDrawTextureOpacityMethod() {
        if (!hostDrawTextureOpacityResolved) {
            Method found = null;
            for (Method m : GuiUtil.class.getMethods()) {
                if ("drawTexture".equals(m.getName()) && m.getParameterCount() == 9
                        && m.getParameterTypes()[8] == float.class) {
                    found = m;
                    break;
                }
            }
            hostDrawTextureOpacityMethod = found;
            hostDrawTextureOpacityResolved = true;
        }
        return hostDrawTextureOpacityMethod;
    }

    /**
     * 计算指定统一风格与当前激活莫奈主题下的推荐前景符号 ARGB 颜色（纯数学计算，无头/测试安全）。
     */
    public static int resolveGlyphColor(ModernIconStyle style, int topRgb, int bottomRgb, int colorfulGlyphArgb) {
        ModernIconStyle resolved = style == null ? ModernIconStyle.MATERIAL_YOU : style;
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        boolean light = p.isLightTheme();
        int top = topRgb & 0x00FFFFFF;
        int bottom = bottomRgb & 0x00FFFFFF;
        return switch (resolved) {
            case MATERIAL_YOU -> light
                    ? AeroPalette.withAlpha(AeroPalette.mixRgb(p.accentColor(), 0x101828, 0.30f), 0xFF)
                    : AeroPalette.withAlpha(AeroPalette.mixRgb(p.accentColor(), 0xFFFFFF, 0.22f), 0xFF);
            case COLORFUL_MODERN -> colorfulGlyphArgb;
            case GLASS_AERO -> light
                    ? AeroPalette.withAlpha(AeroPalette.mixRgb(bottom, 0x101828, 0.25f), 0xFA)
                    : AeroPalette.withAlpha(AeroPalette.mixRgb(0xFFFFFF, top, 0.14f), 0xFA);
            case VANILLA -> p.accentColor();
        };
    }

    /**
     * 按指定统一风格绘制一枚标准圆角底板（莫奈统一 / 多彩现代 / 液态毛玻璃），并返回对应的推荐高对比前景色 ARGB。
     */
    public static int drawStyledPlate(GuiGraphicsExtractor g, ModernIconStyle style,
                                      int x, int y, int size,
                                      int topRgb, int bottomRgb, int colorfulGlyphArgb) {
        return drawStyledPlate(g, style, x, y, size, topRgb, bottomRgb, colorfulGlyphArgb, 1.0f);
    }

    /** 按指定统一风格与透明度绘制一枚标准圆角底板，并返回已叠加透明度的推荐高对比前景色 ARGB。 */
    public static int drawStyledPlate(GuiGraphicsExtractor g, ModernIconStyle style,
                                      int x, int y, int size,
                                      int topRgb, int bottomRgb, int colorfulGlyphArgb, float opacity) {
        float op = Math.max(0f, Math.min(1f, opacity));
        ModernIconStyle resolved = (style == null || !style.isStyled()) ? ModernIconStyle.MATERIAL_YOU : style;
        int fg = scaleAlpha(resolveGlyphColor(resolved, topRgb, bottomRgb, colorfulGlyphArgb), op);
        if (g == null || size <= 0 || op <= 0.005f) return fg;

        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        boolean light = p.isLightTheme();
        int radius = iconCornerRadius(size);
        int top = topRgb & 0x00FFFFFF;
        int bottom = bottomRgb & 0x00FFFFFF;

        switch (resolved) {
            case MATERIAL_YOU -> {
                // 莫奈统一配色圆角方砖：深浅色自适应高对比双色组合
                int tileBg = light
                        ? AeroPalette.withAlpha(AeroPalette.mixRgb(p.glowColor(), 0xFFFFFF, 0.28f), 0xF5)
                        : AeroPalette.withAlpha(AeroPalette.mixRgb(p.glowColor(), p.backdropTop(), 0.25f), 0xF5);
                fillRoundedSafe(g, x, y, size, size, radius, scaleAlpha(tileBg, op));
                if (size >= 14) {
                    int rim = scaleAlpha(light ? 0x26000000 : 0x2AFFFFFF, op);
                    HdSurfaceRenderer.drawRoundedOutline(g, x, y, size, size, radius, rim);
                }
            }
            case COLORFUL_MODERN -> {
                // 多彩现代图标：柔和投影 + 鲜明双色渐变圆角底板 + 顶部微高光
                if (size >= 16) {
                    int shadowAlpha = Math.round(0x3A * op);
                    if (shadowAlpha > 0) {
                        HdSurfaceRenderer.drawSoftShadow(g, x, y, size, size, 2, 1, shadowAlpha);
                    }
                }
                int baseRgb = AeroPalette.mixRgb(top, bottom, 0.45f);
                fillRoundedSafe(g, x, y, size, size, radius, scaleAlpha(0xFF000000 | baseRgb, op));
                // 内部竖向柔和渐变叠层（避开四角防止溢出圆角）
                int innerPad = Math.max(1, radius / 2);
                if (size > innerPad * 2 + 2) {
                    g.fillGradient(
                            x + innerPad, y + 1,
                            x + size - innerPad, y + size - 1,
                            scaleAlpha(0x88000000 | top, op),
                            scaleAlpha(0x88000000 | bottom, op)
                    );
                }
                if (size >= 14) {
                    int specW = Math.max(2, size - radius * 2);
                    g.fill(x + radius, y + 1, x + radius + specW, y + 2, scaleAlpha(0x50FFFFFF, op));
                    HdSurfaceRenderer.drawRoundedOutline(g, x, y, size, size, radius, scaleAlpha(0x28FFFFFF, op));
                }
            }
            case GLASS_AERO -> {
                // 液态毛玻璃图标：半透明磨砂底板 + 顶部玻璃反光 + 极细亮边
                int glassBase = light
                        ? AeroPalette.mixRgb(0xF0F6FF, top, 0.18f)
                        : AeroPalette.mixRgb(0x162030, top, 0.24f);
                int alpha = Math.max(0x78, Math.min(0xCC, Math.round(ModernUiHostConfig.getSurfaceOpacity() * 195f)));
                fillRoundedSafe(g, x, y, size, size, radius, scaleAlpha(AeroPalette.withAlpha(glassBase, alpha), op));
                if (size >= 12) {
                    int pad = Math.max(1, radius / 2);
                    int half = Math.max(2, size / 2);
                    g.fillGradient(x + pad, y + 1, x + size - pad, y + half,
                            scaleAlpha(light ? 0x64FFFFFF : 0x3EFFFFFF, op), scaleAlpha(0x06FFFFFF, op));
                    HdSurfaceRenderer.drawRoundedOutline(g, x, y, size, size, radius,
                            scaleAlpha(light ? 0x99FFFFFF : 0x55FFFFFF, op));
                }
            }
            case VANILLA -> {
                // resolved 已归一化为 MATERIAL_YOU，不会进入
            }
        }
        return fg;
    }

    /** 按指定统一风格渲染一份附属注册的 {@link ModernAppIconSpec}。 */
    public static void renderSpec(GuiGraphicsExtractor g, ModernAppIconSpec spec, ModernIconStyle style,
                                  int x, int y, int size, float partialTick) {
        renderSpec(g, spec, style, x, y, size, partialTick, 1.0f);
    }

    /** 按指定统一风格与透明度渲染一份附属注册的 {@link ModernAppIconSpec}。 */
    public static void renderSpec(GuiGraphicsExtractor g, ModernAppIconSpec spec, ModernIconStyle style,
                                  int x, int y, int size, float partialTick, float opacity) {
        float op = Math.max(0f, Math.min(1f, opacity));
        if (g == null || spec == null || size <= 0 || op <= 0.005f) return;
        ModernIconStyle resolved = (style == null || !style.isStyled()) ? ModernIconStyle.MATERIAL_YOU : style;

        if (spec.styleRenderer() != null) {
            spec.styleRenderer().render(resolved, g, x, y, size, partialTick);
            return;
        }

        ModernAppIconSpec.TextureAsset styleTex = spec.styleTexture(resolved);
        if (styleTex != null) {
            ModernUiPlatform.blitTinted(g, styleTex.texture(),
                    x, y, 0f, 0f, size, size,
                    styleTex.texWidth(), styleTex.texHeight(),
                    styleTex.texWidth(), styleTex.texHeight(),
                    scaleAlpha(0xFFFFFFFF, op));
            return;
        }

        int glyphFg = drawStyledPlate(g, resolved, x, y, size,
                spec.topRgb(), spec.bottomRgb(), spec.colorfulGlyphArgb(), op);

        if (spec.glyphDrawer() != null) {
            spec.glyphDrawer().draw(g, x, y, size, glyphFg, resolved);
            return;
        }

        ModernAppIconSpec.TextureAsset glyphTex = spec.glyphTexture();
        if (glyphTex != null) {
            int pad = Math.round(size * spec.glyphPaddingRatio());
            int inner = Math.max(1, size - pad * 2);
            ModernUiPlatform.blitTinted(g, glyphTex.texture(),
                    x + pad, y + pad, 0f, 0f, inner, inner,
                    glyphTex.texWidth(), glyphTex.texHeight(),
                    glyphTex.texWidth(), glyphTex.texHeight(),
                    glyphFg);
            return;
        }

        if (spec.builtinIcon() != null) {
            int pad = Math.max(1, Math.round(size * spec.glyphPaddingRatio()));
            int inner = Math.max(4, size - pad * 2);
            FunctionalIconAtlas.draw(g, spec.builtinIcon(), x + pad, y + pad, inner, glyphFg);
        }
    }

    /** 供预览卡片或组件实验室按指定符号和风格直接绘制单个高清图标。 */
    public static void renderGlyphIcon(GuiGraphicsExtractor g, GlyphKind glyph, ModernIconStyle style,
                                       int x, int y, int size) {
        renderGlyphIcon(g, glyph, style, x, y, size, 1.0f);
    }

    /** 按指定符号、风格与透明度绘制单个高清图标。 */
    public static void renderGlyphIcon(GuiGraphicsExtractor g, GlyphKind glyph, ModernIconStyle style,
                                       int x, int y, int size, float opacity) {
        float op = Math.max(0f, Math.min(1f, opacity));
        if (g == null || glyph == null || size <= 0 || op <= 0.005f) return;
        if (style == ModernIconStyle.VANILLA) {
            blitGlyph(g, glyph, x, y, size, scaleAlpha(ModernUiThemeRegistry.active().palette().accentColor(), op));
            return;
        }
        int glyphFg = drawStyledPlate(g, style, x, y, size, glyph.topRgb, glyph.bottomRgb, glyph.colorfulGlyphArgb, op);
        blitGlyph(g, glyph, x, y, size, glyphFg);
    }

    /** 当前配置下是否启用现代化文件夹底板。 */
    public static boolean isModernFolderPlateActive() {
        return ModernUiHostConfig.isHostAeroEnabled() && ModernUiHostConfig.getIconStyle().isStyled();
    }

    /** 绘制与当前图标样式协调的现代化桌面文件夹缩略底板。 */
    public static boolean drawModernFolderPlate(GuiGraphicsExtractor g, int x, int y, int size, float opacity) {
        ModernIconStyle style = ModernUiHostConfig.getIconStyle();
        if (!isModernFolderPlateActive()) {
            return false;
        }
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        boolean light = p.isLightTheme();
        int radius = iconCornerRadius(size);
        float op = Math.max(0f, Math.min(1f, opacity));

        int baseRgb = light
                ? AeroPalette.mixRgb(p.glassTint(), 0xFFFFFF, 0.35f)
                : AeroPalette.mixRgb(p.glassTint(), p.accentColor(), 0.12f);
        int alpha = Math.round((style == ModernIconStyle.GLASS_AERO ? 0x92 : 0xC6) * op);
        fillRoundedSafe(g, x, y, size, size, radius, AeroPalette.withAlpha(baseRgb, alpha));
        int rimAlpha = Math.round((light ? 0x55 : 0x48) * op);
        HdSurfaceRenderer.drawRoundedOutline(g, x, y, size, size, radius, AeroPalette.withAlpha(0xFFFFFF, rimAlpha));
        return true;
    }

    private static void drawAdaptiveFallbackPlate(GuiGraphicsExtractor g, ModernIconStyle style,
                                                  int x, int y, int size, float opacity) {
        float op = Math.max(0f, Math.min(1f, opacity));
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        boolean light = p.isLightTheme();
        int radius = iconCornerRadius(size);
        int bg = switch (style) {
            case MATERIAL_YOU -> AeroPalette.withAlpha(p.glowColor(), 0xE8);
            case GLASS_AERO -> AeroPalette.withAlpha(light ? 0xF0F5FF : 0x1A2232, 0x9E);
            default -> AeroPalette.withAlpha(light ? 0xF4F7FC : 0x222836, 0xE6);
        };
        fillRoundedSafe(g, x, y, size, size, radius, scaleAlpha(bg, op));
        if (size >= 14) {
            HdSurfaceRenderer.drawRoundedOutline(g, x, y, size, size, radius,
                    scaleAlpha(light ? 0x28000000 : 0x38FFFFFF, op));
        }
    }

    private static void blitGlyph(GuiGraphicsExtractor g, GlyphKind glyph, int x, int y, int size, int argb) {
        Identifier tex = GLYPH_TEXTURES.get(glyph);
        if (tex == null) return;
        ModernUiPlatform.blitTinted(g, tex, x, y, 0f, 0f, size, size, GLYPH_SIZE, GLYPH_SIZE, GLYPH_SIZE, GLYPH_SIZE, argb);
    }

    private static int iconCornerRadius(int size) {
        if (size <= 10) return Math.max(2, size / 3);
        int userR = ModernUiHostConfig.getCornerRadius();
        int scaled = Math.round(size * (0.20f + (userR / 12f) * 0.14f));
        return Math.max(3, Math.min(size / 2, scaled));
    }

    private static void fillRoundedSafe(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (!HdSurfaceRenderer.fillRounded(g, x, y, w, h, radius, argb)) {
            g.fill(x, y, x + w, y + h, argb);
        }
    }

    // ==================== 64×64 高清 SDF 矢量符号生成器 ====================

    /** 供无头自测与运行时共享的 64×64 纯白 Alpha 通道像素采样（返回 [0..1] 覆盖率）。 */
    public static double sampleGlyphAlpha(GlyphKind kind, double px, double py) {
        // 归一化坐标系：中心 (0, 0)，图标边缘 ±1.0（符号主体位于 ±0.64 留出舒适呼吸边距）
        double x = (px + 0.5 - GLYPH_SIZE * 0.5) / (GLYPH_SIZE * 0.5);
        double y = (py + 0.5 - GLYPH_SIZE * 0.5) / (GLYPH_SIZE * 0.5);
        double aa = AA / (GLYPH_SIZE * 0.5);

        return switch (kind) {
            case CAMERA -> sampleCamera(x, y, aa);
            case GALLERY -> sampleGallery(x, y, aa);
            case MUSIC -> sampleMusic(x, y, aa);
            case CHAT -> sampleChat(x, y, aa);
            case CLOCK -> sampleClock(x, y, aa);
            case WEATHER -> sampleWeather(x, y, aa);
            case NOTES -> sampleNotes(x, y, aa);
            case ENDER_CHEST -> sampleEnderChest(x, y, aa);
            case WAYSTONE -> sampleWaystone(x, y, aa);
            case BROWSER -> sampleBrowser(x, y, aa);
            case BROWSER_ADDON -> sampleBrowserAddon(x, y, aa);
            case READER -> sampleReader(x, y, aa);
            case ONLINE_READER -> sampleOnlineReader(x, y, aa);
            case QUESTS -> sampleQuests(x, y, aa);
            case TERMINAL -> sampleTerminal(x, y, aa);
            case APP_STORE -> sampleAppStore(x, y, aa);
            case SETTINGS -> sampleSettings(x, y, aa);
            case MODERN_UI -> sampleModernUi(x, y, aa);
        };
    }

    private static NativeImage buildGlyphImage(GlyphKind kind) {
        NativeImage img = new NativeImage(GLYPH_SIZE, GLYPH_SIZE, true);
        for (int py = 0; py < GLYPH_SIZE; py++) {
            for (int px = 0; px < GLYPH_SIZE; px++) {
                double alpha = clamp01(sampleGlyphAlpha(kind, px, py));
                int a = (int) Math.round(alpha * 255.0);
                ModernUiPlatform.setNativePixelArgb(img, px, py, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static double sampleCamera(double x, double y, double aa) {
        double body = sdRoundedBox(x, y - 0.06, 0.58, 0.40, 0.14);
        double bump = sdRoundedBox(x, y + 0.36, 0.22, 0.12, 0.07);
        double shell = Math.min(body, bump);
        double lensHole = sdCircle(x, y - 0.06, 0.25);
        double lensCore = sdCircle(x, y - 0.06, 0.14);
        double flash = sdCircle(x - 0.36, y + 0.16, 0.055);
        double primary = Math.min(Math.max(shell, -lensHole), lensCore);
        primary = Math.max(primary, -flash);
        double aPrimary = fill(primary, aa);
        double aLensRing = fill(sdRing(x, y - 0.06, 0.20, 0.025), aa) * 0.45;
        return Math.max(aPrimary, aLensRing);
    }

    private static double sampleGallery(double x, double y, double aa) {
        double frameOuter = sdRoundedBox(x, y, 0.58, 0.54, 0.15);
        double frameInner = sdRoundedBox(x, y, 0.46, 0.42, 0.07);
        double border = Math.max(frameOuter, -frameInner);
        // 太阳
        double sun = sdCircle(x + 0.22, y + 0.18, 0.11);
        // 前后双山峰（裁剪在画框内部）
        double m1 = Math.max(sdTriangle(x, y, -0.44, 0.42, -0.08, -0.10, 0.30, 0.42), frameInner);
        double m2 = Math.max(sdTriangle(x, y, -0.04, 0.42, 0.22, 0.04, 0.48, 0.42), frameInner);
        double aBorder = fill(border, aa);
        double aFront = fill(m1, aa);
        double aBack = fill(m2, aa) * 0.65;
        double aSun = fill(sun, aa) * 0.88;
        return Math.max(Math.max(aBorder, aFront), Math.max(aBack, aSun));
    }

    private static double sampleMusic(double x, double y, double aa) {
        double h1 = sdEllipse(x + 0.24, y - 0.34, 0.17, 0.13);
        double h2 = sdEllipse(x - 0.26, y - 0.24, 0.17, 0.13);
        double s1 = sdSegment(x, y, -0.10, 0.31, -0.10, -0.34, 0.055);
        double s2 = sdSegment(x, y, 0.40, 0.21, 0.40, -0.44, 0.055);
        double beam = sdSegment(x, y, -0.10, -0.34, 0.40, -0.44, 0.075);
        double beam2 = sdSegment(x, y, -0.10, -0.18, 0.40, -0.28, 0.045);
        double d = minAll(h1, h2, s1, s2, beam);
        return Math.max(fill(d, aa), fill(beam2, aa) * 0.65);
    }

    private static double sampleChat(double x, double y, double aa) {
        double bubble = sdRoundedBox(x, y + 0.06, 0.58, 0.42, 0.22);
        double tail = sdTriangle(x, y, -0.38, 0.26, -0.50, 0.56, -0.12, 0.34);
        double shape = Math.min(bubble, tail);
        double d1 = sdCircle(x + 0.24, y + 0.06, 0.075);
        double d2 = sdCircle(x, y + 0.06, 0.075);
        double d3 = sdCircle(x - 0.24, y + 0.06, 0.075);
        double dots = minAll(d1, d2, d3);
        return fill(Math.max(shape, -dots), aa);
    }

    private static double sampleClock(double x, double y, double aa) {
        double rim = sdRing(x, y, 0.54, 0.07);
        double center = sdCircle(x, y, 0.08);
        double hHand = sdSegment(x, y, 0.0, 0.0, -0.24, -0.16, 0.055);
        double mHand = sdSegment(x, y, 0.0, 0.0, 0.30, -0.22, 0.048);
        double face = fill(sdCircle(x, y, 0.47), aa) * 0.16;
        double d = minAll(rim, center, hHand, mHand);
        return Math.max(face, fill(d, aa));
    }

    private static double sampleWeather(double x, double y, double aa) {
        double sun = sdCircle(x - 0.24, y + 0.24, 0.22);
        double c1 = sdCircle(x + 0.18, y - 0.14, 0.22);
        double c2 = sdCircle(x - 0.04, y - 0.04, 0.27);
        double c3 = sdCircle(x - 0.26, y - 0.16, 0.19);
        double cBase = sdRoundedBox(x + 0.02, y - 0.22, 0.44, 0.16, 0.12);
        double cloud = minAll(c1, c2, c3, cBase);
        double aCloud = fill(cloud, aa);
        double aSun = fill(sun, aa) * 0.65;
        return Math.max(aCloud, aSun);
    }

    private static double sampleNotes(double x, double y, double aa) {
        double page = sdRoundedBox(x, y, 0.48, 0.58, 0.13);
        double l1 = sdSegment(x, y, -0.26, -0.16, 0.26, -0.16, 0.048);
        double l2 = sdSegment(x, y, -0.26, 0.06, 0.26, 0.06, 0.048);
        double l3 = sdSegment(x, y, -0.26, 0.28, 0.08, 0.28, 0.048);
        double cut = minAll(l1, l2, l3);
        double headerCut = sdSegment(x, y, -0.48, -0.36, 0.48, -0.36, 0.032);
        return fill(Math.max(page, -Math.min(cut, headerCut)), aa);
    }

    private static double sampleEnderChest(double x, double y, double aa) {
        double outer = sdRoundedBox(x, y, 0.56, 0.52, 0.13);
        double inner = sdRoundedBox(x, y, 0.43, 0.39, 0.06);
        double frame = Math.max(outer, -inner);
        double seam = sdSegment(x, y, -0.52, -0.12, 0.52, -0.12, 0.04);
        // 居中末影之眼
        double eyeOuter = sdEllipse(x, y - 0.06, 0.28, 0.17);
        double pupil = sdRoundedBox(x, y - 0.06, 0.055, 0.13, 0.03);
        double eye = Math.max(eyeOuter, -pupil);
        double aFrame = fill(Math.min(frame, seam), aa) * 0.78;
        double aEye = fill(eye, aa);
        return Math.max(aFrame, aEye);
    }

    private static double sampleWaystone(double x, double y, double aa) {
        double pillar = sdRoundedBox(x, y + 0.02, 0.22, 0.48, 0.06);
        double cap = sdTriangle(x, y, -0.24, -0.38, 0.0, -0.62, 0.24, -0.38);
        double base = sdRoundedBox(x, y - 0.46, 0.46, 0.11, 0.05);
        double stone = minAll(pillar, cap, base);
        // 居中发光菱形符文
        double rune = (Math.abs(x) + Math.abs(y + 0.04)) * 0.7071 - 0.12;
        double aStone = fill(Math.max(stone, -rune), aa);
        double aRuneGlow = fill(rune + 0.035, aa) * 0.45;
        return Math.max(aStone, aRuneGlow);
    }

    private static double sampleBrowser(double x, double y, double aa) {
        double outer = sdRing(x, y, 0.54, 0.065);
        double meridian = Math.abs(sdEllipse(x, y, 0.27, 0.54)) - 0.05;
        double eq = sdSegment(x, y, -0.52, 0.0, 0.52, 0.0, 0.048);
        double lat1 = sdSegment(x, y, -0.42, -0.26, 0.42, -0.26, 0.04);
        double lat2 = sdSegment(x, y, -0.42, 0.26, 0.42, 0.26, 0.04);
        double clip = sdCircle(x, y, 0.56);
        double innerLines = Math.max(minAll(meridian, eq, lat1, lat2), clip);
        return Math.max(fill(outer, aa), fill(innerLines, aa) * 0.85);
    }

    private static double sampleBrowserAddon(double x, double y, double aa) {
        double dial = sdRing(x, y, 0.54, 0.072);
        // 现代指南针双色斜向指针（右上亮、左下柔和）
        double north = sdTriangle(x, y, 0.36, -0.36, -0.12, -0.06, 0.06, 0.12);
        double south = sdTriangle(x, y, -0.36, 0.36, -0.12, -0.06, 0.06, 0.12);
        double pivot = sdCircle(x, y, 0.065);
        double aDial = fill(dial, aa);
        double aNorth = fill(Math.max(north, -pivot), aa);
        double aSouth = fill(Math.max(south, -pivot), aa) * 0.58;
        return Math.max(aDial, Math.max(aNorth, aSouth));
    }

    private static double sampleReader(double x, double y, double aa) {
        // 翻开的精装书（左右双页 + 居中书脊弧 + 页面文字线）
        double leftPage = sdRoundedBox(x + 0.30, y - 0.02, 0.26, 0.42, 0.08);
        double rightPage = sdRoundedBox(x - 0.30, y - 0.02, 0.26, 0.42, 0.08);
        double spineBridge = sdRoundedBox(x, y - 0.24, 0.14, 0.20, 0.06);
        double book = minAll(leftPage, rightPage, spineBridge);
        double spineCut = sdSegment(x, y, 0.0, -0.40, 0.0, 0.38, 0.036);
        double lineL1 = sdSegment(x, y, -0.44, -0.16, -0.14, -0.16, 0.036);
        double lineL2 = sdSegment(x, y, -0.44, 0.02, -0.14, 0.02, 0.036);
        double lineL3 = sdSegment(x, y, -0.44, 0.20, -0.20, 0.20, 0.036);
        double lineR1 = sdSegment(x, y, 0.14, -0.16, 0.44, -0.16, 0.036);
        double lineR2 = sdSegment(x, y, 0.14, 0.02, 0.44, 0.02, 0.036);
        double lineR3 = sdSegment(x, y, 0.14, 0.20, 0.38, 0.20, 0.036);
        double cuts = minAll(spineCut, lineL1, lineL2, lineL3, lineR1, lineR2, lineR3);
        double aBook = fill(Math.max(book, -cuts), aa);
        // 底部书皮柔和阴影托底
        double coverBottom = sdSegment(x, y, -0.54, 0.48, 0.54, 0.48, 0.045);
        return Math.max(aBook, fill(coverBottom, aa) * 0.65);
    }

    private static double sampleOnlineReader(double x, double y, double aa) {
        // 下半部：精装翻开书本
        double leftPage = sdRoundedBox(x + 0.29, y - 0.16, 0.25, 0.34, 0.08);
        double rightPage = sdRoundedBox(x - 0.29, y - 0.16, 0.25, 0.34, 0.08);
        double spineBridge = sdRoundedBox(x, y - 0.34, 0.12, 0.16, 0.05);
        double book = minAll(leftPage, rightPage, spineBridge);
        double spineCut = sdSegment(x, y, 0.0, -0.18, 0.0, 0.48, 0.034);
        double l1 = sdSegment(x, y, -0.42, 0.04, -0.14, 0.04, 0.034);
        double l2 = sdSegment(x, y, -0.42, 0.22, -0.18, 0.22, 0.034);
        // 右页垂落书签丝带（镂空凸显书签轮廓）
        double ribbonBody = sdRoundedBox(x - 0.29, y - 0.04, 0.085, 0.20, 0.025);
        double ribbonNotch = sdTriangle(x, y, 0.21, 0.25, 0.29, 0.14, 0.37, 0.25);
        double ribbonCut = Math.max(ribbonBody, -ribbonNotch);
        double aBook = fill(Math.max(book, -minAll(spineCut, l1, l2, ribbonCut)), aa);

        // 上半部：在线阅读信号双弧波纹（象征在线书源 / RSS 同步）
        double waveCenterY = -0.14;
        double arcInner = sdTopArc(x, y, 0.0, waveCenterY, 0.22, 0.048, 0.85);
        double arcOuter = sdTopArc(x, y, 0.0, waveCenterY, 0.40, 0.048, 0.80);
        double dot = sdCircle(x, y - (waveCenterY - 0.06), 0.055);
        double aWaves = Math.max(fill(Math.min(arcInner, dot), aa), fill(arcOuter, aa) * 0.78);
        return Math.max(aBook, aWaves);
    }

    private static double sampleQuests(double x, double y, double aa) {
        // 盾徽主体
        double topBox = sdRoundedBox(x, y + 0.12, 0.48, 0.36, 0.12);
        double botTip = sdTriangle(x, y, -0.47, 0.08, 0.47, 0.08, 0.0, 0.62);
        double shield = Math.min(topBox, botTip);
        // 居中勾选符号
        double c1 = sdSegment(x, y, -0.22, 0.02, -0.05, 0.20, 0.068);
        double c2 = sdSegment(x, y, -0.05, 0.20, 0.26, -0.16, 0.068);
        double check = Math.min(c1, c2);
        return fill(Math.max(shield, -check), aa);
    }

    private static double sampleTerminal(double x, double y, double aa) {
        double outer = sdRoundedBox(x, y, 0.58, 0.48, 0.14);
        double inner = sdRoundedBox(x, y, 0.46, 0.36, 0.07);
        double frame = Math.max(outer, -inner);
        double g1 = sdSegment(x, y, -0.28, -0.16, -0.08, 0.0, 0.058);
        double g2 = sdSegment(x, y, -0.28, 0.16, -0.08, 0.0, 0.058);
        double cursor = sdSegment(x, y, 0.06, 0.14, 0.32, 0.14, 0.058);
        double aFrame = fill(frame, aa) * 0.72;
        double aPrompt = fill(minAll(g1, g2, cursor), aa);
        return Math.max(aFrame, aPrompt);
    }

    private static double sampleAppStore(double x, double y, double aa) {
        double bag = sdRoundedBox(x, y - 0.12, 0.50, 0.42, 0.13);
        double handle = Math.max(sdRing(x, y + 0.30, 0.22, 0.058), y + 0.26);
        // 袋身内 2×2 精致小圆点网格
        double g1 = sdRoundedBox(x + 0.14, y - 0.02, 0.085, 0.085, 0.03);
        double g2 = sdRoundedBox(x - 0.14, y - 0.02, 0.085, 0.085, 0.03);
        double g3 = sdRoundedBox(x + 0.14, y - 0.24, 0.085, 0.085, 0.03);
        double g4 = sdRoundedBox(x - 0.14, y - 0.24, 0.085, 0.085, 0.03);
        double grid = minAll(g1, g2, g3, g4);
        double shape = Math.min(Math.max(bag, -grid), handle);
        return fill(shape, aa);
    }

    private static double sampleSettings(double x, double y, double aa) {
        double r = Math.hypot(x, y);
        double ang = Math.atan2(y, x);
        // 8 齿精密齿轮：极坐标正弦波形成平滑倒角齿廓
        double toothWave = Math.cos(8.0 * ang);
        double outerR = 0.45 + 0.11 * smoothStep(-0.25, 0.35, toothWave);
        double gearOuter = r - outerR;
        double hole = sdCircle(x, y, 0.20);
        return fill(Math.max(gearOuter, -hole), aa);
    }

    private static double sampleModernUi(double x, double y, double aa) {
        double topPill = sdRoundedBox(x, y + 0.26, 0.50, 0.17, 0.14);
        double botLeft = sdRoundedBox(x + 0.26, y - 0.22, 0.24, 0.22, 0.11);
        double botRight = sdRoundedBox(x - 0.26, y - 0.22, 0.24, 0.22, 0.11);
        double aMain = fill(Math.min(topPill, botLeft), aa);
        double aAccent = fill(botRight, aa) * 0.68;
        return Math.max(aMain, aAccent);
    }

    // ==================== 2D SDF 基础数学函数 ====================

    private static double fill(double dist, double aa) {
        return clamp01(0.5 - dist / aa);
    }

    private static double sdCircle(double x, double y, double r) {
        return Math.hypot(x, y) - r;
    }

    private static double sdRing(double x, double y, double r, double halfThickness) {
        return Math.abs(Math.hypot(x, y) - r) - halfThickness;
    }

    private static double sdEllipse(double x, double y, double rx, double ry) {
        double nx = x / rx;
        double ny = y / ry;
        double len = Math.hypot(nx, ny);
        return (len - 1.0) * Math.min(rx, ry);
    }

    private static double sdRoundedBox(double x, double y, double hx, double hy, double r) {
        double qx = Math.abs(x) - hx + r;
        double qy = Math.abs(y) - hy + r;
        return Math.hypot(Math.max(qx, 0.0), Math.max(qy, 0.0)) + Math.min(Math.max(qx, qy), 0.0) - r;
    }

    private static double sdSegment(double px, double py, double x1, double y1, double x2, double y2, double halfW) {
        double vx = x2 - x1;
        double vy = y2 - y1;
        double lenSq = vx * vx + vy * vy;
        double t = lenSq == 0.0 ? 0.0 : clamp01(((px - x1) * vx + (py - y1) * vy) / lenSq);
        return Math.hypot(px - (x1 + t * vx), py - (y1 + t * vy)) - halfW;
    }

    private static double sdTopArc(double px, double py, double cx, double cy, double r, double halfW, double halfAngleRad) {
        double dx = px - cx;
        double dy = py - cy;
        // 顶部中心方向为 (0, -1)
        double ang = Math.atan2(dx, -dy);
        if (Math.abs(ang) <= halfAngleRad) {
            return Math.abs(Math.hypot(dx, dy) - r) - halfW;
        }
        double ex = Math.sin(halfAngleRad) * r * (ang >= 0 ? 1.0 : -1.0);
        double ey = -Math.cos(halfAngleRad) * r;
        return Math.hypot(dx - ex, dy - ey) - halfW;
    }

    private static double sdTriangle(double px, double py,
                                     double x0, double y0, double x1, double y1, double x2, double y2) {
        double e0x = x1 - x0, e0y = y1 - y0;
        double e1x = x2 - x1, e1y = y2 - y1;
        double e2x = x0 - x2, e2y = y0 - y2;
        double v0x = px - x0, v0y = py - y0;
        double v1x = px - x1, v1y = py - y1;
        double v2x = px - x2, v2y = py - y2;

        double pq0x = v0x - e0x * clamp01((v0x * e0x + v0y * e0y) / (e0x * e0x + e0y * e0y));
        double pq0y = v0y - e0y * clamp01((v0x * e0x + v0y * e0y) / (e0x * e0x + e0y * e0y));
        double pq1x = v1x - e1x * clamp01((v1x * e1x + v1y * e1y) / (e1x * e1x + e1y * e1y));
        double pq1y = v1y - e1y * clamp01((v1x * e1x + v1y * e1y) / (e1x * e1x + e1y * e1y));
        double pq2x = v2x - e2x * clamp01((v2x * e2x + v2y * e2y) / (e2x * e2x + e2y * e2y));
        double pq2y = v2y - e2y * clamp01((v2x * e2x + v2y * e2y) / (e2x * e2x + e2y * e2y));

        double s = Math.signum(e0x * e2y - e0y * e2x);
        double d0 = pq0x * pq0x + pq0y * pq0y;
        double d1 = pq1x * pq1x + pq1y * pq1y;
        double d2 = pq2x * pq2x + pq2y * pq2y;
        double s0 = s * (v0x * e0y - v0y * e0x);
        double s1 = s * (v1x * e1y - v1y * e1x);
        double s2 = s * (v2x * e2y - v2y * e2x);

        double minD = Math.min(d0, Math.min(d1, d2));
        double minS = Math.min(s0, Math.min(s1, s2));
        return -Math.sqrt(minD) * (minS >= 0.0 ? 1.0 : -1.0);
    }

    private static double minAll(double... vals) {
        double m = vals[0];
        for (int i = 1; i < vals.length; i++) {
            if (vals[i] < m) m = vals[i];
        }
        return m;
    }

    private static double smoothStep(double edge0, double edge1, double x) {
        double t = clamp01((x - edge0) / (edge1 - edge0));
        return t * t * (3.0 - 2.0 * t);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}

package com.mcphone.modernui.api.render;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.theme.ModernIconStyle;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.november.mcphone.api.client.app.IPhoneApp;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 面向下游附属模组的「三套统一桌面图标风格」注册表与直接绘制 API。
 *
 * <p>支持两种接入方式：</p>
 * <ol>
 *   <li><b>声明式注册</b>：调用 {@link #register(String, ModernAppIconSpec)}（或通过 {@link ModernAppIconProvider} SPI），
 *       注册后该 App 在桌面、文件夹缩略图、展开文件夹、拖动状态与设置页均自动支持莫奈统一 / 多彩现代 / 液态毛玻璃三套风格，
 *       且完整尊重玩家「单独应用原本图标」开关；</li>
 *   <li><b>直接绘制</b>：在自定义 {@link IPhoneApp#renderIcon} 或页面内直接调用
 *       {@link #drawStyledPlate} / {@link #renderSpec} / {@link #resolveGlyphColor}，
 *       一键绘制与内置 App 完全一致的三种统一风格底板或图标。</li>
 * </ol>
 */
public final class ModernAppIconRegistry {

    private static final Map<String, ModernAppIconSpec> SPECS = new ConcurrentHashMap<>();
    private static volatile boolean spiLoaded;

    private ModernAppIconRegistry() {}

    /** 确保已通过 {@link ServiceLoader} 加载所有 {@link ModernAppIconProvider} 扩展（幂等，仅执行一次）。 */
    public static void ensureSpiLoaded() {
        if (spiLoaded) return;
        synchronized (ModernAppIconRegistry.class) {
            if (spiLoaded) return;
            spiLoaded = true;
            loadSpiWithClassLoader(ModernAppIconProvider.class.getClassLoader());
            ClassLoader tccl = Thread.currentThread().getContextClassLoader();
            if (tccl != null && tccl != ModernAppIconProvider.class.getClassLoader()) {
                loadSpiWithClassLoader(tccl);
            }
        }
    }

    private static void loadSpiWithClassLoader(ClassLoader cl) {
        try {
            ServiceLoader<ModernAppIconProvider> loader = cl != null
                    ? ServiceLoader.load(ModernAppIconProvider.class, cl)
                    : ServiceLoader.load(ModernAppIconProvider.class);
            var it = loader.iterator();
            while (it.hasNext()) {
                try {
                    ModernAppIconProvider provider = it.next();
                    if (provider != null) {
                        provider.registerIcons(ModernAppIconRegistry::registerInternal);
                    }
                } catch (Throwable ignored) {
                    // 单个第三方扩展异常不阻断其他附属图标注册
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void registerInternal(String appId, ModernAppIconSpec spec) {
        if (spec == null) return;
        String norm = ModernUiHostConfig.normalizeAppId(appId);
        if (!norm.isEmpty()) {
            SPECS.put(norm, spec);
        }
    }

    /**
     * 为指定 App ID（如 {@code "myaddon:calculator"}）注册三风格统一图标规范。
     * 重复注册同一 App ID 时以后注册的为准，允许下游覆盖默认图标表现。
     */
    public static void register(String appId, ModernAppIconSpec spec) {
        ensureSpiLoaded();
        registerInternal(appId, spec);
    }

    /** 为指定 {@link Identifier} App ID 注册三风格统一图标规范。 */
    public static void registerId(Identifier appId, ModernAppIconSpec spec) {
        if (appId == null) return;
        register(appId.toString(), spec);
    }

    /** 注销指定 App ID 的自定义图标规范（返回是否曾存在）。 */
    public static boolean unregister(String appId) {
        ensureSpiLoaded();
        String norm = ModernUiHostConfig.normalizeAppId(appId);
        return !norm.isEmpty() && SPECS.remove(norm) != null;
    }

    /** 注销指定 {@link Identifier} App ID 的自定义图标规范（返回是否曾存在）。 */
    public static boolean unregisterId(Identifier appId) {
        return appId != null && unregister(appId.toString());
    }

    /** 查询指定 App ID 已注册的三风格图标规范；未注册返回 {@code null}。 */
    public static ModernAppIconSpec get(String appId) {
        ensureSpiLoaded();
        String norm = ModernUiHostConfig.normalizeAppId(appId);
        return norm.isEmpty() ? null : SPECS.get(norm);
    }

    /** 判断指定 App ID 是否已注册三风格图标规范。 */
    public static boolean has(String appId) {
        return get(appId) != null;
    }

    /** 返回当前所有已注册自定义三风格图标的规范化 App ID 集合（只读）。 */
    public static Set<String> registeredIds() {
        ensureSpiLoaded();
        return Collections.unmodifiableSet(new LinkedHashSet<>(SPECS.keySet()));
    }

    /** 返回玩家当前激活的桌面图标风格。 */
    public static ModernIconStyle activeStyle() {
        return ModernUiHostConfig.getIconStyle();
    }

    /**
     * 判断指定 App 当前是否应直接使用原本图标（包含关闭外观接管、全局设为原版图标、以及玩家单独开启该应用的原版图标）。
     */
    public static boolean shouldUseOriginalIcon(String appId) {
        return ModernAppIconRenderer.shouldUseOriginalIcon(appId);
    }

    /**
     * 计算指定统一风格与当前激活莫奈主题下的推荐前景符号 ARGB 颜色（纯数学计算，无头/测试安全）。
     */
    public static int resolveGlyphColor(ModernIconStyle style, int topRgb, int bottomRgb) {
        return resolveGlyphColor(style, topRgb, bottomRgb, ModernAppIconSpec.DEFAULT_COLORFUL_GLYPH_ARGB);
    }

    /**
     * 计算指定统一风格与当前激活莫奈主题下的推荐前景符号 ARGB 颜色（纯数学计算，无头/测试安全）。
     */
    public static int resolveGlyphColor(ModernIconStyle style, int topRgb, int bottomRgb, int colorfulGlyphArgb) {
        return ModernAppIconRenderer.resolveGlyphColor(style, topRgb, bottomRgb, colorfulGlyphArgb);
    }

    /**
     * 按当前激活风格绘制一枚统一圆角底板（莫奈统一 / 多彩现代 / 液态毛玻璃），并返回对应的高对比前景 ARGB 颜色。
     */
    public static int drawStyledPlate(GuiGraphicsExtractor g, int x, int y, int size, int topRgb, int bottomRgb) {
        return drawStyledPlate(g, activeStyle(), x, y, size, topRgb, bottomRgb, ModernAppIconSpec.DEFAULT_COLORFUL_GLYPH_ARGB);
    }

    /**
     * 按指定统一风格绘制一枚圆角底板，并返回对应的高对比前景 ARGB 颜色，方便附属直接在其上绘制自定义符号/文字/动画。
     */
    public static int drawStyledPlate(GuiGraphicsExtractor g, ModernIconStyle style, int x, int y, int size,
                                      int topRgb, int bottomRgb) {
        return drawStyledPlate(g, style, x, y, size, topRgb, bottomRgb, ModernAppIconSpec.DEFAULT_COLORFUL_GLYPH_ARGB);
    }

    /**
     * 按指定统一风格绘制一枚圆角底板，并返回对应的高对比前景 ARGB 颜色。
     */
    public static int drawStyledPlate(GuiGraphicsExtractor g, ModernIconStyle style, int x, int y, int size,
                                      int topRgb, int bottomRgb, int colorfulGlyphArgb) {
        return ModernAppIconRenderer.drawStyledPlate(g, style, x, y, size, topRgb, bottomRgb, colorfulGlyphArgb);
    }

    /** 按玩家当前激活的图标风格绘制一份 {@link ModernAppIconSpec}。 */
    public static void renderSpec(GuiGraphicsExtractor g, ModernAppIconSpec spec,
                                  int x, int y, int size, float partialTick) {
        renderSpec(g, spec, activeStyle(), x, y, size, partialTick);
    }

    /** 按指定图标风格绘制一份 {@link ModernAppIconSpec}。 */
    public static void renderSpec(GuiGraphicsExtractor g, ModernAppIconSpec spec, ModernIconStyle style,
                                  int x, int y, int size, float partialTick) {
        ModernAppIconRenderer.renderSpec(g, spec, style, x, y, size, partialTick);
    }

    /**
     * 使用完整的现代化 UI 管线绘制任意 {@link IPhoneApp} 图标
     *（自动遵守全局开关、单应用原版图标开关、{@link ModernAppIconSpec} 注册表、内置 18 图标与自适应底板回退）。
     */
    public static void renderAppIcon(IPhoneApp app, GuiGraphicsExtractor g,
                                     int x, int y, int size, float partialTick) {
        ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick);
    }
}

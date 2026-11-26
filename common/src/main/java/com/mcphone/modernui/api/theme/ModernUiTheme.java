package com.mcphone.modernui.api.theme;

import com.mcphone.modernui.api.i18n.ModernI18n;

/**
 * 现代化 UI 主题契约。
 *
 * <p>采用接口 + default 方法设计，确保未来扩展圆角、间距或动效参数时，
 * 已编译的下游附属与多级子附属保持二进制兼容。</p>
 */
public interface ModernUiTheme {

    String id();

    String displayName();

    AeroPalette palette();

    /** 渲染视觉风格，默认采用 Material 3 Expressive。 */
    default VisualStyle visualStyle() {
        return VisualStyle.MATERIAL_EXPRESSIVE;
    }

    /** 是否为 Material 3 Expressive 风格。 */
    default boolean isMaterialExpressive() {
        return visualStyle() == VisualStyle.MATERIAL_EXPRESSIVE;
    }

    /** 默认面板圆角半径（像素）：自动跟随全局圆角设定（Material 3 Expressive 模式下生效）。 */
    default int cornerRadius() {
        if (!isMaterialExpressive()) return 3;
        return com.mcphone.modernui.api.config.ModernUiHostConfig.getCornerRadius();
    }

    /** 是否绘制氛围光晕 / 45° 玻璃反光带（实时跟随全局开关）。 */
    default boolean glassReflectionStripes() {
        return com.mcphone.modernui.api.config.ModernUiHostConfig.isHostScreenSheenEnabled();
    }

    /** 是否启用柔和外阴影 */
    default boolean dropShadow() {
        return true;
    }

    /** 全局表面不透明度系数（0.35 ~ 1.0，实时跟随全局设置）。 */
    default float glassOpacity() {
        return com.mcphone.modernui.api.config.ModernUiHostConfig.getSurfaceOpacity();
    }

    static ModernUiTheme of(AeroPalette palette) {
        return of(palette, VisualStyle.MATERIAL_EXPRESSIVE);
    }

    static ModernUiTheme of(AeroPalette palette, VisualStyle style) {
        VisualStyle resolved = style == null ? VisualStyle.MATERIAL_EXPRESSIVE : style;
        return new ModernUiTheme() {
            @Override public String id() { return palette.id(); }
            @Override public String displayName() {
                return ModernI18n.tr("mcphonemodernui.theme." + palette.id(), palette.displayName());
            }
            @Override public AeroPalette palette() { return palette; }
            @Override public VisualStyle visualStyle() { return resolved; }
        };
    }
}

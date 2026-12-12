package com.mcphone.modernui.api.theme;

import com.mcphone.modernui.api.i18n.ModernI18n;

import java.util.Locale;

/**
 * 桌面与文件夹 App 图标风格预设。
 *
 * <ul>
 *   <li>{@link #MATERIAL_YOU}：莫奈自适应圆角图标，底色与前景矢量符号自动随当前主题配色联动。</li>
 *   <li>{@link #COLORFUL_MODERN}：多彩渐变现代图标（iOS / HyperOS 风格），每个 App 拥有独立鲜明渐变底板与高清纯白符号。</li>
 *   <li>{@link #GLASS_AERO}：液态通透毛玻璃图标，半透明磨砂底板 + 顶部高光 + 极细玻璃描边。</li>
 *   <li>{@link #VANILLA}：原版图标，完全保留 MCphone 与各附属原有贴图。</li>
 * </ul>
 */
public enum ModernIconStyle {

    MATERIAL_YOU("material_you", "mcphonemodernui.icon_style.material_you", "莫奈统一"),
    COLORFUL_MODERN("colorful_modern", "mcphonemodernui.icon_style.colorful_modern", "多彩现代"),
    GLASS_AERO("glass_aero", "mcphonemodernui.icon_style.glass_aero", "液态毛玻璃"),
    VANILLA("vanilla", "mcphonemodernui.icon_style.vanilla", "原版图标");

    private final String id;
    private final String langKey;
    private final String fallbackName;

    ModernIconStyle(String id, String langKey, String fallbackName) {
        this.id = id;
        this.langKey = langKey;
        this.fallbackName = fallbackName;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return ModernI18n.tr(langKey, fallbackName);
    }

    public boolean isStyled() {
        return this != VANILLA;
    }

    public ModernIconStyle next() {
        ModernIconStyle[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static ModernIconStyle fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return MATERIAL_YOU;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (ModernIconStyle style : values()) {
            if (style.id.equals(norm) || style.name().equalsIgnoreCase(norm)) {
                return style;
            }
        }
        return MATERIAL_YOU;
    }
}

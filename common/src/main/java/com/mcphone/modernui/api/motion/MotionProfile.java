package com.mcphone.modernui.api.motion;

import com.mcphone.modernui.api.i18n.ModernI18n;

import java.util.Locale;

/**
 * 全局动效手感档位预设（作用于系统级 App 展开/返回、桌面图标回弹、文件夹弹出以及全部组件弹簧与涟漪）。
 */
public enum MotionProfile {

    /** Material 3 Expressive / HyperOS 风格：带轻微弹性过冲的灵动物理弹簧。 */
    EXPRESSIVE("expressive", "mcphonemodernui.motion_profile.expressive", "灵动弹簧", 1.0f, 1.0f, true),

    /** 柔和顺滑：更高阻尼、无明显回弹，视觉更沉稳舒适。 */
    GENTLE("gentle", "mcphonemodernui.motion_profile.gentle", "柔和顺滑", 0.78f, 1.24f, true),

    /** 极速直达：高刚度快收敛，兼顾跟手与效率。 */
    SNAPPY("snappy", "mcphonemodernui.motion_profile.snappy", "极速直达", 1.55f, 1.12f, true),

    /** 减弱动效：跳过缩放/弹性/涟漪动画，适合低动效偏好或无障碍需求。 */
    REDUCED("reduced", "mcphonemodernui.motion_profile.reduced", "减弱动效", 12.0f, 2.0f, false);

    private final String id;
    private final String langKey;
    private final String fallbackName;
    private final float speedMultiplier;
    private final float dampingMultiplier;
    private final boolean richEffectsEnabled;

    MotionProfile(String id, String langKey, String fallbackName,
                  float speedMultiplier, float dampingMultiplier, boolean richEffectsEnabled) {
        this.id = id;
        this.langKey = langKey;
        this.fallbackName = fallbackName;
        this.speedMultiplier = speedMultiplier;
        this.dampingMultiplier = dampingMultiplier;
        this.richEffectsEnabled = richEffectsEnabled;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return ModernI18n.tr(langKey, fallbackName);
    }

    /** 动效时间/速度倍率（越大越快）。 */
    public float speedMultiplier() {
        return speedMultiplier;
    }

    /** 弹簧阻尼倍率（越大越稳、过冲越小）。 */
    public float dampingMultiplier() {
        return dampingMultiplier;
    }

    /** 是否启用缩放回弹、涟漪波纹与空间展开等丰富动效。 */
    public boolean isRichEffectsEnabled() {
        return richEffectsEnabled;
    }

    public boolean isReduced() {
        return this == REDUCED;
    }

    public MotionProfile next() {
        MotionProfile[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static MotionProfile fromId(String raw) {
        if (raw == null || raw.isBlank()) {
            return EXPRESSIVE;
        }
        String norm = raw.trim().toLowerCase(Locale.ROOT);
        for (MotionProfile profile : values()) {
            if (profile.id.equals(norm) || profile.name().equalsIgnoreCase(norm)) {
                return profile;
            }
        }
        return EXPRESSIVE;
    }
}

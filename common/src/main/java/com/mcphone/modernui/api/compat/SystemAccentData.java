package com.mcphone.modernui.api.compat;

import com.mcphone.modernui.api.i18n.ModernI18n;

/**
 * 操作系统动态配色与深浅色模式快照。
 *
 * <p>支持 Windows 10/11（DWM AccentColor + AppsUseLightTheme）、macOS 与 Linux GNOME，
 * 供 MCphone 现代化UI 本体与所有下游附属读取。</p>
 */
public record SystemAccentData(
        /** 是否成功从操作系统读取到系统配色 */
        boolean available,
        /** 平台标识（windows / macos / linux / unknown） */
        String platform,
        /** 系统强调色（ARGB 0xFFRRGGBB） */
        int accentColor,
        /** 系统当前是否为浅色模式 */
        boolean lightMode
) {
    public static final SystemAccentData UNAVAILABLE = new SystemAccentData(
            false, "unknown", 0xFF7CA7F8, false
    );

    public String accentHex() {
        return String.format("#%06X", accentColor & 0x00FFFFFF);
    }

    public String modeLabel() {
        return lightMode
                ? ModernI18n.tr("mcphonemodernui.mode.light", "浅色")
                : ModernI18n.tr("mcphonemodernui.mode.dark", "深色");
    }
}

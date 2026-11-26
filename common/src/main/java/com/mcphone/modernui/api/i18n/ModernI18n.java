package com.mcphone.modernui.api.i18n;

import net.minecraft.client.resources.language.I18n;

import java.util.IllegalFormatException;

/**
 * 现代化 UI 客户端国际化辅助类（兼容无头自测与未加载语言资源的降级场景）。
 *
 * <p>运行时优先通过 Minecraft {@link I18n#get(String, Object...)} 解析当前玩家语言包中的键；
 * 当键不存在或处于无客户端启动的单元测试环境时，安全回退到指定的默认文案，不抛出异常。</p>
 */
public final class ModernI18n {

    private ModernI18n() {
    }

    /**
     * 按语言键翻译文案，缺失或无头环境下回退至 {@code fallback}。
     */
    public static String tr(String key, String fallback, Object... args) {
        if (key != null && !key.isEmpty()) {
            try {
                String resolved = I18n.get(key, args);
                if (resolved != null && !resolved.equals(key)) {
                    return resolved;
                }
            } catch (Throwable ignored) {
                // Headless unit tests or early init before Minecraft Language is loaded
            }
        }
        return formatFallback(fallback, args);
    }

    /**
     * 仅按语言键翻译；缺失时返回键本身。
     */
    public static String tr(String key, Object... args) {
        return tr(key, key, args);
    }

    private static String formatFallback(String fallback, Object... args) {
        if (fallback == null) return "";
        if (args == null || args.length == 0) return fallback;
        try {
            return String.format(fallback, args);
        } catch (IllegalFormatException ignored) {
            return fallback;
        }
    }
}

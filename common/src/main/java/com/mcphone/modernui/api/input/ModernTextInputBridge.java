package com.mcphone.modernui.api.input;

import com.mcphone.modernui.api.compat.ImBlockerBridge;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.platform.ModernUiPlatform;

/**
 * 跨版本文本输入会话与输入法（IME）候选框位置桥接。
 *
 * <p>同时协调两套输入法通道：</p>
 * <ul>
 *   <li>Minecraft 26.3 (SDL3) 原生 {@code TextInputManager}（{@code SDL_StartTextInput}）与候选框屏幕区域上报；</li>
 *   <li>全版本（1.20.1 – 26.3）{@link ImBlockerBridge} 软桥接（兼容 IMBlocker 与 IngameIME）。</li>
 * </ul>
 * <p>按对象身份追踪当前焦点归属，确保输入框之间切换焦点（{@code A -> true}、{@code B -> true}、{@code A -> false}）
 * 时不会误关正在聚焦的 {@code B} 的输入法会话。</p>
 */
public final class ModernTextInputBridge {

    private static Object activeOwner;

    private ModernTextInputBridge() {
    }

    /** 当前是否存在处于聚焦状态的文本输入框。 */
    public static synchronized boolean hasFocusedInput() {
        return activeOwner != null;
    }

    /** 主动清空当前文本输入焦点归属并安全通知各输入法后端关闭会话。 */
    public static synchronized void clearFocus() {
        Object prev = activeOwner;
        activeOwner = null;
        if (prev != null) {
            safePlatformFocus(prev, false);
        }
        safeImBlockerFocus(false);
    }

    /**
     * 更新指定输入框的文本输入聚焦状态。
     *
     * <p>按引用身份防竞态：当焦点已转移到其他输入框时，旧输入框延迟到达的 {@code false} 不会关闭输入法。</p>
     */
    public static synchronized void setFocused(Object owner, boolean focused) {
        if (owner == null) {
            return;
        }
        if (focused) {
            Object prev = activeOwner;
            activeOwner = owner;
            safeImBlockerFocus(true);
            safePlatformFocus(owner, true);
            if (prev != null && prev != owner) {
                safePlatformFocus(prev, false);
            }
        } else {
            if (activeOwner != owner) {
                return;
            }
            activeOwner = null;
            safePlatformFocus(owner, false);
            safeImBlockerFocus(false);
        }
    }

    public static void updateCursorArea(AeroGraphics g, int caretX, int caretY, int caretHeight) {
        if (g != null) {
            try {
                ModernUiPlatform.updateTextInputArea(g.raw(), caretX, caretY, caretHeight);
            } catch (Throwable ignored) {
            }
        }
        try {
            ImBlockerBridge.updateCursorArea(caretX, caretY, caretHeight);
        } catch (Throwable ignored) {
        }
    }

    private static void safePlatformFocus(Object owner, boolean focused) {
        try {
            ModernUiPlatform.setTextInputFocused(owner, focused);
        } catch (Throwable ignored) {
        }
    }

    private static void safeImBlockerFocus(boolean focused) {
        try {
            ImBlockerBridge.setTextInputFocused(focused);
        } catch (Throwable ignored) {
        }
    }
}

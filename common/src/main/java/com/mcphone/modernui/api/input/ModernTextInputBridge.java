package com.mcphone.modernui.api.input;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.platform.ModernUiPlatform;

/**
 * 跨版本文本输入会话与输入法（IME）候选框位置桥接。
 *
 * <p>在 Minecraft 26.3 (SDL3) 上激活 {@code TextInputManager}（{@code SDL_StartTextInput}）
 * 并上报光标屏幕区域；在旧版 GLFW Minecraft 与无头自测环境自动静默降级。</p>
 */
public final class ModernTextInputBridge {

    private ModernTextInputBridge() {
    }

    public static void setFocused(Object owner, boolean focused) {
        try {
            ModernUiPlatform.setTextInputFocused(owner, focused);
        } catch (Throwable ignored) {
        }
    }

    public static void updateCursorArea(AeroGraphics g, int caretX, int caretY, int caretHeight) {
        if (g == null) return;
        try {
            ModernUiPlatform.updateTextInputArea(g.raw(), caretX, caretY, caretHeight);
        } catch (Throwable ignored) {
        }
    }
}

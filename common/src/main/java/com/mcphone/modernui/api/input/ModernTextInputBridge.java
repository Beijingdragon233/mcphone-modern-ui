package com.mcphone.modernui.api.input;

import com.mcphone.modernui.api.render.AeroGraphics;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

/**
 * Minecraft 26.3 (SDL3) 文本输入会话与输入法（IME）候选框位置桥接。
 *
 * <p>自 Minecraft 26.3 切换至 SDL3 后，底层默认关闭 {@code SDL_EVENT_TEXT_INPUT}，
 * 只有在输入框聚焦时主动调用 {@code Minecraft#textInputManager().onTextInputFocusChange(owner, true)}
 * 触发 {@code SDL_StartTextInput}，窗口才会向 {@code Screen#charTyped} 派发中英文字符输入；
 * 同时通过 {@code setTextInputArea} 上报光标在屏幕上的绝对坐标，使系统中文输入法候选框跟随光标显示。</p>
 */
public final class ModernTextInputBridge {

    private ModernTextInputBridge() {
    }

    public static void setFocused(Object owner, boolean focused) {
        if (owner == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.textInputManager() != null) {
                mc.textInputManager().onTextInputFocusChange(owner, focused);
            }
        } catch (Throwable ignored) {
            // 无头自测或不含 TextInputManager 的旧版 Minecraft
        }
    }

    public static void updateCursorArea(AeroGraphics g, int caretX, int caretY, int caretHeight) {
        if (g == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.textInputManager() == null) return;
            Matrix3x2fStack pose = g.raw().pose();
            Vector2f tl = pose.transformPosition((float) caretX, (float) caretY, new Vector2f());
            Vector2f br = pose.transformPosition((float) (caretX + 1), (float) (caretY + Math.max(1, caretHeight)), new Vector2f());
            int x0 = Math.round(Math.min(tl.x, br.x));
            int y0 = Math.round(Math.min(tl.y, br.y));
            int x1 = Math.max(x0 + 1, Math.round(Math.max(tl.x, br.x)));
            int y1 = Math.max(y0 + 1, Math.round(Math.max(tl.y, br.y)));
            mc.textInputManager().setTextInputArea(x0, y0, x1, y1);
        } catch (Throwable ignored) {
        }
    }
}

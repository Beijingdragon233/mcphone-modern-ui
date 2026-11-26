package com.mcphone.modernui.client.render;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.render.GlassBackdropRenderer;
import com.mcphone.modernui.client.host.HudModeProbe;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * MC 26.3 原生 GPU 真背景模糊实现（基于 {@link GuiGraphicsExtractor#nextStratum()} 与
 * {@link GuiGraphicsExtractor#blurBeforeThisStratum()}）。
 *
 * <p>具备两重安全保护：</p>
 * <ul>
 *   <li><b>HUD 隔离保护</b>：副手 HUD 悬浮态（{@code screen == null} 或 {@code renderAsHud} 期间）与
 *       Alt 原地交互态（{@code PhoneScreen.hudMode == true}）自动跳过全屏模糊，绝不模糊游戏画面；</li>
 *   <li><b>帧级去重保护</b>：同一渲染帧内最多触发一次背景模糊，防止重复模糊把前景卡片和状态栏糊掉。</li>
 * </ul>
 */
public final class NativeBackdropBlur implements GlassBackdropRenderer {

    private static volatile int lastBlurredGraphicsIdentity = 0;
    private static volatile long lastBlurredTimeNanos = 0L;
    private static volatile boolean registered;
    private static int hudRenderDepth = 0;

    private NativeBackdropBlur() {}

    public static void ensureRegistered() {
        if (registered) return;
        registered = true;
        GlassBackdropRenderer.Holder.setActive(new NativeBackdropBlur());
    }

    public static void enterHudRender() {
        hudRenderDepth++;
    }

    public static void exitHudRender() {
        hudRenderDepth = Math.max(0, hudRenderDepth - 1);
    }

    public static boolean isInHudRender() {
        if (hudRenderDepth > 0) return true;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.gui == null) return false;
            Screen screen = mc.gui.screen();
            return screen instanceof HudModeProbe probe && probe.mcphonemodernui$isHudMode();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 仅在全屏打开手机 Screen（非副手 HUD、非 Alt 原地 HUD 交互）时允许触发全屏 GPU 模糊。 */
    public static boolean isBlurAllowedInCurrentContext() {
        if (hudRenderDepth > 0) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.gui == null) return false;
        Screen screen = mc.gui.screen();
        if (screen == null) return false;
        if (screen instanceof HudModeProbe probe && probe.mcphonemodernui$isHudMode()) {
            return false;
        }
        return true;
    }

    /**
     * 在当前帧内安全触发一次 GPU 背景模糊（副手 HUD 模式下自动跳过，已模糊过则直接跳过）。
     */
    public static boolean blurOnceThisFrame(GuiGraphicsExtractor g) {
        if (g == null || !ModernUiHostConfig.isBackdropBlurEnabled()) return false;
        if (!isBlurAllowedInCurrentContext()) return false;

        int id = System.identityHashCode(g);
        long now = System.nanoTime();
        if (id == lastBlurredGraphicsIdentity && (now - lastBlurredTimeNanos) < 8_000_000L) {
            return false;
        }
        try {
            g.nextStratum();
            g.blurBeforeThisStratum();
            lastBlurredGraphicsIdentity = id;
            lastBlurredTimeNanos = now;
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public void renderBackdropBlur(PhoneCanvas canvas, int x, int y, int width, int height, int radius) {
        // 由底幕与前景分界点统一调用 blurOnceThisFrame 完成。
    }
}

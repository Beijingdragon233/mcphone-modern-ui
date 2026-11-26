package com.mcphone.modernui.client.render;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.render.GlassBackdropRenderer;
import com.mcphone.modernui.client.host.HudModeProbe;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/**
 * 原生 GPU 背景模糊管理（支持 26.x {@code blurBeforeThisStratum}，低版本自动降级为半透明毛玻璃底板）。
 *
 * <p>具备 HUD 隔离保护（副手 HUD / Alt 原地交互自动跳过）与帧级去重保护。</p>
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
            Screen screen = ModernUiPlatform.currentScreen(Minecraft.getInstance());
            return screen instanceof HudModeProbe probe && probe.mcphonemodernui$isHudMode();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 仅在全屏打开手机 Screen（非副手 HUD、非 Alt 原地 HUD 交互）时允许触发全屏 GPU 模糊。 */
    public static boolean isBlurAllowedInCurrentContext() {
        if (hudRenderDepth > 0) return false;
        try {
            Screen screen = ModernUiPlatform.currentScreen(Minecraft.getInstance());
            if (screen == null) return false;
            return !(screen instanceof HudModeProbe probe && probe.mcphonemodernui$isHudMode());
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 在当前帧内安全触发一次 GPU 背景模糊（不支持或副手 HUD 模式下自动跳过）。 */
    public static boolean blurOnceThisFrame(GuiGraphicsExtractor g) {
        if (g == null || !ModernUiHostConfig.isBackdropBlurEnabled()) return false;
        if (!isBlurAllowedInCurrentContext()) return false;

        int id = System.identityHashCode(g);
        long now = System.nanoTime();
        if (id == lastBlurredGraphicsIdentity && (now - lastBlurredTimeNanos) < 8_000_000L) {
            return false;
        }
        try {
            if (ModernUiPlatform.triggerBackdropBlur(g)) {
                lastBlurredGraphicsIdentity = id;
                lastBlurredTimeNanos = now;
                return true;
            }
            return false;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public void renderBackdropBlur(PhoneCanvas canvas, int x, int y, int width, int height, int radius) {
        // 由底幕与前景分界点统一调用 blurOnceThisFrame 完成。
    }
}

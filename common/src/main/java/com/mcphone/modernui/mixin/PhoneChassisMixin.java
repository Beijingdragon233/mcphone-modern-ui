package com.mcphone.modernui.mixin;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.client.host.AeroHostChromeRenderer;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.PhoneChassis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 轻量级 Mixin：在不修改 MCphone 源码的前提下，接管手机机身外壳、状态栏、导航栏与壁纸玻璃柔光。
 *
 * <p>全部使用 {@code require = 0}，即使未来 MCphone 内部重构，也不会导致客户端启动崩溃。</p>
 */
@Mixin(value = PhoneChassis.class, remap = false)
public abstract class PhoneChassisMixin {

    @Inject(
            method = "drawFrame(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILcom/november/mcphone/core/client/DeviceMetrics;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void mcphonemodernui$drawAeroFrame(
            GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
            int screenW, int screenH, DeviceMetrics device,
            CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        AeroHostChromeRenderer.drawAeroFrame(g, phoneLeft, phoneTop, screenW, screenH);
        ci.cancel();
    }

    @Inject(
            method = "drawStatusBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IILcom/november/mcphone/core/client/DeviceMetrics;Z)V",
            at = @At("HEAD"),
            require = 0
    )
    private static void mcphonemodernui$drawAeroStatusBar(
            GuiGraphicsExtractor g, Font font, int phoneLeft, int phoneTop,
            DeviceMetrics metrics, boolean drawSkinBackground,
            CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled() || !drawSkinBackground) return;
        AeroHostChromeRenderer.drawAeroStatusBarBackdrop(g, phoneLeft, phoneTop, metrics);
    }

    @Inject(
            method = "drawNavBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IILcom/november/mcphone/core/client/DeviceMetrics;IIZ)V",
            at = @At("HEAD"),
            require = 0
    )
    private static void mcphonemodernui$drawAeroNavBar(
            GuiGraphicsExtractor g, Font font, int phoneLeft, int phoneTop,
            DeviceMetrics metrics, int mouseX, int mouseY, boolean drawSkinBackground,
            CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled() || !drawSkinBackground) return;
        AeroHostChromeRenderer.drawAeroNavBarBackdrop(g, phoneLeft, phoneTop, metrics);
    }

    @Inject(
            method = "drawScreenBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V",
            at = @At("TAIL"),
            require = 0
    )
    private static void mcphonemodernui$drawAeroScreenSheen(
            GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
            int screenW, int screenH,
            CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        if (ModernUiHostConfig.isBackdropBlurEnabled()) {
            NativeBackdropBlur.blurOnceThisFrame(g);
        }
        if (ModernUiHostConfig.isHostScreenSheenEnabled()) {
            AeroHostChromeRenderer.drawAeroScreenSheen(g, phoneLeft, phoneTop, screenW, screenH);
        }
    }
}

package com.mcphone.modernui.mixin;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.client.demo.ModernUiShowcasePage;
import com.mcphone.modernui.client.host.HudModeProbe;
import com.mcphone.modernui.client.host.QuickControlCenter;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.PhoneScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 探测 MCphone 副手 HUD 渲染态与 Alt 原地交互态（{@code hudMode}），
 * 并在非 HUD 全屏手机界面上托管 顶部下拉快捷控制中心（零侵入，全部 {@code require = 0}）。
 */
@Mixin(value = PhoneScreen.class, remap = false)
public abstract class PhoneScreenMixin implements HudModeProbe {

    @Shadow
    private boolean hudMode;

    @Shadow
    private boolean changelogPopup;

    @Shadow
    private int phoneLeft;

    @Shadow
    private int phoneTop;

    @Shadow
    private DeviceMetrics metrics;

    @Shadow
    private double unscaledX(double mx) {
        throw new AssertionError();
    }

    @Shadow
    private double unscaledY(double my) {
        throw new AssertionError();
    }

    @Shadow
    private boolean fullscreenReading() {
        throw new AssertionError();
    }

    @Shadow
    private void openAddonPage(IPhonePage page) {
        throw new AssertionError();
    }

    @Unique
    private final QuickControlCenter mcphonemodernui$quickCenter = new QuickControlCenter();

    @Unique
    private boolean mcphonemodernui$canUseQuickCenter() {
        return ModernUiHostConfig.isHostAeroEnabled()
                && !this.hudMode
                && !this.changelogPopup
                && !this.fullscreenReading()
                && this.metrics != null;
    }

    @Override
    public boolean mcphonemodernui$isHudMode() {
        return this.hudMode;
    }

    @Inject(
            method = "renderAsHud(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$enterHudRender(GuiGraphicsExtractor g, float partialTick, CallbackInfo ci) {
        NativeBackdropBlur.enterHudRender();
    }

    @Inject(
            method = "renderAsHud(Lnet/minecraft/client/gui/GuiGraphicsExtractor;F)V",
            at = @At("RETURN"),
            require = 0
    )
    private void mcphonemodernui$exitHudRender(GuiGraphicsExtractor g, float partialTick, CallbackInfo ci) {
        NativeBackdropBlur.exitHudRender();
    }

    @Inject(
            method = "drawPhone(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/core/client/PhoneChassis;drawFrame(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIILcom/november/mcphone/core/client/DeviceMetrics;)V"
            ),
            require = 0
    )
    private void mcphonemodernui$renderQuickControlCenter(GuiGraphicsExtractor g, int rawMouseX, int rawMouseY,
                                                          float partialTick, CallbackInfo ci) {
        if (!mcphonemodernui$canUseQuickCenter()) {
            if (mcphonemodernui$quickCenter.isActive()) {
                mcphonemodernui$quickCenter.resetImmediate();
            }
            return;
        }
        if (!mcphonemodernui$quickCenter.isActive()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) return;
        int mx = (int) Math.round(unscaledX(rawMouseX));
        int my = (int) Math.round(unscaledY(rawMouseY));
        mcphonemodernui$quickCenter.render(
                g, mc.font,
                this.phoneLeft, this.phoneTop,
                this.metrics.screenW(), this.metrics.screenH(),
                mx, my);
    }

    @Inject(
            method = "mouseClicked(DDI)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$onMouseClicked(double rawX, double rawY, int nativeButton,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (!mcphonemodernui$canUseQuickCenter()) return;
        mcphonemodernui$quickCenter.updateBounds(
                this.phoneLeft, this.phoneTop, this.metrics.screenW(), this.metrics.screenH());
        double mx = unscaledX(rawX);
        double my = unscaledY(rawY);
        int button = ModernUiPlatform.toPageMouseButton(nativeButton);
        if (mcphonemodernui$quickCenter.mouseClicked(mx, my, button,
                () -> this.openAddonPage(new ModernUiShowcasePage()))) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "mouseDragged(DDIDD)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$onMouseDragged(double rawX, double rawY, int nativeButton,
                                                double dx, double dy,
                                                CallbackInfoReturnable<Boolean> cir) {
        if (!mcphonemodernui$canUseQuickCenter() || !mcphonemodernui$quickCenter.isActive()) return;
        mcphonemodernui$quickCenter.updateBounds(
                this.phoneLeft, this.phoneTop, this.metrics.screenW(), this.metrics.screenH());
        double mx = unscaledX(rawX);
        double my = unscaledY(rawY);
        int button = ModernUiPlatform.toPageMouseButton(nativeButton);
        if (mcphonemodernui$quickCenter.mouseDragged(mx, my, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "mouseReleased(DDI)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$onMouseReleased(double rawX, double rawY, int nativeButton,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (!mcphonemodernui$canUseQuickCenter() || !mcphonemodernui$quickCenter.isActive()) return;
        mcphonemodernui$quickCenter.updateBounds(
                this.phoneLeft, this.phoneTop, this.metrics.screenW(), this.metrics.screenH());
        double mx = unscaledX(rawX);
        double my = unscaledY(rawY);
        int button = ModernUiPlatform.toPageMouseButton(nativeButton);
        if (mcphonemodernui$quickCenter.mouseReleased(mx, my, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "onScroll(DDDD)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$onScroll(double rawX, double rawY, double scrollX, double scrollY,
                                          CallbackInfoReturnable<Boolean> cir) {
        if (!mcphonemodernui$canUseQuickCenter()) return;
        if (mcphonemodernui$quickCenter.mouseScrolled()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "keyPressed(III)Z",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$onKeyPressed(int keyCode, int scanCode, int modifiers,
                                              CallbackInfoReturnable<Boolean> cir) {
        if (!mcphonemodernui$canUseQuickCenter()) return;
        if (mcphonemodernui$quickCenter.keyPressed(keyCode, scanCode)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "removed()V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$onRemoved(CallbackInfo ci) {
        mcphonemodernui$quickCenter.resetImmediate();
    }
}

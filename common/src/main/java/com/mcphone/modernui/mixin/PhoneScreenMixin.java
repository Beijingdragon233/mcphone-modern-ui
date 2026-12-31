package com.mcphone.modernui.mixin;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.demo.ModernUiShowcasePage;
import com.mcphone.modernui.client.host.HudModeProbe;
import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.host.QuickControlCenter;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.ui.IPhonePage;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.GuiUtil;
import com.november.mcphone.core.client.HomeGrid;
import com.november.mcphone.core.client.PhoneScreen;
import com.november.mcphone.core.client.PhoneTheme;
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
 * 并在非 HUD 全屏手机界面上托管顶部下拉快捷控制中心与系统级页面空间动效（零侵入，全部 {@code require = 0}）。
 */
@Mixin(value = PhoneScreen.class, remap = false)
public abstract class PhoneScreenMixin implements HudModeProbe {

    @Shadow
    private PhoneScreen.Mode mode;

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
    private HomeGrid homeGrid;

    @Shadow
    private long nowMs;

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
    private boolean inHomeFolder() {
        throw new AssertionError();
    }

    @Shadow
    private void openAddonPage(IPhonePage page) {
        throw new AssertionError();
    }

    @Shadow
    public void navigateTo(PhoneScreen.Mode target) {
        throw new AssertionError();
    }

    @Unique
    private QuickControlCenter mcphonemodernui$quickCenter;

    @Unique
    private PhoneMotionController mcphonemodernui$motion;

    @Unique
    private QuickControlCenter mcphonemodernui$quickCenter() {
        if (this.mcphonemodernui$quickCenter == null) {
            this.mcphonemodernui$quickCenter = new QuickControlCenter();
        }
        return this.mcphonemodernui$quickCenter;
    }

    @Unique
    private PhoneMotionController mcphonemodernui$motion() {
        if (this.mcphonemodernui$motion == null) {
            PhoneMotionController ctrl = new PhoneMotionController();
            ctrl.detectHostNativeTransitions();
            this.mcphonemodernui$motion = ctrl;
        }
        return this.mcphonemodernui$motion;
    }

    @Unique
    private boolean mcphonemodernui$pageTransformPushed;

    @Unique
    private boolean mcphonemodernui$pageScissorPushed;

    @Unique
    private boolean mcphonemodernui$closingToHome;

    @Unique
    private boolean mcphonemodernui$committingHomeClose;

    @Unique
    private int mcphonemodernui$bypassCloseAnimDepth;

    @Unique
    private static int mcphonemodernui$outerScissorDepth;

    @Unique
    private boolean mcphonemodernui$canUseQuickCenter() {
        return ModernUiHostConfig.isHostAeroEnabled()
                && !this.hudMode
                && !this.changelogPopup
                && !this.fullscreenReading()
                && this.metrics != null;
    }

    @Unique
    private void mcphonemodernui$commitPendingHomeClose() {
        if (!mcphonemodernui$closingToHome) return;
        mcphonemodernui$closingToHome = false;
        mcphonemodernui$motion().finishAppClose();
        if (this.mode != null && this.mode != PhoneScreen.Mode.MAIN) {
            mcphonemodernui$committingHomeClose = true;
            try {
                this.navigateTo(PhoneScreen.Mode.MAIN);
            } finally {
                mcphonemodernui$committingHomeClose = false;
            }
        }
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
            method = "leaveFailedAddon()V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$enterFailedAddonLeave(CallbackInfo ci) {
        mcphonemodernui$bypassCloseAnimDepth++;
    }

    @Inject(
            method = "leaveFailedAddon()V",
            at = @At("RETURN"),
            require = 0
    )
    private void mcphonemodernui$exitFailedAddonLeave(CallbackInfo ci) {
        mcphonemodernui$bypassCloseAnimDepth = Math.max(0, mcphonemodernui$bypassCloseAnimDepth - 1);
    }

    /**
     * 拦截「从应用退出回主屏」的瞬时切换：先启动实时窗口缩回图标动效（约 230ms），
     * 在缩回期间保留当前应用画面并在其下方渲染真实桌面，动画抵达图标位置时自动提交真正的 {@code MAIN} 切换。
     */
    @Inject(
            method = "navigateTo(Lcom/november/mcphone/core/client/PhoneScreen$Mode;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$interceptCloseToHome(PhoneScreen.Mode target, CallbackInfo ci) {
        if (PhoneMotionController.hostHasNativeAppTransitions()
                || mcphonemodernui$committingHomeClose
                || mcphonemodernui$bypassCloseAnimDepth > 0) {
            return;
        }
        if (target == PhoneScreen.Mode.MAIN && this.mode != null && this.mode != PhoneScreen.Mode.MAIN) {
            if (mcphonemodernui$closingToHome) {
                ci.cancel();
                return;
            }
            if (mcphonemodernui$canUseQuickCenter()
                    && ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()) {
                int statusH = PhoneTheme.STATUS_BAR_HEIGHT;
                int navH = this.metrics.bottomNavHeight();
                int contentLeft = this.phoneLeft;
                int contentTop = this.phoneTop + statusH;
                int contentW = this.metrics.contentWidth();
                int contentH = Math.max(1, this.metrics.screenH() - statusH - navH);
                if (mcphonemodernui$motion().beginAppClose(contentLeft, contentTop, contentW, contentH)) {
                    mcphonemodernui$closingToHome = true;
                    ci.cancel();
                    return;
                }
            }
        } else if (target != PhoneScreen.Mode.MAIN && mcphonemodernui$closingToHome) {
            mcphonemodernui$closingToHome = false;
            mcphonemodernui$motion().cancelAppClose();
        }
    }

    @Inject(
            method = "drawPhone(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/core/client/PhoneChassis;drawStatusBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IILcom/november/mcphone/core/client/DeviceMetrics;Z)V",
                    shift = At.Shift.AFTER
            ),
            require = 0
    )
    private void mcphonemodernui$beginPageMotion(GuiGraphicsExtractor g, int rawMouseX, int rawMouseY,
                                                 float partialTick, CallbackInfo ci) {
        mcphonemodernui$pageTransformPushed = false;
        mcphonemodernui$pageScissorPushed = false;
        PhoneMotionController.setActiveTabCounterTx(0f);

        if (!mcphonemodernui$canUseQuickCenter()) {
            mcphonemodernui$commitPendingHomeClose();
            mcphonemodernui$motion().reset();
            return;
        }
        PhoneMotionController.updatePointer(unscaledX(rawMouseX), unscaledY(rawMouseY));
        int statusH = PhoneTheme.STATUS_BAR_HEIGHT;
        int navH = this.metrics.bottomNavHeight();
        int contentLeft = this.phoneLeft;
        int contentTop = this.phoneTop + statusH;
        int contentW = this.metrics.contentWidth();
        int contentH = Math.max(1, this.metrics.screenH() - statusH - navH);

        PhoneMotionController.Transform t;
        if (mcphonemodernui$closingToHome) {
            if (this.mode == null || this.mode == PhoneScreen.Mode.MAIN) {
                mcphonemodernui$closingToHome = false;
                mcphonemodernui$motion().finishAppClose();
                t = PhoneMotionController.Transform.IDENTITY;
            } else {
                t = mcphonemodernui$motion().stepAppClose(contentLeft, contentTop, contentW, contentH);
                if (!mcphonemodernui$motion().isClosingApp()) {
                    // 缩回动效完成：立即切换回真实主屏，紧接着的 switch (mode) 直接渲染清晰桌面
                    mcphonemodernui$commitPendingHomeClose();
                    return;
                }
            }
        } else {
            String modeName = this.mode == null ? null : this.mode.name();
            t = mcphonemodernui$motion().stepPageTransition(
                    modeName, this.inHomeFolder(),
                    contentLeft, contentTop, contentW, contentH);
        }

        if (t.isIdentity()) {
            return;
        }

        // 1. 打开/关闭 App 阶段，先在内容区底层渲染真实桌面（带景深微退/浮回与压暗遮罩）
        if (t.needsDesktopBackdrop()) {
            mcphonemodernui$renderDesktopBackdrop(g, partialTick,
                    contentLeft, contentTop, contentW, contentH,
                    t.desktopBackdropScale(), t.desktopDimAlpha());
        }

        // 2. 必须先按未施加页面动效前的手机虚拟屏幕坐标压入裁剪框，再施加空间缩放/位移变换，
        //    确保放大展开、缩回图标及任意子页切换都严格限制在虚拟屏幕内容区内。
        if (t.hasClip()) {
            PhoneMotionController.ClipRect clip = t.clip();
            GuiUtil.enableScissor(g, clip.left(), clip.top(), clip.right(), clip.bottom());
            mcphonemodernui$pageScissorPushed = true;
            mcphonemodernui$outerScissorDepth++;

            float surfaceAlpha = t.windowSurfaceAlpha();
            if (surfaceAlpha > 0.01f) {
                mcphonemodernui$drawTransitionWindowCard(g, clip, surfaceAlpha);
            }
        }

        ModernUiPlatform.pushTransform(g, t.tx(), t.ty(), t.pivotX(), t.pivotY(), t.scale(), t.scale());
        mcphonemodernui$pageTransformPushed = true;

        // 3. 底部导航同级切换时通知 ChatNavigationBarMixin 原地锚定底栏，仅让上方内容按方向轻滑
        if (t.kind() == PhoneMotionController.TransitionKind.TAB_SWITCH) {
            PhoneMotionController.setActiveTabCounterTx(-t.tx());
        }
    }

    @Unique
    private void mcphonemodernui$renderDesktopBackdrop(GuiGraphicsExtractor g, float partialTick,
                                                       int contentLeft, int contentTop, int contentW, int contentH,
                                                       float desktopScale, float dimAlpha) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null || this.homeGrid == null || this.metrics == null) {
            return;
        }
        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;
        float cx = contentLeft + contentW * 0.5f;
        float cy = contentTop + contentH * 0.5f;

        GuiUtil.enableScissor(g, contentLeft, contentTop, contentRight, contentBottom);
        mcphonemodernui$outerScissorDepth++;
        try {
            ModernUiPlatform.withTransform(g, 0f, 0f, cx, cy, desktopScale, desktopScale, () ->
                    this.homeGrid.render(g, this.phoneLeft, this.phoneTop, this.metrics,
                            mc.font, this.nowMs, -10_000, -10_000, partialTick));
            int dimA = Math.max(0, Math.min(255, Math.round(dimAlpha * 255f)));
            if (dimA > 0) {
                g.fill(contentLeft, contentTop, contentRight, contentBottom, (dimA << 24) | 0x080C14);
            }
        } finally {
            mcphonemodernui$outerScissorDepth = Math.max(0, mcphonemodernui$outerScissorDepth - 1);
            try {
                GuiUtil.disableScissor(g);
            } catch (IllegalStateException ignored) {
                // 保持裁剪栈健壮
            }
        }
    }

    /** 为展开/缩回中的 App 窗口绘制轻盈毛玻璃底托与微光描边，避免半透明页面在缩放时透出底下桌面图标。 */
    @Unique
    private static void mcphonemodernui$drawTransitionWindowCard(GuiGraphicsExtractor g,
                                                                 PhoneMotionController.ClipRect clip,
                                                                 float surfaceAlpha) {
        AeroPalette palette = ModernUiThemeRegistry.active().palette();
        int fillA = Math.max(0, Math.min(242, Math.round(surfaceAlpha * 232f)));
        int fillColor = (fillA << 24) | (palette.backdropTop() & 0x00FFFFFF);
        g.fill(clip.left(), clip.top(), clip.right(), clip.bottom(), fillColor);

        int rimA = Math.max(0, Math.min(180, Math.round(surfaceAlpha * 125f)));
        if (rimA > 4 && clip.right() - clip.left() > 2 && clip.bottom() - clip.top() > 2) {
            int rimColor = (rimA << 24) | (palette.borderInner() & 0x00FFFFFF);
            g.fill(clip.left(), clip.top(), clip.right(), clip.top() + 1, rimColor);
            g.fill(clip.left(), clip.bottom() - 1, clip.right(), clip.bottom(), rimColor);
            g.fill(clip.left(), clip.top() + 1, clip.left() + 1, clip.bottom() - 1, rimColor);
            g.fill(clip.right() - 1, clip.top() + 1, clip.right(), clip.bottom() - 1, rimColor);
        }
    }

    @Unique
    private void mcphonemodernui$popPageMotion(GuiGraphicsExtractor g) {
        PhoneMotionController.setActiveTabCounterTx(0f);
        if (mcphonemodernui$pageTransformPushed) {
            ModernUiPlatform.popTransform(g);
            mcphonemodernui$pageTransformPushed = false;
        }
        if (mcphonemodernui$pageScissorPushed) {
            mcphonemodernui$pageScissorPushed = false;
            mcphonemodernui$outerScissorDepth = Math.max(0, mcphonemodernui$outerScissorDepth - 1);
            try {
                GuiUtil.disableScissor(g);
            } catch (IllegalStateException ignored) {
                // 防止外部代码在极少数旧版本上已清空裁剪栈时引发 underflow
            }
        }
    }

    /**
     * MCphone 的 {@code renderAddonPage} 在 {@code finally} 中调用 {@code healLeakedScissor} 兜底清理
     * 未关闭的裁剪栈；当本 Mixin 在外层合法压入了页面转场裁剪框时，需暂停该自动清空，
     * 避免误判附属页面泄漏并提前弹空本帧转场裁剪框导致 {@code Scissor stack underflow}。
     */
    @Inject(
            method = "healLeakedScissor(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/november/mcphone/api/client/ui/IPhonePage;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void mcphonemodernui$guardOuterPageScissor(GuiGraphicsExtractor g, IPhonePage page,
                                                              CallbackInfo ci) {
        if (mcphonemodernui$outerScissorDepth > 0) {
            ci.cancel();
        }
    }

    @Inject(
            method = "drawPhone(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/core/client/PhoneChassis;drawNavBar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IILcom/november/mcphone/core/client/DeviceMetrics;IIZ)V"
            ),
            require = 0
    )
    private void mcphonemodernui$endPageMotion(GuiGraphicsExtractor g, int rawMouseX, int rawMouseY,
                                               float partialTick, CallbackInfo ci) {
        mcphonemodernui$popPageMotion(g);
    }

    @Inject(
            method = "drawPhone(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V",
            at = @At("RETURN"),
            require = 0
    )
    private void mcphonemodernui$ensurePageMotionPopped(GuiGraphicsExtractor g, int rawMouseX, int rawMouseY,
                                                        float partialTick, CallbackInfo ci) {
        mcphonemodernui$popPageMotion(g);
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
            if (mcphonemodernui$quickCenter().isActive()) {
                mcphonemodernui$quickCenter().resetImmediate();
            }
            return;
        }
        if (!mcphonemodernui$quickCenter().isActive()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.font == null) return;
        int mx = (int) Math.round(unscaledX(rawMouseX));
        int my = (int) Math.round(unscaledY(rawMouseY));
        mcphonemodernui$quickCenter().render(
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
        // 正在缩回图标期间若玩家立即发起新点击，马上落位回主屏使点击零延迟命中桌面
        if (mcphonemodernui$closingToHome) {
            mcphonemodernui$commitPendingHomeClose();
        }
        if (!mcphonemodernui$canUseQuickCenter()) return;
        mcphonemodernui$quickCenter().updateBounds(
                this.phoneLeft, this.phoneTop, this.metrics.screenW(), this.metrics.screenH());
        double mx = unscaledX(rawX);
        double my = unscaledY(rawY);
        int button = ModernUiPlatform.toPageMouseButton(nativeButton);
        if (button == 0) {
            PhoneMotionController.setPointerDown(true, mx, my);
        }
        if (mcphonemodernui$quickCenter().mouseClicked(mx, my, button,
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
        if (mcphonemodernui$closingToHome) {
            // 刚点完返回/Home 键未松手时的微幅移动不要干扰缩回动画或透传给正在关闭的页面
            cir.setReturnValue(true);
            return;
        }
        if (!mcphonemodernui$canUseQuickCenter() || !mcphonemodernui$quickCenter().isActive()) return;
        mcphonemodernui$quickCenter().updateBounds(
                this.phoneLeft, this.phoneTop, this.metrics.screenW(), this.metrics.screenH());
        double mx = unscaledX(rawX);
        double my = unscaledY(rawY);
        int button = ModernUiPlatform.toPageMouseButton(nativeButton);
        if (mcphonemodernui$quickCenter().mouseDragged(mx, my, button)) {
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
        double mx = this.metrics != null ? unscaledX(rawX) : -10000d;
        double my = this.metrics != null ? unscaledY(rawY) : -10000d;
        int button = ModernUiPlatform.toPageMouseButton(nativeButton);
        if (button == 0) {
            PhoneMotionController.setPointerDown(false, mx, my);
        }
        if (mcphonemodernui$closingToHome) {
            // 点完 Home/返回键后松开鼠标左键不应中断缩回动效，也不再派发给正在退出的应用
            cir.setReturnValue(true);
            return;
        }
        if (!mcphonemodernui$canUseQuickCenter() || !mcphonemodernui$quickCenter().isActive()) return;
        mcphonemodernui$quickCenter().updateBounds(
                this.phoneLeft, this.phoneTop, this.metrics.screenW(), this.metrics.screenH());
        if (mcphonemodernui$quickCenter().mouseReleased(mx, my, button)) {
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
        if (mcphonemodernui$closingToHome) {
            mcphonemodernui$commitPendingHomeClose();
        }
        if (!mcphonemodernui$canUseQuickCenter()) return;
        if (mcphonemodernui$quickCenter().mouseScrolled()) {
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
        if (mcphonemodernui$closingToHome) {
            mcphonemodernui$commitPendingHomeClose();
        }
        if (!mcphonemodernui$canUseQuickCenter()) return;
        if (mcphonemodernui$quickCenter().keyPressed(keyCode, scanCode)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(
            method = "removed()V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$onRemoved(CallbackInfo ci) {
        // 关机/被顶掉前若仍在缩回中，先提交回 MAIN 确保会话记录为主屏而非已退出的应用
        mcphonemodernui$commitPendingHomeClose();
        mcphonemodernui$quickCenter().resetImmediate();
        mcphonemodernui$motion().reset();
        mcphonemodernui$outerScissorDepth = 0;
        PhoneMotionController.clearPointerState();
    }
}

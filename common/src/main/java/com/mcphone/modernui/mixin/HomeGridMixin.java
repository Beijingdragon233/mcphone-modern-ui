package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.HomeGrid;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管 MCphone 桌面与文件夹缩略图的 App 图标与文件夹底板渲染，应用当前选择的现代化图标样式
 * 与悬停浮起/按压回弹物理弹簧动效（兼容 MCphone 1.12.x 与 1.13.0+，全部使用 {@code require = 0} 零侵入守卫）。
 */
@Mixin(value = HomeGrid.class, remap = false)
public abstract class HomeGridMixin {

    @Unique
    private double mcphonemodernui$localMouseX = -10000d;

    @Unique
    private double mcphonemodernui$localMouseY = -10000d;

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILcom/november/mcphone/core/client/DeviceMetrics;Lnet/minecraft/client/gui/Font;JDDF)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$beginHomeGridFrame(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                                    DeviceMetrics metrics, Font font, long nowMs,
                                                    double localMouseX, double localMouseY, float partialTick,
                                                    CallbackInfo ci) {
        this.mcphonemodernui$localMouseX = localMouseX;
        this.mcphonemodernui$localMouseY = localMouseY;
        PhoneMotionController.beginIconFrame();
    }

    /**
     * MCphone 1.13.0+ 转场背景静态桌面绘制前清除悬停坐标，避免动画背景里残留上帧悬停放大。
     */
    @Inject(
            method = "renderStaticPage",
            at = @At("HEAD"),
            remap = false,
            require = 0
    )
    private void mcphonemodernui$resetHoverForStaticPage(GuiGraphicsExtractor g, int left, int top,
                                                         DeviceMetrics device, Font font, float tick,
                                                         String hiddenId, float labelOpacity, CallbackInfo ci) {
        this.mcphonemodernui$localMouseX = -10000d;
        this.mcphonemodernui$localMouseY = -10000d;
    }

    /** MCphone 1.12.x 桌面 App 图标渲染接管。 */
    @Redirect(
            method = "drawEntry(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/november/mcphone/core/client/home/HomeArrangement$Entry;III)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/api/client/app/IPhoneApp;renderIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIF)V"
            ),
            require = 0
    )
    private void mcphonemodernui$renderStyledEntryIcon(IPhoneApp app, GuiGraphicsExtractor g,
                                                       int x, int y, int size, float partialTick) {
        mcphonemodernui$renderAnimatedDesktopIcon(app, g, x, y, size, partialTick, 1.0f);
    }

    /** MCphone 1.13.0+ 桌面 App 图标渲染接管（含悬停浮起/按压弹簧动效，兼容 Fabric Intermediary 重映射）。 */
    @Redirect(
            method = "drawEntry",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/core/client/GuiUtil;drawAppIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/november/mcphone/api/client/app/IPhoneApp;IIIFF)V"
            ),
            require = 0
    )
    private void mcphonemodernui$renderStyledEntryIconV13(GuiGraphicsExtractor g, IPhoneApp app,
                                                          int x, int y, int size, float partialTick, float opacity) {
        mcphonemodernui$renderAnimatedDesktopIcon(app, g, x, y, size, partialTick, opacity);
    }

    @Unique
    private void mcphonemodernui$renderAnimatedDesktopIcon(IPhoneApp app, GuiGraphicsExtractor g,
                                                           int x, int y, int size, float partialTick, float opacity) {
        boolean hovered = mcphonemodernui$isIconHovered(x, y, size);
        boolean pressed = hovered && PhoneMotionController.isPointerDown();
        if (hovered) {
            PhoneMotionController.recordHoveredIcon(x, y, size, true);
        }
        if (pressed) {
            PhoneMotionController.recordLaunchOriginRect(x, y, size, true);
        }
        String key = (app != null && app.getId() != null) ? ("home:" + app.getId()) : ("home@" + x + ":" + y);
        float scale = PhoneMotionController.updateIconScale(key, hovered, pressed);
        float liftY = PhoneMotionController.iconLiftY(scale);
        ModernUiPlatform.withTransform(g, 0f, liftY, x + size * 0.5f, y + size * 0.5f, scale, scale, () ->
                ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick, opacity));
    }

    /** MCphone 1.12.x 文件夹 2×2 缩略成员图标接管（1.13.0+ 走 GuiUtil.drawAppIcon，由 GuiUtilMixin 统一接管）。 */
    @Redirect(
            method = "drawFolderMembers(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;IIIF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/api/client/app/IPhoneApp;renderIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIF)V"
            ),
            require = 0
    )
    private void mcphonemodernui$renderStyledFolderPreviewIcon(IPhoneApp app, GuiGraphicsExtractor g,
                                                               int x, int y, int size, float partialTick) {
        ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick);
    }

    @Unique
    private boolean mcphonemodernui$isIconHovered(int x, int y, int size) {
        return mcphonemodernui$localMouseX >= x - 2 && mcphonemodernui$localMouseX < x + size + 2
                && mcphonemodernui$localMouseY >= y - 2 && mcphonemodernui$localMouseY < y + size + 2;
    }
}

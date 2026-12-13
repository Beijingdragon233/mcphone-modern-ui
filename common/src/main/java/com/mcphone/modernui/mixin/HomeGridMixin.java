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
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 接管 MCphone 桌面与文件夹缩略图的 App 图标与文件夹底板渲染，应用当前选择的现代化图标样式
 * 与悬停浮起/按压回弹物理弹簧动效（全部使用 {@code require = 0} 零侵入守卫）。
 */
@Mixin(value = HomeGrid.class, remap = false)
public abstract class HomeGridMixin {

    @Unique
    private double mcphonemodernui$localMouseX = -10000d;

    @Unique
    private double mcphonemodernui$localMouseY = -10000d;

    @Shadow
    private void drawFolderMembers(GuiGraphicsExtractor g, List<String> members, int x, int y, int size, float opacity) {
        throw new AssertionError();
    }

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
                ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick));
    }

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

    @Inject(
            method = "drawFolderImage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;IIIF)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$drawStyledFolderPlate(GuiGraphicsExtractor g, List<String> members,
                                                       int x, int y, int size, float opacity,
                                                       CallbackInfo ci) {
        boolean hovered = opacity >= 0.99f && mcphonemodernui$isIconHovered(x, y, size);
        boolean pressed = hovered && PhoneMotionController.isPointerDown();
        if (hovered) {
            PhoneMotionController.recordHoveredIcon(x, y, size, true);
        }
        if (pressed) {
            PhoneMotionController.recordLaunchOriginRect(x, y, size, true);
        }
        String key = "folder:" + (members == null || members.isEmpty() ? (x + ":" + y) : members.get(0));
        float scale = PhoneMotionController.updateIconScale(key, hovered, pressed);
        float liftY = PhoneMotionController.iconLiftY(scale);
        if (ModernAppIconRenderer.isModernFolderPlateActive()) {
            ModernUiPlatform.withTransform(g, 0f, liftY, x + size * 0.5f, y + size * 0.5f, scale, scale, () -> {
                ModernAppIconRenderer.drawModernFolderPlate(g, x, y, size, opacity);
                this.drawFolderMembers(g, members, x, y, size, opacity);
            });
            ci.cancel();
        }
    }

    @Unique
    private boolean mcphonemodernui$isIconHovered(int x, int y, int size) {
        return mcphonemodernui$localMouseX >= x - 2 && mcphonemodernui$localMouseX < x + size + 2
                && mcphonemodernui$localMouseY >= y - 2 && mcphonemodernui$localMouseY < y + size + 2;
    }
}

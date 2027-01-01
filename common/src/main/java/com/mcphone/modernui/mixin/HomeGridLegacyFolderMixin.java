package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.HomeGrid;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 仅用于 MCphone 1.12.x 的旧版 6 参 {@code HomeGrid.drawFolderImage} 底板接管；
 * 在 MCphone 1.13.0+（已升级为 7 参 {@code drawFolderImage(..., hiddenId)} 且上游移除 6 参 {@code drawFolderMembers}）
 * 上由 {@link ModernUiMixinPlugin} 自动跳过，避免 {@code @Shadow} 失配。
 */
@Mixin(value = HomeGrid.class, remap = false)
public abstract class HomeGridLegacyFolderMixin {

    @Unique
    private double mcphonemodernui$legacyMouseX = -10000d;

    @Unique
    private double mcphonemodernui$legacyMouseY = -10000d;

    @Shadow
    private void drawFolderMembers(GuiGraphicsExtractor g, List<String> members, int x, int y, int size, float opacity) {
        throw new AssertionError();
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILcom/november/mcphone/core/client/DeviceMetrics;Lnet/minecraft/client/gui/Font;JDDF)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$captureLegacyMouse(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                                    DeviceMetrics metrics, Font font, long nowMs,
                                                    double localMouseX, double localMouseY, float partialTick,
                                                    CallbackInfo ci) {
        this.mcphonemodernui$legacyMouseX = localMouseX;
        this.mcphonemodernui$legacyMouseY = localMouseY;
    }

    @Inject(
            method = "drawFolderImage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;IIIF)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$drawLegacyStyledFolderPlate(GuiGraphicsExtractor g, List<String> members,
                                                             int x, int y, int size, float opacity,
                                                             CallbackInfo ci) {
        boolean hovered = opacity >= 0.99f
                && mcphonemodernui$legacyMouseX >= x - 2 && mcphonemodernui$legacyMouseX < x + size + 2
                && mcphonemodernui$legacyMouseY >= y - 2 && mcphonemodernui$legacyMouseY < y + size + 2;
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
}

package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.HomeGrid;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 仅在 MCphone 1.13.0+（存在 {@code FolderPanel} 且 {@code HomeGrid.drawFolderImage} 升级为 7 参）
 * 时由 {@link ModernUiMixinPlugin} 启用，负责替换桌面文件夹底板贴图并施加整体悬停/按压弹簧变换；
 * 同时声明当前平台图形类型与 Fabric Intermediary（{@code class_332}）描述符，确保全版本零失配。
 */
@Mixin(value = HomeGrid.class, remap = false)
public abstract class HomeGridV13FolderMixin {

    @Unique
    private double mcphonemodernui$v13MouseX = -10000d;

    @Unique
    private double mcphonemodernui$v13MouseY = -10000d;

    @Unique
    private boolean mcphonemodernui$folderTransformPushed;

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILcom/november/mcphone/core/client/DeviceMetrics;Lnet/minecraft/client/gui/Font;JDDF)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$captureV13Mouse(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                                 DeviceMetrics metrics, Font font, long nowMs,
                                                 double localMouseX, double localMouseY, float partialTick,
                                                 CallbackInfo ci) {
        this.mcphonemodernui$v13MouseX = localMouseX;
        this.mcphonemodernui$v13MouseY = localMouseY;
    }

    @Inject(
            method = "renderStaticPage",
            at = @At("HEAD"),
            remap = false,
            require = 0
    )
    private void mcphonemodernui$resetV13MouseForStaticPage(GuiGraphicsExtractor g, int left, int top,
                                                            DeviceMetrics device, Font font, float tick,
                                                            String hiddenId, float labelOpacity, CallbackInfo ci) {
        this.mcphonemodernui$v13MouseX = -10000d;
        this.mcphonemodernui$v13MouseY = -10000d;
    }

    /** MCphone 1.13.0+ 桌面文件夹整体悬停/按压弹簧变换起始点（零 @Shadow，保留原版 drawFolderMembers 与 hiddenId）。 */
    @Inject(
            method = {
                    "drawFolderImage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;IIIFLjava/lang/String;)V",
                    "drawFolderImage(Lnet/minecraft/class_332;Ljava/util/List;IIIFLjava/lang/String;)V"
            },
            at = @At("HEAD"),
            remap = false,
            require = 0
    )
    private void mcphonemodernui$beginStyledFolderPlateV13(GuiGraphicsExtractor g, List<String> members,
                                                           int x, int y, int size, float opacity, String hiddenId,
                                                           CallbackInfo ci) {
        this.mcphonemodernui$folderTransformPushed = false;
        if (!ModernAppIconRenderer.isModernFolderPlateActive()
                || opacity < 0.99f
                || members == null
                || members.isEmpty()) {
            return;
        }
        boolean hovered = mcphonemodernui$v13MouseX >= x - 2 && mcphonemodernui$v13MouseX < x + size + 2
                && mcphonemodernui$v13MouseY >= y - 2 && mcphonemodernui$v13MouseY < y + size + 2;
        boolean pressed = hovered && PhoneMotionController.isPointerDown();
        if (hovered) {
            PhoneMotionController.recordHoveredIcon(x, y, size, true);
        }
        if (pressed) {
            PhoneMotionController.recordLaunchOriginRect(x, y, size, true);
        }
        String key = "folder:" + members.get(0);
        float scale = PhoneMotionController.updateIconScale(key, hovered, pressed);
        float liftY = PhoneMotionController.iconLiftY(scale);
        if (Math.abs(liftY) >= 0.01f || Math.abs(scale - 1f) >= 0.001f) {
            ModernUiPlatform.pushTransform(g, 0f, liftY, x + size * 0.5f, y + size * 0.5f, scale, scale);
            this.mcphonemodernui$folderTransformPushed = true;
        }
    }

    /** MCphone 1.13.0+ 桌面文件夹底板贴图替换为现代化圆角磨砂底板（仅 7 参 drawFolderImage 调用 9 参 drawTexture）。 */
    @Redirect(
            method = "drawFolderImage",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/core/client/GuiUtil;drawTexture(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;IIIIIIF)V"
            ),
            require = 0
    )
    private void mcphonemodernui$drawStyledFolderPlateV13(GuiGraphicsExtractor g, Identifier tex,
                                                          int x, int y, int w, int h,
                                                          int texW, int texH, float opacity) {
        if (ModernAppIconRenderer.isModernFolderPlateActive()) {
            ModernAppIconRenderer.drawModernFolderPlate(g, x, y, w, opacity);
            return;
        }
        ModernAppIconRenderer.invokeHostDrawTexture(g, tex, x, y, w, h, texW, texH, opacity);
    }

    /** MCphone 1.13.0+ 桌面文件夹悬停/按压变换收尾。 */
    @Inject(
            method = {
                    "drawFolderImage(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/List;IIIFLjava/lang/String;)V",
                    "drawFolderImage(Lnet/minecraft/class_332;Ljava/util/List;IIIFLjava/lang/String;)V"
            },
            at = @At("RETURN"),
            remap = false,
            require = 0
    )
    private void mcphonemodernui$endStyledFolderPlateV13(GuiGraphicsExtractor g, List<String> members,
                                                         int x, int y, int size, float opacity, String hiddenId,
                                                         CallbackInfo ci) {
        if (this.mcphonemodernui$folderTransformPushed) {
            this.mcphonemodernui$folderTransformPushed = false;
            ModernUiPlatform.popTransform(g);
        }
    }
}

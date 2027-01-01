package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.app.IPhoneApp;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管 MCphone 1.13.0+ 展开文件夹面板（{@code FolderPanel}）内的 App 图标渲染与悬停/按压物理弹簧动效，
 * 仅由 {@link ModernUiMixinPlugin} 在宿主存在 {@code FolderPanel} 类时启用（{@code require = 0}）。
 */
@Mixin(targets = "com.november.mcphone.core.client.home.FolderPanel", remap = false)
public abstract class FolderPanelMixin {

    @Unique
    private boolean mcphonemodernui$tileHovered;

    @Inject(
            method = "drawTile(Ljava/lang/String;IIZFF)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$captureTileHover(String id, int x, int y, boolean hovered,
                                                  float opacity, float caption, CallbackInfo ci) {
        this.mcphonemodernui$tileHovered = hovered && opacity >= 0.99f;
        PhoneMotionController.beginIconFrame();
    }

    @Redirect(
            method = "drawTile(Ljava/lang/String;IIZFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/core/client/GuiUtil;drawAppIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/november/mcphone/api/client/app/IPhoneApp;IIIFF)V"
            ),
            require = 0
    )
    private void mcphonemodernui$renderStyledFolderTileIcon(GuiGraphicsExtractor g, IPhoneApp app,
                                                            int x, int y, int size, float tick, float opacity) {
        if (opacity < 0.99f) {
            // 文件夹展开/收起过渡期间不叠加悬停弹簧，直接带透明度渲染现代图标
            ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, tick, opacity);
            return;
        }
        boolean hovered = this.mcphonemodernui$tileHovered;
        boolean pressed = hovered && PhoneMotionController.isPointerDown();
        if (hovered) {
            PhoneMotionController.recordHoveredIcon(x, y, size, false);
        }
        if (pressed) {
            PhoneMotionController.recordLaunchOriginRect(x, y, size, false);
        }
        String key = (app != null && app.getId() != null) ? ("ftile:" + app.getId()) : ("ftile@" + x + ":" + y);
        float scale = PhoneMotionController.updateIconScale(key, hovered, pressed);
        float liftY = PhoneMotionController.iconLiftY(scale);
        ModernUiPlatform.withTransform(g, 0f, liftY, x + size * 0.5f, y + size * 0.5f, scale, scale, () ->
                ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, tick, opacity));
    }
}

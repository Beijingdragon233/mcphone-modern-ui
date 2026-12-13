package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.home.HomeFolderView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管 MCphone 展开文件夹内 App 图标渲染，保持与桌面一致的图标风格与悬停/按压弹簧动效（{@code require = 0}）。
 */
@Mixin(value = HomeFolderView.class, remap = false)
public abstract class HomeFolderViewMixin {

    @Unique
    private boolean mcphonemodernui$tileHovered;

    @Inject(
            method = "drawTile(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/lang/String;IIZF)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$captureTileHover(GuiGraphicsExtractor g, String id, int x, int y,
                                                  boolean hovered, float partialTick, CallbackInfo ci) {
        this.mcphonemodernui$tileHovered = hovered;
        PhoneMotionController.beginIconFrame();
    }

    @Redirect(
            method = "drawTile(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/lang/String;IIZF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/api/client/app/IPhoneApp;renderIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIF)V"
            ),
            require = 0
    )
    private void mcphonemodernui$renderStyledFolderTileIcon(IPhoneApp app, GuiGraphicsExtractor g,
                                                            int x, int y, int size, float partialTick) {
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
                ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick));
    }
}

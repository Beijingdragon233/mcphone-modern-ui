package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.november.mcphone.api.client.app.IPhoneApp;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 接管 MCphone 桌面拖动图标时的渲染，使其与桌面/文件夹的图标样式及单独原版图标设置保持一致（{@code require = 0}）。
 */
@Mixin(targets = "com.november.mcphone.core.client.HomeDragIcon", remap = false)
public abstract class HomeDragIconMixin {

    @Redirect(
            method = "draw(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/november/mcphone/api/client/app/IPhoneApp;IIIFF)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/november/mcphone/api/client/app/IPhoneApp;renderIcon(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIF)V"
            ),
            require = 0
    )
    private static void mcphonemodernui$renderStyledDragIcon(IPhoneApp app, GuiGraphicsExtractor g,
                                                             int x, int y, int size, float partialTick) {
        ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick);
    }
}

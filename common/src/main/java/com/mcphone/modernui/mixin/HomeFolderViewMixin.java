package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.home.HomeFolderView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * 接管 MCphone 展开文件夹内 App 图标渲染，使文件夹内部与桌面主屏保持同一套图标风格（{@code require = 0}）。
 */
@Mixin(value = HomeFolderView.class, remap = false)
public abstract class HomeFolderViewMixin {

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
        ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick);
    }
}

package com.mcphone.modernui.mixin;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.client.host.AeroHostChromeRenderer;
import com.november.mcphone.core.client.HomeLayout;
import com.november.mcphone.core.client.home.HomeBackdrop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 将 MCphone 桌面文件夹展开面板与重命名条替换为随莫奈主题与实体度联动的现代毛玻璃圆角卡片。
 */
@Mixin(value = HomeBackdrop.class, remap = false)
public abstract class HomeBackdropMixin {

    @Inject(
            method = "drawFrostedPanel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lcom/november/mcphone/core/client/HomeLayout$FolderGrid;)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$drawModernFolderPanel(GuiGraphicsExtractor g, HomeLayout.FolderGrid grid,
                                                       CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        AeroHostChromeRenderer.drawModernFolderPanel(g, grid);
        ci.cancel();
    }

    @Inject(
            method = "drawRenameSurface(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$drawModernRenameSurface(GuiGraphicsExtractor g, int x, int y,
                                                         int width, int height, CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        AeroHostChromeRenderer.drawModernFolderRenameSurface(g, x, y, width, height);
        ci.cancel();
    }
}

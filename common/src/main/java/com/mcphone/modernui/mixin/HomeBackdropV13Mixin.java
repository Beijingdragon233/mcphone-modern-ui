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
 * 仅在 MCphone 1.13.0+（存在 {@code FolderPanel} 且 {@code HomeBackdrop.drawFrostedPanel} 升级为 3 参带透明度重载）
 * 时由 {@link ModernUiMixinPlugin} 启用；使用无描述符方法名并禁用重映射，兼容混淆版 Fabric Intermediary 与 26.x。
 */
@Mixin(value = HomeBackdrop.class, remap = false)
public abstract class HomeBackdropV13Mixin {

    @Inject(
            method = "drawFrostedPanel",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0
    )
    private void mcphonemodernui$drawModernFolderPanelV13(GuiGraphicsExtractor g, HomeLayout.FolderGrid grid,
                                                          float opacity, CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        AeroHostChromeRenderer.drawModernFolderPanel(g, grid, opacity);
        ci.cancel();
    }
}

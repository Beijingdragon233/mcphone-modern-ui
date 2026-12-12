package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.HomeGrid;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 接管 MCphone 桌面与文件夹缩略图的 App 图标与文件夹底板渲染，应用当前选择的现代化图标样式
 *（全部使用 {@code require = 0} 零侵入守卫，并在选择原版图标时透明放行）。
 */
@Mixin(value = HomeGrid.class, remap = false)
public abstract class HomeGridMixin {

    @Shadow
    private void drawFolderMembers(GuiGraphicsExtractor g, List<String> members, int x, int y, int size, float opacity) {
        throw new AssertionError();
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
        ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, partialTick);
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
        if (ModernAppIconRenderer.drawModernFolderPlate(g, x, y, size, opacity)) {
            this.drawFolderMembers(g, members, x, y, size, opacity);
            ci.cancel();
        }
    }
}

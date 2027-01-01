package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.GuiUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 接管 MCphone 1.13.0+ 统一的 {@code GuiUtil.drawAppIcon} 图标渲染入口（桌面、文件夹缩略图、
 * 拖动幽灵图标、展开文件夹以及原生应用开合转场动画均走此入口；全部 {@code require = 0}）。
 */
@Mixin(value = GuiUtil.class, remap = false)
public abstract class GuiUtilMixin {

    @Inject(
            method = "drawAppIcon",
            at = @At("HEAD"),
            cancellable = true,
            remap = false,
            require = 0
    )
    private static void mcphonemodernui$renderModernAppIcon(GuiGraphicsExtractor g, IPhoneApp app,
                                                            int x, int y, int size, float tick, float opacity,
                                                            CallbackInfo ci) {
        if (app == null || g == null || size <= 0) return;
        if (ModernAppIconRenderer.isBypassingHostDrawAppIcon()) return;
        String appId = app.getId() == null ? null : app.getId().toString();
        if (ModernAppIconRenderer.shouldUseOriginalIcon(appId)) {
            return;
        }
        ModernAppIconRenderer.renderAppIcon(app, g, x, y, size, tick, opacity);
        ci.cancel();
    }
}

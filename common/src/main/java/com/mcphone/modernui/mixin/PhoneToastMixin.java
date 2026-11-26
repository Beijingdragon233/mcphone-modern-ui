package com.mcphone.modernui.mixin;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.client.host.AeroHostChromeRenderer;
import com.november.mcphone.core.client.PhoneToast;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 将 MCphone 右上角消息通知卡片美化为 Material 3 悬浮莫奈圆角卡片（兼顾 Win7 Aero 风格）。
 */
@Mixin(value = PhoneToast.class, remap = false)
public abstract class PhoneToastMixin {

    @Shadow
    @Final
    private UUID avatar;

    @Shadow
    @Final
    private String senderName;

    @Shadow
    private String text;

    @Shadow
    private int count;

    @Inject(
            method = "drawToast(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;J)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$drawModernToast(GuiGraphicsExtractor g, Font font,
                                                 long timeSinceLastVisible, CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        AeroHostChromeRenderer.drawModernToast(g, font, this.avatar, this.senderName, this.text, this.count, 160, 32);
        ci.cancel();
    }
}

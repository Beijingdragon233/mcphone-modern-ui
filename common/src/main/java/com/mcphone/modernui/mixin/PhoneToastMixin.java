package com.mcphone.modernui.mixin;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.client.host.AeroHostChromeRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.core.client.PhoneToast;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * 将 MCphone 右上角消息通知卡片美化为 Material 3 悬浮莫奈圆角卡片，并附带灵动弹簧入场动效。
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

    @Unique
    private final SpringValue mcphonemodernui$enterSpring = SpringValue.spatial(0f);

    @Unique
    private long mcphonemodernui$lastNanos;

    @Unique
    private boolean mcphonemodernui$started;

    @Inject(
            method = "drawToast(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;J)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private void mcphonemodernui$drawModernToast(GuiGraphicsExtractor g, Font font,
                                                 long timeSinceLastVisible, CallbackInfo ci) {
        if (!ModernUiHostConfig.isHostAeroEnabled()) return;
        if (!mcphonemodernui$started) {
            mcphonemodernui$started = true;
            mcphonemodernui$enterSpring.snap(0f);
            mcphonemodernui$enterSpring.setTarget(1f);
            mcphonemodernui$lastNanos = System.nanoTime();
        }
        long now = System.nanoTime();
        float dt = Math.max(0.001f, Math.min(0.05f, (now - mcphonemodernui$lastNanos) / 1_000_000_000f));
        mcphonemodernui$lastNanos = now;
        float p = mcphonemodernui$enterSpring.update(dt);

        if (ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled() && !mcphonemodernui$enterSpring.isSettled()) {
            float ty = -10f * (1f - p);
            float scale = Math.max(0.84f, 0.90f + 0.10f * p);
            ModernUiPlatform.withTransform(g, 0f, ty, 80f, 16f, scale, scale, () ->
                    AeroHostChromeRenderer.drawModernToast(g, font, this.avatar, this.senderName, this.text, this.count, 160, 32));
        } else {
            AeroHostChromeRenderer.drawModernToast(g, font, this.avatar, this.senderName, this.text, this.count, 160, 32);
        }
        ci.cancel();
    }
}

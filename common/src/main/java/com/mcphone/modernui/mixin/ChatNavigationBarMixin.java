package com.mcphone.modernui.mixin;

import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.platform.ModernUiPlatform;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 聊天底部导航栏（聊天 / 联系人 / 发现 / 我）在同级标签切换期间原地锚定不动，
 * 仅让上方页面内容按左右方向顺滑切换，彻底消除切换底栏时导航条跟着整页飞走或缩放的违和感。
 *
 * <p>在 App 打开/关闭缩回阶段（{@code activeTabCounterTx == 0}）不干预，确保整页随窗口一同缩回桌面图标。</p>
 */
@Mixin(targets = "com.november.mcphone.feature.chat.client.ChatNavigationBar", remap = false)
public abstract class ChatNavigationBarMixin {

    @Unique
    private boolean mcphonemodernui$counterPushed;

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILcom/november/mcphone/feature/chat/client/ChatNavigationBar$Page;)V",
            at = @At("HEAD"),
            require = 0
    )
    private void mcphonemodernui$anchorNavBarHead(GuiGraphicsExtractor g, Font font, int x, int y, int w,
                                                  @Coerce Object active, CallbackInfo ci) {
        float counterTx = PhoneMotionController.activeTabCounterTx();
        if (Math.abs(counterTx) > 0.01f) {
            ModernUiPlatform.pushTransform(g, counterTx, 0f, 0f, 0f, 1f, 1f);
            mcphonemodernui$counterPushed = true;
        } else {
            mcphonemodernui$counterPushed = false;
        }
    }

    @Inject(
            method = "render(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILcom/november/mcphone/feature/chat/client/ChatNavigationBar$Page;)V",
            at = @At("RETURN"),
            require = 0
    )
    private void mcphonemodernui$anchorNavBarReturn(GuiGraphicsExtractor g, Font font, int x, int y, int w,
                                                    @Coerce Object active, CallbackInfo ci) {
        if (mcphonemodernui$counterPushed) {
            ModernUiPlatform.popTransform(g);
            mcphonemodernui$counterPushed = false;
        }
    }
}

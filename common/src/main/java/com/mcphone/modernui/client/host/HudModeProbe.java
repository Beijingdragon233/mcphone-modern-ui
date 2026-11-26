package com.mcphone.modernui.client.host;

/**
 * 由 {@code PhoneScreenMixin} 实现的轻量内部接口，用于无反射探测当前是否处于副手 HUD 模式。
 */
public interface HudModeProbe {
    boolean mcphonemodernui$isHudMode();
}

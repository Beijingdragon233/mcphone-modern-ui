package com.mcphone.modernui;

import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import net.fabricmc.api.ClientModInitializer;

/**
 * Fabric 客户端入口，初始化主题注册表与原生背景模糊桥接。
 */
public final class ModernUiFabric implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ModernUiThemeRegistry.ensureInitialized();
        NativeBackdropBlur.ensureRegistered();
    }
}

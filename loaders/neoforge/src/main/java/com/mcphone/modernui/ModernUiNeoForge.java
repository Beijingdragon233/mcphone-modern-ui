package com.mcphone.modernui;

import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge 客户端入口，初始化主题注册表与原生背景模糊桥接。
 */
@Mod(value = ModernUiMod.MODID, dist = Dist.CLIENT)
public final class ModernUiNeoForge {

    public ModernUiNeoForge() {
        ModernUiThemeRegistry.ensureInitialized();
        NativeBackdropBlur.ensureRegistered();
    }
}

package com.mcphone.modernui;

import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge 1.20.1 入口，仅在客户端初始化主题注册表。
 */
@Mod(ModernUiMod.MODID)
public final class ModernUiForge {

    public ModernUiForge() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            ModernUiThemeRegistry.ensureInitialized();
            NativeBackdropBlur.ensureRegistered();
        });
    }
}

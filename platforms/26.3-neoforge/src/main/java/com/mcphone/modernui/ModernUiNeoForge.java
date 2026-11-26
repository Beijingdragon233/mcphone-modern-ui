package com.mcphone.modernui;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * NeoForge 26.3 入口。
 *
 * <p>演示 App 与主题扩展均通过 {@code META-INF/services} 发现，不在构造器内直接加载客户端类。</p>
 */
@Mod(ModernUiMod.MODID)
public final class ModernUiNeoForge {
    public ModernUiNeoForge(IEventBus modEventBus) {
        // Pure client UI library; SPI services are lazily discovered on the client.
    }
}

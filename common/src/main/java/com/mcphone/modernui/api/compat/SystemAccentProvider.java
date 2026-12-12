package com.mcphone.modernui.api.compat;

/**
 * 操作系统动态配色提供者 SPI（Service Provider Interface）。
 *
 * <p>MCphone 现代化UI 本体不包含任何外部进程调用或原生系统探针；如需跟随操作系统强调色与深浅色模式，
 * 可安装独立的可选联动模组（例如 325的神秘妙妙库 {@code lib325}），通过以下任一方式接入：</p>
 * <ul>
 *   <li>在 {@code META-INF/services/com.mcphone.modernui.api.compat.SystemAccentProvider} 中声明实现类；</li>
 *   <li>在模组客户端初始化时调用 {@link SystemAccentBridge#registerProvider(SystemAccentProvider)}。</li>
 * </ul>
 */
@FunctionalInterface
public interface SystemAccentProvider {

    /**
     * 探测当前操作系统强调色与深浅色模式；若当前平台不支持或读取失败，返回
     * {@link SystemAccentData#UNAVAILABLE} 或 {@code null}。
     */
    SystemAccentData detect();

    /** 提供者唯一标识，用于去重与日志排查。 */
    default String id() {
        return getClass().getName();
    }

    /** 优先级（数值越大越优先）。 */
    default int priority() {
        return 0;
    }
}

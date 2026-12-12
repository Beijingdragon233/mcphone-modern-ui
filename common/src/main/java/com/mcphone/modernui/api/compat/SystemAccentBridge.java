package com.mcphone.modernui.api.compat;

import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.api.theme.VisualStyle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 操作系统动态配色桥（纯 Java SPI 宿主，零外部进程调用）。
 *
 * <p>本类自身不执行任何系统命令或本地探针；实际的操作系统配色读取由独立的可选联动模组
 * （如 325的神秘妙妙库 {@code lib325}）通过 {@link SystemAccentProvider} SPI 提供。
 * 未安装可选联动模组时，所有方法均安全返回 {@link SystemAccentData#UNAVAILABLE} / {@code false}。</p>
 */
public final class SystemAccentBridge {

    public static final String SYSTEM_THEME_ID = "system_accent";

    private static final List<SystemAccentProvider> REGISTERED_PROVIDERS = new CopyOnWriteArrayList<>();
    private static volatile List<SystemAccentProvider> serviceLoaderProviders;
    private static volatile SystemAccentData cached;

    private SystemAccentBridge() {}

    /**
     * 编程式注册系统配色提供者（适合可选联动模组在客户端入口显式注册）。
     *
     * <p>若已有相同 {@link SystemAccentProvider#id()} 的提供者，将替换为最新实例。</p>
     */
    public static void registerProvider(SystemAccentProvider provider) {
        Objects.requireNonNull(provider, "provider");
        String id = provider.id();
        REGISTERED_PROVIDERS.removeIf(existing -> existing == provider
                || (id != null && !id.isEmpty() && id.equals(existing.id())));
        REGISTERED_PROVIDERS.add(provider);
        cached = null;
    }

    /** 注销已注册的系统配色提供者（用于测试或热卸载）。 */
    public static boolean unregisterProvider(SystemAccentProvider provider) {
        if (provider == null) return false;
        boolean removed = REGISTERED_PROVIDERS.remove(provider);
        if (removed) {
            cached = null;
        }
        return removed;
    }

    /** 当前是否已检测到至少一个可用的 {@link SystemAccentProvider} 扩展提供者。 */
    public static boolean hasProvider() {
        return !collectProviders().isEmpty();
    }

    /** 获取已缓存的系统配色快照（首次调用自动探测）。 */
    public static SystemAccentData currentData() {
        SystemAccentData snap = cached;
        if (snap == null) {
            snap = refresh();
        }
        return snap;
    }

    /** 通过已注册的 {@link SystemAccentProvider} 重新读取系统配色，并更新 {@value #SYSTEM_THEME_ID} 主题。 */
    public static SystemAccentData refresh() {
        SystemAccentData detected = detectFromProviders();
        cached = detected;
        if (detected.available()) {
            ModernUiThemeRegistry.registerOrReplace(buildSystemTheme(detected));
        }
        return detected;
    }

    /**
     * 在后台守护线程异步刷新系统配色（避免阻塞渲染帧）。
     *
     * <p>若未安装任何 {@link SystemAccentProvider} 扩展，则不创建后台线程，直接返回。</p>
     */
    public static void refreshAsync() {
        if (!hasProvider()) {
            cached = SystemAccentData.UNAVAILABLE;
            return;
        }
        Thread t = new Thread(SystemAccentBridge::refresh, "mcphone-modernui-sysaccent");
        t.setDaemon(true);
        t.start();
    }

    /** 根据系统配色快照生成 Material 3 Expressive 主题。 */
    public static ModernUiTheme buildSystemTheme(SystemAccentData data) {
        AeroPalette palette = AeroPalette.fromMaterialSeed(
                SYSTEM_THEME_ID,
                ModernI18n.tr("mcphonemodernui.theme.system_accent", "系统配色 (%s)", data.modeLabel()),
                data.accentColor(),
                data.lightMode()
        );
        return new ModernUiTheme() {
            @Override public String id() { return palette.id(); }
            @Override public String displayName() {
                return ModernI18n.tr("mcphonemodernui.theme.system_accent", "系统配色 (%s)", data.modeLabel());
            }
            @Override public AeroPalette palette() { return palette; }
            @Override public VisualStyle visualStyle() { return VisualStyle.MATERIAL_EXPRESSIVE; }
        };
    }

    /** 刷新并立即切换全局主题为操作系统当前配色；若未安装扩展或读取失败返回 false。 */
    public static boolean applySystemTheme() {
        SystemAccentData data = refresh();
        if (!data.available()) {
            return false;
        }
        ModernUiThemeRegistry.registerOrReplace(buildSystemTheme(data));
        return ModernUiThemeRegistry.setActive(SYSTEM_THEME_ID);
    }

    private static SystemAccentData detectFromProviders() {
        List<SystemAccentProvider> providers = collectProviders();
        for (SystemAccentProvider provider : providers) {
            try {
                SystemAccentData data = provider.detect();
                if (data != null && data.available()) {
                    return data;
                }
            } catch (Throwable ignored) {
                // 单个外部提供者异常不应影响主流程
            }
        }
        return SystemAccentData.UNAVAILABLE;
    }

    private static List<SystemAccentProvider> collectProviders() {
        List<SystemAccentProvider> spi = loadServiceProviders();
        if (REGISTERED_PROVIDERS.isEmpty() && spi.isEmpty()) {
            return List.of();
        }
        Map<String, SystemAccentProvider> merged = new LinkedHashMap<>();
        for (SystemAccentProvider p : spi) {
            if (p != null) {
                merged.put(providerKey(p), p);
            }
        }
        for (SystemAccentProvider p : REGISTERED_PROVIDERS) {
            if (p != null) {
                merged.put(providerKey(p), p);
            }
        }
        List<SystemAccentProvider> sorted = new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingInt(SystemAccentProvider::priority).reversed());
        return sorted;
    }

    private static String providerKey(SystemAccentProvider provider) {
        String id = provider.id();
        return (id != null && !id.isEmpty()) ? id : provider.getClass().getName();
    }

    private static List<SystemAccentProvider> loadServiceProviders() {
        List<SystemAccentProvider> loaded = serviceLoaderProviders;
        if (loaded != null) {
            return loaded;
        }
        List<SystemAccentProvider> discovered = new ArrayList<>();
        try {
            ServiceLoader<SystemAccentProvider> loader = ServiceLoader.load(
                    SystemAccentProvider.class, SystemAccentBridge.class.getClassLoader());
            for (SystemAccentProvider provider : loader) {
                if (provider != null) {
                    discovered.add(provider);
                }
            }
        } catch (Throwable ignored) {
            // 某些模块化加载器环境可能限制 ServiceLoader，此时可由扩展通过 registerProvider 显式接入
        }
        loaded = List.copyOf(discovered);
        serviceLoaderProviders = loaded;
        return loaded;
    }
}

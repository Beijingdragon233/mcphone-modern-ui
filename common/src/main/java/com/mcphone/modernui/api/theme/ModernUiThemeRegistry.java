package com.mcphone.modernui.api.theme;

import com.mcphone.modernui.api.config.ModernUiHostConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * 全局现代化 UI 主题注册表。
 *
 * <p>所有依赖本前置的附属共享同一个激活主题，用户切一次 Win7 玻璃配色，所有附属页面同步生效。</p>
 */
public final class ModernUiThemeRegistry {

    private static final Map<String, ModernUiTheme> THEMES = new LinkedHashMap<>();
    private static final List<Consumer<ModernUiTheme>> LISTENERS = new CopyOnWriteArrayList<>();
    private static volatile boolean initialized;
    private static volatile ModernUiTheme activeTheme;

    private ModernUiThemeRegistry() {}

    public static void ensureInitialized() {
        if (initialized) return;
        synchronized (THEMES) {
            if (initialized) return;
            registerBuiltIn(ModernUiTheme.of(AeroPalette.PIXEL_COBALT, VisualStyle.MATERIAL_EXPRESSIVE));
            registerBuiltIn(ModernUiTheme.of(AeroPalette.GLACIER_LIGHT, VisualStyle.MATERIAL_EXPRESSIVE));
            registerBuiltIn(ModernUiTheme.of(AeroPalette.MONET_SAGE, VisualStyle.MATERIAL_EXPRESSIVE));
            registerBuiltIn(ModernUiTheme.of(AeroPalette.EXPRESSIVE_CORAL, VisualStyle.MATERIAL_EXPRESSIVE));
            registerBuiltIn(ModernUiTheme.of(AeroPalette.AURORA_LAVENDER, VisualStyle.MATERIAL_EXPRESSIVE));
            registerBuiltIn(ModernUiTheme.of(AeroPalette.RETRO_AERO_SKY, VisualStyle.AERO_GLASS));
            activeTheme = THEMES.get(AeroPalette.PIXEL_COBALT.id());

            ServiceLoader<ModernUiThemeProvider> loader = ServiceLoader.load(ModernUiThemeProvider.class);
            for (ModernUiThemeProvider provider : loader) {
                try {
                    List<ModernUiTheme> provided = provider.provideThemes();
                    if (provided != null) {
                        for (ModernUiTheme theme : provided) {
                            if (theme != null && theme.id() != null && !theme.id().isBlank()) {
                                THEMES.putIfAbsent(theme.id(), theme);
                            }
                        }
                    }
                } catch (Throwable ignored) {
                    // 单个外部主题扩展异常不应破坏核心 UI 前置启动
                }
            }
            initialized = true;
        }
        try {
            com.mcphone.modernui.api.compat.ModernUiExternalBridge.refresh();
        } catch (Throwable ignored) {
            // 软联动探测异常不影响核心启动
        }
        try {
            com.mcphone.modernui.api.compat.SystemAccentBridge.refreshAsync();
        } catch (Throwable ignored) {
            // 系统配色异步探测异常不影响核心启动
        }
    }

    private static void registerBuiltIn(ModernUiTheme theme) {
        THEMES.put(theme.id(), theme);
    }

    /** 编程式注册主题；返回 true 表示新注册，false 表示 id 已存在未覆盖。 */
    public static boolean register(ModernUiTheme theme) {
        ensureInitialized();
        Objects.requireNonNull(theme, "theme");
        synchronized (THEMES) {
            if (THEMES.containsKey(theme.id())) return false;
            THEMES.put(theme.id(), theme);
            return true;
        }
    }

    /** 注册或热更新动态主题（用于 Modern UI 联动配色热刷新）。 */
    public static void registerOrReplace(ModernUiTheme theme) {
        ensureInitialized();
        Objects.requireNonNull(theme, "theme");
        boolean notify;
        synchronized (THEMES) {
            THEMES.put(theme.id(), theme);
            notify = activeTheme != null && activeTheme.id().equals(theme.id());
            if (notify) {
                activeTheme = theme;
            }
        }
        if (notify) {
            for (Consumer<ModernUiTheme> listener : LISTENERS) {
                listener.accept(theme);
            }
        }
    }

    public static ModernUiTheme active() {
        ensureInitialized();
        ModernUiHostConfig.ensureLoaded();
        return activeTheme;
    }

    /** 内部持久化读取用，不触发重复保存或递归加载。 */
    public static String activeIdWithoutSaving() {
        ensureInitialized();
        return activeTheme != null ? activeTheme.id() : AeroPalette.PIXEL_COBALT.id();
    }

    /** 启动加载配置时恢复已保存的主题（如果对应 ID 已注册）。 */
    public static void applyPersistedTheme(String themeId) {
        ensureInitialized();
        if (themeId == null || themeId.isBlank()) return;
        ModernUiTheme target;
        synchronized (THEMES) {
            target = THEMES.get(themeId);
        }
        if (target == null && com.mcphone.modernui.api.compat.SystemAccentBridge.SYSTEM_THEME_ID.equals(themeId)) {
            com.mcphone.modernui.api.compat.SystemAccentBridge.refresh();
            synchronized (THEMES) {
                target = THEMES.get(themeId);
            }
        }
        if (target != null) {
            activeTheme = target;
        }
    }

    public static boolean setActive(String themeId) {
        ensureInitialized();
        ModernUiHostConfig.ensureLoaded();
        ModernUiTheme target;
        synchronized (THEMES) {
            target = THEMES.get(themeId);
        }
        if (target == null) return false;
        activeTheme = target;
        ModernUiHostConfig.persistCurrent();
        for (Consumer<ModernUiTheme> listener : LISTENERS) {
            listener.accept(target);
        }
        return true;
    }

    /** 顺时针切换到下一套已注册主题，适合快速预览按钮。 */
    public static ModernUiTheme cycleNext() {
        ensureInitialized();
        List<ModernUiTheme> list = all();
        if (list.isEmpty()) return activeTheme;
        int idx = 0;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(activeTheme.id())) {
                idx = (i + 1) % list.size();
                break;
            }
        }
        ModernUiTheme next = list.get(idx);
        setActive(next.id());
        return next;
    }

    public static List<ModernUiTheme> all() {
        ensureInitialized();
        synchronized (THEMES) {
            return Collections.unmodifiableList(new ArrayList<>(THEMES.values()));
        }
    }

    public static void addListener(Consumer<ModernUiTheme> listener) {
        LISTENERS.add(Objects.requireNonNull(listener));
    }

    public static void removeListener(Consumer<ModernUiTheme> listener) {
        LISTENERS.remove(listener);
    }
}

package com.mcphone.modernui.api.config;

import com.mcphone.modernui.api.motion.MotionProfile;
import com.mcphone.modernui.api.theme.ModernIconStyle;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;

import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/**
 * 主程序外观接管与渲染特性的运行时开关与参数（带自动持久化）。
 *
 * <p>玩家或下游附属修改任意选项后立即生效并自动保存到本地配置文件，重启游戏自动恢复。</p>
 */
public final class ModernUiHostConfig {

    private static volatile boolean loaded;
    private static volatile boolean hostAeroEnabled = ModernUiConfigStore.Snapshot.DEFAULTS.hostAeroEnabled();
    private static volatile boolean hostScreenSheenEnabled = ModernUiConfigStore.Snapshot.DEFAULTS.hostScreenSheenEnabled();
    private static volatile boolean backdropBlurEnabled = ModernUiConfigStore.Snapshot.DEFAULTS.backdropBlurEnabled();
    private static volatile float surfaceOpacity = ModernUiConfigStore.Snapshot.DEFAULTS.surfaceOpacity();
    private static volatile int cornerRadius = ModernUiConfigStore.Snapshot.DEFAULTS.cornerRadius();
    private static volatile ModernIconStyle iconStyle = ModernIconStyle.fromId(ModernUiConfigStore.Snapshot.DEFAULTS.iconStyleId());
    private static volatile Set<String> originalIconApps = ModernUiConfigStore.Snapshot.DEFAULTS.originalIconApps();
    private static volatile MotionProfile motionProfile = MotionProfile.fromId(ModernUiConfigStore.Snapshot.DEFAULTS.motionProfileId());

    private ModernUiHostConfig() {}

    public static void ensureLoaded() {
        if (loaded) return;
        synchronized (ModernUiHostConfig.class) {
            if (loaded) return;
            ModernUiConfigStore.Snapshot snap = ModernUiConfigStore.load();
            hostAeroEnabled = snap.hostAeroEnabled();
            hostScreenSheenEnabled = snap.hostScreenSheenEnabled();
            backdropBlurEnabled = snap.backdropBlurEnabled();
            surfaceOpacity = snap.surfaceOpacity();
            cornerRadius = snap.cornerRadius();
            iconStyle = ModernIconStyle.fromId(snap.iconStyleId());
            originalIconApps = snap.originalIconApps();
            motionProfile = MotionProfile.fromId(snap.motionProfileId());
            loaded = true;
            ModernUiThemeRegistry.applyPersistedTheme(snap.themeId());
        }
    }

    /** 供测试或热重载重新从磁盘读取配置。 */
    public static synchronized void reload() {
        loaded = false;
        ensureLoaded();
    }

    /** 是否接管 MCphone 主程序的手机外壳、状态栏与导航栏。 */
    public static boolean isHostAeroEnabled() {
        ensureLoaded();
        return hostAeroEnabled;
    }

    public static void setHostAeroEnabled(boolean enabled) {
        ensureLoaded();
        if (hostAeroEnabled == enabled) return;
        hostAeroEnabled = enabled;
        persistCurrent();
    }

    /** 是否在页面与壁纸上启用莫奈氛围光晕 / 玻璃高光层。 */
    public static boolean isHostScreenSheenEnabled() {
        ensureLoaded();
        return hostScreenSheenEnabled;
    }

    public static void setHostScreenSheenEnabled(boolean enabled) {
        ensureLoaded();
        if (hostScreenSheenEnabled == enabled) return;
        hostScreenSheenEnabled = enabled;
        persistCurrent();
    }

    /** 是否启用 MC 26.3 原生 GPU 真背景模糊（Backdrop Blur）。 */
    public static boolean isBackdropBlurEnabled() {
        ensureLoaded();
        return backdropBlurEnabled;
    }

    public static void setBackdropBlurEnabled(boolean enabled) {
        ensureLoaded();
        if (backdropBlurEnabled == enabled) return;
        backdropBlurEnabled = enabled;
        persistCurrent();
    }

    /** 界面表面不透明度（0.35 = 极通透毛玻璃，1.0 = 纯净实体质感）。 */
    public static float getSurfaceOpacity() {
        ensureLoaded();
        return surfaceOpacity;
    }

    public static void setSurfaceOpacity(float opacity) {
        ensureLoaded();
        float clamped = Math.max(0.35f, Math.min(1.0f, opacity));
        if (Math.abs(surfaceOpacity - clamped) < 0.005f) return;
        surfaceOpacity = clamped;
        persistCurrent();
    }

    /** 卡片与面板圆角半径（0..12 px）。 */
    public static int getCornerRadius() {
        ensureLoaded();
        return cornerRadius;
    }

    public static void setCornerRadius(int radius) {
        ensureLoaded();
        int clamped = Math.max(0, Math.min(12, radius));
        if (cornerRadius == clamped) return;
        cornerRadius = clamped;
        persistCurrent();
    }

    /** 桌面与文件夹 App 图标默认样式（莫奈统一 / 多彩现代 / 液态毛玻璃 / 原版）。 */
    public static ModernIconStyle getIconStyle() {
        ensureLoaded();
        return iconStyle;
    }

    public static void setIconStyle(ModernIconStyle style) {
        ensureLoaded();
        ModernIconStyle resolved = style == null ? ModernIconStyle.MATERIAL_YOU : style;
        if (iconStyle == resolved) return;
        iconStyle = resolved;
        persistCurrent();
    }

    public static ModernIconStyle cycleIconStyle() {
        ModernIconStyle next = getIconStyle().next();
        setIconStyle(next);
        return next;
    }

    /** 规范化应用 ID（小写去空白），供外部判断与存储对齐。 */
    public static String normalizeAppId(String appId) {
        return ModernUiConfigStore.normalizeAppId(appId);
    }

    /** 单独启用「使用应用原本图标」的应用 ID 集合（只读、已排序且小写规范化）。 */
    public static Set<String> getOriginalIconApps() {
        ensureLoaded();
        return originalIconApps;
    }

    /** 判断指定应用是否已单独设置为「使用原本应用图标」。 */
    public static boolean isOriginalIconApp(String appId) {
        ensureLoaded();
        String norm = normalizeAppId(appId);
        return !norm.isEmpty() && originalIconApps.contains(norm);
    }

    /** 单独设置某个应用是否跳过现代化图标样式并保留其原本图标。 */
    public static void setOriginalIconApp(String appId, boolean useOriginal) {
        ensureLoaded();
        String norm = normalizeAppId(appId);
        if (norm.isEmpty()) return;
        synchronized (ModernUiHostConfig.class) {
            boolean currently = originalIconApps.contains(norm);
            if (currently == useOriginal) return;
            TreeSet<String> updated = new TreeSet<>(originalIconApps);
            if (useOriginal) {
                updated.add(norm);
            } else {
                updated.remove(norm);
            }
            originalIconApps = ModernUiConfigStore.normalizeAppIds(updated);
            persistCurrent();
        }
    }

    /** 切换指定应用的「使用原本图标」状态，返回切换后的结果（{@code true} 表示使用原本图标）。 */
    public static boolean toggleOriginalIconApp(String appId) {
        ensureLoaded();
        String norm = normalizeAppId(appId);
        if (norm.isEmpty()) return false;
        synchronized (ModernUiHostConfig.class) {
            boolean next = !originalIconApps.contains(norm);
            setOriginalIconApp(norm, next);
            return next;
        }
    }

    /** 批量替换单独使用原本图标的应用 ID 集合。 */
    public static void setOriginalIconApps(Collection<String> appIds) {
        ensureLoaded();
        Set<String> normalized = ModernUiConfigStore.normalizeAppIds(appIds);
        synchronized (ModernUiHostConfig.class) {
            if (originalIconApps.equals(normalized)) return;
            originalIconApps = normalized;
            persistCurrent();
        }
    }

    /** 清空所有单独设置，使全部应用恢复跟随全局图标样式。 */
    public static void clearOriginalIconApps() {
        ensureLoaded();
        synchronized (ModernUiHostConfig.class) {
            if (originalIconApps.isEmpty()) return;
            originalIconApps = Set.of();
            persistCurrent();
        }
    }

    /** 全局动效手感档位（灵动弹簧 / 柔和顺滑 / 极速直达 / 减弱动效）。 */
    public static MotionProfile getMotionProfile() {
        ensureLoaded();
        return motionProfile;
    }

    public static void setMotionProfile(MotionProfile profile) {
        ensureLoaded();
        MotionProfile resolved = profile == null ? MotionProfile.EXPRESSIVE : profile;
        if (motionProfile == resolved) return;
        motionProfile = resolved;
        persistCurrent();
    }

    public static MotionProfile cycleMotionProfile() {
        MotionProfile next = getMotionProfile().next();
        setMotionProfile(next);
        return next;
    }

    public static void persistCurrent() {
        if (!loaded) return;
        String activeId = ModernUiThemeRegistry.activeIdWithoutSaving();
        ModernUiConfigStore.save(new ModernUiConfigStore.Snapshot(
                activeId,
                hostAeroEnabled,
                hostScreenSheenEnabled,
                backdropBlurEnabled,
                surfaceOpacity,
                cornerRadius,
                iconStyle.id(),
                originalIconApps,
                motionProfile.id()
        ));
    }
}

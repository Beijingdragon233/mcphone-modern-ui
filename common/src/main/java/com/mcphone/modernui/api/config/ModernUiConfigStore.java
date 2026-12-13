package com.mcphone.modernui.api.config;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

/**
 * 客户端配置持久化存储（UTF-8 Properties，原子写入防损坏，零额外依赖）。
 *
 * <p>默认保存在游戏目录的 {@code config/mcphonemodernui-client.properties}。</p>
 */
public final class ModernUiConfigStore {

    private static final String KEY_THEME_ID = "themeId";
    private static final String KEY_HOST_AERO = "hostAeroEnabled";
    private static final String KEY_SCREEN_SHEEN = "hostScreenSheenEnabled";
    private static final String KEY_BACKDROP_BLUR = "backdropBlurEnabled";
    private static final String KEY_SURFACE_OPACITY = "surfaceOpacity";
    private static final String KEY_CORNER_RADIUS = "cornerRadius";
    private static final String KEY_ICON_STYLE = "iconStyle";
    private static final String KEY_ORIGINAL_ICON_APPS = "originalIconApps";
    private static final String KEY_MOTION_PROFILE = "motionProfile";

    private static volatile Path configPath = Path.of("config", "mcphonemodernui-client.properties");

    private ModernUiConfigStore() {}

    public record Snapshot(
            String themeId,
            boolean hostAeroEnabled,
            boolean hostScreenSheenEnabled,
            boolean backdropBlurEnabled,
            float surfaceOpacity,
            int cornerRadius,
            String iconStyleId,
            Set<String> originalIconApps,
            String motionProfileId
    ) {
        public static final Snapshot DEFAULTS = new Snapshot(
                "m3_pixel_cobalt", true, true, true, 0.72f, 7, "material_you", Set.of(), "expressive");

        public Snapshot {
            originalIconApps = normalizeAppIds(originalIconApps);
            if (motionProfileId == null || motionProfileId.isBlank()) {
                motionProfileId = "expressive";
            }
        }

        public Snapshot(String themeId, boolean hostAeroEnabled, boolean hostScreenSheenEnabled, boolean backdropBlurEnabled) {
            this(themeId, hostAeroEnabled, hostScreenSheenEnabled, backdropBlurEnabled,
                    DEFAULTS.surfaceOpacity(), DEFAULTS.cornerRadius(), DEFAULTS.iconStyleId(), Set.of(), DEFAULTS.motionProfileId());
        }

        public Snapshot(String themeId, boolean hostAeroEnabled, boolean hostScreenSheenEnabled,
                        boolean backdropBlurEnabled, float surfaceOpacity, int cornerRadius) {
            this(themeId, hostAeroEnabled, hostScreenSheenEnabled, backdropBlurEnabled,
                    surfaceOpacity, cornerRadius, DEFAULTS.iconStyleId(), Set.of(), DEFAULTS.motionProfileId());
        }

        public Snapshot(String themeId, boolean hostAeroEnabled, boolean hostScreenSheenEnabled,
                        boolean backdropBlurEnabled, float surfaceOpacity, int cornerRadius, String iconStyleId) {
            this(themeId, hostAeroEnabled, hostScreenSheenEnabled, backdropBlurEnabled,
                    surfaceOpacity, cornerRadius, iconStyleId, Set.of(), DEFAULTS.motionProfileId());
        }

        public Snapshot(String themeId, boolean hostAeroEnabled, boolean hostScreenSheenEnabled,
                        boolean backdropBlurEnabled, float surfaceOpacity, int cornerRadius,
                        String iconStyleId, Set<String> originalIconApps) {
            this(themeId, hostAeroEnabled, hostScreenSheenEnabled, backdropBlurEnabled,
                    surfaceOpacity, cornerRadius, iconStyleId, originalIconApps, DEFAULTS.motionProfileId());
        }
    }

    /** 仅用于测试或特殊环境重定向配置文件路径。 */
    public static void setConfigPath(Path path) {
        if (path != null) {
            configPath = path;
        }
    }

    public static Path configPath() {
        return configPath;
    }

    public static Snapshot load() {
        Path path = configPath;
        if (!Files.isRegularFile(path)) {
            return Snapshot.DEFAULTS;
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException ignored) {
            return Snapshot.DEFAULTS;
        }
        String themeId = props.getProperty(KEY_THEME_ID, Snapshot.DEFAULTS.themeId()).trim();
        if (themeId.isEmpty()) themeId = Snapshot.DEFAULTS.themeId();
        boolean hostAero = parseBoolean(props.getProperty(KEY_HOST_AERO), Snapshot.DEFAULTS.hostAeroEnabled());
        boolean sheen = parseBoolean(props.getProperty(KEY_SCREEN_SHEEN), Snapshot.DEFAULTS.hostScreenSheenEnabled());
        boolean blur = parseBoolean(props.getProperty(KEY_BACKDROP_BLUR), Snapshot.DEFAULTS.backdropBlurEnabled());
        float opacity = clampFloat(parseFloat(props.getProperty(KEY_SURFACE_OPACITY), Snapshot.DEFAULTS.surfaceOpacity()), 0.35f, 1.0f);
        int radius = clampInt(parseInt(props.getProperty(KEY_CORNER_RADIUS), Snapshot.DEFAULTS.cornerRadius()), 0, 12);
        String iconStyle = props.getProperty(KEY_ICON_STYLE, Snapshot.DEFAULTS.iconStyleId()).trim();
        if (iconStyle.isEmpty()) iconStyle = Snapshot.DEFAULTS.iconStyleId();
        Set<String> originalIconApps = parseAppIdSet(props.getProperty(KEY_ORIGINAL_ICON_APPS));
        String motionProfile = props.getProperty(KEY_MOTION_PROFILE, Snapshot.DEFAULTS.motionProfileId()).trim();
        if (motionProfile.isEmpty()) motionProfile = Snapshot.DEFAULTS.motionProfileId();
        return new Snapshot(themeId, hostAero, sheen, blur, opacity, radius, iconStyle, originalIconApps, motionProfile);
    }

    public static void save(Snapshot snapshot) {
        if (snapshot == null) return;
        Path path = configPath;
        Properties props = new Properties();
        props.setProperty(KEY_THEME_ID, snapshot.themeId());
        props.setProperty(KEY_HOST_AERO, Boolean.toString(snapshot.hostAeroEnabled()));
        props.setProperty(KEY_SCREEN_SHEEN, Boolean.toString(snapshot.hostScreenSheenEnabled()));
        props.setProperty(KEY_BACKDROP_BLUR, Boolean.toString(snapshot.backdropBlurEnabled()));
        props.setProperty(KEY_SURFACE_OPACITY, String.format(java.util.Locale.ROOT, "%.2f", snapshot.surfaceOpacity()));
        props.setProperty(KEY_CORNER_RADIUS, Integer.toString(snapshot.cornerRadius()));
        props.setProperty(KEY_ICON_STYLE, snapshot.iconStyleId() == null ? Snapshot.DEFAULTS.iconStyleId() : snapshot.iconStyleId());
        props.setProperty(KEY_ORIGINAL_ICON_APPS, String.join(",", normalizeAppIds(snapshot.originalIconApps())));
        props.setProperty(KEY_MOTION_PROFILE, snapshot.motionProfileId() == null ? Snapshot.DEFAULTS.motionProfileId() : snapshot.motionProfileId());

        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
                props.store(writer, "MCphone Modern UI Client Config");
            }
            try {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ignored) {
            // 只读目录或磁盘异常时静默降级，不打断游戏 UI
        }
    }

    private static boolean parseBoolean(String value, boolean fallback) {
        if (value == null) return fallback;
        String trimmed = value.trim();
        if ("true".equalsIgnoreCase(trimmed)) return true;
        if ("false".equalsIgnoreCase(trimmed)) return false;
        return fallback;
    }

    private static float parseFloat(String value, float fallback) {
        if (value == null) return fallback;
        try {
            float v = Float.parseFloat(value.trim());
            return Float.isFinite(v) ? v : fallback;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static int parseInt(String value, int fallback) {
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static float clampFloat(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    static String normalizeAppId(String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    static Set<String> normalizeAppIds(Collection<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return Set.of();
        }
        TreeSet<String> sorted = new TreeSet<>();
        for (String id : ids) {
            String norm = normalizeAppId(id);
            if (!norm.isEmpty()) {
                sorted.add(norm);
            }
        }
        if (sorted.isEmpty()) {
            return Set.of();
        }
        return Collections.unmodifiableSet(new LinkedHashSet<>(sorted));
    }

    private static Set<String> parseAppIdSet(String raw) {
        if (raw == null || raw.isBlank()) {
            return Set.of();
        }
        TreeSet<String> sorted = new TreeSet<>();
        for (String token : raw.split(",")) {
            String norm = normalizeAppId(token);
            if (!norm.isEmpty()) {
                sorted.add(norm);
            }
        }
        if (sorted.isEmpty()) {
            return Set.of();
        }
        return Collections.unmodifiableSet(new LinkedHashSet<>(sorted));
    }
}

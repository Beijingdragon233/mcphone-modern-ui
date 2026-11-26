package com.mcphone.modernui.api.compat;

import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.api.theme.VisualStyle;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 操作系统动态配色读取桥（零外部原生依赖，支持 Windows / macOS / Linux）。
 *
 * <ul>
 *   <li>Windows：读取 {@code HKCU\Software\Microsoft\Windows\DWM\AccentColor}（ABGR 转 RGB，回退
 *       {@code ColorizationColor}）与 {@code Themes\Personalize\AppsUseLightTheme}。</li>
 *   <li>macOS：读取 {@code AppleAccentColor} 与 {@code AppleInterfaceStyle}。</li>
 *   <li>Linux (GNOME)：读取 {@code gsettings} 的 {@code accent-color} 与 {@code color-scheme}。</li>
 * </ul>
 */
public final class SystemAccentBridge {

    public static final String SYSTEM_THEME_ID = "system_accent";

    private static final Pattern REG_DWORD_PATTERN = Pattern.compile("REG_DWORD\\s+0x([0-9A-Fa-f]+)");
    private static final long CMD_TIMEOUT_MS = 1200L;

    private static volatile SystemAccentData cached;

    private SystemAccentBridge() {}

    /** 获取已缓存的系统配色快照（首次调用自动探测）。 */
    public static SystemAccentData currentData() {
        SystemAccentData snap = cached;
        if (snap == null) {
            snap = refresh();
        }
        return snap;
    }

    /** 立即重新从操作系统读取最新系统配色与深浅色模式，并更新 {@value #SYSTEM_THEME_ID} 主题。 */
    public static SystemAccentData refresh() {
        SystemAccentData detected = detectNow();
        cached = detected;
        if (detected.available()) {
            ModernUiThemeRegistry.registerOrReplace(buildSystemTheme(detected));
        }
        return detected;
    }

    /** 在后台守护线程异步刷新系统配色（避免阻塞渲染帧）。 */
    public static void refreshAsync() {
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

    /** 刷新并立即切换全局主题为操作系统当前配色；若读取失败返回 false。 */
    public static boolean applySystemTheme() {
        SystemAccentData data = refresh();
        if (!data.available()) {
            return false;
        }
        ModernUiThemeRegistry.registerOrReplace(buildSystemTheme(data));
        return ModernUiThemeRegistry.setActive(SYSTEM_THEME_ID);
    }

    private static SystemAccentData detectNow() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            return detectWindows();
        }
        if (os.contains("mac") || os.contains("darwin")) {
            return detectMacOs();
        }
        if (os.contains("nix") || os.contains("nux") || os.contains("aix")) {
            return detectLinux();
        }
        return SystemAccentData.UNAVAILABLE;
    }

    // ===== Windows =====

    private static SystemAccentData detectWindows() {
        String accentOut = runCommand("reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\DWM", "/v", "AccentColor");
        Integer accentRgb = parseWindowsDwmAccentAbgr(accentOut);
        if (isNullOrBlack(accentRgb)) {
            String menuOut = runCommand("reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Explorer\\Accent", "/v", "AccentColorMenu");
            Integer menuRgb = parseWindowsDwmAccentAbgr(menuOut);
            if (!isNullOrBlack(menuRgb)) accentRgb = menuRgb;
        }
        if (isNullOrBlack(accentRgb)) {
            String colorOut = runCommand("reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\DWM", "/v", "ColorizationColor");
            Integer colorRgb = parseWindowsDwmColorizationArgb(colorOut);
            if (!isNullOrBlack(colorRgb)) accentRgb = colorRgb;
        }

        String themeOut = runCommand("reg", "query",
                "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                "/v", "AppsUseLightTheme");
        Boolean light = parseWindowsLightTheme(themeOut);

        if (accentRgb == null && light == null) {
            return SystemAccentData.UNAVAILABLE;
        }
        int rgb = accentRgb != null ? (0xFF000000 | (accentRgb & 0x00FFFFFF)) : 0xFF0078D4;
        boolean isLight = light != null && light;
        return new SystemAccentData(true, "windows", rgb, isLight);
    }

    private static boolean isNullOrBlack(Integer argb) {
        return argb == null || (argb & 0x00FFFFFF) == 0;
    }

    /**
     * 解析 Windows {@code DWM\AccentColor} 输出（REG_DWORD 为 0xAABBGGRR 小端序，转换为 0xFFRRGGBB）。
     */
    public static Integer parseWindowsDwmAccentAbgr(String regOutput) {
        Long dword = parseFirstRegDword(regOutput);
        if (dword == null) return null;
        int abgr = (int) (dword & 0xFFFFFFFFL);
        int r = abgr & 0xFF;
        int g = (abgr >>> 8) & 0xFF;
        int b = (abgr >>> 16) & 0xFF;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * 解析 Windows {@code DWM\ColorizationColor} 输出（REG_DWORD 为 0xAARRGGBB）。
     */
    public static Integer parseWindowsDwmColorizationArgb(String regOutput) {
        Long dword = parseFirstRegDword(regOutput);
        if (dword == null) return null;
        return 0xFF000000 | (int) (dword & 0x00FFFFFFL);
    }

    /** 解析 Windows {@code AppsUseLightTheme}（0x1 = 浅色，0x0 = 深色）。 */
    public static Boolean parseWindowsLightTheme(String regOutput) {
        Long dword = parseFirstRegDword(regOutput);
        if (dword == null) return null;
        return dword != 0L;
    }

    private static Long parseFirstRegDword(String text) {
        if (text == null || text.isEmpty()) return null;
        Matcher m = REG_DWORD_PATTERN.matcher(text);
        if (!m.find()) return null;
        try {
            return Long.parseLong(m.group(1), 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ===== macOS =====

    private static SystemAccentData detectMacOs() {
        String style = runCommand("defaults", "read", "-g", "AppleInterfaceStyle");
        boolean light = style == null || !style.toLowerCase(Locale.ROOT).contains("dark");
        String accentRaw = runCommand("defaults", "read", "-g", "AppleAccentColor");
        int rgb = 0xFF0A84FF; // macOS 默认蓝
        if (accentRaw != null) {
            String trimmed = accentRaw.trim();
            rgb = switch (trimmed) {
                case "-1" -> 0xFF8E8E93; // Graphite
                case "0" -> 0xFFFF3B30;  // Red
                case "1" -> 0xFFFF9500;  // Orange
                case "2" -> 0xFFFFCC00;  // Yellow
                case "3" -> 0xFF34C759;  // Green
                case "4" -> 0xFF007AFF;  // Blue
                case "5" -> 0xFFAF52DE;  // Purple
                case "6" -> 0xFFFF2D55;  // Pink
                default -> rgb;
            };
        }
        return new SystemAccentData(true, "macos", rgb, light);
    }

    // ===== Linux (GNOME) =====

    private static SystemAccentData detectLinux() {
        String scheme = runCommand("gsettings", "get", "org.gnome.desktop.interface", "color-scheme");
        String accent = runCommand("gsettings", "get", "org.gnome.desktop.interface", "accent-color");
        if (scheme == null && accent == null) {
            return SystemAccentData.UNAVAILABLE;
        }
        boolean light = scheme == null || !scheme.toLowerCase(Locale.ROOT).contains("dark");
        int rgb = 0xFF3584E4; // GNOME Adwaita Blue
        if (accent != null) {
            String clean = accent.replace("'", "").trim().toLowerCase(Locale.ROOT);
            rgb = switch (clean) {
                case "teal" -> 0xFF2190A4;
                case "green" -> 0xFF3A944A;
                case "yellow" -> 0xFFC88800;
                case "orange" -> 0xFFED5B00;
                case "red" -> 0xFFE62D42;
                case "pink" -> 0xFFD56199;
                case "purple" -> 0xFF9141AC;
                case "slate" -> 0xFF6F8396;
                default -> rgb;
            };
        }
        return new SystemAccentData(true, "linux", rgb, light);
    }

    private static String runCommand(String... cmd) {
        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            process = pb.start();
            boolean finished = process.waitFor(CMD_TIMEOUT_MS, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                return null;
            }
            if (process.exitValue() != 0) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    sb.append(line).append('\n');
                }
            }
            return sb.toString();
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
        }
    }
}

package com.mcphone.modernui.api.compat;

import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.api.theme.VisualStyle;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 与真正的 Modern UI 模组（{@code icyllis.modernui} / {@code modernui}）的零侵入软联动桥。
 *
 * <p>特性：</p>
 * <ul>
 *   <li>无硬依赖：未安装 Modern UI 时静默降级，不报错、不崩溃。</li>
 *   <li>双通道读取：优先反射读取 {@code icyllis.modernui.mc} 运行时状态（{@code BlurHandler}、
 *       {@code TooltipRenderer}、{@code ModernUIClient}），同时解析 {@code config/ModernUI/client.toml}
 *       与 {@code text.toml} 补全配色、模糊半径、圆角与 TrueType 字体家族。</li>
 *   <li>动态主题同步：根据读取到的 Modern UI 配色自动派生并更新 {@value #SYNCED_THEME_ID} 主题，
 *       所有下游附属立即同步生效。</li>
 * </ul>
 */
public final class ModernUiExternalBridge {

    public static final String SYNCED_THEME_ID = "modernui_synced";

    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("#([0-9A-Fa-f]{6,8})");
    private static final Pattern QUOTED_STRING_PATTERN = Pattern.compile("\"([^\"]+)\"");

    private static volatile Path configDirOverride;
    private static volatile ExternalModernUiData cached;
    private static volatile boolean runtimeProbed;

    private ModernUiExternalBridge() {}

    /** 仅用于测试重定向 ModernUI 配置目录。 */
    public static void setConfigDirOverride(Path dir) {
        configDirOverride = dir;
        cached = null;
        runtimeProbed = false;
    }

    /** 是否在当前 JVM 中检测到真正的 Modern UI 模组。 */
    public static boolean isModernUiLoaded() {
        return classExists("icyllis.modernui.mc.ModernUIClient")
                || classExists("icyllis.modernui.ModernUI");
    }

    /**
     * 判断 Minecraft 客户端实例与窗口是否已完成初始化。
     *
     * <p>防止在模组构造早期通过 {@code Class.forName("icyllis.modernui.mc.BlurHandler")} 提前触发
     * Modern UI {@code BlurHandler.INSTANCE} 静态初始化，导致其捕获到 {@code Minecraft.getInstance() == null}
     * 并在首个客户端 tick 崩溃。</p>
     */
    private static boolean isClientReady() {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            return mc != null && mc.getWindow() != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 获取当前缓存的 Modern UI 联动数据（首次调用或客户端就绪后自动补全运行时探测）。 */
    public static ExternalModernUiData currentData() {
        ExternalModernUiData snap = cached;
        if (snap == null || (snap.modLoaded() && !runtimeProbed && isClientReady())) {
            snap = refresh();
        }
        return snap;
    }

    /** 重新探测 Modern UI 运行时字段与配置文件，并同步更新联动主题。 */
    public static ExternalModernUiData refresh() {
        boolean modLoaded = isModernUiLoaded();
        boolean dataFound = false;
        String source = "none";

        boolean blurEnabled = true;
        int blurRadius = 8;
        boolean roundedShapes = true;
        int accentColor = 0xFF7CA7F8;
        int backgroundColor = 0xE0111318;
        String fontFamily = "";

        // 1. 先从本地 config/ModernUI/client.toml 与 text.toml 读取持久化配置
        Path modernUiDir = resolveModernUiConfigDir();
        if (modernUiDir != null) {
            Path clientToml = modernUiDir.resolve("client.toml");
            if (Files.isRegularFile(clientToml)) {
                TomlValues tv = parseTomlFile(clientToml);
                if (tv.foundAny) {
                    dataFound = true;
                    source = "config";
                    if (tv.blurEnabled != null) blurEnabled = tv.blurEnabled;
                    if (tv.blurRadius != null) blurRadius = tv.blurRadius;
                    if (tv.roundedShapes != null) roundedShapes = tv.roundedShapes;
                    if (tv.accentColor != null) accentColor = tv.accentColor;
                    if (tv.backgroundColor != null) backgroundColor = tv.backgroundColor;
                }
            }
            Path textToml = modernUiDir.resolve("text.toml");
            if (Files.isRegularFile(textToml)) {
                String parsedFont = parseFirstFont(textToml);
                if (!parsedFont.isEmpty()) {
                    fontFamily = parsedFont;
                    dataFound = true;
                    if ("none".equals(source)) source = "config";
                }
            }
        }

        // 2. 仅当 Minecraft 客户端已就绪时才反射读取 Modern UI 运行时静态字段，
        //    避免在模组构造早期触发 BlurHandler.<clinit> 捕获 null Minecraft 实例
        if (modLoaded && isClientReady()) {
            runtimeProbed = true;
            boolean runtimeHit = false;
            Integer rtBlurRadius = readStaticInt("icyllis.modernui.mc.BlurHandler", "sBlurRadius");
            if (rtBlurRadius != null && rtBlurRadius >= 0) {
                blurRadius = rtBlurRadius;
                runtimeHit = true;
            }
            Boolean rtBlurEffect = readStaticBoolean("icyllis.modernui.mc.BlurHandler", "sBlurEffect");
            if (rtBlurEffect != null) {
                blurEnabled = rtBlurEffect;
                runtimeHit = true;
            }
            Boolean rtRounded = readStaticBoolean("icyllis.modernui.mc.TooltipRenderer", "sRoundedShapes");
            if (rtRounded != null) {
                roundedShapes = rtRounded;
                runtimeHit = true;
            }
            Integer rtBorder = readFirstStaticIntArrayElement("icyllis.modernui.mc.TooltipRenderer", "sBorderColor");
            if (rtBorder == null) {
                rtBorder = readFirstStaticIntArrayElement("icyllis.modernui.mc.TooltipRenderer", "sStrokeColor");
            }
            if (rtBorder != null && (rtBorder & 0x00FFFFFF) != 0) {
                accentColor = 0xFF000000 | (rtBorder & 0x00FFFFFF);
                runtimeHit = true;
            }
            Integer rtBg = readStaticInt("icyllis.modernui.mc.TooltipRenderer", "sFillColor");
            if (rtBg == null) {
                rtBg = readFirstStaticIntArrayElement("icyllis.modernui.mc.TooltipRenderer", "sFillColor");
            }
            if (rtBg != null && ((rtBg >>> 24) & 0xFF) > 0) {
                backgroundColor = rtBg;
                runtimeHit = true;
            }
            if (runtimeHit) {
                dataFound = true;
                source = "runtime";
            }
        } else if (modLoaded) {
            runtimeProbed = false;
        }

        ExternalModernUiData result = new ExternalModernUiData(
                modLoaded, dataFound, source,
                blurEnabled, blurRadius, roundedShapes,
                accentColor, backgroundColor, fontFamily
        );
        cached = result;

        if (result.isLinked()) {
            registerOrUpdateSyncedTheme(result);
        }
        return result;
    }

    /** 构建与 Modern UI 配色同步的 Material 3 Expressive 主题。 */
    public static ModernUiTheme buildSyncedTheme(ExternalModernUiData data) {
        boolean light = AeroPalette.isLightColor(data.backgroundColor());
        AeroPalette palette = AeroPalette.fromMaterialSeed(
                SYNCED_THEME_ID,
                "Modern UI 联动",
                data.accentColor(),
                light
        );
        return new ModernUiTheme() {
            @Override public String id() { return palette.id(); }
            @Override public String displayName() {
                return ModernI18n.tr("mcphonemodernui.theme.modernui_synced", palette.displayName());
            }
            @Override public AeroPalette palette() { return palette; }
            @Override public VisualStyle visualStyle() { return VisualStyle.MATERIAL_EXPRESSIVE; }
            @Override public int cornerRadius() {
                return data.roundedShapes()
                        ? com.mcphone.modernui.api.config.ModernUiHostConfig.getCornerRadius()
                        : 2;
            }
        };
    }

    /** 刷新并立即切换到 Modern UI 联动主题；若未检测到 Modern UI 数据返回 false。 */
    public static boolean applySyncedTheme() {
        ExternalModernUiData data = refresh();
        if (!data.isLinked()) {
            return false;
        }
        registerOrUpdateSyncedTheme(data);
        return ModernUiThemeRegistry.setActive(SYNCED_THEME_ID);
    }

    private static void registerOrUpdateSyncedTheme(ExternalModernUiData data) {
        ModernUiThemeRegistry.registerOrReplace(buildSyncedTheme(data));
    }

    private static Path resolveModernUiConfigDir() {
        if (configDirOverride != null) {
            return configDirOverride;
        }
        Path upper = Path.of("config", "ModernUI");
        if (Files.isDirectory(upper)) return upper;
        Path lower = Path.of("config", "modernui");
        if (Files.isDirectory(lower)) return lower;
        return null;
    }

    private static TomlValues parseTomlFile(Path file) {
        TomlValues out = new TomlValues();
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = stripComment(raw).trim();
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String key = line.substring(0, eq).trim().toLowerCase();
                String val = line.substring(eq + 1).trim();

                if (key.equals("blureffect") || key.equals("blur_effect")) {
                    Boolean b = parseBool(val);
                    if (b != null) { out.blurEnabled = b; out.foundAny = true; }
                } else if (key.equals("blurradius") || key.equals("blur_radius")) {
                    Integer n = parseInt(val);
                    if (n != null && n >= 0 && n <= 32) { out.blurRadius = n; out.foundAny = true; }
                } else if (key.equals("roundedshapes") || key.equals("rounded_shapes")) {
                    Boolean b = parseBool(val);
                    if (b != null) { out.roundedShapes = b; out.foundAny = true; }
                } else if (key.contains("bordercolor") || key.contains("border_color")) {
                    Integer c = parseFirstHexColor(val);
                    if (c != null) { out.accentColor = 0xFF000000 | (c & 0x00FFFFFF); out.foundAny = true; }
                } else if (key.equals("backgroundcolor") || key.equals("background_color") || key.equals("fillcolor")) {
                    Integer c = parseFirstHexColor(val);
                    if (c != null) { out.backgroundColor = c; out.foundAny = true; }
                }
            }
        } catch (IOException ignored) {
            // 配置文件不可读时静默忽略
        }
        return out;
    }

    private static String parseFirstFont(Path textToml) {
        try {
            List<String> lines = Files.readAllLines(textToml, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = stripComment(raw).trim();
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String key = line.substring(0, eq).trim().toLowerCase();
                if (key.contains("fontfamily") || key.contains("font_family")) {
                    String val = line.substring(eq + 1).trim();
                    Matcher m = QUOTED_STRING_PATTERN.matcher(val);
                    if (m.find()) {
                        String font = m.group(1).trim();
                        if (!font.isEmpty()) return font;
                    }
                }
            }
        } catch (IOException ignored) {
            // ignore
        }
        return "";
    }

    private static String stripComment(String line) {
        boolean inQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') inQuote = !inQuote;
            else if (ch == '#' && !inQuote) return line.substring(0, i);
        }
        return line;
    }

    private static Boolean parseBool(String s) {
        if ("true".equalsIgnoreCase(s)) return Boolean.TRUE;
        if ("false".equalsIgnoreCase(s)) return Boolean.FALSE;
        return null;
    }

    private static Integer parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseFirstHexColor(String val) {
        Matcher m = HEX_COLOR_PATTERN.matcher(val);
        if (!m.find()) return null;
        String hex = m.group(1);
        try {
            long parsed = Long.parseLong(hex, 16);
            if (hex.length() == 6) {
                return (int) (0xFF000000L | parsed);
            }
            return (int) parsed;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean classExists(String className) {
        try {
            Class.forName(className, false, ModernUiExternalBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Integer readStaticInt(String className, String fieldName) {
        try {
            Class<?> cls = Class.forName(className);
            Field f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(null);
            return v instanceof Number n ? n.intValue() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Boolean readStaticBoolean(String className, String fieldName) {
        try {
            Class<?> cls = Class.forName(className);
            Field f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(null);
            return v instanceof Boolean b ? b : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Integer readFirstStaticIntArrayElement(String className, String fieldName) {
        try {
            Class<?> cls = Class.forName(className);
            Field f = cls.getDeclaredField(fieldName);
            f.setAccessible(true);
            Object v = f.get(null);
            if (v instanceof int[] arr && arr.length > 0) {
                return arr[0];
            }
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static final class TomlValues {
        boolean foundAny;
        Boolean blurEnabled;
        Integer blurRadius;
        Boolean roundedShapes;
        Integer accentColor;
        Integer backgroundColor;
    }
}

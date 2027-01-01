package com.mcphone.modernui;

import com.november.mcphone.api.client.ui.IPhonePage;
import com.mcphone.modernui.api.compat.ExternalModernUiData;
import com.mcphone.modernui.api.compat.ImBlockerBridge;
import com.mcphone.modernui.api.compat.ModernUiExternalBridge;
import com.mcphone.modernui.api.compat.SystemAccentBridge;
import com.mcphone.modernui.api.compat.SystemAccentData;
import com.mcphone.modernui.api.compat.SystemAccentProvider;
import com.mcphone.modernui.api.component.AeroBottomNavBar;
import com.mcphone.modernui.api.component.AeroButton;
import com.mcphone.modernui.api.component.AeroCard;
import com.mcphone.modernui.api.component.AeroChip;
import com.mcphone.modernui.api.component.AeroChipGroup;
import com.mcphone.modernui.api.component.AeroDropdown;
import com.mcphone.modernui.api.component.AeroFab;
import com.mcphone.modernui.api.component.AeroImage;
import com.mcphone.modernui.api.component.AeroListTile;
import com.mcphone.modernui.api.component.AeroSegmentedButton;
import com.mcphone.modernui.api.component.AeroShimmer;
import com.mcphone.modernui.api.component.AeroTextArea;
import com.mcphone.modernui.api.component.AeroTextField;
import com.mcphone.modernui.api.config.ModernUiConfigStore;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.input.ModernKeyCodes;
import com.mcphone.modernui.api.input.ModernTextInputBridge;
import com.mcphone.modernui.api.motion.MotionEasing;
import com.mcphone.modernui.api.motion.MotionProfile;
import com.mcphone.modernui.api.motion.RippleEffect;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.api.overlay.AeroBottomSheet;
import com.mcphone.modernui.api.overlay.AeroDialog;
import com.mcphone.modernui.api.page.ModernPhonePage;
import com.mcphone.modernui.api.page.ModernSubPage;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.render.ModernAppIconRegistry;
import com.mcphone.modernui.api.render.ModernAppIconSpec;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernIconStyle;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.api.render.ModernUiIcon;
import com.mcphone.modernui.client.render.FunctionalIconAtlas;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.mcphone.modernui.api.widget.AbstractModernWidget;
import com.mcphone.modernui.api.widget.AeroColumn;
import com.mcphone.modernui.api.widget.AeroResponsiveLayout;
import com.mcphone.modernui.api.widget.AeroRow;
import com.mcphone.modernui.api.widget.AeroScrollView;
import com.mcphone.modernui.api.widget.AeroSplitPane;
import com.mcphone.modernui.api.widget.AeroTabScaffold;
import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.client.host.PhoneMotionController;
import com.mcphone.modernui.client.host.QuickControlCenter;
import com.mcphone.modernui.mixin.ModernUiMixinPolicy;
import com.november.mcphone.api.client.ui.PhoneViewport;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 不依赖 Minecraft 客户端启动的核心逻辑自测
 * （主题注册表、外链软联动、系统配色、持久化、动效、布局、模态覆层、页面转场与进阶输入）。
 */
public final class ModernUiSelfTest {

    private static final int GLFW_KEY_BACKSPACE = 259;
    private static final int GLFW_KEY_DELETE = 261;
    private static final int GLFW_KEY_ENTER = 257;
    private static final int GLFW_KEY_RIGHT = 262;
    private static final int GLFW_KEY_LEFT = 263;
    private static final int GLFW_KEY_UP = 265;
    private static final int GLFW_KEY_HOME = 268;
    private static final int GLFW_KEY_A = 65;
    private static final int GLFW_KEY_C = 67;
    private static final int GLFW_KEY_V = 86;
    private static final int GLFW_KEY_X = 88;
    private static final int GLFW_MOD_SHIFT = 0x1;
    private static final int GLFW_MOD_CTRL = 0x2;

    public static void main(String[] args) throws Exception {
        Path tempConfig = Files.createTempFile("mcphonemodernui-test-", ".properties");
        Files.deleteIfExists(tempConfig);
        ModernUiConfigStore.setConfigPath(tempConfig);
        try {
            ModernUiHostConfig.reload();
            testThemes();
            testExternalModernUiBridge();
            testSystemAccentBridge();
            testConfigPersistence();
            testModernAppIcons();
            testSmoothValue();
            testLayoutsAndScroll();
            testNewComponents();
            testAdvancedTextInputs();
            testNestedFocusAndSdl263Keys();
            testTextInputAndImBlockerBridge();
            testOverlaysAndPageTransitions();
            testQuickControlCenter();
            testResponsiveContainers();
            testI18nResources();
            System.out.println("ModernUiSelfTest PASSED");
        } finally {
            Files.deleteIfExists(tempConfig);
        }
    }

    private static void testThemes() {
        ModernUiThemeRegistry.ensureInitialized();
        assertTrue(ModernUiThemeRegistry.all().size() >= 6, "内置主题数量应不少于 6（5套 Material 3 + 1套怀旧 Aero）");
        assertTrue(AeroPalette.PIXEL_COBALT.id().equals(ModernUiThemeRegistry.active().id()), "默认激活主题应为曜石蓝");
        assertTrue(ModernUiThemeRegistry.active().isMaterialExpressive(), "默认主题应为 Material 3 Expressive 风格");
        assertTrue(AeroPalette.GLACIER_LIGHT.isLightTheme(), "冰川白应识别为浅色主题");
        assertTrue(!AeroPalette.PIXEL_COBALT.isLightTheme(), "Pixel 曜石蓝应识别为暗色主题");
        assertTrue(AeroPalette.contrastText(0xFFFFFFFF) == 0xFF101824, "浅底应自动匹配深色高对比文字");
        assertTrue(AeroPalette.contrastText(0xFF101824) == 0xFFF8FAFF, "深底应自动匹配浅色高对比文字");

        String firstId = ModernUiThemeRegistry.active().id();
        ModernUiTheme next = ModernUiThemeRegistry.cycleNext();
        assertTrue(!firstId.equals(next.id()), "cycleNext 应切换到不同主题");

        AeroPalette darkGraySeed = AeroPalette.fromMaterialSeed("test_gray", "灰黑种子", 0xFF303030, false);
        assertTrue(AeroPalette.isLightColor(darkGraySeed.accentColor()),
                "暗色模式下低亮度单色种子应自动提升为高可读明亮主色");

        AeroPalette customPalette = AeroPalette.fromMaterialSeed("custom_coral", "自定义莫奈珊瑚", 0xFFFF6B6B, false);
        assertTrue(ModernUiThemeRegistry.register(ModernUiTheme.of(customPalette)), "应允许下游注册新主题");
        assertTrue(!ModernUiThemeRegistry.register(ModernUiTheme.of(customPalette)), "重复 ID 注册应返回 false");
        assertTrue(ModernUiThemeRegistry.setActive("custom_coral"), "应允许切换到新注册主题");
        assertTrue("custom_coral".equals(ModernUiThemeRegistry.active().id()), "激活主题应为 custom_coral");

        int mid = AeroPalette.lerpArgb(0x00000000, 0xFFFFFFFF, 0.5f);
        int alpha = (mid >>> 24) & 0xFF;
        assertTrue(alpha >= 127 && alpha <= 128, "lerpArgb 中值 alpha 应接近 128");
    }

    private static void testExternalModernUiBridge() throws Exception {
        Path mockDir = Files.createTempDirectory("modernui-mock-");
        try {
            Files.writeString(mockDir.resolve("client.toml"), """
                    blurEffect = true
                    blurRadius = 11
                    roundedShapes = true
                    borderColor = ["#FF33B5E5", "#FFAA66CC"]
                    backgroundColor = "#E0141822"
                    """);
            Files.writeString(mockDir.resolve("text.toml"), """
                    firstFontFamily = ["HarmonyOS Sans SC", "Microsoft YaHei"]
                    """);
            ModernUiExternalBridge.setConfigDirOverride(mockDir);
            ExternalModernUiData data = ModernUiExternalBridge.refresh();
            assertTrue(data.isLinked(), "应识别模拟 ModernUI 配置");
            assertTrue("config".equals(data.source()), "来源应为 config");
            assertTrue(data.blurRadius() == 11, "blurRadius 应为 11，实际 " + data.blurRadius());
            assertTrue("#33B5E5".equals(data.accentHex()), "主色应提取为 #33B5E5，实际 " + data.accentHex());
            assertTrue("HarmonyOS Sans SC".equals(data.primaryFontFamily()), "首选字体应为 HarmonyOS Sans SC");
            assertTrue(ModernUiExternalBridge.applySyncedTheme(), "应能一键切换到 Modern UI 联动主题");
            assertTrue(ModernUiExternalBridge.SYNCED_THEME_ID.equals(ModernUiThemeRegistry.active().id()),
                    "当前主题应为 modernui_synced");
        } finally {
            ModernUiExternalBridge.setConfigDirOverride(null);
            Files.deleteIfExists(mockDir.resolve("client.toml"));
            Files.deleteIfExists(mockDir.resolve("text.toml"));
            Files.deleteIfExists(mockDir);
        }
    }

    private static void testSystemAccentBridge() {
        assertTrue(!SystemAccentBridge.hasProvider(), "本体默认不应内置系统进程探针提供者");
        SystemAccentData baseline = SystemAccentBridge.refresh();
        assertTrue(!baseline.available(), "未注册外部提供者时应安全返回不可用");

        SystemAccentProvider lowPriority = new SystemAccentProvider() {
            @Override public SystemAccentData detect() {
                return new SystemAccentData(true, "mock-low", 0xFF336699, false);
            }
            @Override public String id() { return "test-low"; }
            @Override public int priority() { return 1; }
        };
        SystemAccentProvider highPriority = new SystemAccentProvider() {
            @Override public SystemAccentData detect() {
                return new SystemAccentData(true, "windows", 0xFF0078D4, true);
            }
            @Override public String id() { return "test-high"; }
            @Override public int priority() { return 10; }
        };

        try {
            SystemAccentBridge.registerProvider(lowPriority);
            SystemAccentBridge.registerProvider(highPriority);
            assertTrue(SystemAccentBridge.hasProvider(), "注册扩展后 hasProvider 应返回 true");

            SystemAccentData live = SystemAccentBridge.refresh();
            assertTrue(live.available() && live.accentColor() == 0xFF0078D4 && live.lightMode(),
                    "应优先采用高优先级提供者返回的配色快照");

            ModernUiTheme built = SystemAccentBridge.buildSystemTheme(live);
            assertTrue(SystemAccentBridge.SYSTEM_THEME_ID.equals(built.id()), "系统主题 ID 应为 system_accent");
            assertTrue(built.palette().isLightTheme(), "浅色系统数据应生成浅色主题");
            assertTrue(SystemAccentBridge.applySystemTheme(), "注册扩展后 applySystemTheme 应成功");
            assertTrue(SystemAccentBridge.SYSTEM_THEME_ID.equals(ModernUiThemeRegistry.active().id()),
                    "applySystemTheme 后激活主题应切换为 system_accent");
        } finally {
            SystemAccentBridge.unregisterProvider(lowPriority);
            SystemAccentBridge.unregisterProvider(highPriority);
            SystemAccentBridge.refresh();
        }
        assertTrue(!SystemAccentBridge.hasProvider(), "注销后应恢复无提供者状态");
    }

    private static void testConfigPersistence() {
        assertTrue(ModernUiThemeRegistry.setActive(AeroPalette.MONET_SAGE.id()), "应能切换到莫奈鼠尾草主题");
        ModernUiHostConfig.setHostAeroEnabled(false);
        ModernUiHostConfig.setHostScreenSheenEnabled(false);
        ModernUiHostConfig.setBackdropBlurEnabled(false);
        ModernUiHostConfig.setSurfaceOpacity(0.55f);
        ModernUiHostConfig.setCornerRadius(11);
        ModernUiHostConfig.setIconStyle(ModernIconStyle.COLORFUL_MODERN);
        ModernUiHostConfig.setMotionProfile(MotionProfile.SNAPPY);
        ModernUiHostConfig.setOriginalIconApp("mcphoneonlinereader:reader", true);
        ModernUiHostConfig.setOriginalIconApp("  MCPHONE:Camera ", true);

        ModernUiThemeRegistry.applyPersistedTheme(AeroPalette.PIXEL_COBALT.id());
        ModernUiHostConfig.reload();

        assertTrue(AeroPalette.MONET_SAGE.id().equals(ModernUiThemeRegistry.active().id()), "重启后应恢复已保存主题");
        assertTrue(!ModernUiHostConfig.isHostAeroEnabled(), "重启后应恢复 hostAeroEnabled=false");
        assertTrue(!ModernUiHostConfig.isHostScreenSheenEnabled(), "重启后应恢复 hostScreenSheenEnabled=false");
        assertTrue(!ModernUiHostConfig.isBackdropBlurEnabled(), "重启后应恢复 backdropBlurEnabled=false");
        assertTrue(Math.abs(ModernUiHostConfig.getSurfaceOpacity() - 0.55f) < 0.02f, "重启后应恢复 surfaceOpacity=0.55");
        assertTrue(ModernUiHostConfig.getCornerRadius() == 11, "重启后应恢复 cornerRadius=11");
        assertTrue(ModernUiHostConfig.getIconStyle() == ModernIconStyle.COLORFUL_MODERN,
                "重启后应恢复 iconStyle=colorful_modern");
        assertTrue(ModernUiHostConfig.getMotionProfile() == MotionProfile.SNAPPY,
                "重启后应恢复 motionProfile=snappy");
        assertTrue(ModernUiHostConfig.getOriginalIconApps().size() == 2,
                "重启后应恢复 2 个单独原版图标应用，实际 " + ModernUiHostConfig.getOriginalIconApps().size());
        assertTrue(ModernUiHostConfig.isOriginalIconApp("mcphone:camera"),
                "应忽略大小写与空白恢复 mcphone:camera");
        assertTrue(ModernUiHostConfig.isOriginalIconApp("mcphoneonlinereader:reader"),
                "应恢复 mcphoneonlinereader:reader");
        assertTrue(!ModernUiHostConfig.isOriginalIconApp("mcphone:settings"),
                "未配置的应用不应被标记为单独原版图标");

        assertTrue(!ModernUiHostConfig.toggleOriginalIconApp("mcphone:camera"),
                "toggleOriginalIconApp 应切换为 false");
        ModernUiHostConfig.reload();
        assertTrue(ModernUiHostConfig.getOriginalIconApps().size() == 1
                        && !ModernUiHostConfig.isOriginalIconApp("mcphone:camera"),
                "重启后应保持移除后的单独原版图标列表");

        ModernUiHostConfig.clearOriginalIconApps();
        ModernUiHostConfig.reload();
        assertTrue(ModernUiHostConfig.getOriginalIconApps().isEmpty(), "清空后重启应无单独原版图标项");

        ModernUiHostConfig.setHostAeroEnabled(true);
        ModernUiHostConfig.setIconStyle(ModernIconStyle.MATERIAL_YOU);
        ModernUiHostConfig.setMotionProfile(MotionProfile.EXPRESSIVE);
    }

    private static void testModernAppIcons() {
        ModernUiHostConfig.setHostAeroEnabled(true);
        ModernUiHostConfig.setIconStyle(ModernIconStyle.MATERIAL_YOU);
        ModernUiHostConfig.clearOriginalIconApps();
        assertTrue(!ModernAppIconRenderer.shouldUseOriginalIcon("mcphone:camera"),
                "默认现代样式下未排除的应用应走样式渲染");
        ModernUiHostConfig.setOriginalIconApp("mcphone:camera", true);
        assertTrue(ModernAppIconRenderer.shouldUseOriginalIcon("mcphone:camera"),
                "单独开启原本图标的应用应跳过样式渲染");
        assertTrue(!ModernAppIconRenderer.shouldUseOriginalIcon("mcphone:settings"),
                "其他应用仍应跟随全局样式");
        ModernUiHostConfig.setIconStyle(ModernIconStyle.VANILLA);
        assertTrue(ModernAppIconRenderer.shouldUseOriginalIcon("mcphone:settings"),
                "全局原版样式下所有应用均应使用原本图标");
        ModernUiHostConfig.setIconStyle(ModernIconStyle.MATERIAL_YOU);
        ModernUiHostConfig.clearOriginalIconApps();

        // 校验 MCphone 1.13.0+ 半透明图标 Alpha 缩放与 Mixin 条件启用矩阵
        assertTrue(ModernAppIconRenderer.scaleAlpha(0xFF336699, 1.0f) == 0xFF336699,
                "opacity=1 时 ARGB 应保持不变");
        assertTrue(ModernAppIconRenderer.scaleAlpha(0xFF336699, 0.0f) == 0x00336699,
                "opacity=0 时 Alpha 应归零且保留 RGB");
        int halfAlpha = (ModernAppIconRenderer.scaleAlpha(0x80336699, 0.5f) >>> 24) & 0xFF;
        assertTrue(halfAlpha == 0x40, "0x80 * 0.5 应等于 0x40，实际 " + halfAlpha);
        assertTrue(ModernAppIconRenderer.scaleAlpha(0xFF112233, 1.8f) == 0xFF112233,
                "超过 1 的透明度应钳位到 1");
        assertTrue(!ModernAppIconRenderer.isBypassingHostDrawAppIcon(),
                "默认情况下不应处于绕过 GuiUtil.drawAppIcon 状态");

        // MCphone 1.12.x（存在 HomeDragIcon，不存在 FolderPanel）
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeDragIconMixin", true, false),
                "1.12.x 应启用 HomeDragIconMixin");
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeGridLegacyFolderMixin", true, false),
                "1.12.x 应启用 HomeGridLegacyFolderMixin");
        assertTrue(!ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.FolderPanelMixin", true, false),
                "1.12.x 应跳过 FolderPanelMixin");
        assertTrue(!ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeBackdropV13Mixin", true, false),
                "1.12.x 应跳过 HomeBackdropV13Mixin");
        assertTrue(!ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeGridV13FolderMixin", true, false),
                "1.12.x 应跳过 HomeGridV13FolderMixin");
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.GuiUtilMixin", true, false),
                "GuiUtilMixin 应允许加载并通过 require=0 安全兜底");

        // MCphone 1.13.0+（移除 HomeDragIcon，新增 FolderPanel）
        assertTrue(!ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeDragIconMixin", false, true),
                "1.13.0+ 应跳过 HomeDragIconMixin");
        assertTrue(!ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeGridLegacyFolderMixin", false, true),
                "1.13.0+ 应跳过 HomeGridLegacyFolderMixin 避免 6 参 @Shadow 失配");
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.FolderPanelMixin", false, true),
                "1.13.0+ 应启用 FolderPanelMixin");
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeBackdropV13Mixin", false, true),
                "1.13.0+ 应启用 HomeBackdropV13Mixin");
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeGridV13FolderMixin", false, true),
                "1.13.0+ 应启用 HomeGridV13FolderMixin");
        assertTrue(ModernUiMixinPolicy.shouldApply("com.mcphone.modernui.mixin.HomeGridMixin", false, true),
                "1.13.0+ 应启用 HomeGridMixin");

        // 校验面向下游附属的公开三风格图标注册表与配色解析 API
        ModernAppIconSpec addonSpec = ModernAppIconSpec.ofIcon(ModernUiIcon.STAR, 0xFF8A4C, 0xE63946);
        assertTrue(addonSpec.builtinIcon() == ModernUiIcon.STAR, "ofIcon 应保留内置功能图标");
        assertTrue(addonSpec.topRgb() == 0xFF8A4C && addonSpec.bottomRgb() == 0xE63946, "ofIcon 应保留渐变顶底色");
        assertTrue(Math.abs(addonSpec.glyphPaddingRatio() - ModernAppIconSpec.DEFAULT_BUILTIN_ICON_PADDING) < 0.001f,
                "ofIcon 默认内边距应为 DEFAULT_BUILTIN_ICON_PADDING");

        ModernAppIconSpec customSpec = ModernAppIconSpec.builder()
                .colors(0x112233, 0x445566)
                .colorfulGlyphColor(0xFF00FFAA)
                .builtinIcon(ModernUiIcon.GLOBE)
                .glyphPaddingRatio(0.12f)
                .build();
        assertTrue(customSpec.colorfulGlyphArgb() == 0xFF00FFAA, "Builder 应保留自定义多彩前景色");
        assertTrue(Math.abs(customSpec.glyphPaddingRatio() - 0.12f) < 0.001f, "Builder 应保留自定义内边距");

        ModernAppIconRegistry.register("  MyAddon:StarApp ", addonSpec);
        try {
            assertTrue(ModernAppIconRegistry.has("myaddon:starapp"), "注册表应支持忽略大小写与空白查询");
            assertTrue(ModernAppIconRegistry.get("MYADDON:STARAPP") == addonSpec, "注册表应返回对应 Spec");
            assertTrue(ModernAppIconRegistry.registeredIds().contains("myaddon:starapp"), "registeredIds 应包含已注册 ID");
            assertTrue(!ModernAppIconRegistry.shouldUseOriginalIcon("myaddon:starapp"), "未开启单独原版时应走三风格");

            ModernUiHostConfig.setOriginalIconApp("myaddon:starapp", true);
            assertTrue(ModernAppIconRegistry.shouldUseOriginalIcon("myaddon:starapp"),
                    "玩家单独开启原版图标后应优先跳过注册的 Spec");
            ModernUiHostConfig.clearOriginalIconApps();

            // 校验三种统一风格的前景色解析在不同明暗主题下均有效且不透明
            ModernUiThemeRegistry.setActive(AeroPalette.PIXEL_COBALT.id());
            int darkMonet = ModernAppIconRegistry.resolveGlyphColor(ModernIconStyle.MATERIAL_YOU, 0xFF8A4C, 0xE63946);
            int darkColorful = ModernAppIconRegistry.resolveGlyphColor(ModernIconStyle.COLORFUL_MODERN, 0xFF8A4C, 0xE63946, 0xFF00FFAA);
            int darkGlass = ModernAppIconRegistry.resolveGlyphColor(ModernIconStyle.GLASS_AERO, 0xFF8A4C, 0xE63946);
            assertTrue(((darkMonet >>> 24) & 0xFF) == 0xFF, "暗色莫奈前景应不透明");
            assertTrue(darkColorful == 0xFF00FFAA, "多彩风格应保留指定前景 ARGB");
            assertTrue(((darkGlass >>> 24) & 0xFF) >= 0xF0, "暗色毛玻璃前景应高可见度");

            ModernUiThemeRegistry.setActive(AeroPalette.GLACIER_LIGHT.id());
            int lightMonet = ModernAppIconRegistry.resolveGlyphColor(ModernIconStyle.MATERIAL_YOU, 0xFF8A4C, 0xE63946);
            int lightGlass = ModernAppIconRegistry.resolveGlyphColor(ModernIconStyle.GLASS_AERO, 0xFF8A4C, 0xE63946);
            assertTrue(lightMonet != darkMonet, "浅色与深色主题下的莫奈前景色应自适应变化");
            assertTrue(lightGlass != darkGlass, "浅色与深色主题下的毛玻璃前景色应自适应变化");
            ModernUiThemeRegistry.setActive(AeroPalette.PIXEL_COBALT.id());
        } finally {
            assertTrue(ModernAppIconRegistry.unregister("myaddon:starapp"), "注销已注册 ID 应返回 true");
            assertTrue(!ModernAppIconRegistry.has("myaddon:starapp"), "注销后不应再查到该 ID");
        }
        assertTrue(ModernAppIconRenderer.resolveGlyph("mcphone:camera") == ModernAppIconRenderer.GlyphKind.CAMERA,
                "应解析内置相机图标");
        assertTrue(ModernAppIconRenderer.resolveGlyph("mcphone:reader") == ModernAppIconRenderer.GlyphKind.READER,
                "应解析内置阅读图标");
        assertTrue(ModernAppIconRenderer.resolveGlyph("mcphoneonlinereader:reader") == ModernAppIconRenderer.GlyphKind.ONLINE_READER,
                "应解析在线阅读专属图标");
        assertTrue(ModernAppIconRenderer.resolveGlyph("mcphonebrowser:browser") == ModernAppIconRenderer.GlyphKind.BROWSER_ADDON,
                "应解析浏览器扩展专属图标");
        assertTrue(ModernAppIconRenderer.resolveGlyph("mcphonemodernui:showcase") == ModernAppIconRenderer.GlyphKind.MODERN_UI,
                "应解析现代化 UI 图标");
        assertTrue(ModernAppIconRenderer.resolveGlyph("thirdparty:custom_app") == null,
                "未知第三方 App 应返回 null 走自适应底板");

        // 校验全部 18 套 64x64 SDF 符号：非空、非全满、边缘留白干净、无 NaN
        for (ModernAppIconRenderer.GlyphKind kind : ModernAppIconRenderer.GlyphKind.values()) {
            int lit = 0;
            int total = 64 * 64;
            for (int py = 0; py < 64; py++) {
                for (int px = 0; px < 64; px++) {
                    double a = ModernAppIconRenderer.sampleGlyphAlpha(kind, px, py);
                    assertTrue(!Double.isNaN(a) && a >= 0.0 && a <= 1.0, "SDF 采样值越界: " + kind);
                    if (a > 0.5) lit++;
                }
            }
            double ratio = lit / (double) total;
            assertTrue(ratio >= 0.05 && ratio <= 0.55,
                    "图标 " + kind + " 像素覆盖率异常: " + String.format("%.3f", ratio));
            double corner = ModernAppIconRenderer.sampleGlyphAlpha(kind, 1, 1);
            assertTrue(corner < 0.05, "图标 " + kind + " 角落应保持透明留白");
        }

        // 校验全部 40 枚内置功能图标图集（覆盖在线阅读 22 枚 + 通用 UI 18 枚）
        assertTrue(ModernUiIcon.values().length == 40, "内置功能图标应为 40 枚");
        assertTrue(ModernUiIcon.byName("CHEV_L") == ModernUiIcon.CHEVRON_LEFT, "应支持 CHEV_L 别名");
        assertTrue(ModernUiIcon.byName("rss") == ModernUiIcon.RSS, "应支持忽略大小写查找");
        for (ModernUiIcon icon : ModernUiIcon.values()) {
            int lit = 0;
            for (int py = 0; py < FunctionalIconAtlas.CELL_SIZE; py++) {
                for (int px = 0; px < FunctionalIconAtlas.CELL_SIZE; px++) {
                    double a = FunctionalIconAtlas.sampleIconAlpha(icon, px, py);
                    assertTrue(!Double.isNaN(a) && a >= 0.0 && a <= 1.0, "功能图标 SDF 越界: " + icon);
                    if (a > 0.5) lit++;
                }
            }
            double ratio = lit / (double) (FunctionalIconAtlas.CELL_SIZE * FunctionalIconAtlas.CELL_SIZE);
            assertTrue(ratio >= 0.03 && ratio <= 0.62,
                    "功能图标 " + icon + " 像素覆盖率异常: " + String.format("%.3f", ratio));
            double corner = FunctionalIconAtlas.sampleIconAlpha(icon, 1, 1);
            assertTrue(corner < 0.05, "功能图标 " + icon + " 角落应保持透明留白");
        }
    }

    private static void testSmoothValue() {
        ModernUiHostConfig.setMotionProfile(MotionProfile.EXPRESSIVE);
        SmoothValue sv = new SmoothValue(0f, 12f);
        sv.setTarget(1f);
        for (int i = 0; i < 60; i++) {
            sv.update(0.016f);
        }
        assertTrue(sv.value() > 0.99f, "SmoothValue 应平滑收敛到目标值");

        // 弹簧物理：灵动档位应存在轻微过冲并稳定收敛
        SpringValue spring = SpringValue.spatial(0f);
        spring.setTarget(1f);
        float maxVal = 0f;
        for (int i = 0; i < 90; i++) {
            maxVal = Math.max(maxVal, spring.update(0.016f));
        }
        assertTrue(maxVal > 1.005f && maxVal < 1.12f, "Expressive 空间弹簧应有细腻过冲，实际峰值 " + maxVal);
        assertTrue(spring.isSettled() && Math.abs(spring.value() - 1f) < 0.002f, "弹簧最终应稳定收敛到 1.0");

        // 减弱动效档位应立即到位
        ModernUiHostConfig.setMotionProfile(MotionProfile.REDUCED);
        SpringValue reducedSpring = SpringValue.spatial(0f);
        reducedSpring.setTarget(1f);
        assertTrue(Math.abs(reducedSpring.update(0.016f) - 1f) < 0.001f, "REDUCED 档位弹簧应立即到位");
        ModernUiHostConfig.setMotionProfile(MotionProfile.EXPRESSIVE);

        // 涟漪波纹生命周期
        RippleEffect ripple = new RippleEffect();
        ripple.trigger(50f, 10f, 0, 0, 100, 20);
        assertTrue(ripple.isActive(), "触发后涟漪应处于激活态");
        for (int i = 0; i < 10; i++) ripple.update(0.016f);
        assertTrue(ripple.radiusProgress() > 0.3f, "按住期间涟漪应持续扩散");
        ripple.release();
        for (int i = 0; i < 40; i++) ripple.update(0.016f);
        assertTrue(!ripple.isActive(), "松开后涟漪应平滑淡出并结束");

        // 缓动曲线与骨架屏
        assertTrue(MotionEasing.emphasizedDecelerate(0f) == 0f && MotionEasing.emphasizedDecelerate(1f) == 1f,
                "emphasizedDecelerate 端点应严格为 0 与 1");
        assertTrue(MotionEasing.emphasizedDecelerate(0.5f) > 0.85f, "emphasizedDecelerate 中点应快于线性");
        assertTrue(new AeroShimmer(3).lineHeight(7).lineGap(4).preferredHeight(120) == 29, "AeroShimmer 高度计算错误");

        // 系统级动效控制器：从角落 App 图标放大展开、应用内底栏/子页方向感知、退出缩回图标与文件夹缩回
        PhoneMotionController mc = new PhoneMotionController();
        int cLeft = 10, cTop = 12, cW = 120, cH = 176;
        // 1. 模拟悬停并点击右下角图标 (104, 158, 22x22) 打开聊天
        PhoneMotionController.recordHoveredIcon(104, 158, 22, true);
        PhoneMotionController.setPointerDown(true, 110, 165);
        mc.stepPageTransition("MAIN", false, cLeft, cTop, cW, cH, 0.016f);
        PhoneMotionController.Transform openT = mc.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.APP_OPEN, "MAIN -> CHAT 应触发 APP_OPEN");
        assertTrue(mc.hasActiveAppCloseOrigin(), "打开桌面 App 后应锁定其桌面图标作为退出缩回目标");
        assertTrue(!openT.needsDesktopBackdrop(), "APP_OPEN 时桌面图标应立即退场，不应残留渲染在半透明应用背后");
        assertTrue(openT.scale() < 0.55f, "APP_OPEN 首帧应从接近 App 图标的较小缩放开始放大，实际 " + openT.scale());
        assertTrue(openT.tx() > 0f && openT.ty() > 0f, "点击右下角图标时首帧应从右下方图标处展开");
        assertTrue(openT.hasClip(), "APP_OPEN 必须携带虚拟屏幕内动态裁剪框");
        PhoneMotionController.ClipRect firstClip = openT.clip();
        assertTrue(firstClip.left() >= cLeft && firstClip.top() >= cTop
                        && firstClip.right() <= cLeft + cW && firstClip.bottom() <= cTop + cH,
                "APP_OPEN 首帧裁剪框不得越出虚拟屏幕内容区: " + firstClip);
        assertTrue((firstClip.right() - firstClip.left()) < cW && (firstClip.bottom() - firstClip.top()) < cH,
                "APP_OPEN 首帧裁剪框应从图标尺寸平滑扩张，而非一步占满全屏: " + firstClip);
        for (int i = 0; i < 80; i++) {
            PhoneMotionController.Transform stepT = mc.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);
            if (stepT.hasClip()) {
                PhoneMotionController.ClipRect cl = stepT.clip();
                assertTrue(cl.left() >= cLeft && cl.top() >= cTop
                                && cl.right() <= cLeft + cW && cl.bottom() <= cTop + cH,
                        "APP_OPEN 任意帧（含弹簧过冲）裁剪框均不得越出虚拟屏幕: " + cl);
            }
        }
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.NONE, "APP_OPEN 结束后应回到 NONE");

        // 2. 聊天底部导航栏同级切换：聊天(0) -> 联系人(1) 向右轻滑，联系人(1) -> 聊天(0) 向左轻滑，无缩放失真
        PhoneMotionController.Transform tabRight = mc.stepPageTransition("CHAT_CONTACTS", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.TAB_SWITCH, "CHAT -> CHAT_CONTACTS 应触发 TAB_SWITCH");
        assertTrue(tabRight.tx() > 0f && Math.abs(tabRight.ty()) < 0.01f && Math.abs(tabRight.scale() - 1f) < 0.001f,
                "向右切换底部标签时内容应从右侧轻滑入且不缩放: " + tabRight);
        for (int i = 0; i < 60; i++) mc.stepPageTransition("CHAT_CONTACTS", false, cLeft, cTop, cW, cH, 0.016f);

        PhoneMotionController.Transform tabLeft = mc.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.TAB_SWITCH, "CHAT_CONTACTS -> CHAT 应触发 TAB_SWITCH");
        assertTrue(tabLeft.tx() < 0f && Math.abs(tabLeft.scale() - 1f) < 0.001f,
                "向左切换底部标签时内容应从左侧轻滑入且不缩放: " + tabLeft);
        for (int i = 0; i < 60; i++) mc.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);

        // 3. 应用内子页压栈/出栈方向区分：CHAT -> CHAT_CONVERSATION 右进，返回 CHAT 左退
        PhoneMotionController.Transform pushT = mc.stepPageTransition("CHAT_CONVERSATION", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.SUB_PAGE_PUSH && pushT.tx() > 0f,
                "进入深层子页应触发 SUB_PAGE_PUSH 并从右侧滑入");
        for (int i = 0; i < 60; i++) mc.stepPageTransition("CHAT_CONVERSATION", false, cLeft, cTop, cW, cH, 0.016f);

        PhoneMotionController.Transform popT = mc.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.SUB_PAGE_POP && popT.tx() < 0f,
                "从深层子页返回上级应触发 SUB_PAGE_POP 并从左侧滑入");
        for (int i = 0; i < 60; i++) mc.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);

        // 4. 在应用内任意位置点击（如底部 Home 键）不应破坏已锁定的桌面图标缩回原点
        PhoneMotionController.setPointerDown(true, 70, 195);
        PhoneMotionController.setPointerDown(false, 70, 195);
        assertTrue(mc.beginAppClose(cLeft, cTop, cW, cH), "退出应用应成功启动 APP_CLOSE 缩回动效");
        assertTrue(mc.isClosingApp(), "启动缩回后 isClosingApp 应为 true");
        PhoneMotionController.Transform closeEarly = mc.stepAppClose(cLeft, cTop, cW, cH, 0.016f);
        assertTrue(closeEarly.kind() == PhoneMotionController.TransitionKind.APP_CLOSE && closeEarly.needsDesktopBackdrop(),
                "APP_CLOSE 应启用底层桌面景深并缩回前景窗口");
        assertTrue(closeEarly.scale() > 0.85f && closeEarly.scale() < 1.0f,
                "APP_CLOSE 首帧应从接近全屏平滑起缩，实际 " + closeEarly.scale());
        float prevScale = closeEarly.scale();
        PhoneMotionController.Transform closeLate = closeEarly;
        int closeFrames = 1;
        while (mc.isClosingApp() && closeFrames < 40) {
            PhoneMotionController.Transform stepT = mc.stepAppClose(cLeft, cTop, cW, cH, 0.016f);
            closeFrames++;
            if (mc.isClosingApp()) {
                assertTrue(stepT.scale() <= prevScale + 0.001f, "APP_CLOSE 应单调缩回图标，无反弹出戏");
                assertTrue(stepT.tx() > 0f && stepT.ty() > 0f, "退出右下角图标的应用应朝右下方图标位置收拢");
                PhoneMotionController.ClipRect cl = stepT.clip();
                assertTrue(cl != null && cl.left() >= cLeft && cl.top() >= cTop
                                && cl.right() <= cLeft + cW && cl.bottom() <= cTop + cH,
                        "APP_CLOSE 任意帧裁剪框均不得越出虚拟屏幕: " + cl);
                prevScale = stepT.scale();
                closeLate = stepT;
            }
        }
        assertTrue(!mc.isClosingApp(), "APP_CLOSE 应在 ~0.25s（<40 帧）内干净完成，实际帧数 " + closeFrames);
        assertTrue(closeLate.scale() < 0.35f, "APP_CLOSE 末帧应缩至接近桌面图标尺寸，实际 " + closeLate.scale());

        // 5. 从左上角文件夹打开内部 App，退出时应缩回左上角桌面文件夹图标
        PhoneMotionController.recordLaunchOriginRect(14, 24, 22, true);
        PhoneMotionController.Transform folderT = mc.stepPageTransition("MAIN", true, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(mc.activeTransition() == PhoneMotionController.TransitionKind.FOLDER_OPEN, "展开文件夹应触发 FOLDER_OPEN");
        assertTrue(folderT.hasClip() && folderT.scale() < 0.6f, "FOLDER_OPEN 应从文件夹位置放大并裁剪在屏幕内");
        for (int i = 0; i < 60; i++) mc.stepPageTransition("MAIN", true, cLeft, cTop, cW, cH, 0.016f);

        PhoneMotionController.recordLaunchOriginRect(92, 130, 22, false);
        PhoneMotionController.Transform fromFolderOpen = mc.stepPageTransition("SETTINGS", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(fromFolderOpen.tx() > 0f && fromFolderOpen.ty() > 0f, "从文件夹右下瓷砖启动应从该瓷砖展开");
        for (int i = 0; i < 80; i++) mc.stepPageTransition("SETTINGS", false, cLeft, cTop, cW, cH, 0.016f);

        assertTrue(mc.beginAppClose(cLeft, cTop, cW, cH), "从文件夹内打开的应用退出也应启动 APP_CLOSE");
        PhoneMotionController.Transform fromFolderClose = mc.stepAppClose(cLeft, cTop, cW, cH, 0.06f);
        assertTrue(fromFolderClose.tx() < 0f && fromFolderClose.ty() < 0f,
                "从左上角文件夹内启动的应用，退出回已关闭的桌面时应缩回左上角桌面文件夹图标: " + fromFolderClose);
        mc.finishAppClose();

        PhoneMotionController.beginIconFrame();
        float hovScale = 1f;
        for (int i = 0; i < 15; i++) hovScale = PhoneMotionController.updateIconScale("test:app", true, false);
        assertTrue(hovScale > 1.03f, "悬停图标应弹性放大，实际 " + hovScale);
        float pressScale = 1f;
        for (int i = 0; i < 15; i++) pressScale = PhoneMotionController.updateIconScale("test:app", true, true);
        assertTrue(pressScale < 0.95f, "按下图标应弹性缩小，实际 " + pressScale);
        PhoneMotionController.clearPointerState();

        // 宿主自带原生开合动画（如 MCphone 1.13.0+）时应避让开合与文件夹缩放，但保留标签切换与子页滑入滑出
        PhoneMotionController nativeHost = new PhoneMotionController();
        nativeHost.setHostNativeTransitions(true, true);
        nativeHost.stepPageTransition("MAIN", false, cLeft, cTop, cW, cH, 0.016f);
        PhoneMotionController.Transform nativeFolder = nativeHost.stepPageTransition("MAIN", true, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(nativeFolder.isIdentity(), "宿主自带文件夹动画时应返回 IDENTITY");
        PhoneMotionController.Transform nativeOpen = nativeHost.stepPageTransition("CHAT", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(nativeOpen.isIdentity(), "宿主自带应用展开动画时应返回 IDENTITY");
        assertTrue(!nativeHost.beginAppClose(cLeft, cTop, cW, cH), "宿主自带应用退出动画时不应拦截关闭");
        PhoneMotionController.Transform nativeTab = nativeHost.stepPageTransition("CHAT_CONTACTS", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(nativeHost.activeTransition() == PhoneMotionController.TransitionKind.TAB_SWITCH && !nativeTab.isIdentity(),
                "宿主自带开合动画时仍应保留 TAB_SWITCH");
        for (int i = 0; i < 60; i++) nativeHost.stepPageTransition("CHAT_CONTACTS", false, cLeft, cTop, cW, cH, 0.016f);
        PhoneMotionController.Transform nativeReturn = nativeHost.stepPageTransition("MAIN", false, cLeft, cTop, cW, cH, 0.016f);
        assertTrue(nativeReturn.isIdentity(), "宿主自带返回桌面动画时应返回 IDENTITY");
    }

    private static void testLayoutsAndScroll() {
        AeroColumn col = new AeroColumn().padding(4).gap(2);
        StubWidget a = col.add(new StubWidget(20));
        StubWidget b = col.add(new StubWidget(30));
        AeroRow row = col.add(new AeroRow().gap(4));
        StubWidget r1 = row.add(new StubWidget(16));
        StubWidget r2 = row.add(new StubWidget(16));

        int prefH = col.preferredHeight(100);
        assertTrue(prefH == 78, "Column preferredHeight 期望 78，实际 " + prefH);

        col.layout(10, 20, 100, prefH);
        assertTrue(a.x() == 14 && a.y() == 24 && a.width() == 92 && a.height() == 20, "子项 A 布局错误");
        assertTrue(b.y() == 46 && b.height() == 30, "子项 B 布局错误");
        assertTrue(r1.x() == 14 && r1.width() == 44 && r2.x() == 62 && r2.width() == 44, "Row 均分布局错误");

        AeroScrollView scroll = new AeroScrollView(col);
        scroll.layout(0, 0, 100, 40);
        assertTrue(scroll.maxScroll() == 38, "ScrollView maxScroll 期望 38，实际 " + scroll.maxScroll());
        scroll.scrollTo(999f);
        assertTrue(scroll.maxScroll() == 38, "ScrollView 应限制最大滚动范围");
    }

    private static void testNewComponents() {
        // BottomNavBar & TabScaffold
        AeroTabScaffold scaffold = new AeroTabScaffold();
        StubWidget pageA = new StubWidget(40);
        StubWidget pageB = new StubWidget(40);
        scaffold.addTab("a", "A", "主页", pageA);
        scaffold.addTab("b", "B", "设置", pageB);
        scaffold.layout(0, 0, 120, 160);
        assertTrue(scaffold.selectedIndex() == 0 && scaffold.activePage() == pageA, "TabScaffold 默认应选中第 0 页");
        AeroBottomNavBar nav = scaffold.navBar();
        nav.mouseClicked(nav.x() + nav.width() - 10, nav.y() + 5, ModernWidget.BUTTON_LEFT);
        assertTrue(scaffold.selectedIndex() == 1 && scaffold.activePage() == pageB, "点击右侧 Tab 应切换到第 1 页");

        // SegmentedButton
        AtomicInteger segPicked = new AtomicInteger(-1);
        AeroSegmentedButton seg = new AeroSegmentedButton(List.of("全部", "常用", "收藏"), 0, segPicked::set);
        seg.layout(0, 0, 120, 18);
        seg.mouseClicked(100, 9, ModernWidget.BUTTON_LEFT);
        assertTrue(seg.selectedIndex() == 2 && segPicked.get() == 2, "SegmentedButton 点击第 3 段应选中索引 2");

        // ChipGroup 单选与自动换行
        AeroChipGroup group = new AeroChipGroup().singleSelection(true);
        AeroChip c1 = group.addChip("Material 3", true);
        AeroChip c2 = group.addChip("毛玻璃模糊", false);
        AeroChip c3 = group.addChip("莫奈配色", false);
        int groupH = group.preferredHeight(90);
        assertTrue(groupH >= 36, "窄宽下 ChipGroup 应自动换行，期望高度 >= 36，实际 " + groupH);
        group.layout(0, 0, 90, groupH);
        c2.mouseClicked(c2.x() + 4, c2.y() + 4, ModernWidget.BUTTON_LEFT);
        assertTrue(!c1.isSelected() && c2.isSelected() && !c3.isSelected(), "单选模式 ChipGroup 应自动取消先前选中项");

        // Dropdown (无宿主时点击循环切换)
        AeroDropdown dropdown = new AeroDropdown("模式", List.of("流畅", "节能", "极速"), 0);
        dropdown.layout(0, 0, 120, 20);
        dropdown.mouseClicked(60, 10, ModernWidget.BUTTON_LEFT);
        assertTrue(dropdown.selectedIndex() == 1 && "节能".equals(dropdown.selectedValue()), "Dropdown 点击应切换到下一项");

        // ListTile & FAB & Image
        AtomicBoolean tileClicked = new AtomicBoolean();
        AeroListTile tile = new AeroListTile("外观设置").subtitle("管理主题").onClick(() -> tileClicked.set(true));
        tile.layout(0, 0, 120, tile.preferredHeight(120));
        tile.mouseClicked(20, 10, ModernWidget.BUTTON_LEFT);
        tile.mouseReleased(20, 10, ModernWidget.BUTTON_LEFT);
        assertTrue(tileClicked.get(), "ListTile 点击应触发回调");

        AtomicBoolean fabClicked = new AtomicBoolean();
        AeroFab fab = new AeroFab("+", "新建", () -> fabClicked.set(true));
        fab.layout(80, 100, fab.preferredWidth(), fab.preferredHeight(100));
        fab.mouseClicked(90, 110, ModernWidget.BUTTON_LEFT);
        fab.mouseReleased(90, 110, ModernWidget.BUTTON_LEFT);
        assertTrue(fabClicked.get(), "AeroFab 点击应触发回调");

        AtomicBoolean imgClicked = new AtomicBoolean();
        AeroImage avatar = AeroImage.ofAvatar("MC", 0xFF4C8DFF).size(24).onClick(() -> imgClicked.set(true));
        avatar.layout(0, 0, 24, 24);
        avatar.mouseClicked(12, 12, ModernWidget.BUTTON_LEFT);
        assertTrue(imgClicked.get(), "AeroImage 点击应触发回调");
    }

    private static void testAdvancedTextInputs() {
        AeroTextField field = new AeroTextField("输入").clearable(true);
        field.layout(0, 0, 120, 18);
        field.onFocusChanged(true);
        field.setText("Hello");
        // 光标左移并插入
        field.keyPressed(GLFW_KEY_LEFT, 0, 0);
        field.charTyped('!', 0);
        assertTrue("Hell!o".equals(field.text()), "光标中间插入失败，实际: " + field.text());

        // Ctrl+A 全选 + Ctrl+C 复制 + Backspace 删除 + Ctrl+V 粘贴
        field.keyPressed(GLFW_KEY_A, 0, GLFW_MOD_CTRL);
        assertTrue("Hell!o".equals(field.selectedText()), "Ctrl+A 应全选文本");
        field.keyPressed(GLFW_KEY_C, 0, GLFW_MOD_CTRL);
        field.keyPressed(GLFW_KEY_BACKSPACE, 0, 0);
        assertTrue(field.text().isEmpty(), "退格应清空选中文本");
        field.keyPressed(GLFW_KEY_V, 0, GLFW_MOD_CTRL);
        assertTrue("Hell!o".equals(field.text()), "Ctrl+V 应粘贴剪贴板文本，实际: " + field.text());

        // Shift+Left 选区 + Delete
        field.keyPressed(GLFW_KEY_LEFT, 0, GLFW_MOD_SHIFT);
        field.keyPressed(GLFW_KEY_DELETE, 0, 0);
        assertTrue("Hell!".equals(field.text()), "Shift+Left + Delete 应删除末尾字符，实际: " + field.text());

        // 点击右侧清除按钮
        field.mouseClicked(field.x() + field.width() - 5, 9, ModernWidget.BUTTON_LEFT);
        assertTrue(field.text().isEmpty(), "点击清除按钮应清空文本");

        // 密码模式禁止 Ctrl+C 复制明文
        AeroTextField pwd = new AeroTextField("密码").password(true);
        pwd.onFocusChanged(true);
        pwd.setText("secret123");
        pwd.keyPressed(GLFW_KEY_A, 0, GLFW_MOD_CTRL);
        pwd.keyPressed(GLFW_KEY_C, 0, GLFW_MOD_CTRL);
        // 剪贴板应仍保持旧值 "Hell!o" 而非 "secret123"
        field.keyPressed(GLFW_KEY_V, 0, GLFW_MOD_CTRL);
        assertTrue("Hell!o".equals(field.text()), "密码模式不应允许 Ctrl+C 复制明文");

        // 多行 TextArea 测试
        AeroTextArea area = new AeroTextArea("备注").maxLength(100);
        area.onFocusChanged(true);
        area.setText("Line1");
        area.keyPressed(GLFW_KEY_ENTER, 0, 0);
        area.charTyped('A', 0);
        area.charTyped('B', 0);
        assertTrue("Line1\nAB".equals(area.text()), "TextArea Enter 换行失败，实际: " + area.text());
        area.keyPressed(GLFW_KEY_UP, 0, 0);
        area.keyPressed(GLFW_KEY_HOME, 0, 0);
        area.charTyped('#', 0);
        assertTrue("#Line1\nAB".equals(area.text()), "TextArea 上移+Home 插入失败，实际: " + area.text());
        area.keyPressed(GLFW_KEY_A, 0, GLFW_MOD_CTRL);
        area.keyPressed(GLFW_KEY_X, 0, GLFW_MOD_CTRL);
        assertTrue(area.text().isEmpty(), "TextArea Ctrl+X 剪切应清空内容");
        area.keyPressed(GLFW_KEY_V, 0, GLFW_MOD_CTRL);
        assertTrue("#Line1\nAB".equals(area.text()), "TextArea Ctrl+V 粘贴应还原多行内容");
    }

    private static void testNestedFocusAndSdl263Keys() {
        // 完整模拟 ModernUiShowcasePage 嵌套树：ModernPhonePage -> AeroTabScaffold -> AeroScrollView -> AeroColumn -> AeroCard -> TextField / TextArea
        AeroColumn tabCol = new AeroColumn().padding(2).gap(6);
        AeroCard card1 = tabCol.add(new AeroCard());
        AeroTextField field = card1.add(new AeroTextField("输入"));
        field.setText("Hi");
        AeroButton dummyBtn = card1.add(new AeroButton("按钮", () -> {}));

        AeroCard card2 = tabCol.add(new AeroCard());
        AeroTextArea area = card2.add(new AeroTextArea("多行").height(48));
        area.setText("A");

        AeroTabScaffold scaffold = new AeroTabScaffold();
        scaffold.addTab("in", "✎", "输入", new AeroScrollView(tabCol));

        ModernPhonePage page = new ModernPhonePage(simplePage("测试", scaffold));
        page.onResize(new PhoneViewport(0, 0, 140, 220, 1.0));

        assertTrue(!page.capturesKeyboard(), "未点击输入框前 capturesKeyboard 应为 false");

        // 1. 通过顶层 page.mouseClicked 点击嵌套在 Card 里的单行输入框末尾
        assertTrue(page.mouseClicked(field.x() + 60, field.y() + 6, ModernWidget.BUTTON_LEFT),
                "点击嵌套 AeroTextField 应消费鼠标事件");
        assertTrue(page.capturesKeyboard(), "点击嵌套 AeroTextField 后 capturesKeyboard 应为 true");

        // 2. 输入字符（含中文）
        assertTrue(page.charTyped('!', 0), "聚焦时 charTyped 应送达嵌套 AeroTextField");
        assertTrue(page.charTyped('中', 0), "聚焦时中文 charTyped 应送达嵌套 AeroTextField");
        assertTrue("Hi!中".equals(field.text()), "嵌套输入框输入失败，实际: " + field.text());

        // 3. 模拟 MC 26.3 SDL3 键码：Backspace=(keycode=8, scancode=42)
        assertTrue(page.keyPressed(8, 42, 0), "MC 26.3 SDL3 Backspace 应被消费");
        assertTrue("Hi!".equals(field.text()), "SDL3 Backspace 应删除最后一个字符，实际: " + field.text());

        // 4. 模拟 MC 26.3 SDL3 Right Shift (mod=2) + Left Arrow=(1073741904, 80) + Delete=(127, 76)
        assertTrue(!ModernKeyCodes.isCtrlOrCmdDown(97, 4, 2), "SDL3 Right Shift (mod=2) 不应误判为 Ctrl");
        assertTrue(page.keyPressed(1073741904, 80, 2), "SDL3 RightShift+Left 应被消费");
        assertTrue("!".equals(field.selectedText()), "SDL3 RightShift+Left 应选中末尾感叹号，实际: " + field.selectedText());
        assertTrue(page.keyPressed(127, 76, 0), "SDL3 Delete 应被消费");
        assertTrue("Hi".equals(field.text()), "SDL3 Delete 应删除选中字符，实际: " + field.text());

        // 5. 模拟 MC 26.3 SDL3 Ctrl+A / Ctrl+C / Backspace / Ctrl+V (Left Ctrl mod=64)
        assertTrue(page.keyPressed(97, 4, 64), "SDL3 Ctrl+A 应被消费");
        assertTrue("Hi".equals(field.selectedText()), "SDL3 Ctrl+A 应全选");
        assertTrue(page.keyPressed(99, 6, 64), "SDL3 Ctrl+C 应被消费");
        assertTrue(page.keyPressed(8, 42, 0), "SDL3 Backspace 应清空全选文本");
        assertTrue(field.text().isEmpty(), "清空后应为空");
        assertTrue(page.keyPressed(118, 25, 64), "SDL3 Ctrl+V 应粘贴");
        assertTrue("Hi".equals(field.text()), "SDL3 Ctrl+V 应恢复 Hi，实际: " + field.text());

        // 6. 切换到第二个 Card 的 AeroTextArea（前一个输入框应失焦）
        assertTrue(page.mouseClicked(area.x() + 6, area.y() + 6, ModernWidget.BUTTON_LEFT),
                "点击第二个卡片内的 AeroTextArea 应消费点击");
        assertTrue(page.capturesKeyboard(), "聚焦 AeroTextArea 时 capturesKeyboard 应为 true");
        assertTrue(!field.capturesKeyboard(), "切换焦点后旧 AeroTextField 应失焦");
        assertTrue(page.keyPressed(13, 40, 0), "SDL3 Enter 应换行");
        assertTrue(page.charTyped('B', 0), "TextArea 应接收字符");
        assertTrue("A\nB".equals(area.text()), "TextArea SDL3 换行输入失败，实际: " + area.text());
        assertTrue(page.keyPressed(8, 42, 0), "TextArea SDL3 Backspace 应删除 B");
        assertTrue("A\n".equals(area.text()), "TextArea SDL3 Backspace 失败，实际: " + area.text());

        // 7. 点击普通按钮后应失焦，不再抢占背包键
        page.mouseClicked(dummyBtn.x() + 6, dummyBtn.y() + 6, ModernWidget.BUTTON_LEFT);
        assertTrue(!page.capturesKeyboard(), "点击普通按钮后 capturesKeyboard 应恢复为 false");
    }

    private static void testTextInputAndImBlockerBridge() {
        ModernTextInputBridge.clearFocus();
        assertTrue(!ModernTextInputBridge.hasFocusedInput(), "clearFocus 后应无聚焦输入框");

        // 1. 焦点归属与切换竞态保护：A -> true, B -> true, A -> false 不应误关 B 的 IME
        Object ownerA = new Object();
        Object ownerB = new Object();
        ModernTextInputBridge.setFocused(ownerA, true);
        assertTrue(ModernTextInputBridge.hasFocusedInput(), "ownerA 聚焦后 hasFocusedInput 应为 true");

        ModernTextInputBridge.setFocused(ownerB, true);
        assertTrue(ModernTextInputBridge.hasFocusedInput(), "ownerB 接管焦点后 hasFocusedInput 应保持 true");

        ModernTextInputBridge.setFocused(ownerA, false);
        assertTrue(ModernTextInputBridge.hasFocusedInput(), "旧 ownerA 延迟失焦绝不应关闭 ownerB 的输入法会话");

        ModernTextInputBridge.setFocused(ownerB, false);
        assertTrue(!ModernTextInputBridge.hasFocusedInput(), "当前 ownerB 失焦后 hasFocusedInput 应恢复为 false");

        // 重复失焦与 null owner 安全
        ModernTextInputBridge.setFocused(ownerA, false);
        ModernTextInputBridge.setFocused(null, true);
        assertTrue(!ModernTextInputBridge.hasFocusedInput(), "null owner 不应占据焦点");

        // clearFocus 复位验证
        ModernTextInputBridge.setFocused(ownerA, true);
        assertTrue(ModernTextInputBridge.hasFocusedInput(), "重新聚焦后应为 true");
        ModernTextInputBridge.clearFocus();
        assertTrue(!ModernTextInputBridge.hasFocusedInput(), "clearFocus 应可靠清空焦点归属");

        // 2. 真实组件（AeroTextField <-> AeroTextArea）焦点交接验证
        AeroTextField tf = new AeroTextField("单行");
        AeroTextArea ta = new AeroTextArea("多行");
        tf.onFocusChanged(true);
        assertTrue(ModernTextInputBridge.hasFocusedInput(), "AeroTextField 聚焦应激活输入法桥");
        ta.onFocusChanged(true);
        tf.onFocusChanged(false);
        assertTrue(ModernTextInputBridge.hasFocusedInput(), "切换到 AeroTextArea 后旧 TextField 失焦不应关闭输入法桥");
        ta.onInputCancelled();
        assertTrue(!ModernTextInputBridge.hasFocusedInput(), "AeroTextArea 取消输入后应关闭输入法桥");

        // 3. 无头环境安全验证（未启动 Minecraft 时绝不抛异常）
        boolean imLoaded = ImBlockerBridge.isImBlockerLoaded();
        assertTrue(!imLoaded, "无头自测环境不应检测到 IMBlocker");
        ImBlockerBridge.setTextInputFocused(true);
        ImBlockerBridge.updateCursorArea(48, 96, 9);
        ImBlockerBridge.setTextInputFocused(false);
        ModernTextInputBridge.updateCursorArea(null, 48, 96, 9);
        ModernTextInputBridge.clearFocus();
    }

    private static void testOverlaysAndPageTransitions() {
        ModernSubPage p1 = simplePage("主页", new StubWidget(50));
        ModernSubPage p2 = simplePage("详情", new StubWidget(50));
        ModernPhonePage page = new ModernPhonePage(p1);
        page.onResize(new PhoneViewport(0, 0, 140, 220, 1.0));

        // 压栈触发平滑转场
        page.push(p2);
        assertTrue(page.stackDepth() == 2 && page.isTransitioning(), "push 后应进入转场动画状态");
        page.stepTransition(0.30f);
        assertTrue(!page.isTransitioning(), "转场动画推进 0.30s 后应完成");

        // 弹出 Dialog 时，onBack() 应优先关闭 Dialog 而不是 pop 页面
        AtomicBoolean dismissed = new AtomicBoolean();
        AeroDialog dialog = new AeroDialog("确认").message("测试弹窗").onDismiss(() -> dismissed.set(true));
        page.showDialog(dialog);
        assertTrue(page.hasOverlay(), "showDialog 后 hasOverlay 应为 true");
        assertTrue(page.onBack(), "存在弹窗时 onBack 应被消费");
        assertTrue(dismissed.get() && dialog.isDismissing(), "onBack 应触发弹窗关闭");
        assertTrue(page.stackDepth() == 2, "关闭弹窗时不应误 pop 子页面");
        for (int i = 0; i < 60; i++) dialog.stepAnimation(0.016f);
        assertTrue(dialog.isFinished(), "Dialog 退场动画完成后 isFinished 应为 true");

        // BottomSheet 测试（点击遮罩区域关闭）
        AeroBottomSheet sheet = new AeroBottomSheet("操作").addAction("选项1", () -> {});
        page.showBottomSheet(sheet);
        for (int i = 0; i < 30; i++) sheet.stepAnimation(0.016f);
        // 点击顶部遮罩区域（y=5 在抽屉上方）
        sheet.mouseClicked(70, 5, ModernWidget.BUTTON_LEFT);
        assertTrue(sheet.isDismissing(), "点击 BottomSheet 遮罩区域应关闭抽屉");
        for (int i = 0; i < 60; i++) sheet.stepAnimation(0.016f);
        assertTrue(sheet.isFinished(), "BottomSheet 退场动画完成后 isFinished 应为 true");

        // 无覆层时 onBack() 执行 pop 并触发返程转场
        assertTrue(page.onBack(), "无覆层时 onBack 应 pop 子页面");
        assertTrue(page.stackDepth() == 1 && page.isTransitioning(), "pop 后应回到深度 1 并触发退场动画");
        page.stepTransition(0.30f);
        assertTrue(!page.isTransitioning(), "pop 动画完成后 isTransitioning 应为 false");
    }

    private static void testQuickControlCenter() {
        QuickControlCenter qc = new QuickControlCenter();
        qc.updateBounds(10, 20, 120, 200);
        assertTrue(!qc.isActive() && !qc.isOpen(), "初始状态下快捷控制中心应关闭");

        // 1. 点击状态栏并松手（轻点打开）
        assertTrue(qc.mouseClicked(60, 24, 0, null), "点击状态栏应被快捷控制中心拦截");
        assertTrue(qc.isPulling(), "按下状态栏后应进入下拉手势态");
        assertTrue(qc.mouseReleased(60, 24, 0), "松手应消费事件");
        assertTrue(qc.isOpen(), "轻点状态栏后应打开快捷控制中心");
        for (int i = 0; i < 60; i++) qc.stepAnimation(0.016f);
        qc.updateBounds(10, 20, 120, 200);
        assertTrue(qc.openProgress() > 0.98f, "展开动画应收敛到 1.0");

        // 2. 点击 2x2 磁贴：切主题、切毛玻璃、切光晕
        String beforeTheme = ModernUiThemeRegistry.active().id();
        qc.mouseClicked(qc.tileCenterX(0), qc.tileCenterY(0), 0, null);
        assertTrue(!beforeTheme.equals(ModernUiThemeRegistry.active().id()), "点击主题磁贴应切换莫奈配色");

        boolean beforeBlur = ModernUiHostConfig.isBackdropBlurEnabled();
        qc.mouseClicked(qc.tileCenterX(1), qc.tileCenterY(1), 0, null);
        assertTrue(ModernUiHostConfig.isBackdropBlurEnabled() != beforeBlur, "点击毛玻璃磁贴应切换模糊开关");

        boolean beforeSheen = ModernUiHostConfig.isHostScreenSheenEnabled();
        qc.mouseClicked(qc.tileCenterX(2), qc.tileCenterY(2), 0, null);
        assertTrue(ModernUiHostConfig.isHostScreenSheenEnabled() != beforeSheen, "点击光晕磁贴应切换光晕开关");

        // 3. 拖动实体度与圆角滑块
        qc.mouseClicked(qc.sliderLeftX(0) + qc.sliderWidth(0) / 2.0, qc.sliderCenterY(0), 0, null);
        qc.mouseDragged(qc.sliderLeftX(0) + qc.sliderWidth(0), qc.sliderCenterY(0), 0);
        qc.mouseReleased(qc.sliderLeftX(0) + qc.sliderWidth(0), qc.sliderCenterY(0), 0);
        assertTrue(ModernUiHostConfig.getSurfaceOpacity() >= 0.98f, "拖动实体度滑块到最右应接近 1.0");

        qc.mouseClicked(qc.sliderLeftX(1) + qc.sliderWidth(1) / 2.0, qc.sliderCenterY(1), 0, null);
        qc.mouseReleased(qc.sliderLeftX(1) + qc.sliderWidth(1) / 2.0, qc.sliderCenterY(1), 0);
        assertTrue(ModernUiHostConfig.getCornerRadius() >= 5 && ModernUiHostConfig.getCornerRadius() <= 7,
                "点击圆角滑块中点应约为 6px，实际 " + ModernUiHostConfig.getCornerRadius());

        // 4. 点击设置齿轮应关闭控制中心并回调打开完整设置页
        AtomicBoolean openedSettings = new AtomicBoolean();
        qc.mouseClicked(qc.gearCenterX(), qc.gearCenterY(), 0, () -> openedSettings.set(true));
        assertTrue(openedSettings.get() && !qc.isOpen(), "点击齿轮应触发打开完整设置页并收起控制中心");

        // 5. 重新下拉并按 SDL3 ESC (27, 41) 关闭
        qc.mouseClicked(60, 24, 0, null);
        qc.mouseDragged(60, 120, 0);
        qc.mouseReleased(60, 120, 0);
        assertTrue(qc.isOpen(), "从状态栏下拉并松手应展开控制中心");
        assertTrue(qc.keyPressed(27, 41), "SDL3 ESC 应关闭控制中心");
        assertTrue(!qc.isOpen(), "按 ESC 后控制中心应关闭");
    }

    private static void testResponsiveContainers() {
        StubWidget phoneView = new StubWidget(60);
        StubWidget tabletView = new StubWidget(60);
        AeroResponsiveLayout responsive = new AeroResponsiveLayout(phoneView, tabletView);

        responsive.layout(0, 0, 120, 200);
        assertTrue(!responsive.isTabletActive(), "竖屏 120x200 应激活手机布局");
        assertTrue(phoneView.width() == 120 && phoneView.height() == 200, "手机布局尺寸应匹配视口");

        responsive.layout(0, 0, 260, 160);
        assertTrue(responsive.isTabletActive(), "横屏 260x160 应激活平板布局");
        assertTrue(tabletView.width() == 260 && tabletView.height() == 160, "平板布局尺寸应匹配视口");

        StubWidget left = new StubWidget(80);
        StubWidget right = new StubWidget(80);
        AeroSplitPane split = new AeroSplitPane(left, right).leftRatio(0.4f).gap(6);
        split.layout(0, 0, 260, 160);
        assertTrue(left.width() > 60 && right.width() > 100 && right.x() > left.x() + left.width(),
                "AeroSplitPane 应正确划分左右双栏");
        split.setLeftVisible(false);
        assertTrue(right.width() == 260, "隐藏左栏后右栏应铺满全宽");

        AeroTabScaffold scaffold = new AeroTabScaffold().adaptiveRail(true);
        StubWidget tab0 = new StubWidget(50);
        StubWidget tab1 = new StubWidget(50);
        scaffold.addTab("a", "", "书架", tab0);
        scaffold.addTab("b", "", "搜索", tab1);
        scaffold.layout(0, 0, 120, 200);
        assertTrue(!scaffold.isUsingRail(), "竖屏手机应使用底部导航栏");
        scaffold.layout(0, 0, 260, 160);
        assertTrue(scaffold.isUsingRail(), "横屏平板应自动切换为左侧 Navigation Rail");
        assertTrue(tab0.x() > 30 && tab0.height() == 160, "左侧 Rail 模式下内容区应占满垂直高度");
        assertTrue(scaffold.mouseClicked(10, 32, ModernWidget.BUTTON_LEFT), "点击左侧 Rail 第二项应消费事件");
        assertTrue(scaffold.selectedIndex() == 1, "点击左侧 Rail 第二项应切换到 Tab 1");
    }

    private static void testI18nResources() throws Exception {
        assertTrue("Hello 42".equals(ModernI18n.tr("nonexistent.key", "Hello %s", 42)),
                "ModernI18n 无头环境应安全回退格式化默认文案");

        java.util.Map<String, String> zh = loadLangJson("assets/mcphonemodernui/lang/zh_cn.json");
        java.util.Map<String, String> en = loadLangJson("assets/mcphonemodernui/lang/en_us.json");
        assertTrue(zh.size() >= 80, "zh_cn.json 应包含完整本地化键，实际 " + zh.size());
        assertTrue(zh.keySet().equals(en.keySet()),
                "zh_cn.json 与 en_us.json 键集合必须完全一致");
        for (String key : zh.keySet()) {
            String zv = zh.get(key);
            String ev = en.get(key);
            assertTrue(zv != null && !zv.isBlank(), "zh_cn.json 存在空值键: " + key);
            assertTrue(ev != null && !ev.isBlank(), "en_us.json 存在空值键: " + key);
        }
    }

    private static java.util.Map<String, String> loadLangJson(String resourcePath) throws Exception {
        try (var in = ModernUiSelfTest.class.getClassLoader().getResourceAsStream(resourcePath)) {
            assertTrue(in != null, "缺少语言文件资源: " + resourcePath);
            String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            java.util.Map<String, String> map = new java.util.LinkedHashMap<>();
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\"([^\"]+)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
                    .matcher(json);
            while (m.find()) {
                String prev = map.put(m.group(1), m.group(2));
                assertTrue(prev == null, "语言文件存在重复键 " + m.group(1) + ": " + resourcePath);
            }
            return map;
        }
    }

    private static ModernSubPage simplePage(String title, ModernWidget root) {
        return new ModernSubPage() {
            @Override public String title() { return title; }
            @Override public ModernWidget rootWidget() { return root; }
        };
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class StubWidget extends AbstractModernWidget {
        private final int prefH;
        StubWidget(int prefH) { this.prefH = prefH; }
        @Override public int preferredHeight(int availableWidth) { return prefH; }
        @Override public void render(AeroGraphics g) {}
    }
}

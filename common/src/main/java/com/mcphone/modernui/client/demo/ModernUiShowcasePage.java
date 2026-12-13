package com.mcphone.modernui.client.demo;

import com.mcphone.modernui.api.compat.ExternalModernUiData;
import com.mcphone.modernui.api.compat.ModernUiExternalBridge;
import com.mcphone.modernui.api.compat.SystemAccentBridge;
import com.mcphone.modernui.api.compat.SystemAccentData;
import com.mcphone.modernui.api.component.AeroButton;
import com.mcphone.modernui.api.component.AeroCard;
import com.mcphone.modernui.api.component.AeroChipGroup;
import com.mcphone.modernui.api.component.AeroDropdown;
import com.mcphone.modernui.api.component.AeroFab;
import com.mcphone.modernui.api.component.AeroImage;
import com.mcphone.modernui.api.component.AeroLabel;
import com.mcphone.modernui.api.component.AeroListTile;
import com.mcphone.modernui.api.component.AeroSegmentedButton;
import com.mcphone.modernui.api.component.AeroShimmer;
import com.mcphone.modernui.api.component.AeroSlider;
import com.mcphone.modernui.api.component.AeroSwitch;
import com.mcphone.modernui.api.component.AeroTextArea;
import com.mcphone.modernui.api.component.AeroTextField;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.motion.MotionProfile;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.overlay.AeroBottomSheet;
import com.mcphone.modernui.api.overlay.AeroDialog;
import com.mcphone.modernui.api.page.ModernPhonePage;
import com.mcphone.modernui.api.page.ModernSubPage;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernIconStyle;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.api.widget.AbstractModernWidget;
import com.mcphone.modernui.api.widget.AeroColumn;
import com.mcphone.modernui.api.widget.AeroRow;
import com.mcphone.modernui.api.widget.AeroScrollView;
import com.mcphone.modernui.api.widget.AeroTabScaffold;
import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.client.render.ModernAppIconRenderer;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.core.client.PhoneScreenRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 内置 Material 3 Expressive 现代化 UI 控制中心与组件实验室（全量接入客户端国际化）。
 *
 * <p>主页所有开关与滑块均实时作用于全局主题与主程序渲染并持久化；
 * 点击「组件实验室」可体验平滑转场、模态弹窗、底部抽屉、底部导航栏、筛选标签、FAB 与多行输入。</p>
 */
public final class ModernUiShowcasePage extends ModernPhonePage {

    public ModernUiShowcasePage() {
        super();
        setRoot(buildHomePage());
    }

    private static String tr(String key, String fallback, Object... args) {
        return ModernI18n.tr(key, fallback, args);
    }

    private ModernSubPage buildHomePage() {
        AeroColumn rootList = new AeroColumn().padding(2).gap(6);

        // 1. 莫奈动态主题卡片
        AeroCard themeCard = rootList.add(new AeroCard());
        themeCard.add(new AeroLabel(tr("mcphonemodernui.showcase.theme.title", "莫奈动态主题"))
                .style(AeroLabel.Style.TITLE));
        themeCard.add(new AeroLabel(() -> tr("mcphonemodernui.showcase.theme.current", "当前: %s",
                ModernUiThemeRegistry.active().displayName()))
                .style(AeroLabel.Style.SUBTLE));

        AeroRow themeActions = themeCard.add(new AeroRow().gap(5));
        themeActions.add(new AeroButton(tr("mcphonemodernui.showcase.theme.cycle", "切换莫奈配色"), () -> {
            ModernUiTheme next = ModernUiThemeRegistry.cycleNext();
            showToast(tr("mcphonemodernui.showcase.theme.switched", "已切换: %s", next.displayName()));
        }).accent(true));
        themeActions.add(new AeroButton(tr("mcphonemodernui.showcase.theme.follow_system", "跟随系统配色"), () -> {
            if (SystemAccentBridge.applySystemTheme()) {
                SystemAccentData sys = SystemAccentBridge.currentData();
                showToast(tr("mcphonemodernui.showcase.theme.system_synced", "已同步系统色 %s (%s)",
                        sys.accentHex(), sys.modeLabel()));
            } else {
                showToast(tr("mcphonemodernui.showcase.theme.system_failed", "未能读取当前系统配色"));
            }
        }));
        themeCard.add(new AeroLabel(() -> {
            SystemAccentData sys = SystemAccentBridge.currentData();
            return sys.available()
                    ? tr("mcphonemodernui.showcase.theme.system_status", "系统配色: %s · %s (%s)",
                            sys.accentHex(), sys.modeLabel(), sys.platform())
                    : tr("mcphonemodernui.showcase.theme.system_none", "系统配色: 未检测到");
        }).style(AeroLabel.Style.SUBTLE));
        themeCard.add(new AeroButton(tr("mcphonemodernui.showcase.open_lab", "组件实验室 (弹窗/抽屉/导航)"),
                () -> push(buildComponentLabPage())));

        // 2. 真正的 Modern UI 模组软联动卡片
        AeroCard bridgeCard = rootList.add(new AeroCard());
        bridgeCard.add(new AeroLabel(tr("mcphonemodernui.showcase.bridge.title", "Modern UI (icyllis) 联动"))
                .style(AeroLabel.Style.TITLE));
        bridgeCard.add(new AeroLabel(() -> {
            ExternalModernUiData d = ModernUiExternalBridge.currentData();
            if (!d.isLinked()) {
                return tr("mcphonemodernui.showcase.bridge.unlinked", "状态: 未检测到 (使用内置高清渲染)");
            }
            String fontInfo = d.primaryFontFamily().isEmpty() ? "" : (" · " + d.primaryFontFamily());
            return tr("mcphonemodernui.showcase.bridge.linked", "状态: 已联动 (%s)%s", d.source(), fontInfo);
        }).style(AeroLabel.Style.SUBTLE));
        bridgeCard.add(new AeroLabel(() -> {
            ExternalModernUiData d = ModernUiExternalBridge.currentData();
            if (!d.isLinked()) {
                return tr("mcphonemodernui.showcase.bridge.hint", "安装 Modern UI 后可自动同步配色与矢量字体");
            }
            String roundState = d.roundedShapes()
                    ? tr("mcphonemodernui.common.on", "开启")
                    : tr("mcphonemodernui.common.off", "关闭");
            return tr("mcphonemodernui.showcase.bridge.detail", "主色 %s · 模糊半径 %s · 圆角 %s",
                    d.accentHex(), d.blurRadius(), roundState);
        }).style(AeroLabel.Style.SUBTLE));
        bridgeCard.add(new AeroButton(tr("mcphonemodernui.showcase.bridge.sync_btn", "同步 Modern UI 数据"), () -> {
            if (ModernUiExternalBridge.applySyncedTheme()) {
                ExternalModernUiData d = ModernUiExternalBridge.currentData();
                showToast(tr("mcphonemodernui.showcase.bridge.synced", "已同步 Modern UI 配色 %s", d.accentHex()));
            } else {
                showToast(tr("mcphonemodernui.showcase.bridge.sync_failed", "未检测到 Modern UI 配置或模组"));
            }
        }));

        // 3. 系统外壳与实时材质控制卡片（所有项均实时生效并持久化）
        AeroCard controlsCard = rootList.add(new AeroCard());
        controlsCard.add(new AeroLabel(tr("mcphonemodernui.showcase.controls.title", "系统外观与实时材质"))
                .style(AeroLabel.Style.TITLE));
        controlsCard.add(new AeroSwitch(tr("mcphonemodernui.showcase.controls.host_aero", "接管主程序外壳"),
                ModernUiHostConfig.isHostAeroEnabled(), checked -> {
            ModernUiHostConfig.setHostAeroEnabled(checked);
            showToast(checked
                    ? tr("mcphonemodernui.showcase.controls.host_aero_on", "已启用现代化机身与系统栏")
                    : tr("mcphonemodernui.showcase.controls.host_aero_off", "已恢复原版手机外壳"));
        }));
        controlsCard.add(new AeroSwitch(tr("mcphonemodernui.showcase.controls.blur", "26.3 毛玻璃背景模糊"),
                ModernUiHostConfig.isBackdropBlurEnabled(), checked -> {
            ModernUiHostConfig.setBackdropBlurEnabled(checked);
            showToast(checked
                    ? tr("mcphonemodernui.showcase.controls.blur_on", "已开启 GPU 通透毛玻璃模糊")
                    : tr("mcphonemodernui.showcase.controls.blur_off", "已切换为纯净实体莫奈背景"));
        }));
        controlsCard.add(new AeroSwitch(tr("mcphonemodernui.showcase.controls.sheen", "莫奈顶部氛围光晕"),
                ModernUiHostConfig.isHostScreenSheenEnabled(), checked -> {
            ModernUiHostConfig.setHostScreenSheenEnabled(checked);
            showToast(checked
                    ? tr("mcphonemodernui.showcase.controls.sheen_on", "已开启莫奈氛围光晕")
                    : tr("mcphonemodernui.showcase.controls.sheen_off", "已关闭氛围光晕"));
        }));

        float initialOpacityNorm = (ModernUiHostConfig.getSurfaceOpacity() - 0.35f) / 0.65f;
        controlsCard.add(new AeroSlider(tr("mcphonemodernui.showcase.controls.opacity", "界面实体度 (低=更通透)"),
                initialOpacityNorm, v -> {
            float opacity = 0.35f + v * 0.65f;
            ModernUiHostConfig.setSurfaceOpacity(opacity);
        }));

        float initialRadiusNorm = ModernUiHostConfig.getCornerRadius() / 12f;
        controlsCard.add(new AeroSlider(tr("mcphonemodernui.showcase.controls.radius", "卡片圆角弧度 (0-12px)"),
                initialRadiusNorm, v -> {
            int r = Math.round(v * 12f);
            ModernUiHostConfig.setCornerRadius(r);
        }));

        ModernIconStyle[] iconStyles = ModernIconStyle.values();
        List<String> iconStyleLabels = List.of(
                ModernIconStyle.MATERIAL_YOU.displayName(),
                ModernIconStyle.COLORFUL_MODERN.displayName(),
                ModernIconStyle.GLASS_AERO.displayName(),
                ModernIconStyle.VANILLA.displayName()
        );
        controlsCard.add(new AeroDropdown(
                tr("mcphonemodernui.showcase.controls.icon_style", "桌面图标样式"),
                iconStyleLabels,
                ModernUiHostConfig.getIconStyle().ordinal()
        ).host(this).onSelected((idx, label) -> {
            if (idx >= 0 && idx < iconStyles.length) {
                ModernUiHostConfig.setIconStyle(iconStyles[idx]);
                showToast(tr("mcphonemodernui.showcase.controls.icon_style_changed", "图标样式: %s", label));
            }
        }));

        controlsCard.add(new AeroListTile(tr("mcphonemodernui.showcase.controls.per_app_icons", "单独应用原本图标"))
                .subtitle(() -> {
                    int count = ModernUiHostConfig.getOriginalIconApps().size();
                    return count == 0
                            ? tr("mcphonemodernui.showcase.controls.per_app_icons_none", "全部跟随全局图标样式")
                            : tr("mcphonemodernui.showcase.controls.per_app_icons_count", "已单独保留 %s 个应用原图标", count);
                })
                .chevron(true)
                .onClick(() -> push(buildPerAppIconPage())));

        MotionProfile[] motionProfiles = MotionProfile.values();
        List<String> motionLabels = List.of(
                MotionProfile.EXPRESSIVE.displayName(),
                MotionProfile.GENTLE.displayName(),
                MotionProfile.SNAPPY.displayName(),
                MotionProfile.REDUCED.displayName()
        );
        controlsCard.add(new AeroDropdown(
                tr("mcphonemodernui.showcase.controls.motion_profile", "系统动效手感"),
                motionLabels,
                ModernUiHostConfig.getMotionProfile().ordinal()
        ).host(this).onSelected((idx, label) -> {
            if (idx >= 0 && idx < motionProfiles.length) {
                ModernUiHostConfig.setMotionProfile(motionProfiles[idx]);
                showToast(tr("mcphonemodernui.showcase.controls.motion_profile_changed", "动效手感: %s", label));
            }
        }));

        // 4. 输入框防误触测试卡片
        AeroCard inputCard = rootList.add(new AeroCard());
        inputCard.add(new AeroLabel(tr("mcphonemodernui.showcase.input.title", "输入防误触测试 (支持剪贴板/选区)"))
                .style(AeroLabel.Style.SUBTLE));
        AeroTextField input = inputCard.add(new AeroTextField(
                tr("mcphonemodernui.showcase.input.placeholder", "输入文字按回车...")));
        input.onSubmit(text -> showToast(text.isBlank()
                ? tr("mcphonemodernui.showcase.input.empty", "内容为空")
                : tr("mcphonemodernui.showcase.input.submitted", "提交: %s", text)));

        AeroScrollView scroll = new AeroScrollView(rootList);
        return new ModernSubPage() {
            @Override public String title() { return tr("mcphonemodernui.showcase.title", "MCphone 现代化UI"); }
            @Override public ModernWidget rootWidget() { return scroll; }
        };
    }

    private ModernSubPage buildPerAppIconPage() {
        AeroColumn root = new AeroColumn().padding(2).gap(6);
        List<IPhoneApp> apps = collectDiscoverableApps();
        List<AppIconToggleRow> rows = new ArrayList<>(apps.size());

        AeroCard summaryCard = root.add(new AeroCard());
        summaryCard.add(new AeroLabel(() -> tr(
                "mcphonemodernui.per_app_icons.summary",
                "全局样式: %s · 单独原版: %s",
                ModernUiHostConfig.getIconStyle().displayName(),
                ModernUiHostConfig.getOriginalIconApps().size()
        )).style(AeroLabel.Style.TITLE));
        summaryCard.add(new AeroLabel(() -> ModernUiHostConfig.getIconStyle().isStyled()
                ? tr("mcphonemodernui.per_app_icons.hint_styled", "开启开关的应用将跳过样式与底板，直接使用原本图标")
                : tr("mcphonemodernui.per_app_icons.hint_vanilla", "当前全局已是原版图标，切换其他样式后以下单独开关生效")
        ).style(AeroLabel.Style.SUBTLE));

        AeroRow quickActions = summaryCard.add(new AeroRow().gap(5));
        quickActions.add(new AeroButton(tr("mcphonemodernui.per_app_icons.reset_all", "全部跟随"), () -> {
            ModernUiHostConfig.clearOriginalIconApps();
            for (AppIconToggleRow row : rows) {
                row.setChecked(false);
            }
            showToast(tr("mcphonemodernui.per_app_icons.reset_all_done", "已恢复全部应用跟随全局样式"));
        }));
        quickActions.add(new AeroButton(tr("mcphonemodernui.per_app_icons.all_original", "全部原版"), () -> {
            List<String> ids = new ArrayList<>(rows.size());
            for (AppIconToggleRow row : rows) {
                ids.add(row.appId());
                row.setChecked(true);
            }
            ModernUiHostConfig.setOriginalIconApps(ids);
            showToast(tr("mcphonemodernui.per_app_icons.all_original_done", "已将 %s 个应用设为原本图标", ids.size()));
        }));

        AeroCard listCard = root.add(new AeroCard());
        listCard.add(new AeroLabel(tr("mcphonemodernui.per_app_icons.list_title", "应用列表（点击切换）"))
                .style(AeroLabel.Style.TITLE));

        if (apps.isEmpty()) {
            listCard.add(new AeroLabel(tr("mcphonemodernui.per_app_icons.empty", "未检测到已注册应用"))
                    .style(AeroLabel.Style.SUBTLE));
        } else {
            for (IPhoneApp app : apps) {
                String appId = safeAppId(app);
                if (appId.isEmpty()) continue;
                String displayName = safeAppDisplayName(app, appId);
                boolean initial = ModernUiHostConfig.isOriginalIconApp(appId);
                AppIconToggleRow row = new AppIconToggleRow(app, appId, displayName, initial, checked -> {
                    ModernUiHostConfig.setOriginalIconApp(appId, checked);
                    showToast(checked
                            ? tr("mcphonemodernui.per_app_icons.toggled_original", "%s: 使用原本图标", displayName)
                            : tr("mcphonemodernui.per_app_icons.toggled_follow", "%s: 跟随全局样式", displayName));
                });
                rows.add(row);
                listCard.add(row);
            }
        }

        AeroScrollView scroll = new AeroScrollView(root);
        return new ModernSubPage() {
            @Override public String title() { return tr("mcphonemodernui.per_app_icons.title", "单独应用原本图标"); }
            @Override public ModernWidget rootWidget() { return scroll; }
        };
    }

    private static List<IPhoneApp> collectDiscoverableApps() {
        Map<String, IPhoneApp> ordered = new LinkedHashMap<>();
        try {
            for (IPhoneApp app : PhoneScreenRegistry.getApps()) {
                addDiscoverableApp(ordered, app);
            }
            for (IPhoneApp app : PhoneScreenRegistry.getAvailable()) {
                addDiscoverableApp(ordered, app);
            }
        } catch (Throwable ignored) {
            // 兼容无世界/离线状态
        }
        return List.copyOf(ordered.values());
    }

    private static void addDiscoverableApp(Map<String, IPhoneApp> target, IPhoneApp app) {
        if (app == null) return;
        String id = safeAppId(app);
        if (!id.isEmpty()) {
            target.putIfAbsent(id, app);
        }
    }

    private static String safeAppId(IPhoneApp app) {
        try {
            Object raw = app.getId();
            return raw == null ? "" : ModernUiHostConfig.normalizeAppId(raw.toString());
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String safeAppDisplayName(IPhoneApp app, String fallbackId) {
        try {
            if (app.getDisplayName() != null) {
                String name = app.getDisplayName().getString();
                if (name != null && !name.isBlank()) {
                    return name;
                }
            }
        } catch (Throwable ignored) {
        }
        int colon = fallbackId.indexOf(':');
        return colon >= 0 && colon + 1 < fallbackId.length() ? fallbackId.substring(colon + 1) : fallbackId;
    }

    /** 带实时图标预览与应用原版图标开关的紧凑列表行。 */
    private static final class AppIconToggleRow extends AbstractModernWidget {

        private final IPhoneApp app;
        private final String appId;
        private final String displayName;
        private boolean checked;
        private final Consumer<Boolean> onChanged;
        private final SmoothValue knobPos;

        AppIconToggleRow(IPhoneApp app, String appId, String displayName, boolean initial, Consumer<Boolean> onChanged) {
            this.app = app;
            this.appId = appId;
            this.displayName = displayName;
            this.checked = initial;
            this.onChanged = onChanged;
            this.knobPos = new SmoothValue(initial ? 1f : 0f, 18f);
        }

        String appId() {
            return appId;
        }

        void setChecked(boolean value) {
            this.checked = value;
            this.knobPos.setTarget(value ? 1f : 0f);
        }

        @Override public int preferredHeight(int availableWidth) { return 26; }
        @Override public boolean focusable() { return enabled; }

        @Override
        public void render(AeroGraphics g) {
            if (!visible) return;
            float hover = updateHover(g.hovered(x, y, width, height), g.deltaSeconds());
            float pos = knobPos.update(g.deltaSeconds());
            AeroPalette p = g.palette();

            int rowRadius = g.theme().isMaterialExpressive() ? Math.min(8, height / 3) : 2;
            if (hover > 0.01f) {
                int hl = p.isLightTheme() ? 0xFF000000 : 0xFFFFFFFF;
                g.fillRounded(x, y, width, height, rowRadius, AeroPalette.withAlpha(hl, Math.round(hover * 0x16)));
            }

            int iconSize = 16;
            int iconX = x + 3;
            int iconY = y + (height - iconSize) / 2;
            try {
                ModernAppIconRenderer.renderAppIcon(app, g.raw(), iconX, iconY, iconSize, 0f);
            } catch (Throwable ignored) {
                g.fillRounded(iconX, iconY, iconSize, iconSize, 4, p.insetBackground());
            }

            boolean m3 = g.theme().isMaterialExpressive();
            int trackW = m3 ? 26 : 24;
            int trackH = m3 ? 14 : 12;
            int trackX = x + width - trackW - 3;
            int trackY = y + (height - trackH) / 2;

            int textX = iconX + iconSize + 5;
            int textW = Math.max(8, trackX - textX - 5);
            int topY = y + Math.max(2, (height - g.font().lineHeight * 2 - 1) / 2);
            g.drawText(g.ellipsize(displayName, textW), textX, topY,
                    enabled ? p.textPrimary() : p.textDisabled());
            String stateText = checked
                    ? tr("mcphonemodernui.per_app_icons.state_original", "使用原本图标")
                    : tr("mcphonemodernui.per_app_icons.state_follow", "跟随全局样式");
            int stateColor = checked ? p.accentColor() : p.textSecondary();
            g.drawText(g.ellipsize(stateText, textW), textX, topY + g.font().lineHeight + 1, stateColor);

            if (m3) {
                int trackColor = AeroPalette.lerpArgb(p.insetBackground(), p.accentColor(), pos);
                g.fillRounded(trackX, trackY, trackW, trackH, trackH / 2, trackColor);
                if (pos < 0.96f) {
                    int outlineColor = AeroPalette.scaleAlpha(p.borderInner(), (1f - pos) * (0.85f + hover * 0.15f));
                    g.drawRoundedOutline(trackX, trackY, trackW, trackH, trackH / 2, outlineColor);
                }
                int knobSize = Math.round(6f + 4f * pos);
                float centerStart = trackX + 7f;
                float centerEnd = trackX + trackW - 7f;
                int knobCenterX = Math.round(centerStart + (centerEnd - centerStart) * pos);
                int knobX = knobCenterX - knobSize / 2;
                int knobY = trackY + (trackH - knobSize) / 2;
                int knobColor = AeroPalette.lerpArgb(p.borderInner(), AeroPalette.contrastText(p.accentColor()), pos);
                g.fillRounded(knobX, knobY, knobSize, knobSize, knobSize / 2, knobColor);
            } else {
                int trackColor = AeroPalette.lerpArgb(p.insetBackground(), AeroPalette.withAlpha(p.accentColor(), 0xD8), pos);
                g.fillRounded(trackX, trackY, trackW, trackH, 2, trackColor);
                g.drawDoubleGlassBorder(trackX, trackY, trackW, trackH, 2,
                        AeroPalette.lerpArgb(p.borderOuter(), p.glowColor(), hover * 0.6f), p.borderInner());
                int knobSize = trackH - 4;
                int knobX = trackX + 2 + Math.round((trackW - knobSize - 4) * pos);
                int knobY = trackY + 2;
                g.fillRounded(knobX, knobY, knobSize, knobSize, 1, 0xFFF4FAFF);
            }
        }

        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
            setChecked(!checked);
            if (onChanged != null) onChanged.accept(checked);
            return true;
        }
    }

    private ModernSubPage buildComponentLabPage() {
        AeroTabScaffold scaffold = new AeroTabScaffold();

        // Tab 0: 弹窗、抽屉、下拉与图标
        AeroColumn modalTab = new AeroColumn().padding(2).gap(6);
        AeroCard overlayCard = modalTab.add(new AeroCard());
        overlayCard.add(new AeroLabel(tr("mcphonemodernui.lab.overlay.title", "模态弹窗与底部抽屉"))
                .style(AeroLabel.Style.TITLE));
        overlayCard.add(new AeroLabel(tr("mcphonemodernui.lab.overlay.subtitle", "支持弹性动画、遮罩点击与返回键关闭"))
                .style(AeroLabel.Style.SUBTLE));
        AeroRow overlayBtns = overlayCard.add(new AeroRow().gap(5));
        overlayBtns.add(new AeroButton(tr("mcphonemodernui.lab.overlay.dialog_btn", "确认弹窗"), () -> showDialog(
                new AeroDialog(tr("mcphonemodernui.lab.overlay.dialog_title", "确认执行操作？"))
                        .message(tr("mcphonemodernui.lab.overlay.dialog_message",
                                "这是 Material 3 模态对话框，支持自定义内容、暗幕淡入与键盘 ESC 关闭。"))
                        .negativeButton(tr("mcphonemodernui.common.cancel", "取消"),
                                () -> showToast(tr("mcphonemodernui.lab.overlay.dialog_cancelled", "已取消")))
                        .positiveButton(tr("mcphonemodernui.common.confirm", "确认"),
                                () -> showToast(tr("mcphonemodernui.lab.overlay.dialog_confirmed", "已确认执行")))
        )).accent(true));
        overlayBtns.add(new AeroButton(tr("mcphonemodernui.lab.overlay.sheet_btn", "底部抽屉"), this::openQuickActionSheet));

        AeroCard pickerCard = modalTab.add(new AeroCard());
        pickerCard.add(new AeroLabel(tr("mcphonemodernui.lab.picker.title", "下拉选择器与微光骨架屏"))
                .style(AeroLabel.Style.TITLE));
        MotionProfile[] labProfiles = MotionProfile.values();
        pickerCard.add(new AeroDropdown(
                tr("mcphonemodernui.lab.picker.motion_label", "动效档位"),
                List.of(
                        MotionProfile.EXPRESSIVE.displayName(),
                        MotionProfile.GENTLE.displayName(),
                        MotionProfile.SNAPPY.displayName(),
                        MotionProfile.REDUCED.displayName()
                ),
                ModernUiHostConfig.getMotionProfile().ordinal())
                .host(this)
                .onSelected((idx, val) -> {
                    if (idx >= 0 && idx < labProfiles.length) {
                        ModernUiHostConfig.setMotionProfile(labProfiles[idx]);
                    }
                    showToast(tr("mcphonemodernui.lab.picker.selected", "已选择: %s", val));
                }));
        pickerCard.add(new AeroShimmer(3).lineHeight(7).lineGap(4));

        AeroRow mediaRow = pickerCard.add(new AeroRow().gap(6));
        mediaRow.add(AeroImage.ofAvatar("M3", 0xFF4C8DFF).size(24)
                .onClick(() -> showToast(tr("mcphonemodernui.lab.media.avatar_clicked", "点击了圆形头像"))));
        mediaRow.add(safeItemImage(Items.DIAMOND, tr("mcphonemodernui.lab.media.diamond", "钻石图标")));
        mediaRow.add(safeItemImage(Items.GOLDEN_APPLE, tr("mcphonemodernui.lab.media.golden_apple", "金苹果图标")));
        mediaRow.add(AeroImage.ofAvatar("HD", 0xFF7BD39A).size(24)
                .onClick(() -> showToast(tr("mcphonemodernui.lab.media.hidpi", "HiDPI 矢量渲染"))));

        // Tab 1: 分段按钮、筛选标签与标准列表行
        AeroColumn controlTab = new AeroColumn().padding(2).gap(6);
        AeroCard segCard = controlTab.add(new AeroCard());
        segCard.add(new AeroLabel(tr("mcphonemodernui.lab.seg.title", "分段按钮与流式筛选标签"))
                .style(AeroLabel.Style.TITLE));
        segCard.add(new AeroSegmentedButton(
                List.of(
                        tr("mcphonemodernui.lab.seg.all", "全部"),
                        tr("mcphonemodernui.lab.seg.frequent", "常用"),
                        tr("mcphonemodernui.lab.seg.favorite", "收藏")
                ),
                0,
                idx -> showToast(tr("mcphonemodernui.lab.seg.switched", "切换分段 #%s", idx + 1))));
        AeroChipGroup chips = segCard.add(new AeroChipGroup().onSelectionChanged(
                selected -> showToast(tr("mcphonemodernui.lab.chips.selected", "已选 %s 项", selected.size()))));
        chips.addChip("Material 3", true);
        chips.addChip(tr("mcphonemodernui.lab.chips.blur", "毛玻璃"), true);
        chips.addChip("HiDPI", false);
        chips.addChip(tr("mcphonemodernui.lab.chips.monet", "莫奈取色"), false);
        chips.addChip(tr("mcphonemodernui.lab.chips.motion", "流畅动效"), false);

        AeroCard listCard = controlTab.add(new AeroCard());
        listCard.add(new AeroLabel(tr("mcphonemodernui.lab.list.title", "标准列表行 (ListTile)"))
                .style(AeroLabel.Style.TITLE));
        listCard.add(new AeroListTile(tr("mcphonemodernui.lab.list.route_title", "二级深层路由测试"))
                .leading("R")
                .subtitle(tr("mcphonemodernui.lab.list.route_sub", "体验连续压栈与向右滑出返回动画"))
                .chevron(true)
                .onClick(() -> push(buildDeepPage())));
        listCard.add(new AeroListTile(tr("mcphonemodernui.lab.list.toast_title", "快捷通知提示"))
                .leading("N", 0xFF5B9BFF)
                .subtitle(tr("mcphonemodernui.lab.list.toast_sub", "点击触发反色胶囊 Snackbar"))
                .trailingText(tr("mcphonemodernui.lab.list.toast_trailing", "测试"))
                .onClick(() -> showToast(tr("mcphonemodernui.lab.list.toast_clicked", "ListTile 点击响应成功!"))));

        // Tab 2: 进阶单行/密码与多行输入
        AeroColumn inputTab = new AeroColumn().padding(2).gap(6);
        AeroCard textCard = inputTab.add(new AeroCard());
        textCard.add(new AeroLabel(tr("mcphonemodernui.lab.text.title", "高阶单行与密码输入"))
                .style(AeroLabel.Style.TITLE));
        textCard.add(new AeroLabel(tr("mcphonemodernui.lab.text.subtitle", "支持光标移动、双击全选、Ctrl+C/V、右侧清空"))
                .style(AeroLabel.Style.SUBTLE));
        AeroTextField richField = textCard.add(new AeroTextField(
                tr("mcphonemodernui.lab.text.placeholder", "试试长文本滚动与 Ctrl+A/C/V...")).clearable(true));
        richField.setText("Material 3 Expressive");
        AeroTextField pwdField = textCard.add(new AeroTextField(
                tr("mcphonemodernui.lab.text.pwd_placeholder", "输入密码 (自动掩码)...")).password(true).clearable(true));
        pwdField.onSubmit(v -> showToast(tr("mcphonemodernui.lab.text.pwd_len", "密码长度: %s", v.length())));

        AeroCard areaCard = inputTab.add(new AeroCard());
        areaCard.add(new AeroLabel(tr("mcphonemodernui.lab.area.title", "多行文本域 (TextArea)"))
                .style(AeroLabel.Style.TITLE));
        AeroTextArea noteArea = areaCard.add(new AeroTextArea(
                tr("mcphonemodernui.lab.area.placeholder", "支持 Enter 换行、自动折行与滚轮滚动..."))
                .maxLength(200)
                .height(58));
        noteArea.setText(tr("mcphonemodernui.lab.area.default_text", "第一行：支持多行编辑\n第二行：右下角实时字数统计"));

        scaffold.addTab("modal", "◎", tr("mcphonemodernui.lab.tab.modal", "弹窗"), new AeroScrollView(modalTab));
        scaffold.addTab("controls", "≡", tr("mcphonemodernui.lab.tab.controls", "控件"), new AeroScrollView(controlTab));
        scaffold.addTab("input", "✎", tr("mcphonemodernui.lab.tab.input", "输入"), new AeroScrollView(inputTab));
        scaffold.navBar().badge(0, 2);

        AeroFab labFab = new AeroFab("+", tr("mcphonemodernui.lab.fab", "快捷"), this::openQuickActionSheet);

        return new ModernSubPage() {
            @Override public String title() { return tr("mcphonemodernui.lab.title", "组件实验室"); }
            @Override public ModernWidget rootWidget() { return scaffold; }
            @Override public AeroFab floatingActionButton() { return labFab; }
        };
    }

    private ModernSubPage buildDeepPage() {
        AeroColumn col = new AeroColumn().padding(2).gap(6);
        AeroCard card = col.add(new AeroCard());
        card.add(new AeroLabel(tr("mcphonemodernui.deep.heading", "三级子页面")).style(AeroLabel.Style.TITLE));
        card.add(new AeroLabel(tr("mcphonemodernui.deep.hint1", "点左上角返回箭头或手机返回键")).style(AeroLabel.Style.SUBTLE));
        card.add(new AeroLabel(tr("mcphonemodernui.deep.hint2", "可观看平滑右滑退场与底页归位动画。")).style(AeroLabel.Style.SUBTLE));
        card.add(new AeroButton(tr("mcphonemodernui.deep.back_btn", "返回组件实验室"), this::pop).accent(true));
        AeroScrollView scroll = new AeroScrollView(col);
        return new ModernSubPage() {
            @Override public String title() { return tr("mcphonemodernui.deep.title", "三级路由演示"); }
            @Override public ModernWidget rootWidget() { return scroll; }
        };
    }

    private void openQuickActionSheet() {
        showBottomSheet(new AeroBottomSheet(tr("mcphonemodernui.sheet.title", "快捷操作面板"))
                .subtitle(tr("mcphonemodernui.sheet.subtitle", "可向下拖动顶部药丸把手关闭"))
                .addAction(tr("mcphonemodernui.sheet.action_theme", "切换下一个莫奈主题"), true, () -> {
                    ModernUiTheme next = ModernUiThemeRegistry.cycleNext();
                    showToast(tr("mcphonemodernui.sheet.theme_switched", "主题已切换: %s", next.displayName()));
                })
                .addAction(tr("mcphonemodernui.sheet.action_dialog", "弹出确认对话框"), () -> showDialog(
                        new AeroDialog(tr("mcphonemodernui.sheet.nested_title", "嵌套弹窗测试"))
                                .message(tr("mcphonemodernui.sheet.nested_msg", "BottomSheet 可无缝衔接 Dialog。"))
                                .positiveButton(tr("mcphonemodernui.common.got_it", "知道了"), null)))
                .addAction(tr("mcphonemodernui.sheet.action_home", "回到主页"), () -> {
                    while (stackDepth() > 1) pop();
                }));
    }

    private AeroImage safeItemImage(net.minecraft.world.item.Item item, String toastLabel) {
        try {
            return AeroImage.ofItem(new ItemStack(item)).size(24)
                    .onClick(() -> showToast(tr("mcphonemodernui.lab.media.item_clicked", "点击了%s", toastLabel)));
        } catch (Throwable ignored) {
            return AeroImage.ofAvatar("IT", 0xFF6FA8DC).size(24);
        }
    }
}

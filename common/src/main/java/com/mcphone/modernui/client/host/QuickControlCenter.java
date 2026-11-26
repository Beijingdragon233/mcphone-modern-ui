package com.mcphone.modernui.client.host;

import com.mcphone.modernui.api.compat.ExternalModernUiData;
import com.mcphone.modernui.api.compat.ModernUiExternalBridge;
import com.mcphone.modernui.api.compat.SystemAccentBridge;
import com.mcphone.modernui.api.compat.SystemAccentData;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.input.ModernKeyCodes;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.render.HdSurfaceRenderer;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.core.client.PhoneTheme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Material 3 Expressive 顶部下拉快捷控制中心（兼容 Win7 Aero 风格）。
 *
 * <p>在非 HUD 模式下，点击状态栏或从状态栏向下拖动即可平滑滑出，支持在任意页面实时调节：
 * <ul>
 *   <li>2×2 快捷磁贴：切换莫奈主题、毛玻璃模糊开关、氛围光晕开关、同步系统/ModernUI 取色</li>
 *   <li>两条厚胶囊滑块：界面实体度（35%–100%）与卡片圆角弧度（0–12px）</li>
 *   <li>顶栏设置齿轮：一键跳转至完整的「MCphone 现代化UI」设置与组件实验室页面</li>
 * </ul>
 * </p>
 */
public final class QuickControlCenter {

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final int HANDLE_ZONE_H = 11;
    private static final int HEADER_H = 16;
    private static final int TILE_H = 24;
    private static final int TILE_GAP = 4;
    private static final int SLIDER_H = 15;
    private static final int SLIDER_GAP = 4;
    private static final int PAD = 6;

    private final SmoothValue openProgress = new SmoothValue(0f, 16f);
    private boolean open;
    private boolean pullingFromStatusBar;
    private boolean draggingHandle;
    private int draggingSlider = -1; // 0 = opacity, 1 = radius
    private double pullStartY;
    private double lastMouseY;
    private boolean movedDuringPull;

    private long lastFrameNanos;
    private String feedbackText;
    private float feedbackSeconds;

    // 布局缓存（手机未缩放坐标系）
    private int screenX;
    private int screenY;
    private int screenW;
    private int screenH;
    private int panelX;
    private int panelW;
    private int panelH;

    private int gearX, gearY, gearSize;
    private final int[] tileX = new int[4];
    private final int[] tileY = new int[4];
    private final int[] tileW = new int[4];
    private final int[] tileH = new int[4];
    private final int[] sliderX = new int[2];
    private final int[] sliderY = new int[2];
    private final int[] sliderW = new int[2];

    public boolean isOpen() {
        return open;
    }

    public boolean isPulling() {
        return pullingFromStatusBar;
    }

    /** 是否处于展开、下拉手势或收起动画中（用于决定是否绘制与阻断底层交互）。 */
    public boolean isActive() {
        return open || pullingFromStatusBar || openProgress.value() > 0.015f;
    }

    public float openProgress() {
        return openProgress.value();
    }

    public void open() {
        this.open = true;
        this.pullingFromStatusBar = false;
        this.draggingHandle = false;
        this.draggingSlider = -1;
        this.openProgress.setTarget(1f);
    }

    public void close() {
        this.open = false;
        this.pullingFromStatusBar = false;
        this.draggingHandle = false;
        this.draggingSlider = -1;
        this.openProgress.setTarget(0f);
    }

    public void resetImmediate() {
        this.open = false;
        this.pullingFromStatusBar = false;
        this.draggingHandle = false;
        this.draggingSlider = -1;
        this.feedbackText = null;
        this.feedbackSeconds = 0f;
        this.openProgress.snap(0f);
        this.lastFrameNanos = 0L;
    }

    /** 便于无头自测推进动画。 */
    public void stepAnimation(float dtSeconds) {
        if (!pullingFromStatusBar && !draggingHandle) {
            openProgress.update(Math.max(0f, dtSeconds));
        }
        if (feedbackSeconds > 0f) {
            feedbackSeconds = Math.max(0f, feedbackSeconds - Math.max(0f, dtSeconds));
        }
    }

    public void updateBounds(int screenX, int screenY, int screenW, int screenH) {
        this.screenX = screenX;
        this.screenY = screenY;
        this.screenW = Math.max(0, screenW);
        this.screenH = Math.max(0, screenH);

        this.panelW = Math.min(Math.max(88, screenW - 6), 168);
        this.panelX = screenX + (screenW - panelW) / 2;
        int contentH = PAD + HEADER_H + 5 + TILE_H * 2 + TILE_GAP + 6 + SLIDER_H * 2 + SLIDER_GAP + HANDLE_ZONE_H + 2;
        this.panelH = Math.min(Math.max(108, contentH), Math.max(80, screenH - 18));
        computeInternalRects(currentPanelTop());
    }

    private int currentPanelTop() {
        float p = Math.max(0f, Math.min(1f, openProgress.value()));
        return screenY + Math.round((p - 1f) * (panelH + 6)) + 2;
    }

    private void computeInternalRects(int topY) {
        int innerX = panelX + PAD;
        int innerW = Math.max(20, panelW - PAD * 2);

        gearSize = 13;
        gearX = innerX + innerW - gearSize;
        gearY = topY + PAD + (HEADER_H - gearSize) / 2;

        int gridTop = topY + PAD + HEADER_H + 4;
        int halfW = Math.max(16, (innerW - TILE_GAP) / 2);
        int rightW = Math.max(16, innerW - TILE_GAP - halfW);

        for (int i = 0; i < 4; i++) {
            int col = i % 2;
            int row = i / 2;
            tileX[i] = innerX + (col == 0 ? 0 : halfW + TILE_GAP);
            tileY[i] = gridTop + row * (TILE_H + TILE_GAP);
            tileW[i] = col == 0 ? halfW : rightW;
            tileH[i] = TILE_H;
        }

        int slidersTop = gridTop + TILE_H * 2 + TILE_GAP + 5;
        for (int i = 0; i < 2; i++) {
            sliderX[i] = innerX;
            sliderY[i] = slidersTop + i * (SLIDER_H + SLIDER_GAP);
            sliderW[i] = innerW;
        }
    }

    public boolean isInStatusBar(double mx, double my) {
        return mx >= screenX && mx < screenX + screenW
                && my >= screenY && my < screenY + PhoneTheme.STATUS_BAR_HEIGHT;
    }

    /**
     * 处理手机本地坐标系中的鼠标按下。
     *
     * @param openFullSettings 点击顶栏齿轮时调用以打开完整现代化 UI 设置页
     * @return true 表示事件已被快捷控制中心拦截消费
     */
    public boolean mouseClicked(double mx, double my, int button, Runnable openFullSettings) {
        if (button != 0) {
            return open;
        }

        if (!open) {
            if (isInStatusBar(mx, my)) {
                pullingFromStatusBar = true;
                pullStartY = my;
                lastMouseY = my;
                movedDuringPull = false;
                openProgress.snap(Math.max(openProgress.value(), 0.08f));
                return true;
            }
            return false;
        }

        int topY = currentPanelTop();
        computeInternalRects(topY);

        boolean insidePanel = mx >= panelX && mx < panelX + panelW
                && my >= topY && my < topY + panelH;
        if (!insidePanel) {
            close();
            return true;
        }

        // 1. 顶栏设置齿轮
        if (hitRect(mx, my, gearX - 1, gearY - 1, gearSize + 2, gearSize + 2)) {
            close();
            if (openFullSettings != null) openFullSettings.run();
            return true;
        }

        // 2. 2x2 快捷磁贴
        for (int i = 0; i < 4; i++) {
            if (hitRect(mx, my, tileX[i], tileY[i], tileW[i], tileH[i])) {
                triggerTile(i);
                return true;
            }
        }

        // 3. 两条胶囊滑块
        for (int i = 0; i < 2; i++) {
            if (hitRect(mx, my, sliderX[i], sliderY[i], sliderW[i], SLIDER_H)) {
                draggingSlider = i;
                applySliderFromMouse(i, mx);
                return true;
            }
        }

        // 4. 底部药丸把手区（向上拖动收起或点击收起）
        if (my >= topY + panelH - HANDLE_ZONE_H - 3) {
            draggingHandle = true;
            pullStartY = my;
            lastMouseY = my;
            movedDuringPull = false;
            return true;
        }

        return true;
    }

    public boolean mouseDragged(double mx, double my, int button) {
        if (pullingFromStatusBar) {
            double dy = my - pullStartY;
            if (Math.abs(dy) > 3.0) movedDuringPull = true;
            lastMouseY = my;
            float p = (float) Math.max(0.06, Math.min(1.0, (dy + 10.0) / Math.max(48.0, panelH * 0.85)));
            openProgress.snap(p);
            return true;
        }

        if (draggingSlider >= 0) {
            applySliderFromMouse(draggingSlider, mx);
            return true;
        }

        if (draggingHandle) {
            double dy = my - pullStartY;
            if (Math.abs(dy) > 3.0) movedDuringPull = true;
            lastMouseY = my;
            float p = (float) Math.max(0.0, Math.min(1.0, 1.0 + dy / Math.max(48.0, panelH * 0.85)));
            openProgress.snap(p);
            return true;
        }

        return open;
    }

    public boolean mouseReleased(double mx, double my, int button) {
        if (pullingFromStatusBar) {
            pullingFromStatusBar = false;
            if (!movedDuringPull || openProgress.value() >= 0.26f) {
                open();
            } else {
                close();
            }
            return true;
        }

        if (draggingSlider >= 0) {
            applySliderFromMouse(draggingSlider, mx);
            draggingSlider = -1;
            return true;
        }

        if (draggingHandle) {
            draggingHandle = false;
            if (!movedDuringPull || openProgress.value() <= 0.72f) {
                close();
            } else {
                open();
            }
            return true;
        }

        return open;
    }

    public boolean mouseScrolled() {
        return open || pullingFromStatusBar;
    }

    public boolean keyPressed(int keyCode, int scanCode) {
        if (!open && !pullingFromStatusBar) return false;
        if (ModernKeyCodes.isEscape(keyCode, scanCode)) {
            close();
            return true;
        }
        return true;
    }

    private void triggerTile(int index) {
        switch (index) {
            case 0 -> {
                ModernUiTheme next = ModernUiThemeRegistry.cycleNext();
                showFeedback(shortThemeName(next.displayName()));
            }
            case 1 -> {
                boolean next = !ModernUiHostConfig.isBackdropBlurEnabled();
                ModernUiHostConfig.setBackdropBlurEnabled(next);
                showFeedback(next
                        ? ModernI18n.tr("mcphonemodernui.quick.feedback.blur_on", "毛玻璃: 开")
                        : ModernI18n.tr("mcphonemodernui.quick.feedback.blur_off", "毛玻璃: 关"));
            }
            case 2 -> {
                boolean next = !ModernUiHostConfig.isHostScreenSheenEnabled();
                ModernUiHostConfig.setHostScreenSheenEnabled(next);
                showFeedback(next
                        ? ModernI18n.tr("mcphonemodernui.quick.feedback.sheen_on", "氛围光晕: 开")
                        : ModernI18n.tr("mcphonemodernui.quick.feedback.sheen_off", "氛围光晕: 关"));
            }
            case 3 -> {
                if (SystemAccentBridge.applySystemTheme()) {
                    SystemAccentData sys = SystemAccentBridge.currentData();
                    showFeedback(ModernI18n.tr("mcphonemodernui.quick.feedback.system_accent", "系统色 %s", sys.accentHex()));
                } else if (ModernUiExternalBridge.applySyncedTheme()) {
                    ExternalModernUiData d = ModernUiExternalBridge.currentData();
                    showFeedback(ModernI18n.tr("mcphonemodernui.quick.feedback.mui_accent", "MUI %s", d.accentHex()));
                } else {
                    showFeedback(ModernI18n.tr("mcphonemodernui.quick.feedback.accent_unavailable", "未检测到系统色"));
                }
            }
            default -> {
            }
        }
    }

    private void applySliderFromMouse(int index, double mx) {
        int sx = sliderX[index];
        int sw = Math.max(1, sliderW[index]);
        float norm = (float) Math.max(0.0, Math.min(1.0, (mx - sx) / (double) sw));
        if (index == 0) {
            ModernUiHostConfig.setSurfaceOpacity(0.35f + norm * 0.65f);
        } else {
            ModernUiHostConfig.setCornerRadius(Math.round(norm * 12f));
        }
    }

    private void showFeedback(String text) {
        this.feedbackText = text;
        this.feedbackSeconds = 1.8f;
    }

    public void render(GuiGraphicsExtractor g, Font font, int screenX, int screenY, int screenW, int screenH,
                       int mouseX, int mouseY) {
        updateBounds(screenX, screenY, screenW, screenH);
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.016f : (now - lastFrameNanos) / 1_000_000_000f;
        lastFrameNanos = now;
        dt = Math.max(0.001f, Math.min(0.1f, dt));
        stepAnimation(dt);

        if (!isActive()) return;

        float p = Math.max(0f, Math.min(1f, openProgress.value()));
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette pal = theme.palette();
        boolean m3 = theme.isMaterialExpressive();
        boolean light = pal.isLightTheme();

        if (ModernUiHostConfig.isBackdropBlurEnabled() && p > 0.1f) {
            NativeBackdropBlur.ensureRegistered();
            NativeBackdropBlur.blurOnceThisFrame(g);
        }

        int topY = currentPanelTop();
        computeInternalRects(topY);

        g.enableScissor(screenX, screenY, screenX + screenW, screenY + screenH);
        try {
            // 1. 渐入暗幕
            int scrimAlpha = Math.round(p * 0x8C);
            if (scrimAlpha > 2) {
                g.fill(screenX, screenY, screenX + screenW, screenY + screenH, scrimAlpha << 24);
            }

            // 2. 控制中心主卡片背景
            int radius = m3 ? Math.max(10, theme.cornerRadius() + 3) : 5;
            if (theme.dropShadow()) {
                HdSurfaceRenderer.drawSoftShadow(g, panelX, topY, panelW, panelH, radius, 3, light ? 0x26 : 0x52);
            }
            int baseBg = m3
                    ? (light ? 0xF3F3F6FC : 0xF3161B26)
                    : AeroPalette.withAlpha(pal.glassTint(), 0xE6);
            int panelBg = AeroPalette.scaleAlpha(baseBg, Math.min(1f, p * 1.35f));
            if (!HdSurfaceRenderer.fillRounded(g, panelX, topY, panelW, panelH, radius, panelBg)) {
                g.fill(panelX, topY, panelX + panelW, topY + panelH, panelBg);
            }
            if (!m3) {
                g.fillGradient(panelX + 2, topY + 1, panelX + panelW - 2, topY + Math.min(18, panelH / 3),
                        0x36FFFFFF, 0x04FFFFFF);
            }
            int borderColor = AeroPalette.withAlpha(m3 ? pal.borderOuter() : pal.borderInner(), m3 ? 0x6E : 0xAA);
            HdSurfaceRenderer.drawRoundedOutline(g, panelX, topY, panelW, panelH, radius, borderColor);

            if (p < 0.18f) return;

            // 3. 顶栏：时间 + 反馈/主题名 + 设置齿轮
            int innerX = panelX + PAD;
            String clock = LocalTime.now().format(CLOCK_FMT);
            int headerTextY = topY + PAD + (HEADER_H - font.lineHeight) / 2;
            ModernUiPlatform.drawText(g, font, clock, innerX, headerTextY, pal.textPrimary());

            int clockW = font.width(clock);
            String statusNote = (feedbackSeconds > 0f && feedbackText != null)
                    ? feedbackText
                    : shortThemeName(theme.displayName());
            int noteMaxW = Math.max(0, gearX - (innerX + clockW + 6) - 4);
            if (noteMaxW > 12) {
                String clipped = ellipsize(font, statusNote, noteMaxW);
                int noteColor = (feedbackSeconds > 0f) ? pal.accentColor() : pal.textSecondary();
                ModernUiPlatform.drawText(g, font, clipped, innerX + clockW + 5, headerTextY, noteColor);
            }

            boolean gearHover = hitRect(mouseX, mouseY, gearX - 1, gearY - 1, gearSize + 2, gearSize + 2);
            int gearBg = gearHover
                    ? AeroPalette.withAlpha(pal.accentColor(), 0xD8)
                    : (light ? 0xD8E3EAF7 : 0xCC252C3B);
            if (!HdSurfaceRenderer.fillCircle(g, gearX, gearY, gearSize, gearBg)) {
                g.fill(gearX, gearY, gearX + gearSize, gearY + gearSize, gearBg);
            }
            int gearFg = gearHover ? AeroPalette.contrastText(pal.accentColor()) : pal.textPrimary();
            String gearGlyph = "⚙";
            ModernUiPlatform.drawText(g, font, gearGlyph, gearX + (gearSize - font.width(gearGlyph)) / 2,
                    gearY + (gearSize - font.lineHeight) / 2 + 1, gearFg);

            // 4. 2x2 快捷磁贴
            String onText = ModernI18n.tr("mcphonemodernui.common.on", "开启");
            String offText = ModernI18n.tr("mcphonemodernui.common.off", "关闭");
            renderTile(g, font, 0, ModernI18n.tr("mcphonemodernui.quick.tile.theme", "主题"),
                    shortThemeName(theme.displayName()), true,
                    hitRect(mouseX, mouseY, tileX[0], tileY[0], tileW[0], tileH[0]), theme);
            renderTile(g, font, 1, ModernI18n.tr("mcphonemodernui.quick.tile.blur", "毛玻璃"),
                    ModernUiHostConfig.isBackdropBlurEnabled() ? onText : offText,
                    ModernUiHostConfig.isBackdropBlurEnabled(),
                    hitRect(mouseX, mouseY, tileX[1], tileY[1], tileW[1], tileH[1]), theme);
            renderTile(g, font, 2, ModernI18n.tr("mcphonemodernui.quick.tile.sheen", "光晕"),
                    ModernUiHostConfig.isHostScreenSheenEnabled() ? onText : offText,
                    ModernUiHostConfig.isHostScreenSheenEnabled(),
                    hitRect(mouseX, mouseY, tileX[2], tileY[2], tileW[2], tileH[2]), theme);
            boolean sysLinked = SystemAccentBridge.SYSTEM_THEME_ID.equals(theme.id())
                    || ModernUiExternalBridge.SYNCED_THEME_ID.equals(theme.id());
            renderTile(g, font, 3, ModernI18n.tr("mcphonemodernui.quick.tile.accent", "取色"),
                    sysLinked
                            ? ModernI18n.tr("mcphonemodernui.quick.tile.accent.synced", "已同步")
                            : ModernI18n.tr("mcphonemodernui.quick.tile.accent.sync", "同步"),
                    sysLinked,
                    hitRect(mouseX, mouseY, tileX[3], tileY[3], tileW[3], tileH[3]), theme);

            // 5. 两条厚胶囊滑块
            float opacityNorm = (ModernUiHostConfig.getSurfaceOpacity() - 0.35f) / 0.65f;
            int opacityPct = Math.round(ModernUiHostConfig.getSurfaceOpacity() * 100f);
            renderPillSlider(g, font, 0, ModernI18n.tr("mcphonemodernui.quick.slider.opacity", "实体"),
                    opacityPct + "%", opacityNorm,
                    draggingSlider == 0 || hitRect(mouseX, mouseY, sliderX[0], sliderY[0], sliderW[0], SLIDER_H), theme);

            float radiusNorm = ModernUiHostConfig.getCornerRadius() / 12f;
            renderPillSlider(g, font, 1, ModernI18n.tr("mcphonemodernui.quick.slider.radius", "圆角"),
                    ModernUiHostConfig.getCornerRadius() + "px", radiusNorm,
                    draggingSlider == 1 || hitRect(mouseX, mouseY, sliderX[1], sliderY[1], sliderW[1], SLIDER_H), theme);

            // 6. 底部收起药丸把手
            int pillW = Math.min(28, Math.max(18, panelW / 4));
            int pillH = 2;
            int pillX = panelX + (panelW - pillW) / 2;
            int pillY = topY + panelH - 5;
            int pillColor = AeroPalette.withAlpha(pal.textSecondary(), draggingHandle ? 0xEE : 0x99);
            if (!HdSurfaceRenderer.fillRounded(g, pillX, pillY, pillW, pillH, 1, pillColor)) {
                g.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillColor);
            }
        } finally {
            g.disableScissor();
        }
    }

    private void renderTile(GuiGraphicsExtractor g, Font font, int index, String title, String sub,
                            boolean active, boolean hovered, ModernUiTheme theme) {
        int tx = tileX[index];
        int ty = tileY[index];
        int tw = tileW[index];
        int th = tileH[index];
        AeroPalette p = theme.palette();
        boolean m3 = theme.isMaterialExpressive();
        int r = m3 ? Math.min(th / 2, Math.max(7, theme.cornerRadius())) : 3;

        int bg;
        int titleFg;
        int subFg;
        if (active) {
            int accent = hovered ? AeroPalette.mixRgb(p.accentColor(), 0xFFFFFF, 0.14f) : p.accentColor();
            bg = AeroPalette.withAlpha(accent, m3 ? 0xEE : 0xCC);
            titleFg = AeroPalette.contrastText(accent);
            subFg = AeroPalette.withAlpha(titleFg, 0xCC);
        } else {
            int tonal = p.isLightTheme() ? 0xDDE5ECF8 : 0xD2252C3B;
            if (hovered) tonal = AeroPalette.mixRgb(tonal, p.accentColor(), 0.16f);
            bg = AeroPalette.withAlpha(tonal, 0xDF);
            titleFg = p.textPrimary();
            subFg = p.textSecondary();
        }

        if (!HdSurfaceRenderer.fillRounded(g, tx, ty, tw, th, r, bg)) {
            g.fill(tx, ty, tx + tw, ty + th, bg);
        }
        if (!active) {
            HdSurfaceRenderer.drawRoundedOutline(g, tx, ty, tw, th, r,
                    AeroPalette.withAlpha(p.borderOuter(), hovered ? 0x99 : 0x52));
        }

        int textMaxW = Math.max(8, tw - 10);
        String t1 = ellipsize(font, title, textMaxW);
        String t2 = ellipsize(font, sub, textMaxW);
        int topLineY = ty + 3;
        int botLineY = ty + th - font.lineHeight - 2;
        ModernUiPlatform.drawText(g, font, t1, tx + 5, topLineY, titleFg);
        ModernUiPlatform.drawText(g, font, t2, tx + 5, botLineY, subFg);
    }

    private void renderPillSlider(GuiGraphicsExtractor g, Font font, int index, String label, String valueText,
                                  float norm, boolean active, ModernUiTheme theme) {
        int sx = sliderX[index];
        int sy = sliderY[index];
        int sw = sliderW[index];
        int sh = SLIDER_H;
        float clamped = Math.max(0f, Math.min(1f, norm));
        AeroPalette p = theme.palette();
        int r = sh / 2;

        int trackBg = p.isLightTheme() ? 0xDCE1E8F4 : 0xD8232938;
        if (!HdSurfaceRenderer.fillRounded(g, sx, sy, sw, sh, r, trackBg)) {
            g.fill(sx, sy, sx + sw, sy + sh, trackBg);
        }

        int fillW = Math.max(sh, Math.round(sw * clamped));
        int fillColor = active
                ? AeroPalette.mixRgb(p.accentColor(), 0xFFFFFF, 0.10f)
                : p.accentColor();
        int fillArgb = AeroPalette.withAlpha(fillColor, 0xE6);
        if (!HdSurfaceRenderer.fillRounded(g, sx, sy, fillW, sh, r, fillArgb)) {
            g.fill(sx, sy, sx + fillW, sy + sh, fillArgb);
        }

        // 末端小圆点手柄
        int knobSize = Math.max(5, sh - 6);
        int kx = Math.max(sx + 3, Math.min(sx + sw - knobSize - 3, sx + fillW - knobSize - 3));
        int ky = sy + (sh - knobSize) / 2;
        int knobColor = AeroPalette.contrastText(fillColor);
        HdSurfaceRenderer.fillCircle(g, kx, ky, knobSize, AeroPalette.withAlpha(knobColor, 0xDD));

        int ty = sy + (sh - font.lineHeight) / 2 + 1;
        int leftFg = AeroPalette.contrastText(fillColor);
        int rightFg = (clamped > 0.72f) ? leftFg : p.textPrimary();
        ModernUiPlatform.drawText(g, font, label, sx + 6, ty, leftFg);
        int vw = font.width(valueText);
        ModernUiPlatform.drawText(g, font, valueText, sx + sw - vw - 5, ty, rightFg);
    }

    private static boolean hitRect(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String shortThemeName(String full) {
        if (full == null || full.isBlank()) return "莫奈";
        int idx = full.indexOf('·');
        if (idx > 0) return full.substring(0, idx).trim();
        int sp = full.indexOf(' ');
        if (sp > 0 && full.length() > 8) return full.substring(0, sp).trim();
        return full.length() > 7 ? full.substring(0, 7) : full;
    }

    private static String ellipsize(Font font, String text, int maxW) {
        if (text == null || text.isEmpty() || maxW <= 0) return "";
        if (font.width(text) <= maxW) return text;
        int ellW = font.width("…");
        if (maxW <= ellW) return "";
        return font.plainSubstrByWidth(text, maxW - ellW) + "…";
    }

    // 测试辅助访问器
    public int tileCenterX(int index) { return tileX[index] + tileW[index] / 2; }
    public int tileCenterY(int index) { return tileY[index] + tileH[index] / 2; }
    public int sliderLeftX(int index) { return sliderX[index]; }
    public int sliderCenterY(int index) { return sliderY[index] + SLIDER_H / 2; }
    public int sliderWidth(int index) { return sliderW[index]; }
    public int gearCenterX() { return gearX + gearSize / 2; }
    public int gearCenterY() { return gearY + gearSize / 2; }
    public int panelBottomY() { return currentPanelTop() + panelH; }
}

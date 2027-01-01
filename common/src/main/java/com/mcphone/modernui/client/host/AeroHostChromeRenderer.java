package com.mcphone.modernui.client.host;

import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.render.HdSurfaceRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.core.client.DeviceMetrics;
import com.november.mcphone.core.client.GuiUtil;
import com.november.mcphone.core.client.HomeLayout;
import com.november.mcphone.core.client.NavBarLayout;
import com.november.mcphone.core.client.PhoneTheme;
import com.november.mcphone.core.client.PlayerAvatar;
import com.november.mcphone.core.client.UnreadBadge;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.UUID;

/**
 * MCphone 主程序手机外壳、状态栏、导航栏与壁纸柔光的现代化渲染实现。
 *
 * <p>默认以 Pixel 极简哑光金属中框 + 莫奈磨砂系统栏 + 手势小白条渲染；
 * 当用户切到怀旧 Win7 主题时自动切回经典 Aero 毛玻璃外壳。</p>
 */
public final class AeroHostChromeRenderer {

    private AeroHostChromeRenderer() {}

    /**
     * 绘制手机机身外壳（严格仅画四条边，中间镂空不遮挡屏幕内容）。
     */
    public static void drawAeroFrame(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                     int screenW, int screenH) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        if (theme.isMaterialExpressive()) {
            drawAndroidFrame(g, theme, phoneLeft, phoneTop, screenW, screenH);
        } else {
            drawWin7AeroFrame(g, theme, phoneLeft, phoneTop, screenW, screenH);
        }
    }

    private static void drawAndroidFrame(GuiGraphicsExtractor g, ModernUiTheme theme,
                                         int phoneLeft, int phoneTop, int screenW, int screenH) {
        AeroPalette p = theme.palette();
        final int b = PhoneTheme.PHONE_BORDER;
        final int fl = phoneLeft - b;
        final int ft = phoneTop - b;
        final int fw = screenW + b * 2;
        final int fh = screenH + b * 2;
        final boolean light = p.isLightTheme();

        // 1. 高清高斯羽化悬浮阴影（Pixel 现代质感）
        if (theme.dropShadow()) {
            if (!HdSurfaceRenderer.drawSoftShadow(g, fl, ft, fw, fh, 7, 3, light ? 0x36 : 0x58)) {
                for (int i = 1; i <= 4; i++) {
                    int alpha = Math.max(0x06, (light ? 0x1E : 0x28) - i * 6);
                    int shadow = alpha << 24;
                    g.fill(fl + 2, ft + fh - 1 + i, fl + fw + i - 1, ft + fh + i, shadow);
                    g.fill(fl + fw - 1 + i, ft + 2, fl + fw + i, ft + fh - 1 + i, shadow);
                }
            }
        }

        // 2. 哑光钛金属/阳极氧化铝中框（随莫奈主题微调色温）
        int metalBase = light
                ? AeroPalette.mixRgb(0xDCE2EC, p.accentColor(), 0.10f)
                : AeroPalette.mixRgb(0x1B1E25, p.accentColor(), 0.08f);
        int metalDark = light
                ? AeroPalette.mixRgb(0xBCC4D2, p.accentColor(), 0.12f)
                : AeroPalette.mixRgb(0x111319, p.accentColor(), 0.06f);
        int rimOuter = light ? 0xFF8E97A8 : 0xFF0A0C10;
        int rimHighlight = light ? 0xCCF8FAFF : 0x38FFFFFF;

        int topFill = AeroPalette.withAlpha(metalBase, 0xFA);
        int botFill = AeroPalette.withAlpha(metalDark, 0xFC);

        // 上下左右中框主体（四角留 1px 圆角切口）
        g.fillGradient(fl + 1, ft + 1, fl + fw - 1, ft + b, topFill, botFill);
        g.fillGradient(fl + 1, ft + fh - b, fl + fw - 1, ft + fh - 1, topFill, botFill);
        g.fillGradient(fl + 1, ft + b, fl + b, ft + fh - b, topFill, botFill);
        g.fillGradient(fl + fw - b, ft + b, fl + fw - 1, ft + fh - b, topFill, botFill);

        // 顶部与左侧极细金属倒角高光
        g.fill(fl + 2, ft + 1, fl + fw - 2, ft + 2, rimHighlight);
        g.fill(fl + 1, ft + 2, fl + 2, ft + fh - 2, AeroPalette.scaleAlpha(rimHighlight, 0.65f));

        // 3. 外圈高清抗锯齿圆角金属轮廓线
        if (!HdSurfaceRenderer.drawRoundedOutline(g, fl, ft, fw, fh, Math.min(5, b + 1), rimOuter)) {
            g.fill(fl + 2, ft, fl + fw - 2, ft + 1, rimOuter);
            g.fill(fl + 2, ft + fh - 1, fl + fw - 2, ft + fh, rimOuter);
            g.fill(fl, ft + 2, fl + 1, ft + fh - 2, rimOuter);
            g.fill(fl + fw - 1, ft + 2, fl + fw, ft + fh - 2, rimOuter);
        }

        // 4. 顶部超窄微缝听筒 + 居中高清前置摄像头微孔
        int cx = phoneLeft + screenW / 2;
        if (b >= 4) {
            int slitW = Math.min(20, Math.max(10, screenW / 7));
            HdSurfaceRenderer.fillRounded(g, cx - slitW / 2, ft + 2, slitW, 2, 1, 0xAA080A0E);
        }
        int camSize = 4;
        int camX = cx - camSize / 2;
        int camY = Math.max(ft + 1, phoneTop - camSize);
        if (!HdSurfaceRenderer.fillCircle(g, camX, camY, camSize, 0xFF090B0F)) {
            g.fill(camX, camY, camX + 3, camY + 3, 0xFF090B0F);
        }
        HdSurfaceRenderer.fillCircle(g, camX + 1, camY + 1, 2, AeroPalette.withAlpha(p.accentColor(), 0x99));

        // 5. 右侧物理电源键 + 音量键（Pixel 标志性侧键）
        int btnColor = AeroPalette.withAlpha(AeroPalette.mixRgb(metalBase, 0xFFFFFF, light ? 0.25f : 0.16f), 0xEE);
        int powerY = ft + fh / 4;
        int volY = powerY + 16;
        g.fill(fl + fw, powerY, fl + fw + 1, powerY + 10, btnColor);
        g.fill(fl + fw, volY, fl + fw + 1, volY + 18, btnColor);

        // 6. 屏幕内黑边（1px 极窄屏幕内框）
        int innerBezel = 0xFF090B10;
        g.fill(phoneLeft - 1, phoneTop - 1, phoneLeft + screenW + 1, phoneTop, innerBezel);
        g.fill(phoneLeft - 1, phoneTop + screenH, phoneLeft + screenW + 1, phoneTop + screenH + 1, innerBezel);
        g.fill(phoneLeft - 1, phoneTop, phoneLeft, phoneTop + screenH, innerBezel);
        g.fill(phoneLeft + screenW, phoneTop, phoneLeft + screenW + 1, phoneTop + screenH, innerBezel);
    }

    private static void drawWin7AeroFrame(GuiGraphicsExtractor g, ModernUiTheme theme,
                                          int phoneLeft, int phoneTop, int screenW, int screenH) {
        AeroPalette p = theme.palette();

        final int b = PhoneTheme.PHONE_BORDER;
        final int fl = phoneLeft - b;
        final int ft = phoneTop - b;
        final int fw = screenW + b * 2;
        final int fh = screenH + b * 2;

        if (theme.dropShadow()) {
            for (int i = 1; i <= 4; i++) {
                int shadow = Math.max(0x08, 0x2A - i * 7) << 24;
                g.fill(fl + 2, ft + fh - 1 + i, fl + fw + i, ft + fh + i, shadow);
                g.fill(fl + fw - 1 + i, ft + 2, fl + fw + i, ft + fh - 1 + i, shadow);
            }
        }

        int frameTop = AeroPalette.withAlpha(p.glassTint(), 0xD6);
        int frameMid = AeroPalette.withAlpha(AeroPalette.mixRgb(p.glassTint(), p.backdropBottom(), 0.45f), 0xDC);
        int frameBottom = AeroPalette.withAlpha(p.backdropBottom(), 0xE4);

        g.fillGradient(fl + 1, ft + 1, fl + fw - 1, ft + b, frameTop, frameMid);
        g.fillGradient(fl + 2, ft + 1, fl + fw - 2, ft + Math.max(2, b / 2 + 1), 0x70FFFFFF, 0x16FFFFFF);

        g.fillGradient(fl + 1, ft + fh - b, fl + fw - 1, ft + fh - 1, frameMid, frameBottom);
        g.fill(fl + 2, ft + fh - 2, fl + fw - 2, ft + fh - 1, AeroPalette.scaleAlpha(p.glowColor(), 0.45f));

        g.fillGradient(fl + 1, ft + b, fl + b, ft + fh - b, frameTop, frameBottom);
        g.fillGradient(fl + fw - b, ft + b, fl + fw - 1, ft + fh - b, frameTop, frameBottom);
        g.fill(fl + 1, ft + b, fl + 2, ft + fh - b, 0x52FFFFFF);
        g.fill(fl + fw - 2, ft + b, fl + fw - 1, ft + fh - b, 0x36FFFFFF);

        int speakerW = Math.min(26, Math.max(12, screenW / 5));
        int speakerX = phoneLeft + (screenW - speakerW) / 2;
        int speakerY = ft + Math.max(2, b / 2 - 1);
        g.fill(speakerX, speakerY, speakerX + speakerW, speakerY + 2, 0x88081018);
        g.fill(speakerX, speakerY + 2, speakerX + speakerW, speakerY + 3, 0x48FFFFFF);

        int outer = p.borderOuter();
        int inner = p.borderInner();
        g.fill(fl + 1, ft, fl + fw - 1, ft + 1, outer);
        g.fill(fl + 1, ft + fh - 1, fl + fw - 1, ft + fh, outer);
        g.fill(fl, ft + 1, fl + 1, ft + fh - 1, outer);
        g.fill(fl + fw - 1, ft + 1, fl + fw, ft + fh - 1, outer);

        g.fill(fl + 2, ft + 1, fl + fw - 2, ft + 2, 0x9CFFFFFF);
        g.fill(fl + 2, ft + fh - 2, fl + fw - 2, ft + fh - 1, AeroPalette.scaleAlpha(inner, 0.55f));

        int bezelOuter = AeroPalette.withAlpha(p.borderOuter(), 0xD8);
        int bezelGlow = AeroPalette.scaleAlpha(p.glowColor(), 0.42f);
        g.fill(phoneLeft - 1, phoneTop - 1, phoneLeft + screenW + 1, phoneTop, bezelOuter);
        g.fill(phoneLeft - 1, phoneTop + screenH, phoneLeft + screenW + 1, phoneTop + screenH + 1, bezelOuter);
        g.fill(phoneLeft - 1, phoneTop, phoneLeft, phoneTop + screenH, bezelOuter);
        g.fill(phoneLeft + screenW, phoneTop, phoneLeft + screenW + 1, phoneTop + screenH, bezelOuter);

        g.fill(phoneLeft - 2, phoneTop - 2, phoneLeft + screenW + 2, phoneTop - 1, bezelGlow);
        g.fill(phoneLeft - 2, phoneTop + screenH + 1, phoneLeft + screenW + 2, phoneTop + screenH + 2, bezelGlow);
    }

    /** 绘制顶部状态栏底（莫奈通透状态栏 / Win7 玻璃状态栏）。 */
    public static void drawAeroStatusBarBackdrop(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                                 DeviceMetrics metrics) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        int w = metrics.screenW();
        int h = PhoneTheme.STATUS_BAR_HEIGHT;

        if (theme.isMaterialExpressive()) {
            int top = AeroPalette.withAlpha(p.backdropTop(), 0xB8);
            int bot = AeroPalette.withAlpha(p.backdropTop(), 0x86);
            g.fillGradient(phoneLeft, phoneTop, phoneLeft + w, phoneTop + h, top, bot);
            // 顶部居中极细快捷控制中心下拉提示胶囊（仅非 HUD 模式）
            if (!com.mcphone.modernui.client.render.NativeBackdropBlur.isInHudRender()) {
                int hintW = Math.min(20, Math.max(12, w / 8));
                int hx = phoneLeft + (w - hintW) / 2;
                int hy = phoneTop + h - 2;
                int hintColor = AeroPalette.withAlpha(p.textPrimary(), 0x48);
                if (!HdSurfaceRenderer.fillRounded(g, hx, hy, hintW, 2, 1, hintColor)) {
                    g.fill(hx + 1, hy, hx + hintW - 1, hy + 1, hintColor);
                }
            }
            return;
        }

        int top = AeroPalette.withAlpha(p.glassTint(), 0x9E);
        int bottom = AeroPalette.withAlpha(p.backdropBottom(), 0xAE);
        g.fillGradient(phoneLeft, phoneTop, phoneLeft + w, phoneTop + h, top, bottom);
        g.fillGradient(phoneLeft, phoneTop, phoneLeft + w, phoneTop + Math.max(2, h / 2), 0x42FFFFFF, 0x0AFFFFFF);
        g.fill(phoneLeft, phoneTop + h - 1, phoneLeft + w, phoneTop + h, AeroPalette.scaleAlpha(p.borderInner(), 0.55f));
    }

    /** 绘制导航栏底（磨砂导航栏 + 手势胶囊指示条 / Win7 玻璃导航栏）。 */
    public static void drawAeroNavBarBackdrop(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                              DeviceMetrics metrics) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        NavBarLayout bar = NavBarLayout.of(phoneLeft, phoneTop, metrics);
        int x = bar.x();
        int y = bar.y();
        int w = bar.w();
        int h = bar.h();

        if (theme.isMaterialExpressive()) {
            int bgTop = AeroPalette.withAlpha(p.backdropBottom(), 0x8E);
            int bgBot = AeroPalette.withAlpha(p.backdropBottom(), 0xC4);
            g.fillGradient(x, y, x + w, y + h, bgTop, bgBot);
            int pillColor = AeroPalette.withAlpha(p.textPrimary(), 0x66);
            if (bar.vertical()) {
                int pillH = Math.min(28, Math.max(12, h / 4));
                int py = y + (h - pillH) / 2;
                g.fill(x + w - 3, py, x + w - 1, py + pillH, pillColor);
            } else {
                // Android 标志性底部高清手势小白条（Gesture Pill）
                int pillW = Math.min(44, Math.max(20, w / 3));
                int px = x + (w - pillW) / 2;
                int py = y + h - 3;
                if (!HdSurfaceRenderer.fillRounded(g, px, py, pillW, 2, 1, pillColor)) {
                    g.fill(px + 1, py, px + pillW - 1, py + 2, pillColor);
                }
            }
            return;
        }

        int top = AeroPalette.withAlpha(p.glassTint(), 0xA2);
        int bottom = AeroPalette.withAlpha(p.backdropBottom(), 0xB8);
        g.fillGradient(x, y, x + w, y + h, top, bottom);

        if (bar.vertical()) {
            g.fill(x, y, x + 1, y + h, AeroPalette.scaleAlpha(p.borderInner(), 0.60f));
            g.fill(x + 1, y, x + Math.min(4, w), y + h, 0x1EFFFFFF);
        } else {
            g.fill(x, y, x + w, y + 1, AeroPalette.scaleAlpha(p.borderInner(), 0.60f));
            g.fillGradient(x, y + 1, x + w, y + Math.max(2, h / 2), 0x34FFFFFF, 0x08FFFFFF);
        }
    }

    /** 在玩家壁纸上方叠加一层氛围光影（莫奈上下柔光渐变 / Win7 45° 斜向反光）。 */
    public static void drawAeroScreenSheen(GuiGraphicsExtractor g, int phoneLeft, int phoneTop,
                                           int screenW, int screenH) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        if (theme.isMaterialExpressive()) {
            AeroPalette p = theme.palette();
            int topH = Math.min(34, screenH / 4);
            int botH = Math.min(34, screenH / 4);
            int tint = AeroPalette.withAlpha(p.backdropTop(), 0x44);
            int clear = AeroPalette.withAlpha(p.backdropTop(), 0x00);
            if (topH > 2) {
                g.fillGradient(phoneLeft, phoneTop, phoneLeft + screenW, phoneTop + topH, tint, clear);
            }
            if (botH > 2) {
                int botTint = AeroPalette.withAlpha(p.backdropBottom(), 0x4E);
                int botClear = AeroPalette.withAlpha(p.backdropBottom(), 0x00);
                g.fillGradient(phoneLeft, phoneTop + screenH - botH, phoneLeft + screenW, phoneTop + screenH, botClear, botTint);
            }
            return;
        }

        if (!theme.glassReflectionStripes()) return;
        int sheenH = Math.min(24, screenH / 5);
        if (sheenH > 2) {
            g.fillGradient(phoneLeft, phoneTop, phoneLeft + screenW, phoneTop + sheenH, 0x22FFFFFF, 0x00FFFFFF);
        }
        int step = 4;
        int startX = phoneLeft + screenW / 4;
        for (int dy = 0; dy < screenH; dy += step) {
            int bx = startX - dy / 2;
            int left = Math.max(phoneLeft, bx);
            int right = Math.min(phoneLeft + screenW, bx + 12);
            if (right > left) {
                g.fill(left, phoneTop + dy, right, phoneTop + Math.min(screenH, dy + step), 0x0EFFFFFF);
            }
        }
    }

    /** 绘制现代莫奈毛玻璃桌面文件夹面板（替换原版固定米色贴图）。 */
    public static void drawModernFolderPanel(GuiGraphicsExtractor g, HomeLayout.FolderGrid grid) {
        drawModernFolderPanel(g, grid, 1.0f);
    }

    /** 带动画透明度绘制现代莫奈毛玻璃桌面文件夹面板（适配 MCphone 1.13.0+ 文件夹开合过渡）。 */
    public static void drawModernFolderPanel(GuiGraphicsExtractor g, HomeLayout.FolderGrid grid, float animOpacity) {
        float op = Math.max(0f, Math.min(1f, animOpacity));
        if (op <= 0.005f) return;
        int x = grid.panelLeft();
        int y = grid.panelTop();
        int w = grid.panelWidth();
        int h = grid.panelHeight();
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        boolean m3 = theme.isMaterialExpressive();
        int radius = m3 ? Math.max(HomeLayout.FolderGrid.PANEL_RADIUS, theme.cornerRadius() + 4) : 6;

        if (theme.dropShadow()) {
            int shadowAlpha = Math.round((p.isLightTheme() ? 0x26 : 0x4C) * op);
            if (shadowAlpha > 0) {
                HdSurfaceRenderer.drawSoftShadow(g, x, y, w, h, radius, 3, shadowAlpha);
            }
        }

        float opacity = com.mcphone.modernui.api.config.ModernUiHostConfig.getSurfaceOpacity();
        int fillAlpha = Math.round(Math.max(0x74, Math.min(0xDC, Math.round(opacity * 0xD2))) * op);
        int baseColor = m3
                ? (p.isLightTheme()
                        ? AeroPalette.mixRgb(0xF0F4FB, p.accentColor(), 0.08f)
                        : AeroPalette.mixRgb(0x181F2C, p.accentColor(), 0.12f))
                : p.glassTint();
        int panelArgb = AeroPalette.withAlpha(baseColor, fillAlpha);

        if (!HdSurfaceRenderer.fillRounded(g, x, y, w, h, radius, panelArgb)) {
            g.fill(x, y, x + w, y + h, panelArgb);
        }
        // 顶部柔和莫奈高光边
        int rimColor = AeroPalette.withAlpha(m3 ? p.accentColor() : p.borderInner(), Math.round((m3 ? 0x62 : 0x99) * op));
        HdSurfaceRenderer.drawRoundedOutline(g, x, y, w, h, radius, rimColor);
    }

    /** 绘制现代桌面文件夹重命名条底板。 */
    public static void drawModernFolderRenameSurface(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        int radius = Math.min(h / 2, Math.max(5, theme.cornerRadius()));
        int fill = p.isLightTheme() ? 0xE8F4F7FC : 0xE61A2232;
        if (!HdSurfaceRenderer.fillRounded(g, x, y, w, h, radius, fill)) {
            g.fill(x, y, x + w, y + h, fill);
        }
        HdSurfaceRenderer.drawRoundedOutline(g, x, y, w, h, radius, AeroPalette.withAlpha(p.accentColor(), 0xB8));
    }

    /** 绘制 Material 3 风格悬浮消息通知卡片（兼容 Win7 Aero 玻璃通知）。 */
    public static void drawModernToast(GuiGraphicsExtractor g, Font font, UUID avatar,
                                       String senderName, String text, int count, int width, int height) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();
        boolean m3 = theme.isMaterialExpressive();
        int radius = m3 ? Math.max(9, theme.cornerRadius() + 2) : 4;

        if (theme.dropShadow()) {
            HdSurfaceRenderer.drawSoftShadow(g, 0, 0, width, height, radius, 2, p.isLightTheme() ? 0x24 : 0x48);
        }

        int bg = m3
                ? (p.isLightTheme() ? 0xF2F5F8FD : 0xF2181E2B)
                : AeroPalette.withAlpha(p.glassTint(), 0xE2);
        if (!HdSurfaceRenderer.fillRounded(g, 0, 0, width, height, radius, bg)) {
            g.fill(0, 0, width, height, bg);
        }
        int border = AeroPalette.withAlpha(m3 ? p.borderOuter() : p.borderInner(), m3 ? 0x7A : 0xB0);
        HdSurfaceRenderer.drawRoundedOutline(g, 0, 0, width, height, radius, border);

        // 左侧莫奈主题竖向胶囊强调条
        int stripH = Math.max(10, height - 12);
        int stripY = (height - stripH) / 2;
        int accent = AeroPalette.withAlpha(p.accentColor(), 0xEE);
        if (!HdSurfaceRenderer.fillRounded(g, 3, stripY, 2, stripH, 1, accent)) {
            g.fill(3, stripY, 5, stripY + stripH, accent);
        }

        final int pad = 4;
        final int avatarSize = 22;
        final int ax = 8;
        final int ay = (height - avatarSize) / 2;
        // 头像外圈细环
        g.fill(ax - 1, ay - 1, ax + avatarSize + 1, ay + avatarSize + 1, AeroPalette.withAlpha(p.accentColor(), 0x58));
        PlayerAvatar.draw(g, avatar, ax, ay, avatarSize);

        int textX = ax + avatarSize + 6;
        int textW = width - textX - pad - 2;
        String badgeLabel = count > 99 ? "99+" : String.valueOf(count);
        int badgeW = count > 1 ? Math.max(14, font.width(badgeLabel) + 6) : 0;

        String nameStr = GuiUtil.truncate(font, senderName == null ? "" : senderName, Math.max(8, textW - badgeW - 3));
        String bodyStr = GuiUtil.truncate(font, text == null ? "" : text, Math.max(8, textW));
        ModernUiPlatform.drawText(g, font, nameStr, textX, 6, p.textPrimary());
        ModernUiPlatform.drawText(g, font, bodyStr, textX, 17, p.textSecondary());

        if (count > 1) {
            int bx = width - pad - 2 - badgeW;
            int by = 5;
            int bh = 10;
            if (!HdSurfaceRenderer.fillRounded(g, bx, by, badgeW, bh, bh / 2, accent)) {
                g.fill(bx, by, bx + badgeW, by + bh, accent);
            }
            int badgeFg = AeroPalette.contrastText(p.accentColor());
            ModernUiPlatform.drawText(g, font, badgeLabel, bx + (badgeW - font.width(badgeLabel)) / 2,
                    by + (bh - font.lineHeight) / 2 + 1, badgeFg);
        }
    }
}

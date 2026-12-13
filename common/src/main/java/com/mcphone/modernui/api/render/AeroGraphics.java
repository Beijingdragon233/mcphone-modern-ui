package com.mcphone.modernui.api.render;

import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernIconStyle;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.client.render.HdSurfaceRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * 现代化 UI 2D 绘制原语。
 *
 * <p>默认以 Material 3 Expressive（莫奈动态色阶 + 大圆角胶囊 + 表达力控件）渲染，
 * 当主题切换为 {@code AERO_GLASS} 时自动切回经典 Win7 Aero 毛玻璃光学渲染。</p>
 */
public final class AeroGraphics {

    private final PhoneCanvas canvas;
    private final ModernUiTheme theme;
    private final float deltaSeconds;

    public AeroGraphics(PhoneCanvas canvas, ModernUiTheme theme, float deltaSeconds) {
        this.canvas = canvas;
        this.theme = theme;
        this.deltaSeconds = deltaSeconds;
    }

    public PhoneCanvas canvas() { return canvas; }
    public GuiGraphicsExtractor raw() { return canvas.graphics(); }
    public Font font() { return canvas.font(); }

    /** 统一文字绘制入口，屏蔽 MC 26.x 与旧版 GuiGraphics 的方法名差异。 */
    public void drawText(String text, int x, int y, int color) {
        ModernUiPlatform.drawText(raw(), font(), text, x, y, color);
    }

    public ModernUiTheme theme() { return theme; }
    public AeroPalette palette() { return theme.palette(); }
    public float deltaSeconds() { return deltaSeconds; }

    public int mouseX() { return canvas.mouseX(); }
    public int mouseY() { return canvas.mouseY(); }
    public boolean hovered(int x, int y, int w, int h) { return canvas.hovered(x, y, w, h); }

    public void clipped(int x, int y, int w, int h, Runnable body) {
        canvas.clipped(x, y, w, h, body);
    }

    /** 以 {@code (pivotX, pivotY)} 为锚点施加 2D 平移与缩放变换（1.20.1 – 26.4 全版本统一）。 */
    public void withTransform(float tx, float ty, float pivotX, float pivotY, float scale, Runnable body) {
        ModernUiPlatform.withTransform(raw(), tx, ty, pivotX, pivotY, scale, scale, body);
    }

    /** 以 {@code (pivotX, pivotY)} 为锚点施加 2D 非等比平移与缩放变换。 */
    public void withTransform(float tx, float ty, float pivotX, float pivotY,
                              float scaleX, float scaleY, Runnable body) {
        ModernUiPlatform.withTransform(raw(), tx, ty, pivotX, pivotY, scaleX, scaleY, body);
    }

    /** 绘制整页底幕（开启 26.3 背景模糊时自动进入通透磨砂态，关闭时呈纯净莫奈实体色阶）。 */
    public void drawAeroBackdrop(int x, int y, int w, int h) {
        AeroPalette p = palette();
        GuiGraphicsExtractor g = raw();
        boolean blurOn = com.mcphone.modernui.api.config.ModernUiHostConfig.isBackdropBlurEnabled();
        float baseOpacity = theme.glassOpacity();
        float effectiveOpacity = blurOn
                ? Math.max(0.28f, baseOpacity * 0.72f)
                : Math.min(1.0f, baseOpacity + 0.22f);

        int top = AeroPalette.scaleAlpha(p.backdropTop(), effectiveOpacity);
        int bottom = AeroPalette.scaleAlpha(p.backdropBottom(), effectiveOpacity);
        g.fillGradient(x, y, x + w, y + h, top, bottom);

        if (theme.isMaterialExpressive()) {
            // 莫奈氛围光晕受「莫奈氛围光晕」开关实时控制，开关切换肉眼立即可见
            if (theme.glassReflectionStripes()) {
                int washH = Math.min(86, (h * 45) / 100);
                if (washH > 6) {
                    int washTop = AeroPalette.withAlpha(p.accentColor(), p.isLightTheme() ? 0x36 : 0x46);
                    int washZero = AeroPalette.withAlpha(p.accentColor(), 0x00);
                    g.fillGradient(x, y, x + w, y + washH, washTop, washZero);
                }
                int botGlowH = Math.min(40, h / 4);
                if (botGlowH > 4) {
                    int botColor = AeroPalette.withAlpha(p.accentColor(), p.isLightTheme() ? 0x18 : 0x22);
                    int clear = AeroPalette.withAlpha(p.accentColor(), 0x00);
                    g.fillGradient(x, y + h - botGlowH, x + w, y + h, clear, botColor);
                }
            }
            return;
        }

        if (theme.glassReflectionStripes()) {
            drawReflectionStripes(x, y, w, h, 0x18FFFFFF);
        }
        int sheenH = Math.min(28, h / 4);
        if (sheenH > 2) {
            g.fillGradient(x, y, x + w, y + sheenH, 0x26FFFFFF, 0x00FFFFFF);
        }
    }

    /** 绘制标准面板 / Material 3 Expressive 色阶卡片。 */
    public void drawGlassPanel(int x, int y, int w, int h) {
        drawGlassPanel(x, y, w, h, theme.cornerRadius(), palette().glassTint());
    }

    public void drawGlassPanel(int x, int y, int w, int h, int radius, int tintArgb) {
        if (w <= 2 || h <= 2) return;
        AeroPalette p = palette();
        GuiGraphicsExtractor g = raw();

        if (theme.isMaterialExpressive()) {
            if (theme.dropShadow() && radius > 0) {
                drawSoftElevation(x, y, w, h, radius, p.isLightTheme());
            }
            GlassBackdropRenderer.Holder.active().renderBackdropBlur(canvas, x, y, w, h, radius);
            int fill = AeroPalette.scaleAlpha(tintArgb, theme.glassOpacity());
            fillRounded(x, y, w, h, radius, fill);
            // 极细腻 1px outlineVariant 边界线
            drawRoundedOutline(x, y, w, h, radius, AeroPalette.scaleAlpha(p.borderOuter(), 0.72f));
            // 顶部极微弱的通透边光
            if (w > radius * 2 + 4 && h > 4) {
                int topEdge = p.isLightTheme() ? 0x55FFFFFF : 0x14FFFFFF;
                g.fill(x + radius + 1, y + 1, x + w - radius - 1, y + 2, topEdge);
            }
            return;
        }

        if (theme.dropShadow()) {
            drawDropShadow(x, y, w, h, 3);
        }

        GlassBackdropRenderer.Holder.active().renderBackdropBlur(canvas, x, y, w, h, radius);

        int scaledTint = AeroPalette.scaleAlpha(tintArgb, theme.glassOpacity());
        fillRounded(x, y, w, h, radius, scaledTint);

        int mid = Math.max(2, h / 2);
        clipped(x + 1, y + 1, w - 2, h - 2, () -> {
            g.fillGradient(x + 1, y + 1, x + w - 1, y + mid,
                    AeroPalette.scaleAlpha(p.glassHighlightTop(), 0.72f),
                    0x0CFFFFFF);
            g.fillGradient(x + 1, y + mid, x + w - 1, y + h - 1,
                    0x00000000,
                    AeroPalette.scaleAlpha(p.glassShadeBottom(), 0.78f));
            if (theme.glassReflectionStripes()) {
                drawReflectionStripes(x, y, w, h, 0x16FFFFFF);
            }
        });

        drawDoubleGlassBorder(x, y, w, h, radius, p.borderOuter(), p.borderInner());
    }

    /** 绘制输入框/凹槽容器。 */
    public void drawInsetBox(int x, int y, int w, int h, boolean focused) {
        if (w <= 2 || h <= 2) return;
        AeroPalette p = palette();
        GuiGraphicsExtractor g = raw();

        if (theme.isMaterialExpressive()) {
            int r = Math.min(6, h / 2);
            int bg = focused
                    ? AeroPalette.lerpArgb(p.insetBackground(), AeroPalette.withAlpha(p.accentColor(), 0x38), 0.14f)
                    : p.insetBackground();
            fillRounded(x, y, w, h, r, bg);
            int border = focused ? p.accentColor() : AeroPalette.scaleAlpha(p.borderOuter(), 0.85f);
            drawRoundedOutline(x, y, w, h, r, border);
            if (focused && w > r * 2 + 2) {
                // Material 3 聚焦底部强调线
                g.fill(x + r, y + h - 2, x + w - r, y + h, p.accentColor());
            }
            return;
        }

        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, p.insetBackground());
        g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x55000000);
        int outer = focused ? p.glowColor() : p.borderOuter();
        drawOutline(x, y, w, h, outer);
        if (focused) {
            drawOutline(x - 1, y - 1, w + 2, h + 2, AeroPalette.scaleAlpha(p.glowColor(), 0.45f));
        } else {
            g.fill(x + 1, y + h - 1, x + w - 1, y + h, AeroPalette.scaleAlpha(p.borderInner(), 0.55f));
        }
    }

    /**
     * 绘制按钮（Material 3 Expressive 变形胶囊按钮 / Win7 光泽按钮）。
     */
    public void drawGlossyButton(int x, int y, int w, int h, float hover, boolean pressed, boolean enabled, boolean accent) {
        if (w <= 2 || h <= 2) return;
        AeroPalette p = palette();
        GuiGraphicsExtractor g = raw();

        if (theme.isMaterialExpressive()) {
            // Material 3 Expressive 标志性按压圆角微变形：常态全胶囊，按下收敛为柔和方角
            int r = pressed ? Math.max(3, h / 4) : (h / 2);
            int base;
            if (!enabled) {
                base = AeroPalette.scaleAlpha(p.insetBackground(), 0.65f);
            } else if (accent) {
                base = p.accentColor();
            } else {
                base = p.glowColor();
            }

            if (enabled) {
                int stateTint = AeroPalette.isLightColor(base) ? 0xFF000000 : 0xFFFFFFFF;
                if (pressed) {
                    base = AeroPalette.lerpArgb(base, AeroPalette.withAlpha(stateTint, 0xFF), 0.16f);
                } else if (hover > 0.01f) {
                    base = AeroPalette.lerpArgb(base, AeroPalette.withAlpha(stateTint, 0xFF), hover * 0.10f);
                }
            }

            fillRounded(x, y, w, h, r, base);
            if (!accent && enabled) {
                int borderAlpha = hover > 0.05f ? 0x99 : 0x66;
                drawRoundedOutline(x, y, w, h, r, AeroPalette.withAlpha(p.borderOuter(), borderAlpha));
            }
            return;
        }

        int r = Math.min(2, theme.cornerRadius());

        if (enabled && hover > 0.02f && !pressed) {
            int glow = AeroPalette.scaleAlpha(p.glowColor(), hover * 0.55f);
            drawOutline(x - 1, y - 1, w + 2, h + 2, glow);
        }

        int base = accent ? AeroPalette.withAlpha(p.accentColor(), 0xC8) : p.glassTint();
        if (!enabled) {
            base = 0x58303842;
        } else if (pressed) {
            base = AeroPalette.lerpArgb(base, 0xCC0C1D30, 0.35f);
        } else if (hover > 0.01f) {
            base = AeroPalette.lerpArgb(base, AeroPalette.withAlpha(p.glowColor(), 0xD4), hover * 0.48f);
        }

        fillRounded(x, y, w, h, r, base);

        int half = Math.max(2, h / 2);
        int topSheenA = !enabled ? 0x20FFFFFF : (pressed ? 0x22FFFFFF : AeroPalette.lerpArgb(0x66FFFFFF, 0x8AFFFFFF, hover));
        int topSheenB = !enabled ? 0x0CFFFFFF : (pressed ? 0x08FFFFFF : 0x26FFFFFF);
        int bottomShade = pressed ? 0x3A000000 : 0x24000000;

        g.fillGradient(x + 1, y + 1, x + w - 1, y + half, topSheenA, topSheenB);
        g.fillGradient(x + 1, y + half, x + w - 1, y + h - 1, 0x06000000, bottomShade);
        if (enabled && !pressed) {
            int bottomGlow = AeroPalette.scaleAlpha(p.glowColor(), 0.20f + hover * 0.40f);
            g.fill(x + 2, y + h - 2, x + w - 2, y + h - 1, bottomGlow);
        }

        int outerBorder = enabled
                ? AeroPalette.lerpArgb(p.borderOuter(), AeroPalette.withAlpha(p.glowColor(), 0xEE), hover * 0.65f)
                : 0x8020262E;
        int innerBorder = enabled ? AeroPalette.lerpArgb(p.borderInner(), 0xB8FFFFFF, hover * 0.5f) : 0x26FFFFFF;
        drawDoubleGlassBorder(x, y, w, h, r, outerBorder, innerBorder);
    }

    /** 绘制进度条（Material 3 Expressive 分段胶囊进度条 / Win7 流光进度条）。 */
    public void drawAeroProgressBar(int x, int y, int w, int h, float progress, float shimmerPhase) {
        if (w <= 4 || h <= 4) return;
        AeroPalette p = palette();
        GuiGraphicsExtractor g = raw();
        float clamped = Math.max(0f, Math.min(1f, progress));

        if (theme.isMaterialExpressive()) {
            int barH = Math.min(6, Math.max(4, h - 2));
            int by = y + (h - barH) / 2;
            int r = barH / 2;
            int activeW = Math.round(w * clamped);
            int gap = (activeW > 0 && activeW < w) ? 3 : 0;

            // 激活段
            if (activeW >= barH) {
                fillRounded(x, by, activeW, barH, r, p.accentColor());
                // 细腻高光微扫：严格裁切在胶囊直边内部，绝不溢出圆角端点
                int innerW = activeW - r * 2;
                if (innerW > 10) {
                    int innerX = x + r;
                    clipped(innerX, by, innerW, barH, () -> {
                        int bandW = 14;
                        int travel = innerW + bandW * 2;
                        int bandX = innerX - bandW + Math.round((shimmerPhase % 1.0f) * travel);
                        g.fillGradient(bandX, by, bandX + bandW / 2, by + barH, 0x00FFFFFF, 0x38FFFFFF);
                        g.fillGradient(bandX + bandW / 2, by, bandX + bandW, by + barH, 0x38FFFFFF, 0x00FFFFFF);
                    });
                }
            } else if (activeW > 0) {
                fillRounded(x, by, Math.min(w, barH), barH, r, p.accentColor());
            }

            // 未激活轨道段 + Material 3 末端止点（stop indicator）
            int trackX = x + activeW + gap;
            int trackW = x + w - trackX;
            if (trackW >= 4) {
                fillRounded(trackX, by, trackW, barH, r, p.insetBackground());
                int dotSize = 2;
                int dotX = x + w - dotSize - 1;
                int dotY = by + (barH - dotSize) / 2;
                g.fill(dotX, dotY, dotX + dotSize, dotY + dotSize, p.accentColor());
            }
            return;
        }

        drawInsetBox(x, y, w, h, false);

        int fillW = Math.round((w - 2) * clamped);
        if (fillW <= 0) return;

        int fx = x + 1;
        int fy = y + 1;
        int fh = h - 2;
        int mid = Math.max(1, fh / 2);

        int bright = AeroPalette.withAlpha(AeroPalette.mixRgb(p.accentColor(), 0xFFFFFF, 0.25f), 0xEE);
        int dark = AeroPalette.withAlpha(AeroPalette.mixRgb(p.accentColor(), 0x001018, 0.28f), 0xF0);
        g.fillGradient(fx, fy, fx + fillW, fy + mid, bright, p.accentColor());
        g.fillGradient(fx, fy + mid, fx + fillW, fy + fh, p.accentColor(), dark);
        g.fill(fx, fy, fx + fillW, fy + 1, 0x80FFFFFF);

        if (fillW > 8) {
            clipped(fx, fy, fillW, fh, () -> {
                int bandW = 14;
                int travel = fillW + bandW * 2;
                int bandX = fx - bandW + Math.round((shimmerPhase % 1.0f) * travel);
                g.fillGradient(bandX, fy, bandX + bandW / 2, fy + fh, 0x00FFFFFF, 0x58FFFFFF);
                g.fillGradient(bandX + bandW / 2, fy, bandX + bandW, fy + fh, 0x58FFFFFF, 0x00FFFFFF);
            });
        }
    }

    /** 绘制标题文字（Aero 模式附带微光 Halo，Material 3 模式保持极简清晰）。 */
    public void drawTextWithHalo(String text, int x, int y, int color) {
        if (text == null || text.isEmpty()) return;
        if (!theme.isMaterialExpressive()) {
            int halo = palette().textHalo();
            if (((halo >>> 24) & 0xFF) > 0) {
                drawText(text, x + 1, y + 1, halo);
            }
        }
        drawText(text, x, y, color);
    }

    /** 截断超长文本并加省略号。 */
    public String ellipsize(String text, int maxWidth) {
        if (text == null || maxWidth <= 0) return "";
        Font f = font();
        if (f.width(text) <= maxWidth) return text;
        int ellipsisW = f.width("...");
        if (maxWidth <= ellipsisW) return "";
        return f.plainSubstrByWidth(text, maxWidth - ellipsisW) + "...";
    }

    /** 绘制 45° Win7 玻璃斜向反光带。 */
    public void drawReflectionStripes(int x, int y, int w, int h, int color) {
        GuiGraphicsExtractor g = raw();
        int step = 3;
        int s1 = x + w / 5;
        int s2 = x + (w * 3) / 5;
        for (int dy = 0; dy < h; dy += step) {
            int offset = dy / 2;
            int bx1 = s1 - offset;
            int bx2 = s2 - offset;
            int rowH = Math.min(step, h - dy);
            drawClippedBand(g, x, x + w, bx1, 14, y + dy, rowH, color);
            drawClippedBand(g, x, x + w, bx2, 7, y + dy, rowH, AeroPalette.scaleAlpha(color, 0.72f));
        }
    }

    private static void drawClippedBand(GuiGraphicsExtractor g, int minX, int maxX, int bx, int bw, int by, int bh, int color) {
        int left = Math.max(minX, bx);
        int right = Math.min(maxX, bx + bw);
        if (right > left) {
            g.fill(left, by, right, by + bh, color);
        }
    }

    /** 高清抗锯齿圆角矩形填充（优先走 GPU SDF 线性纹理，无客户端上下文时优雅降级）。 */
    public void fillRounded(int x, int y, int w, int h, int radius, int color) {
        if (w <= 0 || h <= 0) return;
        if (HdSurfaceRenderer.fillRounded(raw(), x, y, w, h, radius, color)) {
            return;
        }
        GuiGraphicsExtractor g = raw();
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + w, y + h - r, color);
        }
        for (int i = 0; i < r; i++) {
            int inset = circleInset(r, i);
            int left = x + inset;
            int right = x + w - inset;
            if (right > left) {
                g.fill(left, y + i, right, y + i + 1, color);
                int bottomY = y + h - 1 - i;
                if (bottomY != y + i) {
                    g.fill(left, bottomY, right, bottomY + 1, color);
                }
            }
        }
    }

    /** 绘制高清抗锯齿 1px 圆角描边。 */
    public void drawRoundedOutline(int x, int y, int w, int h, int radius, int color) {
        if (w <= 2 || h <= 2) return;
        if (HdSurfaceRenderer.drawRoundedOutline(raw(), x, y, w, h, radius, color)) {
            return;
        }
        GuiGraphicsExtractor g = raw();
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            drawOutline(x, y, w, h, color);
            return;
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + 1, y + h - r, color);
            g.fill(x + w - 1, y + r, x + w, y + h - r, color);
        }
        for (int i = 0; i < r; i++) {
            int curr = circleInset(r, i);
            int next = (i + 1 < r) ? circleInset(r, i + 1) : 0;
            if (i == 0) {
                g.fill(x + curr, y, x + w - curr, y + 1, color);
                g.fill(x + curr, y + h - 1, x + w - curr, y + h, color);
            } else {
                int span = Math.max(1, curr - next);
                g.fill(x + curr, y + i, x + curr + span, y + i + 1, color);
                g.fill(x + w - curr - span, y + i, x + w - curr, y + i + 1, color);
                int by = y + h - 1 - i;
                g.fill(x + curr, by, x + curr + span, by + 1, color);
                g.fill(x + w - curr - span, by, x + w - curr, by + 1, color);
            }
        }
    }

    /** 绘制高清抗锯齿圆形。 */
    public void fillCircle(int x, int y, int diameter, int color) {
        if (!HdSurfaceRenderer.fillCircle(raw(), x, y, diameter, color)) {
            fillRounded(x, y, diameter, diameter, diameter / 2, color);
        }
    }

    /** 绘制高清矢量抗锯齿返回箭头。 */
    public boolean drawBackChevron(int x, int y, int size, int color) {
        return HdSurfaceRenderer.drawBackChevron(raw(), x, y, size, color);
    }

    private static int circleInset(int r, int rowFromEdge) {
        double dy = r - rowFromEdge - 0.5;
        double dx = r - Math.sqrt(Math.max(0.0, r * r - dy * dy));
        return Math.max(0, (int) Math.floor(dx));
    }

    private void drawSoftElevation(int x, int y, int w, int h, int r, boolean light) {
        if (HdSurfaceRenderer.drawSoftShadow(raw(), x, y, w, h, 4, 2, light ? 0x26 : 0x44)) {
            return;
        }
        int a1 = light ? 0x16 : 0x26;
        int a2 = light ? 0x0A : 0x12;
        fillRounded(x, y + 1, w, h, r, a1 << 24);
        fillRounded(x, y + 2, w, h, r, a2 << 24);
    }

    public void drawDoubleGlassBorder(int x, int y, int w, int h, int radius, int outer, int inner) {
        GuiGraphicsExtractor g = raw();
        int r = Math.max(0, Math.min(radius, 2));
        g.fill(x + r, y, x + w - r, y + 1, outer);
        g.fill(x + r, y + h - 1, x + w - r, y + h, outer);
        g.fill(x, y + r, x + 1, y + h - r, outer);
        g.fill(x + w - 1, y + r, x + w, y + h - r, outer);
        if (r >= 1) {
            g.fill(x + 1, y + 1, x + 2, y + 2, outer);
            g.fill(x + w - 2, y + 1, x + w - 1, y + 2, outer);
            g.fill(x + 1, y + h - 2, x + 2, y + h - 1, outer);
            g.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, outer);
        }
        if (w > 4 && h > 4) {
            int innerDim = AeroPalette.scaleAlpha(inner, 0.55f);
            g.fill(x + 1 + r, y + 1, x + w - 1 - r, y + 2, inner);
            g.fill(x + 1, y + 1 + r, x + 2, y + h - 1 - r, inner);
            g.fill(x + 1 + r, y + h - 2, x + w - 1 - r, y + h - 1, innerDim);
            g.fill(x + w - 2, y + 1 + r, x + w - 1, y + h - 1 - r, innerDim);
        }
    }

    public void drawOutline(int x, int y, int w, int h, int color) {
        GuiGraphicsExtractor g = raw();
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** 绘制 64×64 高清抗锯齿内置功能图标（任意尺寸平滑缩放、任意颜色着色）。 */
    public void drawIcon(ModernUiIcon icon, int x, int y, int size, int color) {
        if (icon == null || size <= 0) return;
        icon.draw(this, x, y, size, color);
    }

    /** 以 (cx, cy) 为中心绘制内置高清功能图标。 */
    public void drawIconCentered(ModernUiIcon icon, int cx, int cy, int size, int color) {
        if (icon == null || size <= 0) return;
        icon.drawCentered(this, cx, cy, size, color);
    }

    /** 按玩家当前激活的桌面图标风格绘制一份 {@link ModernAppIconSpec}。 */
    public void drawStyledIcon(ModernAppIconSpec spec, int x, int y, int size) {
        ModernAppIconRegistry.renderSpec(raw(), spec, x, y, size, 0f);
    }

    /** 按指定统一风格（莫奈统一 / 多彩现代 / 液态毛玻璃）绘制一份 {@link ModernAppIconSpec}。 */
    public void drawStyledIcon(ModernAppIconSpec spec, ModernIconStyle style, int x, int y, int size) {
        ModernAppIconRegistry.renderSpec(raw(), spec, style, x, y, size, 0f);
    }

    /**
     * 按指定统一风格绘制一枚标准圆角图标底板，并返回适配该风格与当前莫奈主题的推荐前景 ARGB 颜色。
     */
    public int drawStyledIconPlate(ModernIconStyle style, int x, int y, int size, int topRgb, int bottomRgb) {
        return ModernAppIconRegistry.drawStyledPlate(raw(), style, x, y, size, topRgb, bottomRgb);
    }

    /** 使用现代化 UI 完整管线（含单应用原版图标开关与三风格注册表）绘制任意 {@link IPhoneApp} 图标。 */
    public void drawAppIcon(IPhoneApp app, int x, int y, int size) {
        ModernAppIconRegistry.renderAppIcon(app, raw(), x, y, size, 0f);
    }

    public void drawDropShadow(int x, int y, int w, int h, int spread) {
        GuiGraphicsExtractor g = raw();
        for (int i = 1; i <= spread; i++) {
            int alpha = Math.max(0x08, 0x26 - i * 8);
            int c = alpha << 24;
            g.fill(x + 1, y + h - 1 + i, x + w + i, y + h + i, c);
            g.fill(x + w - 1 + i, y + 1, x + w + i, y + h - 1 + i, c);
        }
    }
}

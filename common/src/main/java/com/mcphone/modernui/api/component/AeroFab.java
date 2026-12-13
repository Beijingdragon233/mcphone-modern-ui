package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.RippleEffect;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

/**
 * Material 3 Expressive 悬浮操作按钮（Floating Action Button，内置悬停微浮、按压回弹与点击涟漪）。
 *
 * <p>支持标准方圆角图标 FAB（如 {@code "+"}）和扩展胶囊 FAB（图标 + 文字），
 * 可直接通过 {@link com.mcphone.modernui.api.page.ModernPhonePage#setFab(AeroFab)} 悬浮固定在右下角。</p>
 */
public class AeroFab extends AbstractModernWidget {

    private final String icon;
    private final String label;
    private final Runnable onClick;
    private boolean pressed;
    private int fabHeight = 22;
    private final SpringValue pressScale = SpringValue.snappy(1f);
    private final RippleEffect ripple = new RippleEffect();

    /** 创建标准圆角方块 FAB（例如 "+"、"✎"）。 */
    public AeroFab(String icon, Runnable onClick) {
        this(icon, null, onClick);
    }

    /** 创建扩展胶囊 FAB（图标 + 短标题）。 */
    public AeroFab(String icon, String label, Runnable onClick) {
        this.icon = icon == null ? "+" : icon;
        this.label = label == null ? "" : label;
        this.onClick = onClick;
    }

    public boolean isExtended() {
        return !label.isEmpty();
    }

    public int preferredWidth() {
        if (!isExtended()) return fabHeight;
        int units = 0;
        for (int i = 0; i < label.length(); i++) {
            units += label.charAt(i) > 127 ? 9 : 6;
        }
        return Math.max(fabHeight + 18, units + 24);
    }

    public AeroFab size(int height) {
        this.fabHeight = Math.max(18, height);
        return this;
    }

    @Override public int preferredHeight(int availableWidth) { return fabHeight; }
    @Override public boolean focusable() { return enabled; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        boolean hov = enabled && g.hovered(x, y, width, height);
        float hover = updateHover(hov, g.deltaSeconds());
        AeroPalette p = g.palette();

        boolean rich = ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled();
        pressScale.setTarget((enabled && rich) ? (pressed ? 0.92f : (hov ? 1.05f : 1f)) : 1f);
        float scale = rich ? pressScale.update(g.deltaSeconds()) : 1f;
        float liftY = (rich && hov && !pressed) ? -0.8f * hover : 0f;

        g.withTransform(0f, liftY, x + width * 0.5f, y + height * 0.5f, scale, () -> {
            int r = g.theme().isMaterialExpressive()
                    ? (pressed ? Math.max(4, height / 4) : (isExtended() ? height / 2 : Math.min(8, height / 3 + 1)))
                    : 4;

            // 悬浮高度投影
            int shadowAlpha = p.isLightTheme() ? 0x36 : 0x56;
            g.fillRounded(x, y + 2, width, height, r, shadowAlpha << 24);

            int bg = p.accentColor();
            if (!enabled) {
                bg = AeroPalette.scaleAlpha(p.insetBackground(), 0.72f);
            } else {
                int stateTint = AeroPalette.isLightColor(bg) ? 0xFF000000 : 0xFFFFFFFF;
                if (pressed) {
                    bg = AeroPalette.lerpArgb(bg, stateTint, 0.18f);
                } else if (hover > 0.01f) {
                    bg = AeroPalette.lerpArgb(bg, stateTint, hover * 0.12f);
                }
            }
            g.fillRounded(x, y, width, height, r, bg);

            int fg = enabled ? AeroPalette.contrastText(bg) : p.textDisabled();
            if (ripple.isActive()) {
                ripple.render(g, x, y, width, height, AeroPalette.isLightColor(fg) ? 0xFFFFFF : 0x000000);
            }

            String display = isExtended()
                    ? (icon.isEmpty() ? label : (icon + " " + label))
                    : icon;
            String clipped = g.ellipsize(display, Math.max(6, width - 6));
            int tw = g.font().width(clipped);
            int tx = x + (width - tw) / 2;
            int ty = y + (height - g.font().lineHeight) / 2;
            g.drawText(clipped, tx, ty, fg);
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        pressed = true;
        ripple.trigger((float) mouseX, (float) mouseY, x, y, width, height);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!pressed || button != ModernWidget.BUTTON_LEFT) return false;
        pressed = false;
        ripple.release();
        if (enabled && contains(mouseX, mouseY) && onClick != null) {
            onClick.run();
        }
        return true;
    }

    @Override
    public void onInputCancelled() {
        pressed = false;
        ripple.cancel();
    }
}

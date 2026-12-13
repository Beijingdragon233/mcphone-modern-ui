package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.RippleEffect;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;
import com.mcphone.modernui.api.widget.ModernWidget;

import java.util.function.Supplier;

/**
 * 标准设置项 / 列表行组件（ListTile）。
 *
 * <p>支持左侧圆形图标徽章、主标题、可选副标题、右侧辅助值文字 / 箭头 / 自定义尾部控件（如开关或按钮），
 * 内置点击涟漪波纹与细腻按压回弹。</p>
 */
public class AeroListTile extends AbstractModernWidget {

    private String leadingIcon;
    private int leadingColor;
    private final Supplier<String> titleSupplier;
    private Supplier<String> subtitleSupplier;
    private Supplier<String> trailingTextSupplier;
    private ModernWidget trailingWidget;
    private boolean showChevron;
    private Runnable onClick;
    private boolean pressed;
    private final SpringValue pressScale = SpringValue.snappy(1f);
    private final RippleEffect ripple = new RippleEffect();

    public AeroListTile(String title) {
        this(() -> title);
    }

    public AeroListTile(Supplier<String> titleSupplier) {
        this.titleSupplier = titleSupplier;
    }

    public AeroListTile leading(String iconText) {
        return leading(iconText, 0);
    }

    public AeroListTile leading(String iconText, int badgeArgb) {
        this.leadingIcon = iconText;
        this.leadingColor = badgeArgb;
        return this;
    }

    public AeroListTile subtitle(String subtitle) {
        return subtitle(() -> subtitle);
    }

    public AeroListTile subtitle(Supplier<String> subtitleSupplier) {
        this.subtitleSupplier = subtitleSupplier;
        return this;
    }

    public AeroListTile trailingText(String text) {
        return trailingText(() -> text);
    }

    public AeroListTile trailingText(Supplier<String> trailingTextSupplier) {
        this.trailingTextSupplier = trailingTextSupplier;
        return this;
    }

    public AeroListTile trailing(ModernWidget widget) {
        this.trailingWidget = widget;
        return this;
    }

    public AeroListTile chevron(boolean showChevron) {
        this.showChevron = showChevron;
        return this;
    }

    public AeroListTile onClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        boolean hasSub = subtitleSupplier != null;
        int base = hasSub ? 28 : 20;
        if (trailingWidget != null) {
            base = Math.max(base, trailingWidget.preferredHeight(availableWidth / 3) + 4);
        }
        return base;
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        if (trailingWidget != null) {
            int tw = Math.min(width / 2, 42);
            int th = Math.min(height - 4, trailingWidget.preferredHeight(tw));
            trailingWidget.layout(x + width - tw - 4, y + (height - th) / 2, tw, th);
        }
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        boolean interactive = onClick != null && enabled;
        boolean hov = interactive && g.hovered(x, y, width, height);
        float hover = updateHover(hov, g.deltaSeconds());
        AeroPalette p = g.palette();

        boolean rich = interactive && ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled();
        pressScale.setTarget(rich && pressed ? 0.98f : 1f);
        float scale = rich ? pressScale.update(g.deltaSeconds()) : 1f;

        g.withTransform(0f, 0f, x + width * 0.5f, y + height * 0.5f, scale, () -> {
            int r = g.theme().isMaterialExpressive() ? Math.min(8, height / 3) : 2;
            if (hover > 0.01f || pressed) {
                int hl = p.isLightTheme() ? 0xFF000000 : 0xFFFFFFFF;
                int alpha = pressed ? 0x22 : Math.round(hover * 0x16);
                g.fillRounded(x, y, width, height, r, AeroPalette.withAlpha(hl, alpha));
            }
            if (ripple.isActive()) {
                ripple.render(g, x, y, width, height, p.isLightTheme() ? 0x000000 : 0xFFFFFF);
            }

            int leftX = x + 4;
            if (leadingIcon != null && !leadingIcon.isEmpty()) {
                int iconSize = Math.min(18, height - 4);
                int iconY = y + (height - iconSize) / 2;
                int badgeBg = leadingColor != 0
                        ? leadingColor
                        : AeroPalette.withAlpha(p.accentColor(), p.isLightTheme() ? 0x30 : 0x3A);
                g.fillCircle(leftX, iconY, iconSize, badgeBg);
                int fg = leadingColor != 0 ? AeroPalette.contrastText(badgeBg) : p.accentColor();
                int iw = g.font().width(leadingIcon);
                g.drawText(leadingIcon, leftX + (iconSize - iw) / 2, iconY + (iconSize - g.font().lineHeight) / 2, fg);
                leftX += iconSize + 6;
            }

            int rightLimit = x + width - 4;
            if (trailingWidget != null && trailingWidget.visible()) {
                trailingWidget.render(g);
                rightLimit = trailingWidget.x() - 4;
            } else {
                if (showChevron) {
                    int cw = g.font().width(">");
                    g.drawText(">", rightLimit - cw, y + (height - g.font().lineHeight) / 2, p.textSecondary());
                    rightLimit -= cw + 4;
                }
                if (trailingTextSupplier != null) {
                    String tText = trailingTextSupplier.get();
                    if (tText != null && !tText.isEmpty()) {
                        String clippedTrail = g.ellipsize(tText, Math.max(12, width / 3));
                        int tw = g.font().width(clippedTrail);
                        g.drawText(clippedTrail, rightLimit - tw, y + (height - g.font().lineHeight) / 2, p.textSecondary());
                        rightLimit -= tw + 4;
                    }
                }
            }

            int textW = Math.max(8, rightLimit - leftX);
            String title = g.ellipsize(titleSupplier.get(), textW);
            String sub = subtitleSupplier != null ? subtitleSupplier.get() : null;
            if (sub != null && !sub.isEmpty()) {
                int topY = y + Math.max(2, (height - g.font().lineHeight * 2 - 1) / 2);
                g.drawText(title, leftX, topY, enabled ? p.textPrimary() : p.textDisabled());
                g.drawText(g.ellipsize(sub, textW), leftX, topY + g.font().lineHeight + 1, p.textSecondary());
            } else {
                int ty = y + (height - g.font().lineHeight) / 2;
                g.drawText(title, leftX, ty, enabled ? p.textPrimary() : p.textDisabled());
            }
        });
    }

    @Override
    public void tick() {
        if (trailingWidget != null) trailingWidget.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || !contains(mouseX, mouseY)) return false;
        if (trailingWidget != null && trailingWidget.visible()
                && trailingWidget.contains(mouseX, mouseY)
                && trailingWidget.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (onClick != null && button == ModernWidget.BUTTON_LEFT) {
            pressed = true;
            ripple.trigger((float) mouseX, (float) mouseY, x, y, width, height);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (trailingWidget != null && trailingWidget.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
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
        if (trailingWidget != null) trailingWidget.onInputCancelled();
    }
}

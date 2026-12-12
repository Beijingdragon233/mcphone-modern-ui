package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.render.ModernUiIcon;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Supplier;

/**
 * 现代化按钮（支持纯文字、纯图标或图标+文字组合）。
 */
public class AeroButton extends AbstractModernWidget {

    private final Supplier<String> labelSupplier;
    private final Runnable onClick;
    private boolean accent;
    private boolean pressed;
    private int fixedHeight = 18;
    private ModernUiIcon icon;
    private int iconSize = ModernUiIcon.DEFAULT_SIZE;

    public AeroButton(String label, Runnable onClick) {
        this(() -> label, onClick);
    }

    public AeroButton(Supplier<String> labelSupplier, Runnable onClick) {
        this.labelSupplier = labelSupplier;
        this.onClick = onClick;
    }

    public AeroButton accent(boolean accent) {
        this.accent = accent;
        return this;
    }

    public AeroButton height(int height) {
        this.fixedHeight = Math.max(12, height);
        return this;
    }

    public AeroButton icon(ModernUiIcon icon) {
        this.icon = icon;
        return this;
    }

    public AeroButton iconSize(int iconSize) {
        this.iconSize = Math.max(6, iconSize);
        return this;
    }

    @Override public int preferredHeight(int availableWidth) { return fixedHeight; }
    @Override public boolean focusable() { return enabled; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        boolean hov = g.hovered(x, y, width, height);
        float hover = updateHover(hov, g.deltaSeconds());
        g.drawGlossyButton(x, y, width, height, hover, pressed, enabled, accent);

        int textColor;
        if (!enabled) {
            textColor = g.palette().textDisabled();
        } else if (g.theme().isMaterialExpressive()) {
            int bg = accent ? g.palette().accentColor() : g.palette().glowColor();
            textColor = com.mcphone.modernui.api.theme.AeroPalette.contrastText(bg);
        } else {
            textColor = g.palette().textPrimary();
        }

        int pressShift = (pressed && !g.theme().isMaterialExpressive()) ? 1 : 0;
        String rawLabel = labelSupplier.get();
        boolean hasText = rawLabel != null && !rawLabel.isEmpty();
        if (icon != null && !hasText) {
            int sz = Math.min(iconSize, Math.max(6, Math.min(width, height) - 4));
            g.drawIcon(icon, x + (width - sz) / 2, y + (height - sz) / 2 + pressShift, sz, textColor);
            return;
        }

        int padX = width >= 48 ? 8 : (width >= 26 ? 4 : 2);
        int iconReserve = (icon != null) ? (iconSize + 3) : 0;
        String label = g.ellipsize(rawLabel, Math.max(0, width - padX - iconReserve));
        int textW = g.font().width(label);
        int contentW = textW + (icon != null && textW > 0 ? iconReserve : (icon != null ? iconSize : 0));
        int startX = x + (width - contentW) / 2;
        if (icon != null) {
            int sz = Math.min(iconSize, Math.max(6, height - 4));
            g.drawIcon(icon, startX, y + (height - sz) / 2 + pressShift, sz, textColor);
            startX += sz + 3;
        }
        if (textW > 0) {
            int ty = y + (height - g.font().lineHeight) / 2 + pressShift;
            g.drawTextWithHalo(label, startX, ty, textColor);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        pressed = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!pressed || button != ModernWidget.BUTTON_LEFT) return false;
        pressed = false;
        if (enabled && contains(mouseX, mouseY) && onClick != null) {
            onClick.run();
        }
        return true;
    }

    @Override
    public void onInputCancelled() {
        pressed = false;
    }
}

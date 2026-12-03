package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Supplier;

/**
 * Win7 Aero 光泽按钮（Glossy Button）。
 */
public class AeroButton extends AbstractModernWidget {

    private final Supplier<String> labelSupplier;
    private final Runnable onClick;
    private boolean accent;
    private boolean pressed;
    private int fixedHeight = 18;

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

    @Override public int preferredHeight(int availableWidth) { return fixedHeight; }
    @Override public boolean focusable() { return enabled; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        boolean hov = g.hovered(x, y, width, height);
        float hover = updateHover(hov, g.deltaSeconds());
        g.drawGlossyButton(x, y, width, height, hover, pressed, enabled, accent);

        int padX = width >= 48 ? 8 : (width >= 26 ? 4 : 2);
        String label = g.ellipsize(labelSupplier.get(), Math.max(0, width - padX));
        int textW = g.font().width(label);
        int tx = x + (width - textW) / 2;
        int ty = y + (height - g.font().lineHeight) / 2 + (pressed && !g.theme().isMaterialExpressive() ? 1 : 0);
        int textColor;
        if (!enabled) {
            textColor = g.palette().textDisabled();
        } else if (g.theme().isMaterialExpressive()) {
            int bg = accent ? g.palette().accentColor() : g.palette().glowColor();
            textColor = com.mcphone.modernui.api.theme.AeroPalette.contrastText(bg);
        } else {
            textColor = g.palette().textPrimary();
        }
        g.drawTextWithHalo(label, tx, ty, textColor);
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

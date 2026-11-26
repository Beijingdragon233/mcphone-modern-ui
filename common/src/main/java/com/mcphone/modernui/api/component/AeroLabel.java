package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Supplier;

/**
 * 支持标题 / 正文 / 次要文本样式的 Aero 标签。
 */
public class AeroLabel extends AbstractModernWidget {

    public enum Style { TITLE, BODY, SUBTLE, ACCENT }

    private final Supplier<String> textSupplier;
    private Style style = Style.BODY;

    public AeroLabel(String text) {
        this(() -> text);
    }

    public AeroLabel(Supplier<String> textSupplier) {
        this.textSupplier = textSupplier;
    }

    public AeroLabel style(Style style) {
        this.style = style;
        return this;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        return style == Style.TITLE ? 11 : 10;
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        String text = textSupplier.get();
        if (text == null || text.isEmpty()) return;
        String clipped = g.ellipsize(text, width);
        int color = switch (style) {
            case TITLE -> g.palette().textPrimary();
            case BODY -> g.palette().textPrimary();
            case SUBTLE -> g.palette().textSecondary();
            case ACCENT -> g.palette().accentColor();
        };
        if (style == Style.TITLE) {
            g.drawTextWithHalo(clipped, x, y + 1, color);
        } else {
            g.drawText(clipped, x, y + 1, color);
        }
    }
}

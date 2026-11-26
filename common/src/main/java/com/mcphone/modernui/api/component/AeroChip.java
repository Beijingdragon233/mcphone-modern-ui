package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Consumer;

/**
 * Material 3 Expressive 筛选 / 辅助胶囊标签（Filter / Assist Chip）。
 */
public class AeroChip extends AbstractModernWidget {

    private final String label;
    private boolean selected;
    private boolean toggleable = true;
    private Consumer<Boolean> onToggle;
    private Runnable onClick;
    private final SmoothValue selectAnim;
    private int fixedHeight = 16;

    public AeroChip(String label) {
        this(label, false, null);
    }

    public AeroChip(String label, boolean initialSelected, Consumer<Boolean> onToggle) {
        this.label = label == null ? "" : label;
        this.selected = initialSelected;
        this.onToggle = onToggle;
        this.selectAnim = new SmoothValue(initialSelected ? 1f : 0f, 16f);
    }

    public String label() { return label; }
    public boolean isSelected() { return selected; }

    public AeroChip toggleable(boolean toggleable) {
        this.toggleable = toggleable;
        return this;
    }

    public AeroChip onToggle(Consumer<Boolean> onToggle) {
        this.onToggle = onToggle;
        return this;
    }

    public AeroChip onClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    public AeroChip height(int height) {
        this.fixedHeight = Math.max(12, height);
        return this;
    }

    public void setSelected(boolean selected) {
        setSelected(selected, false);
    }

    public void setSelected(boolean selected, boolean notify) {
        if (this.selected == selected) return;
        this.selected = selected;
        selectAnim.setTarget(selected ? 1f : 0f);
        if (notify && onToggle != null) {
            onToggle.accept(selected);
        }
    }

    /** 估算推荐宽度（便于流式布局 {@link AeroChipGroup} 自动换行）。 */
    public int estimateWidth() {
        int units = 0;
        for (int i = 0; i < label.length(); i++) {
            units += label.charAt(i) > 127 ? 9 : 6;
        }
        return Math.max(26, units + (selected ? 20 : 14));
    }

    @Override public int preferredHeight(int availableWidth) { return fixedHeight; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        boolean hov = g.hovered(x, y, width, height);
        float hover = updateHover(hov, g.deltaSeconds());
        float sel = selectAnim.update(g.deltaSeconds());
        AeroPalette p = g.palette();

        int r = g.theme().isMaterialExpressive() ? height / 2 : 3;
        int unselectedBg = AeroPalette.lerpArgb(p.insetBackground(), p.glowColor(), hover * 0.22f);
        int selectedBg = AeroPalette.lerpArgb(p.accentColor(),
                AeroPalette.isLightColor(p.accentColor()) ? 0xFF000000 : 0xFFFFFFFF,
                hover * 0.10f);
        int bg = AeroPalette.lerpArgb(unselectedBg, selectedBg, sel);
        g.fillRounded(x, y, width, height, r, bg);

        if (sel < 0.9f) {
            int outline = AeroPalette.scaleAlpha(p.borderOuter(), (1f - sel * 0.7f) * 0.85f);
            g.drawRoundedOutline(x, y, width, height, r, outline);
        }

        String text = (selected ? "✓ " : "") + label;
        String clipped = g.ellipsize(text, Math.max(4, width - 8));
        int tw = g.font().width(clipped);
        int tx = x + (width - tw) / 2;
        int ty = y + (height - g.font().lineHeight) / 2;
        int fg = sel > 0.5f ? AeroPalette.contrastText(p.accentColor()) : p.textPrimary();
        g.drawText(clipped, tx, ty, fg);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        if (toggleable) {
            setSelected(!selected, true);
        }
        if (onClick != null) onClick.run();
        return true;
    }
}

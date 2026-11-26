package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Material 3 Expressive 分段选择按钮（Segmented Button）。
 *
 * <p>共享外胶囊边框，内部激活态滑块通过阻尼动画平滑过渡，适合切换排序/视图/筛选模式。</p>
 */
public class AeroSegmentedButton extends AbstractModernWidget {

    private final List<String> options = new ArrayList<>();
    private int selectedIndex;
    private final SmoothValue slidePos = new SmoothValue(0f, 18f);
    private IntConsumer onChange;
    private int fixedHeight = 18;

    public AeroSegmentedButton(String... options) {
        if (options != null) {
            this.options.addAll(Arrays.asList(options));
        }
    }

    public AeroSegmentedButton(List<String> options, int initialIndex, IntConsumer onChange) {
        if (options != null) this.options.addAll(options);
        this.onChange = onChange;
        select(initialIndex, false);
        this.slidePos.snap(this.selectedIndex);
    }

    public AeroSegmentedButton onChange(IntConsumer onChange) {
        this.onChange = onChange;
        return this;
    }

    public AeroSegmentedButton height(int height) {
        this.fixedHeight = Math.max(14, height);
        return this;
    }

    public int selectedIndex() { return selectedIndex; }

    public String selectedLabel() {
        return (selectedIndex >= 0 && selectedIndex < options.size()) ? options.get(selectedIndex) : "";
    }

    public void select(int index) {
        select(index, true);
    }

    public void select(int index, boolean notify) {
        if (options.isEmpty()) return;
        int clamped = Math.max(0, Math.min(options.size() - 1, index));
        boolean changed = this.selectedIndex != clamped;
        this.selectedIndex = clamped;
        slidePos.setTarget(clamped);
        if (changed && notify && onChange != null) {
            onChange.accept(clamped);
        }
    }

    @Override public int preferredHeight(int availableWidth) { return fixedHeight; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible || options.isEmpty()) return;
        float pos = slidePos.update(g.deltaSeconds());
        AeroPalette p = g.palette();
        int count = options.size();
        int r = g.theme().isMaterialExpressive() ? height / 2 : 3;

        g.fillRounded(x, y, width, height, r, p.insetBackground());
        g.drawRoundedOutline(x, y, width, height, r, AeroPalette.scaleAlpha(p.borderOuter(), 0.78f));

        int pad = 2;
        int innerW = Math.max(1, width - pad * 2);
        float segW = (float) innerW / count;
        int pillX = x + pad + Math.round(pos * segW);
        int pillW = Math.max(8, Math.round(segW));
        int pillH = Math.max(6, height - pad * 2);
        int pillColor = p.accentColor();
        g.fillRounded(pillX, y + pad, pillW, pillH, g.theme().isMaterialExpressive() ? pillH / 2 : 2, pillColor);

        int activeTextColor = AeroPalette.contrastText(pillColor);
        for (int i = 0; i < count; i++) {
            int sx = x + pad + Math.round(i * segW);
            int sw = Math.round((i + 1) * segW) - Math.round(i * segW);
            boolean active = (i == selectedIndex);
            String label = g.ellipsize(options.get(i), Math.max(6, sw - 4));
            int tw = g.font().width(label);
            int tx = sx + (sw - tw) / 2;
            int ty = y + (height - g.font().lineHeight) / 2;
            g.drawText(label, tx, ty, active ? activeTextColor : p.textSecondary());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || options.isEmpty() || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        int pad = 2;
        int innerW = Math.max(1, width - pad * 2);
        double relX = Math.max(0, mouseX - (x + pad));
        int idx = (int) Math.floor(relX * options.size() / innerW);
        select(idx, true);
        return true;
    }
}

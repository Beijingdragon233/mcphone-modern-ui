package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.overlay.AeroBottomSheet;
import com.mcphone.modernui.api.page.ModernPhonePage;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * 风格下拉选择器（Dropdown / Picker）。
 *
 * <p>绑定 {@link ModernPhonePage} 时点击自动弹出流畅的 {@link AeroBottomSheet} 选择列表，
 * 避免传统小菜单在窄手机屏幕上被裁剪；未绑定宿主页面时自动降级为点击循环切换。</p>
 */
public class AeroDropdown extends AbstractModernWidget {

    private final String label;
    private final List<String> options = new ArrayList<>();
    private int selectedIndex;
    private ModernPhonePage hostPage;
    private BiConsumer<Integer, String> onSelected;

    public AeroDropdown(String label, List<String> options, int initialIndex) {
        this.label = label == null ? "" : label;
        if (options != null) this.options.addAll(options);
        this.selectedIndex = this.options.isEmpty() ? -1 : Math.max(0, Math.min(this.options.size() - 1, initialIndex));
    }

    public AeroDropdown host(ModernPhonePage hostPage) {
        this.hostPage = hostPage;
        return this;
    }

    public AeroDropdown onSelected(BiConsumer<Integer, String> onSelected) {
        this.onSelected = onSelected;
        return this;
    }

    public int selectedIndex() { return selectedIndex; }

    public String selectedValue() {
        return (selectedIndex >= 0 && selectedIndex < options.size()) ? options.get(selectedIndex) : "";
    }

    public void select(int index, boolean notify) {
        if (options.isEmpty()) return;
        int clamped = Math.max(0, Math.min(options.size() - 1, index));
        boolean changed = this.selectedIndex != clamped;
        this.selectedIndex = clamped;
        if (changed && notify && onSelected != null) {
            onSelected.accept(clamped, options.get(clamped));
        }
    }

    @Override public int preferredHeight(int availableWidth) { return 20; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        boolean hov = g.hovered(x, y, width, height);
        float hover = updateHover(hov, g.deltaSeconds());
        AeroPalette p = g.palette();

        int r = g.theme().isMaterialExpressive() ? Math.min(8, height / 2) : 3;
        int bg = AeroPalette.lerpArgb(p.insetBackground(), p.glowColor(), hover * 0.24f);
        g.fillRounded(x, y, width, height, r, bg);
        g.drawRoundedOutline(x, y, width, height, r,
                AeroPalette.scaleAlpha(hov ? p.accentColor() : p.borderOuter(), hov ? 0.9f : 0.75f));

        int ty = y + (height - g.font().lineHeight) / 2;
        String arrow = "▾";
        int arrowW = g.font().width(arrow);
        g.drawText(arrow, x + width - arrowW - 6, ty, p.accentColor());

        int availW = Math.max(12, width - arrowW - 16);
        String val = selectedValue();
        if (!label.isEmpty()) {
            String left = g.ellipsize(label, Math.max(10, availW / 2));
            g.drawText(left, x + 6, ty, p.textSecondary());
            int leftW = g.font().width(left);
            String right = g.ellipsize(val, Math.max(8, availW - leftW - 6));
            int rw = g.font().width(right);
            g.drawText(right, x + width - arrowW - 10 - rw, ty, p.textPrimary());
        } else {
            g.drawText(g.ellipsize(val, availW), x + 6, ty, p.textPrimary());
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || options.isEmpty() || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        if (hostPage != null) {
            AeroBottomSheet sheet = new AeroBottomSheet(label.isEmpty() ? "请选择" : label)
                    .subtitle("当前选择: " + selectedValue());
            for (int i = 0; i < options.size(); i++) {
                final int idx = i;
                String itemLabel = (i == selectedIndex ? "✓ " : "") + options.get(i);
                sheet.addAction(itemLabel, i == selectedIndex, () -> select(idx, true));
            }
            hostPage.showBottomSheet(sheet);
        } else {
            select((selectedIndex + 1) % options.size(), true);
        }
        return true;
    }
}

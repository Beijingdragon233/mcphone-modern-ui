package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * Material 3 Expressive 胶囊底部导航栏。
 *
 * <p>具备平滑滑动的莫奈强调色胶囊指示器、可选未读角标（Badge）与紧凑的手机端触控区。</p>
 */
public class AeroBottomNavBar extends AbstractModernWidget {

    public record TabItem(String id, String icon, String label) {}

    private final List<TabItem> tabs = new ArrayList<>();
    private final List<Integer> badges = new ArrayList<>();
    private int selectedIndex;
    private final SmoothValue indicatorPos = new SmoothValue(0f, 16f);
    private IntConsumer onSelect;
    private int barHeight = 26;

    public AeroBottomNavBar addTab(String id, String icon, String label) {
        tabs.add(new TabItem(
                id == null ? ("tab_" + tabs.size()) : id,
                icon == null ? "•" : icon,
                label == null ? "" : label));
        badges.add(0);
        return this;
    }

    public AeroBottomNavBar badge(int index, int count) {
        if (index >= 0 && index < badges.size()) {
            badges.set(index, Math.max(0, count));
        }
        return this;
    }

    public AeroBottomNavBar onSelect(IntConsumer onSelect) {
        this.onSelect = onSelect;
        return this;
    }

    public AeroBottomNavBar height(int barHeight) {
        this.barHeight = Math.max(20, barHeight);
        return this;
    }

    public int selectedIndex() { return selectedIndex; }

    public TabItem selectedTab() {
        return (selectedIndex >= 0 && selectedIndex < tabs.size()) ? tabs.get(selectedIndex) : null;
    }

    public int tabCount() { return tabs.size(); }

    public TabItem tabAt(int index) {
        return (index >= 0 && index < tabs.size()) ? tabs.get(index) : null;
    }

    public void select(int index) {
        select(index, true);
    }

    public void select(int index, boolean notify) {
        if (tabs.isEmpty()) return;
        int clamped = Math.max(0, Math.min(tabs.size() - 1, index));
        boolean changed = this.selectedIndex != clamped;
        this.selectedIndex = clamped;
        indicatorPos.setTarget(clamped);
        if (changed && notify && onSelect != null) {
            onSelect.accept(clamped);
        }
    }

    @Override public int preferredHeight(int availableWidth) { return barHeight; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible || tabs.isEmpty()) return;
        float pos = indicatorPos.update(g.deltaSeconds());
        AeroPalette p = g.palette();
        int count = tabs.size();

        int radius = g.theme().isMaterialExpressive() ? Math.min(height / 2, 12) : 3;
        int containerBg = p.isLightTheme() ? 0xE6EEF2FA : 0xE6141A24;
        g.drawGlassPanel(x, y, width, height, radius, containerBg);

        int pad = 2;
        int innerX = x + pad;
        int innerW = Math.max(1, width - pad * 2);
        float cellW = (float) innerW / count;

        // 滑动胶囊激活指示器
        int indW = Math.max(16, Math.round(cellW) - 4);
        int indH = Math.max(12, height - 4);
        int indX = innerX + Math.round(pos * cellW + (cellW - indW) * 0.5f);
        int indY = y + (height - indH) / 2;
        int indBg = g.theme().isMaterialExpressive()
                ? AeroPalette.withAlpha(p.accentColor(), p.isLightTheme() ? 0x3A : 0x42)
                : AeroPalette.withAlpha(p.glowColor(), 0x70);
        g.fillRounded(indX, indY, indW, indH, indH / 2, indBg);

        for (int i = 0; i < count; i++) {
            TabItem tab = tabs.get(i);
            int cx = innerX + Math.round(i * cellW);
            int cw = Math.round((i + 1) * cellW) - Math.round(i * cellW);
            boolean active = (i == selectedIndex);
            boolean hov = g.hovered(cx, y, cw, height);

            int textColor = active
                    ? p.accentColor()
                    : (hov ? p.textPrimary() : p.textSecondary());

            boolean compact = height < 24 || tab.icon().isEmpty();
            if (compact) {
                String label = g.ellipsize(tab.label(), Math.max(8, cw - 4));
                int tw = g.font().width(label);
                g.drawText(label, cx + (cw - tw) / 2, y + (height - g.font().lineHeight) / 2, textColor);
            } else {
                String icon = tab.icon();
                int iw = g.font().width(icon);
                int ix = cx + (cw - iw) / 2;
                int iy = y + 3;
                g.drawText(icon, ix, iy, textColor);

                String label = g.ellipsize(tab.label(), Math.max(8, cw - 4));
                int tw = g.font().width(label);
                int ly = y + height - g.font().lineHeight - 2;
                g.drawText(label, cx + (cw - tw) / 2, ly, active ? p.textPrimary() : textColor);
            }

            // 未读角标
            int badge = badges.get(i);
            if (badge > 0) {
                String bStr = badge > 99 ? "99+" : String.valueOf(badge);
                int bw = Math.max(8, g.font().width(bStr) + 4);
                int bh = 8;
                int bx = Math.min(cx + cw - bw - 1, cx + cw / 2 + 4);
                int by = y + 2;
                g.fillRounded(bx, by, bw, bh, bh / 2, 0xFFE53935);
                g.drawText(bStr, bx + (bw - g.font().width(bStr)) / 2, by, 0xFFFFFFFF);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || tabs.isEmpty() || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        int pad = 2;
        int innerW = Math.max(1, width - pad * 2);
        double relX = Math.max(0, mouseX - (x + pad));
        int idx = (int) Math.floor(relX * tabs.size() / innerW);
        idx = Math.max(0, Math.min(tabs.size() - 1, idx));
        select(idx, true);
        return true;
    }
}

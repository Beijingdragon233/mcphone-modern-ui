package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 自动流式换行的筛选标签组（Chip Group），支持单选或多选模式。
 */
public class AeroChipGroup extends AbstractModernWidget {

    private final List<AeroChip> chips = new ArrayList<>();
    private int hGap = 4;
    private int vGap = 4;
    private boolean singleSelection;
    private Consumer<List<String>> onSelectionChanged;

    public AeroChipGroup gap(int horizontalGap, int verticalGap) {
        this.hGap = Math.max(0, horizontalGap);
        this.vGap = Math.max(0, verticalGap);
        return this;
    }

    public AeroChipGroup singleSelection(boolean singleSelection) {
        this.singleSelection = singleSelection;
        return this;
    }

    public AeroChipGroup onSelectionChanged(Consumer<List<String>> onSelectionChanged) {
        this.onSelectionChanged = onSelectionChanged;
        return this;
    }

    public AeroChip addChip(String label, boolean selected) {
        AeroChip chip = new AeroChip(label, selected, null);
        return add(chip);
    }

    public AeroChip add(AeroChip chip) {
        Objects.requireNonNull(chip);
        chip.onToggle(isSelected -> handleChipToggled(chip, isSelected));
        chips.add(chip);
        return chip;
    }

    public List<AeroChip> chips() {
        return Collections.unmodifiableList(chips);
    }

    public List<String> selectedLabels() {
        List<String> out = new ArrayList<>();
        for (AeroChip c : chips) {
            if (c.isSelected()) out.add(c.label());
        }
        return out;
    }

    private void handleChipToggled(AeroChip target, boolean isSelected) {
        if (singleSelection && isSelected) {
            for (AeroChip c : chips) {
                if (c != target && c.isSelected()) {
                    c.setSelected(false, false);
                }
            }
        }
        if (onSelectionChanged != null) {
            onSelectionChanged.accept(selectedLabels());
        }
    }

    @Override
    public int preferredHeight(int availableWidth) {
        if (chips.isEmpty()) return 0;
        int maxW = Math.max(20, availableWidth);
        int cursorX = 0;
        int totalH = 0;
        int rowH = 0;
        for (AeroChip chip : chips) {
            if (!chip.visible()) continue;
            int cw = Math.min(maxW, chip.estimateWidth());
            int ch = chip.preferredHeight(cw);
            if (cursorX > 0 && cursorX + cw > maxW) {
                totalH += rowH + vGap;
                cursorX = 0;
                rowH = 0;
            }
            cursorX += cw + hGap;
            rowH = Math.max(rowH, ch);
        }
        return totalH + rowH;
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        int maxW = Math.max(20, width);
        int cursorX = 0;
        int cursorY = 0;
        int rowH = 0;
        for (AeroChip chip : chips) {
            if (!chip.visible()) continue;
            int cw = Math.min(maxW, chip.estimateWidth());
            int ch = chip.preferredHeight(cw);
            if (cursorX > 0 && cursorX + cw > maxW) {
                cursorY += rowH + vGap;
                cursorX = 0;
                rowH = 0;
            }
            chip.layout(x + cursorX, y + cursorY, cw, ch);
            cursorX += cw + hGap;
            rowH = Math.max(rowH, ch);
        }
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        for (AeroChip chip : chips) {
            if (chip.visible()) chip.render(g);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled) return false;
        for (AeroChip chip : chips) {
            if (chip.visible() && chip.contains(mouseX, mouseY) && chip.mouseClicked(mouseX, mouseY, button)) {
                return true;
            }
        }
        return false;
    }
}

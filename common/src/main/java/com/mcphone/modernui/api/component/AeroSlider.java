package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Consumer;

/**
 * 滑块组件（Material 3 Expressive 竖条句柄滑块 / Win7 玻璃滑块）。
 */
public class AeroSlider extends AbstractModernWidget {

    private final String label;
    private float value; // 0..1
    private final Consumer<Float> onChanged;
    private boolean dragging;

    public AeroSlider(String label, float initial, Consumer<Float> onChanged) {
        this.label = label;
        this.value = clamp(initial);
        this.onChanged = onChanged;
    }

    public float value() { return value; }

    public void setValue(float v) { this.value = clamp(v); }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    @Override public int preferredHeight(int availableWidth) { return 26; }
    @Override public boolean focusable() { return enabled; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        float hover = updateHover(g.hovered(x, y, width, height) || dragging, g.deltaSeconds());
        AeroPalette p = g.palette();

        String pct = Math.round(value * 100) + "%";
        int pctW = g.font().width(pct);
        g.drawText(g.ellipsize(label, Math.max(0, width - pctW - 6)), x, y, p.textSecondary());
        g.drawText(pct, x + width - pctW, y, p.textPrimary());

        if (g.theme().isMaterialExpressive()) {
            // Material 3 Expressive：粗圆角轨道 + 两侧留白 + 竖向胶囊句柄
            int trackH = 6;
            int trackY = y + 14;
            int handleW = dragging ? 4 : 3;
            int handleH = 14;
            int handleX = x + Math.round((width - handleW) * value);
            int handleY = trackY + (trackH - handleH) / 2;
            int gap = 2;

            // 左侧已激活粗轨
            int leftW = (handleX - gap) - x;
            if (leftW >= 3) {
                g.fillRounded(x, trackY, leftW, trackH, trackH / 2, p.accentColor());
            }

            // 右侧未激活轨 + 末端止点
            int rightX = handleX + handleW + gap;
            int rightW = (x + width) - rightX;
            if (rightW >= 3) {
                g.fillRounded(rightX, trackY, rightW, trackH, trackH / 2, p.insetBackground());
                g.raw().fill(x + width - 3, trackY + 2, x + width - 1, trackY + 4, p.accentColor());
            }

            // 标志性竖向胶囊句柄
            int handleColor = dragging || hover > 0.1f
                    ? AeroPalette.lerpArgb(p.accentColor(), 0xFFFFFFFF, p.isLightTheme() ? 0.0f : 0.18f)
                    : p.accentColor();
            g.fillRounded(handleX, handleY, handleW, handleH, 1, handleColor);
            return;
        }

        int trackY = y + 14;
        int trackH = 5;
        g.drawInsetBox(x, trackY, width, trackH, dragging);

        int fillW = Math.round((width - 2) * value);
        if (fillW > 0) {
            g.raw().fillGradient(x + 1, trackY + 1, x + 1 + fillW, trackY + trackH - 1,
                    AeroPalette.withAlpha(p.glowColor(), 0xEE), p.accentColor());
        }

        int knobW = 7;
        int knobH = 11;
        int knobX = x + Math.round((width - knobW) * value);
        int knobY = trackY - 3;
        g.drawGlossyButton(knobX, knobY, knobW, knobH, hover, dragging, enabled, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        dragging = true;
        updateFromMouse(mouseX);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (!dragging || button != ModernWidget.BUTTON_LEFT) return false;
        updateFromMouse(mouseX);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!dragging || button != ModernWidget.BUTTON_LEFT) return false;
        dragging = false;
        return true;
    }

    @Override
    public void onInputCancelled() {
        dragging = false;
    }

    private void updateFromMouse(double mouseX) {
        if (width <= 2) return;
        float next = clamp((float) ((mouseX - x) / width));
        if (Math.abs(next - value) > 0.001f) {
            value = next;
            if (onChanged != null) onChanged.accept(value);
        }
    }
}

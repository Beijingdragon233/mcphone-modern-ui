package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Consumer;

/**
 * 带平滑缓动与 Material 3 Expressive 缩放圆钮的开关组件。
 */
public class AeroSwitch extends AbstractModernWidget {

    private final String label;
    private boolean checked;
    private final Consumer<Boolean> onChanged;
    private final SmoothValue knobPos;

    public AeroSwitch(String label, boolean initial, Consumer<Boolean> onChanged) {
        this.label = label;
        this.checked = initial;
        this.onChanged = onChanged;
        this.knobPos = new SmoothValue(initial ? 1f : 0f, 18f);
    }

    public boolean isChecked() { return checked; }

    public void setChecked(boolean value) {
        this.checked = value;
        this.knobPos.setTarget(value ? 1f : 0f);
    }

    @Override public int preferredHeight(int availableWidth) { return 18; }
    @Override public boolean focusable() { return enabled; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        float hover = updateHover(g.hovered(x, y, width, height), g.deltaSeconds());
        float pos = knobPos.update(g.deltaSeconds());
        AeroPalette p = g.palette();

        if (g.theme().isMaterialExpressive()) {
            int trackW = 28;
            int trackH = 14;
            int trackX = x + width - trackW;
            int trackY = y + (height - trackH) / 2;

            String text = g.ellipsize(label, Math.max(0, width - trackW - 6));
            g.drawText(text, x, y + (height - g.font().lineHeight) / 2,
                    enabled ? p.textPrimary() : p.textDisabled());

            int trackOff = p.insetBackground();
            int trackOn = p.accentColor();
            int trackColor = AeroPalette.lerpArgb(trackOff, trackOn, pos);
            g.fillRounded(trackX, trackY, trackW, trackH, trackH / 2, trackColor);

            // OFF 态显示标志性 Material 3 轮廓边，ON 态淡出
            if (pos < 0.96f) {
                int outlineColor = AeroPalette.scaleAlpha(p.borderInner(), (1f - pos) * (0.85f + hover * 0.15f));
                g.drawRoundedOutline(trackX, trackY, trackW, trackH, trackH / 2, outlineColor);
            }

            // Material 3 标志性拇指圆钮缩放：OFF 为 6px 小圆，ON 为 10px 饱满圆
            int knobSize = Math.round(6f + 4f * pos);
            float centerStart = trackX + 7f;
            float centerEnd = trackX + trackW - 7f;
            int knobCenterX = Math.round(centerStart + (centerEnd - centerStart) * pos);
            int knobX = knobCenterX - knobSize / 2;
            int knobY = trackY + (trackH - knobSize) / 2;
            int knobColor = AeroPalette.lerpArgb(p.borderInner(), AeroPalette.contrastText(trackOn), pos);
            g.fillRounded(knobX, knobY, knobSize, knobSize, knobSize / 2, knobColor);
            return;
        }

        int trackW = 24;
        int trackH = 12;
        int trackX = x + width - trackW;
        int trackY = y + (height - trackH) / 2;

        String text = g.ellipsize(label, Math.max(0, width - trackW - 6));
        g.drawText(text, x, y + (height - g.font().lineHeight) / 2,
                enabled ? p.textPrimary() : p.textDisabled());

        int trackColor = AeroPalette.lerpArgb(p.insetBackground(), AeroPalette.withAlpha(p.accentColor(), 0xD8), pos);
        g.fillRounded(trackX, trackY, trackW, trackH, 2, trackColor);
        g.raw().fillGradient(trackX + 1, trackY + 1, trackX + trackW - 1, trackY + trackH / 2, 0x48FFFFFF, 0x0CFFFFFF);
        g.drawDoubleGlassBorder(trackX, trackY, trackW, trackH, 2,
                AeroPalette.lerpArgb(p.borderOuter(), p.glowColor(), hover * 0.6f), p.borderInner());

        int knobSize = trackH - 4;
        int knobX = trackX + 2 + Math.round((trackW - knobSize - 4) * pos);
        int knobY = trackY + 2;
        g.fillRounded(knobX, knobY, knobSize, knobSize, 1, 0xFFF4FAFF);
        g.raw().fill(knobX, knobY + knobSize - 1, knobX + knobSize, knobY + knobSize, 0x55223344);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        setChecked(!checked);
        if (onChanged != null) onChanged.accept(checked);
        return true;
    }
}

package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

import java.util.function.Supplier;

/**
 * Win7 经典流光进度条。
 */
public class AeroProgressBar extends AbstractModernWidget {

    private final Supplier<Float> progressSupplier;
    private float shimmerPhase;

    public AeroProgressBar(Supplier<Float> progressSupplier) {
        this.progressSupplier = progressSupplier;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        return 10;
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        shimmerPhase = (shimmerPhase + g.deltaSeconds() * 0.55f) % 1.0f;
        g.drawAeroProgressBar(x, y, width, height, progressSupplier.get(), shimmerPhase);
    }
}

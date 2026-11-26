package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.widget.AeroColumn;

/**
 * Win7 Aero 毛玻璃卡片容器。
 */
public class AeroCard extends AeroColumn {

    private Integer tintOverride;

    public AeroCard() {
        padding(6);
        gap(4);
    }

    public AeroCard tint(int argb) {
        this.tintOverride = argb;
        return this;
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        int tint = tintOverride != null ? tintOverride : g.palette().glassTint();
        g.drawGlassPanel(x, y, width, height, g.theme().cornerRadius(), tint);
        super.render(g);
    }
}

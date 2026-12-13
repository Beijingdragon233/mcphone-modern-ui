package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.MotionProfile;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;

/**
 * Material 3 微光骨架屏加载占位组件（Shimmer Skeleton）。
 *
 * <p>适用于在线阅读、商店、网络列表等异步加载场景：自动以柔和的莫奈高光扫描带呈现加载反馈，
 * 并在用户开启「减弱动效」时自动切为静态占位条。</p>
 */
public class AeroShimmer extends AbstractModernWidget {

    private int lines = 3;
    private int lineHeight = 8;
    private int lineGap = 5;
    private float phase;

    public AeroShimmer() {}

    public AeroShimmer(int lines) {
        this.lines = Math.max(1, lines);
    }

    public AeroShimmer lines(int lines) {
        this.lines = Math.max(1, lines);
        return this;
    }

    public AeroShimmer lineHeight(int lineHeight) {
        this.lineHeight = Math.max(4, lineHeight);
        return this;
    }

    public AeroShimmer lineGap(int lineGap) {
        this.lineGap = Math.max(2, lineGap);
        return this;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        return lines * lineHeight + Math.max(0, lines - 1) * lineGap;
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible || width <= 4 || height <= 2) return;
        MotionProfile profile = ModernUiHostConfig.getMotionProfile();
        if (profile.isRichEffectsEnabled()) {
            phase = (phase + g.deltaSeconds() * 0.85f * profile.speedMultiplier()) % 1f;
        } else {
            phase = 0.5f;
        }

        AeroPalette p = g.palette();
        int baseColor = p.isLightTheme()
                ? AeroPalette.withAlpha(AeroPalette.mixRgb(p.insetBackground(), p.accentColor(), 0.08f), 0xB8)
                : AeroPalette.withAlpha(AeroPalette.mixRgb(p.insetBackground(), p.accentColor(), 0.14f), 0xB8);
        int highlightColor = p.isLightTheme() ? 0x66FFFFFF : 0x38FFFFFF;
        int radius = Math.min(4, lineHeight / 2);

        for (int i = 0; i < lines; i++) {
            int ly = y + i * (lineHeight + lineGap);
            if (ly + lineHeight > y + height + 1) break;
            float widthRatio = (i == lines - 1 && lines > 1) ? 0.62f : (i == 0 ? 0.88f : 1.0f);
            int lw = Math.max(12, Math.round(width * widthRatio));
            g.fillRounded(x, ly, lw, lineHeight, radius, baseColor);

            if (profile.isRichEffectsEnabled() && lw > 14) {
                int bandW = Math.max(16, lw / 3);
                float linePhase = (phase + i * 0.14f) % 1f;
                int bandX = x - bandW + Math.round((lw + bandW * 2) * linePhase);
                int maxAlpha = p.isLightTheme() ? 0x62 : 0x36;
                int steps = 6;
                g.clipped(x, ly, lw, lineHeight, () -> {
                    int stepW = Math.max(1, bandW / steps);
                    for (int s = 0; s < steps; s++) {
                        float u = (s + 0.5f) / steps;
                        float bell = (float) Math.sin(u * Math.PI);
                        int a = Math.round(maxAlpha * bell * bell);
                        if (a <= 1) continue;
                        int sx0 = bandX + s * stepW;
                        int sx1 = (s == steps - 1) ? (bandX + bandW) : (sx0 + stepW);
                        g.raw().fill(sx0, ly, sx1, ly + lineHeight, (a << 24) | 0x00FFFFFF);
                    }
                });
            }
        }
    }
}

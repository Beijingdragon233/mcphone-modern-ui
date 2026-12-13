package com.mcphone.modernui.api.motion;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;

/**
 * Material 3 点击涟漪波纹控制器（轻量零分配，支持在任意圆角控件内自动裁剪扩散并淡出）。
 */
public final class RippleEffect {

    private boolean active;
    private boolean holding;
    private float originX;
    private float originY;
    private float maxRadius;
    private float radiusProgress;
    private float alpha;

    /** 在控件局部或屏幕坐标 {@code (clickX, clickY)} 处触发涟漪扩散。 */
    public void trigger(float clickX, float clickY, int boundsX, int boundsY, int boundsW, int boundsH) {
        if (!ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()) {
            active = false;
            holding = false;
            return;
        }
        this.originX = clickX;
        this.originY = clickY;
        float dx = Math.max(Math.abs(clickX - boundsX), Math.abs(clickX - (boundsX + boundsW)));
        float dy = Math.max(Math.abs(clickY - boundsY), Math.abs(clickY - (boundsY + boundsH)));
        this.maxRadius = Math.max(10f, (float) Math.hypot(dx, dy) * 1.08f);
        this.radiusProgress = 0.08f;
        this.alpha = 1f;
        this.active = true;
        this.holding = true;
    }

    /** 鼠标松开或取消时释放按住状态，使波纹继续扩散并自然淡出。 */
    public void release() {
        this.holding = false;
    }

    public void cancel() {
        this.active = false;
        this.holding = false;
        this.alpha = 0f;
    }

    public boolean isActive() {
        return active;
    }

    /** 推进动画状态（供无头自测与渲染复用）。 */
    public void update(float deltaSeconds) {
        if (!active) return;
        MotionProfile profile = ModernUiHostConfig.getMotionProfile();
        if (!profile.isRichEffectsEnabled()) {
            cancel();
            return;
        }
        float dt = Math.max(0.001f, Math.min(0.08f, deltaSeconds)) * profile.speedMultiplier();
        radiusProgress = Math.min(1f, radiusProgress + dt * (holding ? 3.2f : 4.2f));
        if (!holding) {
            alpha -= dt * 3.8f;
            if (alpha <= 0.01f) {
                cancel();
            }
        }
    }

    /** 在指定控件区域内裁剪并绘制扩散中的柔和圆波纹。 */
    public void render(AeroGraphics g, int x, int y, int width, int height, int tintRgb) {
        if (!active || g == null || width <= 2 || height <= 2) return;
        update(g.deltaSeconds());
        if (!active) return;

        float eased = MotionEasing.emphasizedDecelerate(radiusProgress);
        int diameter = Math.max(4, Math.round(eased * maxRadius * 2f));
        int drawX = Math.round(originX - diameter * 0.5f);
        int drawY = Math.round(originY - diameter * 0.5f);
        int a = Math.max(0, Math.min(0xFF, Math.round(alpha * 0x36)));
        if (a <= 1) return;

        int color = AeroPalette.withAlpha(tintRgb, a);
        g.clipped(x + 1, y + 1, Math.max(1, width - 2), Math.max(1, height - 2), () ->
                g.fillCircle(drawX, drawY, diameter, color));
    }

    public float radiusProgress() {
        return radiusProgress;
    }

    public float alpha() {
        return alpha;
    }
}

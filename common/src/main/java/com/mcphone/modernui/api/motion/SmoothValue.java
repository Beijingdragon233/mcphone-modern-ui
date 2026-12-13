package com.mcphone.modernui.api.motion;

import com.mcphone.modernui.api.config.ModernUiHostConfig;

/**
 * 指数阻尼平滑数值，用于悬停 Aero Glow、开关滑块与惯性滚动（自动适配全局动效档位）。
 */
public final class SmoothValue {

    private float current;
    private float target;
    private final float speed;

    public SmoothValue(float initial, float speed) {
        this.current = initial;
        this.target = initial;
        this.speed = Math.max(0.01f, speed);
    }

    public void setTarget(float target) {
        this.target = target;
    }

    public void snap(float value) {
        this.current = value;
        this.target = value;
    }

    /** 按帧步进（dt 建议传秒，例如 0.016f 或基于 System.nanoTime 计算）。 */
    public float update(float deltaSeconds) {
        MotionProfile profile = ModernUiHostConfig.getMotionProfile();
        if (profile.isReduced()) {
            current = target;
            return current;
        }
        float dt = Math.max(0.001f, Math.min(0.1f, deltaSeconds));
        float factor = 1.0f - (float) Math.exp(-speed * profile.speedMultiplier() * dt);
        current += (target - current) * factor;
        if (Math.abs(target - current) < 0.001f) {
            current = target;
        }
        return current;
    }

    public float value() {
        return current;
    }

    public float target() {
        return target;
    }

    public boolean isSettled() {
        return Math.abs(target - current) < 0.001f;
    }
}

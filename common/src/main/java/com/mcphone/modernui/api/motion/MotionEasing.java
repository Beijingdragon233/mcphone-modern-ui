package com.mcphone.modernui.api.motion;

/**
 * Material 3 Expressive 常用缓动曲线工具（纯数学计算，无头/跨版本安全）。
 */
public final class MotionEasing {

    private MotionEasing() {}

    public static float clamp01(float t) {
        return Math.max(0f, Math.min(1f, t));
    }

    /** Material 3 Emphasized Decelerate：起步迅捷、末尾丝滑减速落位。 */
    public static float emphasizedDecelerate(float t) {
        float x = clamp01(t);
        float inv = 1f - x;
        return 1f - inv * inv * inv * inv;
    }

    /** Material 3 Emphasized Accelerate：轻快加速离场。 */
    public static float emphasizedAccelerate(float t) {
        float x = clamp01(t);
        return x * x * x;
    }

    /** 平滑 S 曲线（Hermite smoothstep）。 */
    public static float smoothStep(float t) {
        float x = clamp01(t);
        return x * x * (3f - 2f * x);
    }

    /** 带轻微回弹过冲的弹性入场曲线（适合弹窗、图标弹出）。 */
    public static float overshoot(float t, float tension) {
        float x = clamp01(t) - 1f;
        float k = Math.max(0f, tension);
        return x * x * ((k + 1f) * x + k) + 1f;
    }
}

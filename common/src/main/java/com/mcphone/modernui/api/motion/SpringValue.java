package com.mcphone.modernui.api.motion;

import com.mcphone.modernui.api.config.ModernUiHostConfig;

/**
 * 二阶阻尼弹簧物理引擎（无条件数值稳定子步积分，支持 Material 3 Expressive 弹性过冲）。
 *
 * <p>默认自动读取 {@link ModernUiHostConfig#getMotionProfile()} 调整刚度、阻尼与减弱动效行为；
 * 也可通过 {@link #ignoreGlobalProfile(boolean)} 独立控制，供主程序与全部下游附属直接复用。</p>
 */
public final class SpringValue {

    private static final float MAX_STEP_DT = 1f / 120f;
    private static final float MAX_FRAME_DT = 0.08f;
    private static final float POS_EPSILON = 0.0008f;
    private static final float VEL_EPSILON = 0.008f;

    private float value;
    private float target;
    private float velocity;
    private final float baseStiffness;
    private final float baseDampingRatio;
    private boolean respectGlobalProfile = true;

    public SpringValue(float initial, float stiffness, float dampingRatio) {
        this.value = initial;
        this.target = initial;
        this.baseStiffness = Math.max(10f, stiffness);
        this.baseDampingRatio = Math.max(0.25f, dampingRatio);
    }

    /** 空间展开/弹出弹簧（带细腻过冲，适合 App 展开、文件夹弹出、弹窗与抽屉）。 */
    public static SpringValue spatial(float initial) {
        return new SpringValue(initial, 320f, 0.76f);
    }

    /** 跟手微交互弹簧（高刚度快回弹，适合桌面图标悬停/按压、按钮缩放、FAB）。 */
    public static SpringValue snappy(float initial) {
        return new SpringValue(initial, 480f, 0.78f);
    }

    /** 柔和无过冲弹簧（适合暗幕淡入、背景偏移、细腻过渡）。 */
    public static SpringValue gentle(float initial) {
        return new SpringValue(initial, 220f, 0.96f);
    }

    public SpringValue respectGlobalProfile(boolean respect) {
        this.respectGlobalProfile = respect;
        return this;
    }

    public void setTarget(float target) {
        this.target = target;
    }

    public void addImpulse(float velocityDelta) {
        if (respectGlobalProfile && ModernUiHostConfig.getMotionProfile().isReduced()) {
            return;
        }
        this.velocity += velocityDelta;
    }

    public void snap(float value) {
        this.value = value;
        this.target = value;
        this.velocity = 0f;
    }

    /** 步进物理弹簧并返回最新值（dt 单位为秒，自动限幅防掉帧爆冲）。 */
    public float update(float deltaSeconds) {
        if (isSettled()) {
            value = target;
            velocity = 0f;
            return value;
        }

        MotionProfile profile = respectGlobalProfile ? ModernUiHostConfig.getMotionProfile() : MotionProfile.EXPRESSIVE;
        if (profile.isReduced()) {
            snap(target);
            return value;
        }

        float dt = Math.max(0.0005f, Math.min(MAX_FRAME_DT, deltaSeconds));
        float speedMul = profile.speedMultiplier();
        float stiffness = baseStiffness * speedMul * speedMul;
        float dampingRatio = Math.min(1.6f, baseDampingRatio * profile.dampingMultiplier());
        float damping = 2f * dampingRatio * (float) Math.sqrt(stiffness);

        float remaining = dt;
        while (remaining > 1e-6f) {
            float step = Math.min(remaining, MAX_STEP_DT);
            float displacement = value - target;
            float force = -stiffness * displacement - damping * velocity;
            velocity += force * step;
            value += velocity * step;
            remaining -= step;
        }

        if (isSettled()) {
            value = target;
            velocity = 0f;
        }
        return value;
    }

    public float value() {
        return value;
    }

    public float target() {
        return target;
    }

    public float velocity() {
        return velocity;
    }

    public boolean isSettled() {
        return Math.abs(target - value) < POS_EPSILON && Math.abs(velocity) < VEL_EPSILON;
    }
}

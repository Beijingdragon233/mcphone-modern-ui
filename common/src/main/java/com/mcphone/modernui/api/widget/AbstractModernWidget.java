package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.motion.SmoothValue;

/**
 * 现代化 UI 组件基类，提供坐标缓存、启用/可见状态与悬停缓动。
 */
public abstract class AbstractModernWidget implements ModernWidget {

    protected int x;
    protected int y;
    protected int width;
    protected int height;
    protected boolean visible = true;
    protected boolean enabled = true;
    protected boolean focused;
    protected final SmoothValue hoverProgress = new SmoothValue(0f, 14f);

    @Override public int x() { return x; }
    @Override public int y() { return y; }
    @Override public int width() { return width; }
    @Override public int height() { return height; }
    @Override public boolean visible() { return visible; }
    @Override public boolean enabled() { return enabled; }

    public AbstractModernWidget setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }

    public AbstractModernWidget setEnabled(boolean enabled) {
        this.enabled = enabled;
        return this;
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
    }

    @Override
    public void onFocusChanged(boolean focused) {
        this.focused = focused;
    }

    protected float updateHover(boolean isHovered, float dt) {
        hoverProgress.setTarget((enabled && isHovered) ? 1f : 0f);
        return hoverProgress.update(dt);
    }
}

package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.render.AeroGraphics;

/**
 * 现代化 UI 组件核心接口。
 *
 * <p>附属或“附属的附属”可以直接实现本接口（或继承 {@link AbstractModernWidget}）来封装
 * 可复用的业务组件，并无缝放入 {@link AeroColumn}、{@link AeroRow}、{@link AeroScrollView}。</p>
 */
public interface ModernWidget {

    /** 鼠标左键编号（与 MCphone IPhonePage 对外编号一致，兼容上游与分支所有 1.20+ 版本）。 */
    int BUTTON_LEFT = 0;

    int x();
    int y();
    int width();
    int height();

    /** 期望高度（在可用宽度 {@code availableWidth} 下的建议高度）。 */
    int preferredHeight(int availableWidth);

    /** 由父容器下发最终矩形位置与尺寸。 */
    void layout(int x, int y, int width, int height);

    void render(AeroGraphics g);

    default boolean visible() { return true; }
    default boolean enabled() { return true; }
    default boolean focusable() { return false; }
    default boolean capturesKeyboard() { return false; }

    default boolean contains(double mouseX, double mouseY) {
        return visible()
                && mouseX >= x() && mouseX < x() + width()
                && mouseY >= y() && mouseY < y() + height();
    }

    default void onFocusChanged(boolean focused) {}
    default void onInputCancelled() {}
    default void tick() {}

    default boolean mouseClicked(double mouseX, double mouseY, int button) { return false; }
    default boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) { return false; }
    default boolean mouseReleased(double mouseX, double mouseY, int button) { return false; }
    default boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) { return false; }
    default boolean keyPressed(int keyCode, int scanCode, int modifiers) { return false; }
    default boolean charTyped(int codePoint, int modifiers) { return false; }
}

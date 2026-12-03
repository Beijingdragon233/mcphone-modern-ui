package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.render.AeroGraphics;

import java.util.Objects;

/**
 * 手机 / 平板双形态响应式布局容器。
 *
 * <p>当视口为横屏平板形态（{@link #isTablet(int, int)}）时自动渲染并分发事件给平板组件树，
 * 竖屏手机形态下自动切换为手机紧凑组件树，并可在形态切换时安全释放旧布局的输入状态。</p>
 */
public class AeroResponsiveLayout extends AbstractModernWidget {

    public static final int DEFAULT_TABLET_MIN_WIDTH = 165;

    private final ModernWidget phoneLayout;
    private final ModernWidget tabletLayout;
    private int tabletMinWidth = DEFAULT_TABLET_MIN_WIDTH;
    private boolean usingTablet;
    private Runnable onModeChanged;

    public AeroResponsiveLayout(ModernWidget phoneLayout, ModernWidget tabletLayout) {
        this.phoneLayout = Objects.requireNonNull(phoneLayout, "phoneLayout");
        this.tabletLayout = Objects.requireNonNull(tabletLayout, "tabletLayout");
    }

    public static boolean isTablet(int width, int height) {
        return width > height && width >= DEFAULT_TABLET_MIN_WIDTH;
    }

    public AeroResponsiveLayout tabletMinWidth(int minWidth) {
        this.tabletMinWidth = Math.max(120, minWidth);
        return this;
    }

    public AeroResponsiveLayout onModeChanged(Runnable onModeChanged) {
        this.onModeChanged = onModeChanged;
        return this;
    }

    public boolean isTabletActive() {
        return usingTablet;
    }

    public ModernWidget activeLayout() {
        return usingTablet ? tabletLayout : phoneLayout;
    }

    public ModernWidget phoneLayout() { return phoneLayout; }
    public ModernWidget tabletLayout() { return tabletLayout; }

    @Override
    public int preferredHeight(int availableWidth) {
        return activeLayout().preferredHeight(availableWidth);
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        boolean nextTablet = width > height && width >= tabletMinWidth;
        if (nextTablet != usingTablet) {
            activeLayout().onInputCancelled();
            usingTablet = nextTablet;
            if (onModeChanged != null) onModeChanged.run();
        }
        activeLayout().layout(x, y, width, height);
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        ModernWidget active = activeLayout();
        if (active.visible()) {
            active.render(g);
        }
    }

    @Override public void tick() { activeLayout().tick(); }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return visible && enabled && activeLayout().mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return activeLayout().mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return activeLayout().mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return visible && enabled && activeLayout().mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return activeLayout().keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        return activeLayout().charTyped(codePoint, modifiers);
    }

    @Override
    public boolean focusable() {
        return enabled && activeLayout().focusable();
    }

    @Override
    public boolean capturesKeyboard() {
        return activeLayout().capturesKeyboard();
    }

    @Override
    public void onFocusChanged(boolean focused) {
        super.onFocusChanged(focused);
        if (!focused) activeLayout().onFocusChanged(false);
    }

    @Override
    public void onInputCancelled() {
        phoneLayout.onInputCancelled();
        tabletLayout.onInputCancelled();
    }
}

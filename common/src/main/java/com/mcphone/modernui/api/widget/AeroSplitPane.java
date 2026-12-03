package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;

import java.util.Objects;

/**
 * 面向平板/宽屏场景的左右双栏分屏容器（Master-Detail Split Pane）。
 *
 * <p>左侧放置主列表/目录栏，中间绘制 1px 柔和莫奈分隔线，右侧放置详情/正文区；
 * 支持按比例分配宽度并动态折叠左侧栏（如平板阅读器的一键收起/展开常驻目录）。</p>
 */
public class AeroSplitPane extends AbstractModernWidget {

    private final ModernWidget left;
    private final ModernWidget right;
    private float leftRatio = 0.42f;
    private int minLeftWidth = 64;
    private int maxLeftWidth = 160;
    private int gap = 5;
    private boolean showLeft = true;
    private boolean showDivider = true;

    private ModernWidget focusedPane;
    private ModernWidget capturedPane;
    private int dividerX;

    public AeroSplitPane(ModernWidget left, ModernWidget right) {
        this.left = Objects.requireNonNull(left, "left");
        this.right = Objects.requireNonNull(right, "right");
    }

    public AeroSplitPane leftRatio(float ratio) {
        this.leftRatio = Math.max(0.18f, Math.min(0.75f, ratio));
        return this;
    }

    public AeroSplitPane leftWidthBounds(int minWidth, int maxWidth) {
        this.minLeftWidth = Math.max(24, minWidth);
        this.maxLeftWidth = Math.max(this.minLeftWidth, maxWidth);
        return this;
    }

    public AeroSplitPane gap(int gap) {
        this.gap = Math.max(1, gap);
        return this;
    }

    public AeroSplitPane showDivider(boolean showDivider) {
        this.showDivider = showDivider;
        return this;
    }

    public boolean isLeftVisible() {
        return showLeft;
    }

    public void setLeftVisible(boolean visible) {
        if (this.showLeft == visible) return;
        this.showLeft = visible;
        if (!visible) {
            left.onInputCancelled();
            if (focusedPane == left) setFocus(null);
            if (capturedPane == left) capturedPane = null;
        }
        if (width > 0 && height > 0) {
            relayoutPanes();
        }
    }

    public ModernWidget leftPane() { return left; }
    public ModernWidget rightPane() { return right; }

    @Override
    public int preferredHeight(int availableWidth) {
        int lh = showLeft ? left.preferredHeight(Math.max(20, Math.round(availableWidth * leftRatio))) : 0;
        int rh = right.preferredHeight(Math.max(20, Math.round(availableWidth * (1f - leftRatio))));
        return Math.max(lh, rh);
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        relayoutPanes();
    }

    private void relayoutPanes() {
        if (!showLeft || width <= minLeftWidth + gap + 24) {
            dividerX = -1;
            right.layout(x, y, width, height);
            return;
        }
        int desired = Math.round(width * leftRatio);
        int leftW = Math.max(minLeftWidth, Math.min(maxLeftWidth, desired));
        leftW = Math.min(leftW, Math.max(24, width - gap - 40));
        int rightX = x + leftW + gap;
        int rightW = Math.max(0, x + width - rightX);
        this.dividerX = x + leftW + gap / 2;

        left.layout(x, y, leftW, height);
        right.layout(rightX, y, rightW, height);
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        if (showLeft && dividerX >= 0 && left.visible()) {
            left.render(g);
            if (showDivider) {
                int divColor = AeroPalette.scaleAlpha(g.palette().borderOuter(), 0.55f);
                g.raw().fill(dividerX, y + 2, dividerX + 1, y + height - 2, divColor);
            }
        }
        if (right.visible()) {
            right.render(g);
        }
    }

    @Override
    public void tick() {
        if (showLeft) left.tick();
        right.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || !contains(mouseX, mouseY)) return false;
        if (showLeft && dividerX >= 0 && left.visible() && left.contains(mouseX, mouseY)) {
            if (left.mouseClicked(mouseX, mouseY, button)) {
                setFocus(left.focusable() ? left : null);
                capturedPane = left;
                return true;
            }
        }
        if (right.visible() && right.contains(mouseX, mouseY)) {
            if (right.mouseClicked(mouseX, mouseY, button)) {
                setFocus(right.focusable() ? right : null);
                capturedPane = right;
                return true;
            }
        }
        setFocus(null);
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return capturedPane != null && capturedPane.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        ModernWidget target = capturedPane;
        capturedPane = null;
        return target != null && target.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!visible || !enabled || !contains(mouseX, mouseY)) return false;
        if (showLeft && dividerX >= 0 && left.visible() && left.contains(mouseX, mouseY)
                && left.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return right.visible() && right.contains(mouseX, mouseY)
                && right.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focusedPane != null && focusedPane.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (right != focusedPane && right.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return showLeft && left != focusedPane && left.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        return focusedPane != null && focusedPane.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean focusable() {
        return enabled && ((showLeft && left.focusable()) || right.focusable());
    }

    @Override
    public boolean capturesKeyboard() {
        return focusedPane != null && focusedPane.capturesKeyboard();
    }

    @Override
    public void onFocusChanged(boolean focused) {
        super.onFocusChanged(focused);
        if (!focused) setFocus(null);
    }

    @Override
    public void onInputCancelled() {
        capturedPane = null;
        setFocus(null);
        left.onInputCancelled();
        right.onInputCancelled();
    }

    private void setFocus(ModernWidget next) {
        if (focusedPane == next) return;
        ModernWidget prev = focusedPane;
        focusedPane = next;
        if (prev != null) prev.onFocusChanged(false);
        if (next != null) next.onFocusChanged(true);
    }
}

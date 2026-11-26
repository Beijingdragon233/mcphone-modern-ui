package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.render.AeroGraphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 纵向线性布局容器，自动按 {@link ModernWidget#preferredHeight(int)} 堆叠子组件并分发事件与焦点。
 */
public class AeroColumn extends AbstractModernWidget {

    private final List<ModernWidget> children = new ArrayList<>();
    private int padding;
    private int gap = 4;
    private ModernWidget focusedChild;
    private ModernWidget capturedChild;

    public AeroColumn padding(int padding) {
        this.padding = Math.max(0, padding);
        return this;
    }

    public AeroColumn gap(int gap) {
        this.gap = Math.max(0, gap);
        return this;
    }

    public <T extends ModernWidget> T add(T child) {
        children.add(Objects.requireNonNull(child));
        return child;
    }

    public void clear() {
        setFocus(null);
        capturedChild = null;
        children.clear();
    }

    public List<ModernWidget> children() {
        return Collections.unmodifiableList(children);
    }

    @Override
    public int preferredHeight(int availableWidth) {
        int innerW = Math.max(0, availableWidth - padding * 2);
        int total = padding * 2;
        int visibleCount = 0;
        for (ModernWidget child : children) {
            if (!child.visible()) continue;
            if (visibleCount > 0) total += gap;
            total += Math.max(0, child.preferredHeight(innerW));
            visibleCount++;
        }
        return total;
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        int innerX = x + padding;
        int innerW = Math.max(0, width - padding * 2);
        int cursorY = y + padding;
        for (ModernWidget child : children) {
            if (!child.visible()) continue;
            int childH = Math.max(0, child.preferredHeight(innerW));
            child.layout(innerX, cursorY, innerW, childH);
            cursorY += childH + gap;
        }
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        for (ModernWidget child : children) {
            if (child.visible()) {
                child.render(g);
            }
        }
    }

    @Override
    public void tick() {
        for (ModernWidget child : children) {
            child.tick();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled) return false;
        for (int i = children.size() - 1; i >= 0; i--) {
            ModernWidget child = children.get(i);
            if (child.visible() && child.contains(mouseX, mouseY) && child.mouseClicked(mouseX, mouseY, button)) {
                setFocus(child.focusable() ? child : null);
                capturedChild = child;
                return true;
            }
        }
        setFocus(null);
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return capturedChild != null && capturedChild.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        ModernWidget target = capturedChild;
        capturedChild = null;
        return target != null && target.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (int i = children.size() - 1; i >= 0; i--) {
            ModernWidget child = children.get(i);
            if (child.visible() && child.contains(mouseX, mouseY) && child.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return focusedChild != null && focusedChild.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        return focusedChild != null && focusedChild.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean focusable() {
        if (!enabled) return false;
        for (ModernWidget child : children) {
            if (child.visible() && child.focusable()) return true;
        }
        return false;
    }

    @Override
    public boolean capturesKeyboard() {
        return focusedChild != null && focusedChild.capturesKeyboard();
    }

    @Override
    public void onFocusChanged(boolean focused) {
        super.onFocusChanged(focused);
        if (!focused) setFocus(null);
    }

    @Override
    public void onInputCancelled() {
        capturedChild = null;
        setFocus(null);
        for (ModernWidget child : children) {
            child.onInputCancelled();
        }
    }

    private void setFocus(ModernWidget next) {
        if (focusedChild == next) return;
        ModernWidget prev = focusedChild;
        focusedChild = next;
        if (prev != null) prev.onFocusChanged(false);
        if (next != null) next.onFocusChanged(true);
    }
}

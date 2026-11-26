package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.render.AeroGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 横向均分布局容器，适合并排按钮、标签与开关组合。
 */
public class AeroRow extends AbstractModernWidget {

    private final List<ModernWidget> children = new ArrayList<>();
    private int gap = 4;
    private ModernWidget focusedChild;
    private ModernWidget capturedChild;

    public AeroRow gap(int gap) {
        this.gap = Math.max(0, gap);
        return this;
    }

    public <T extends ModernWidget> T add(T child) {
        children.add(Objects.requireNonNull(child));
        return child;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        int count = visibleCount();
        if (count == 0) return 0;
        int cellW = Math.max(1, (availableWidth - gap * (count - 1)) / count);
        int maxH = 0;
        for (ModernWidget child : children) {
            if (!child.visible()) continue;
            maxH = Math.max(maxH, child.preferredHeight(cellW));
        }
        return maxH;
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        int count = visibleCount();
        if (count == 0) return;
        int totalGap = gap * (count - 1);
        int usableW = Math.max(0, width - totalGap);
        int baseW = usableW / count;
        int rem = usableW % count;
        int cursorX = x;
        int idx = 0;
        for (ModernWidget child : children) {
            if (!child.visible()) continue;
            int w = baseW + (idx < rem ? 1 : 0);
            child.layout(cursorX, y, w, height);
            cursorX += w + gap;
            idx++;
        }
    }

    private int visibleCount() {
        int n = 0;
        for (ModernWidget c : children) if (c.visible()) n++;
        return n;
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        for (ModernWidget child : children) {
            if (child.visible()) child.render(g);
        }
    }

    @Override public void tick() { for (ModernWidget c : children) c.tick(); }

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
        for (ModernWidget c : children) c.onInputCancelled();
    }

    private void setFocus(ModernWidget next) {
        if (focusedChild == next) return;
        ModernWidget prev = focusedChild;
        focusedChild = next;
        if (prev != null) prev.onFocusChanged(false);
        if (next != null) next.onFocusChanged(true);
    }
}

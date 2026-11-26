package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;

import java.util.Objects;

/**
 * 带阻尼惯性滚动与 Win7 玻璃滚动条的滚动容器。
 *
 * <p>严格通过 {@link AeroGraphics#clipped} 裁剪，保证在手机 75%–300% 缩放下内容不越界。</p>
 */
public class AeroScrollView extends AbstractModernWidget {

    private final ModernWidget content;
    private final SmoothValue scrollY = new SmoothValue(0f, 16f);
    private int contentHeight;
    private int scrollStep = 18;

    public AeroScrollView(ModernWidget content) {
        this.content = Objects.requireNonNull(content);
    }

    public AeroScrollView scrollStep(int pixelsPerNotch) {
        this.scrollStep = Math.max(4, pixelsPerNotch);
        return this;
    }

    public int maxScroll() {
        return Math.max(0, contentHeight - height);
    }

    public float currentScroll() {
        return scrollY.value();
    }

    public void scrollTo(float targetY) {
        scrollY.setTarget(clampScroll(targetY));
    }

    private float clampScroll(float v) {
        return Math.max(0f, Math.min(maxScroll(), v));
    }

    @Override
    public int preferredHeight(int availableWidth) {
        return content.preferredHeight(availableWidth);
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        int barReserve = 5;
        int innerW = Math.max(1, width - barReserve);
        this.contentHeight = Math.max(height, content.preferredHeight(innerW));
        scrollY.setTarget(clampScroll(scrollY.target()));
        if (scrollY.value() > maxScroll()) {
            scrollY.snap(maxScroll());
        }
        relayoutContent();
    }

    private void relayoutContent() {
        int barReserve = maxScroll() > 0 ? 5 : 0;
        int innerW = Math.max(1, width - barReserve);
        int offset = Math.round(scrollY.value());
        content.layout(x, y - offset, innerW, contentHeight);
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        scrollY.update(g.deltaSeconds());
        relayoutContent();

        g.clipped(x, y, width, height, () -> content.render(g));

        int max = maxScroll();
        if (max > 0 && height > 12) {
            int trackX = x + width - 4;
            int trackH = height - 4;
            int trackY = y + 2;
            AeroPalette p = g.palette();
            g.raw().fill(trackX, trackY, trackX + 3, trackY + trackH, 0x38000000);
            int thumbH = Math.max(14, Math.round(trackH * ((float) height / contentHeight)));
            int thumbTravel = Math.max(1, trackH - thumbH);
            int thumbY = trackY + Math.round((scrollY.value() / max) * thumbTravel);
            g.raw().fill(trackX, thumbY, trackX + 3, thumbY + thumbH, AeroPalette.withAlpha(p.glowColor(), 0xB8));
            g.raw().fill(trackX, thumbY, trackX + 1, thumbY + thumbH, 0x99FFFFFF);
        }
    }

    @Override public void tick() { content.tick(); }
    @Override public boolean focusable() { return enabled && content.focusable(); }
    @Override public boolean capturesKeyboard() { return content.capturesKeyboard(); }

    @Override
    public void onFocusChanged(boolean focused) {
        super.onFocusChanged(focused);
        if (!focused) content.onFocusChanged(false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollYDelta) {
        if (!contains(mouseX, mouseY)) return false;
        if (content.mouseScrolled(mouseX, mouseY, scrollX, scrollYDelta)) return true;
        if (maxScroll() <= 0) return false;
        scrollTo(scrollY.target() - (float) (scrollYDelta * scrollStep));
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!contains(mouseX, mouseY)) return false;
        return content.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        return content.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return content.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return content.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        return content.charTyped(codePoint, modifiers);
    }

    @Override
    public void onInputCancelled() {
        content.onInputCancelled();
    }
}

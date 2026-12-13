package com.mcphone.modernui.api.page;

import com.november.mcphone.api.client.ui.IPhonePage;
import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.component.AeroFab;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.MotionEasing;
import com.mcphone.modernui.api.motion.MotionProfile;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.api.overlay.AeroBottomSheet;
import com.mcphone.modernui.api.overlay.AeroDialog;
import com.mcphone.modernui.api.overlay.ModernOverlay;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.api.widget.AeroTabScaffold;
import com.mcphone.modernui.client.render.NativeBackdropBlur;
import com.november.mcphone.api.client.ui.PhoneCanvas;
import com.november.mcphone.api.client.ui.PhoneViewport;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.Objects;

/**
 * 面向下游附属的现代化页面宿主（支持 Material 3 Expressive 与 Win7 Aero）。
 *
 * <p>直接实现 MCphone 的 {@link IPhonePage}，零侵入 MCphone 本体，开箱提供：</p>
 * <ul>
 *   <li>GPU 背景模糊 + 莫奈动态色阶顶栏</li>
 *   <li>多级子页面路由栈（{@link #push} / {@link #pop}）与 Android 风格平滑滑入/滑出转场动画</li>
 *   <li>模态覆层托管（{@link #showDialog} / {@link #showBottomSheet} / {@link #showOverlay}）</li>
 *   <li>右下角悬浮按钮（{@link #setFab} 或 {@link ModernSubPage#floatingActionButton()}）</li>
 *   <li>悬浮反色胶囊 Snackbar / Toast 通知（{@link #showToast}）</li>
 * </ul>
 */
public class ModernPhonePage implements IPhonePage {

    private static final int HEADER_HEIGHT = 18;
    private static final float TRANSITION_DURATION_SECONDS = 0.24f;

    private final Deque<ModernSubPage> stack = new ArrayDeque<>();
    private final Deque<ModernOverlay> overlays = new ArrayDeque<>();
    private PhoneViewport viewport;
    private long lastFrameNanos;
    private String toastText;
    private float toastRemainingSeconds;
    private final SpringValue toastPop = SpringValue.spatial(0f);
    private AeroFab pageFab;

    // 页面转场动画状态
    private ModernSubPage transitioningOut;
    private float transitionProgress = 1f;
    private boolean transitionForward = true;

    protected ModernPhonePage() {
    }

    public ModernPhonePage(ModernSubPage rootPage) {
        setRoot(rootPage);
    }

    /** 重置路由栈并设置新的根页面（适合子类构造器中初始化）。 */
    protected final void setRoot(ModernSubPage rootPage) {
        Objects.requireNonNull(rootPage, "rootPage");
        transitioningOut = null;
        transitionProgress = 1f;
        while (!stack.isEmpty()) {
            ModernSubPage old = stack.pop();
            old.rootWidget().onInputCancelled();
            old.onLeave();
        }
        stack.push(rootPage);
        rootPage.onEnter();
        relayoutCurrent();
    }

    public final void push(ModernSubPage subPage) {
        Objects.requireNonNull(subPage, "subPage");
        ModernSubPage prev = stack.peek();
        if (prev != null) {
            prev.rootWidget().onInputCancelled();
            prev.onLeave();
            transitioningOut = prev;
            transitionForward = true;
            transitionProgress = 0f;
        }
        stack.push(subPage);
        subPage.onEnter();
        relayoutCurrent();
    }

    public final boolean pop() {
        if (stack.size() <= 1) return false;
        ModernSubPage leaving = stack.pop();
        leaving.rootWidget().onInputCancelled();
        leaving.onLeave();
        transitioningOut = leaving;
        transitionForward = false;
        transitionProgress = 0f;
        ModernSubPage resumed = stack.peek();
        if (resumed != null) {
            resumed.onEnter();
            relayoutCurrent();
        }
        return true;
    }

    public final int stackDepth() {
        return stack.size();
    }

    public final ModernSubPage currentSubPage() {
        return stack.peek();
    }

    public final boolean isTransitioning() {
        return transitioningOut != null && transitionProgress < 1f;
    }

    /** 便于无渲染自测推进转场进度。 */
    public final void stepTransition(float dtSeconds) {
        if (transitioningOut == null) return;
        transitionProgress = Math.min(1f, transitionProgress + Math.max(0f, dtSeconds) / TRANSITION_DURATION_SECONDS);
        if (transitionProgress >= 1f) {
            transitioningOut = null;
            relayoutCurrent();
        }
    }

    /** 弹出任意自定义模态覆层。 */
    public final void showOverlay(ModernOverlay overlay) {
        Objects.requireNonNull(overlay, "overlay");
        ModernSubPage current = stack.peek();
        if (current != null) current.rootWidget().onInputCancelled();
        overlays.push(overlay);
        if (viewport != null) {
            overlay.layout(viewport.x(), viewport.y(), viewport.width(), viewport.height());
        }
    }

    /** 弹出 Material 3 确认弹窗。 */
    public final void showDialog(AeroDialog dialog) {
        showOverlay(dialog);
    }

    /** 弹出 Android 风格底部抽屉。 */
    public final void showBottomSheet(AeroBottomSheet sheet) {
        showOverlay(sheet);
    }

    /** 关闭当前最顶层模态覆层。 */
    public final boolean dismissOverlay() {
        ModernOverlay top = activeOverlay();
        if (top == null) return false;
        top.dismiss();
        return true;
    }

    public final boolean hasOverlay() {
        return activeOverlay() != null;
    }

    private ModernOverlay activeOverlay() {
        for (ModernOverlay ov : overlays) {
            if (!ov.isFinished()) return ov;
        }
        return null;
    }

    /** 设置宿主级右下角悬浮操作按钮（若当前子页面声明了专属 FAB，则优先显示子页面 FAB）。 */
    public final void setFab(AeroFab fab) {
        this.pageFab = fab;
        relayoutFab();
    }

    private AeroFab resolveActiveFab() {
        ModernSubPage current = stack.peek();
        if (current != null) {
            AeroFab subFab = current.floatingActionButton();
            if (subFab != null) return subFab;
        }
        return pageFab;
    }

    /** 显示悬浮反色胶囊 Toast / Snackbar 提示条。 */
    public final void showToast(String message, float durationSeconds) {
        this.toastText = message;
        this.toastRemainingSeconds = Math.max(0.5f, durationSeconds);
        this.toastPop.snap(0f);
        this.toastPop.setTarget(1f);
    }

    public final void showToast(String message) {
        showToast(message, 2.2f);
    }

    /** 子类可覆写以锁定局部主题；默认跟随全局主题注册表。 */
    protected ModernUiTheme resolveTheme() {
        return ModernUiThemeRegistry.active();
    }

    @Override
    public void onOpen() {
        lastFrameNanos = System.nanoTime();
    }

    @Override
    public void onClose() {
        for (ModernOverlay ov : overlays) {
            ov.onInputCancelled();
        }
        ModernSubPage current = stack.peek();
        if (current != null) {
            current.rootWidget().onInputCancelled();
            current.onLeave();
        }
    }

    @Override
    public void onResize(PhoneViewport viewport) {
        this.viewport = viewport;
        relayoutCurrent();
        relayoutOverlays();
    }

    @Override
    public void render(PhoneCanvas canvas) {
        if (viewport == null
                || viewport.x() != canvas.x()
                || viewport.y() != canvas.y()
                || viewport.width() != canvas.width()
                || viewport.height() != canvas.height()) {
            viewport = new PhoneViewport(canvas.x(), canvas.y(), canvas.width(), canvas.height(), 1.0);
            relayoutCurrent();
            relayoutOverlays();
        }

        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L ? 0.016f : (now - lastFrameNanos) / 1_000_000_000f;
        lastFrameNanos = now;
        dt = Math.max(0.001f, Math.min(0.1f, dt));

        NativeBackdropBlur.ensureRegistered();
        if (ModernUiHostConfig.isBackdropBlurEnabled()) {
            NativeBackdropBlur.blurOnceThisFrame(canvas.graphics());
        }

        AeroGraphics g = new AeroGraphics(canvas, resolveTheme(), dt);
        int x = canvas.x();
        int y = canvas.y();
        int w = canvas.width();
        int h = canvas.height();

        g.drawAeroBackdrop(x, y, w, h);
        renderHeader(g, x, y, w);
        renderBodyWithTransition(g, x, y, w, h, dt);

        AeroFab fab = resolveActiveFab();
        if (fab != null && fab.visible() && !isTransitioning()) {
            relayoutFab();
            fab.render(g);
        }

        // 从底到顶渲染模态覆层并清理已结束动画的覆层
        renderOverlays(g);

        if (toastRemainingSeconds > 0f && toastText != null && !toastText.isEmpty()) {
            toastRemainingSeconds = Math.max(0f, toastRemainingSeconds - dt);
            renderToast(g, x, y, w, h);
        }
    }

    private void renderBodyWithTransition(AeroGraphics g, int x, int y, int w, int h, float dt) {
        ModernSubPage current = stack.peek();
        if (current == null) return;

        int bodyY = y + HEADER_HEIGHT + 2;
        int bodyH = Math.max(0, h - HEADER_HEIGHT - 2);
        int baseX = x + 4;
        int bodyW = Math.max(0, w - 8);

        if (transitioningOut != null && transitionProgress < 1f) {
            MotionProfile profile = ModernUiHostConfig.getMotionProfile();
            if (profile.isReduced()) {
                transitionProgress = 1f;
                transitioningOut = null;
                relayoutCurrent();
                current.rootWidget().render(g);
                return;
            }
            float effectiveDuration = Math.max(0.06f, TRANSITION_DURATION_SECONDS / profile.speedMultiplier());
            transitionProgress = Math.min(1f, transitionProgress + dt / effectiveDuration);
            float eased = MotionEasing.emphasizedDecelerate(transitionProgress);

            ModernSubPage bottomPage = transitionForward ? transitioningOut : current;
            ModernSubPage topPage = transitionForward ? current : transitioningOut;

            int bottomOffset = transitionForward
                    ? -Math.round(eased * w * 0.26f)
                    : -Math.round((1f - eased) * w * 0.26f);
            int topOffset = transitionForward
                    ? Math.round((1f - eased) * w)
                    : Math.round(eased * w);
            int dimAlpha = transitionForward
                    ? Math.round(eased * 0x44)
                    : Math.round((1f - eased) * 0x44);

            g.clipped(x, bodyY, w, bodyH, () -> {
                bottomPage.rootWidget().layout(baseX + bottomOffset, bodyY, bodyW, bodyH);
                bottomPage.rootWidget().render(g);

                if (dimAlpha > 2) {
                    g.raw().fill(x, bodyY, x + w, bodyY + bodyH, dimAlpha << 24);
                }

                // 顶层滑入页柔和左侧边缘投影 + 底幕遮挡避免透字
                int topEdgeX = x + topOffset;
                if (topEdgeX > x && topEdgeX < x + w) {
                    int shadowW = Math.min(8, topEdgeX - x);
                    g.raw().fill(topEdgeX - shadowW, bodyY, topEdgeX, bodyY + bodyH, 0x2A000000);
                }
                g.raw().fill(topEdgeX, bodyY, topEdgeX + w, bodyY + bodyH,
                        AeroPalette.scaleAlpha(g.palette().backdropTop(), 0.92f));

                topPage.rootWidget().layout(baseX + topOffset, bodyY, bodyW, bodyH);
                topPage.rootWidget().render(g);
            });

            if (transitionProgress >= 1f) {
                transitioningOut = null;
                relayoutCurrent();
            }
            return;
        }

        current.rootWidget().render(g);
    }

    private void renderOverlays(AeroGraphics g) {
        if (overlays.isEmpty()) return;
        Iterator<ModernOverlay> it = overlays.descendingIterator();
        while (it.hasNext()) {
            ModernOverlay ov = it.next();
            if (!ov.isFinished()) {
                ov.render(g);
            }
        }
        overlays.removeIf(ModernOverlay::isFinished);
    }

    private static float easeOutCubic(float t) {
        float inv = 1f - Math.max(0f, Math.min(1f, t));
        return 1f - inv * inv * inv;
    }

    private void renderHeader(AeroGraphics g, int x, int y, int w) {
        AeroPalette p = g.palette();
        if (g.theme().isMaterialExpressive()) {
            g.raw().fill(x, y, x + w, y + HEADER_HEIGHT, AeroPalette.scaleAlpha(p.backdropTop(), 0.76f));
            g.raw().fill(x + 8, y + HEADER_HEIGHT - 1, x + w - 8, y + HEADER_HEIGHT,
                    AeroPalette.scaleAlpha(p.borderOuter(), 0.45f));
            boolean canBack = stack.size() > 1;
            int titleX = x + 8;
            if (canBack) {
                int bx = x + 4;
                int by = y + 2;
                int bw = 16;
                int bh = HEADER_HEIGHT - 4;
                boolean hov = !hasOverlay() && g.hovered(bx, by, bw, bh);
                g.drawGlossyButton(bx, by, bw, bh, hov ? 1f : 0f, false, true, false);
                int iconColor = AeroPalette.contrastText(p.glowColor());
                int iconSize = Math.min(bw, bh) - 2;
                if (!g.drawBackChevron(bx + (bw - iconSize) / 2, by + (bh - iconSize) / 2, iconSize, iconColor)) {
                    g.drawText("<", bx + 5, by + (bh - g.font().lineHeight) / 2, iconColor);
                }
                titleX = bx + bw + 6;
            }
            ModernSubPage current = stack.peek();
            String title = current != null ? current.title() : "";
            String clipped = g.ellipsize(title, Math.max(0, x + w - titleX - 8));
            g.drawText(clipped, titleX, y + (HEADER_HEIGHT - g.font().lineHeight) / 2, p.textPrimary());
            return;
        }

        g.drawGlassPanel(x, y, w, HEADER_HEIGHT, 0, AeroPalette.scaleAlpha(p.glassTint(), 0.92f));
        boolean canBack = stack.size() > 1;
        int titleX = x + 6;
        if (canBack) {
            int bx = x + 3;
            int by = y + 3;
            int bw = 18;
            int bh = HEADER_HEIGHT - 6;
            boolean hov = !hasOverlay() && g.hovered(bx, by, bw, bh);
            g.drawGlossyButton(bx, by, bw, bh, hov ? 1f : 0f, false, true, false);
            g.drawTextWithHalo("<", bx + 6, by + 2, p.textPrimary());
            titleX = bx + bw + 5;
        }
        ModernSubPage current = stack.peek();
        String title = current != null ? current.title() : "";
        String clipped = g.ellipsize(title, Math.max(0, x + w - titleX - 6));
        g.drawTextWithHalo(clipped, titleX, y + (HEADER_HEIGHT - g.font().lineHeight) / 2, p.textPrimary());
    }

    private void renderToast(AeroGraphics g, int x, int y, int w, int h) {
        float pop = toastPop.update(g.deltaSeconds());
        float alpha = Math.min(1f, Math.min(Math.max(0f, pop), toastRemainingSeconds * 2.5f));
        String msg = g.ellipsize(toastText, Math.max(20, w - 24));
        int tw = Math.min(w - 12, g.font().width(msg) + 16);
        int th = 16;
        int tx = x + (w - tw) / 2;
        int riseOffset = ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()
                ? Math.round((1f - pop) * 10f)
                : 0;
        int ty = y + h - th - 6 + riseOffset;
        float scale = ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()
                ? Math.max(0.86f, 0.92f + 0.08f * pop)
                : 1f;

        g.withTransform(0f, 0f, tx + tw * 0.5f, ty + th * 0.5f, scale, () -> {
            if (g.theme().isMaterialExpressive()) {
                AeroPalette p = g.palette();
                int bg = p.isLightTheme() ? 0xEE222731 : 0xEEF1F4FA;
                int fg = p.isLightTheme() ? 0xFFF5F8FF : 0xFF141820;
                g.fillRounded(tx, ty, tw, th, th / 2, AeroPalette.scaleAlpha(bg, alpha));
                g.drawText(msg, tx + (tw - g.font().width(msg)) / 2, ty + (th - g.font().lineHeight) / 2,
                        AeroPalette.scaleAlpha(fg, alpha));
                return;
            }

            int tint = AeroPalette.scaleAlpha(g.palette().glassTint(), alpha);
            g.drawGlassPanel(tx, ty, tw, th, 3, tint);
            int textColor = AeroPalette.scaleAlpha(g.palette().textPrimary(), alpha);
            g.drawTextWithHalo(msg, tx + (tw - g.font().width(msg)) / 2, ty + (th - g.font().lineHeight) / 2, textColor);
        });
    }

    private void relayoutCurrent() {
        ModernSubPage current = stack.peek();
        if (current == null || viewport == null) return;
        int bodyY = viewport.y() + HEADER_HEIGHT + 2;
        int bodyH = Math.max(0, viewport.height() - HEADER_HEIGHT - 2);
        current.rootWidget().layout(viewport.x() + 4, bodyY, Math.max(0, viewport.width() - 8), bodyH);
        relayoutFab();
    }

    private void relayoutFab() {
        AeroFab fab = resolveActiveFab();
        if (fab == null || viewport == null) return;
        int fw = Math.min(viewport.width() - 16, fab.preferredWidth());
        int fh = fab.preferredHeight(fw);
        ModernSubPage current = stack.peek();
        boolean hasBottomNav = current != null
                && current.rootWidget() instanceof AeroTabScaffold scaffold
                && !scaffold.isUsingRail();
        int bottomReserve = hasBottomNav ? 36 : 8;
        int fx = viewport.x() + viewport.width() - fw - 8;
        int fy = viewport.y() + viewport.height() - fh - bottomReserve;
        fab.layout(fx, fy, fw, fh);
    }

    private void relayoutOverlays() {
        if (viewport == null) return;
        for (ModernOverlay ov : overlays) {
            ov.layout(viewport.x(), viewport.y(), viewport.width(), viewport.height());
        }
    }

    @Override
    public void tick() {
        ModernOverlay top = activeOverlay();
        if (top != null) {
            top.tick();
            return;
        }
        ModernSubPage current = stack.peek();
        if (current != null) current.rootWidget().tick();
        AeroFab fab = resolveActiveFab();
        if (fab != null) fab.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        ModernOverlay top = activeOverlay();
        if (top != null) {
            return top.mouseClicked(mouseX, mouseY, button);
        }
        if (viewport != null && button == ModernWidget.BUTTON_LEFT && stack.size() > 1) {
            int bx = viewport.x() + 2;
            int by = viewport.y();
            if (mouseX >= bx && mouseX < bx + 20 && mouseY >= by && mouseY < by + HEADER_HEIGHT) {
                pop();
                return true;
            }
        }
        AeroFab fab = resolveActiveFab();
        if (fab != null && fab.visible() && fab.contains(mouseX, mouseY) && fab.mouseClicked(mouseX, mouseY, button)) {
            ModernSubPage current = stack.peek();
            if (current != null) current.rootWidget().onFocusChanged(false);
            return true;
        }
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        ModernOverlay top = activeOverlay();
        if (top != null) return top.mouseDragged(mouseX, mouseY, button, dx, dy);
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        ModernOverlay top = activeOverlay();
        if (top != null) return top.mouseReleased(mouseX, mouseY, button);
        AeroFab fab = resolveActiveFab();
        if (fab != null && fab.mouseReleased(mouseX, mouseY, button)) {
            return true;
        }
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        ModernOverlay top = activeOverlay();
        if (top != null) return top.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        ModernOverlay top = activeOverlay();
        if (top != null) return top.keyPressed(keyCode, scanCode, modifiers);
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        ModernOverlay top = activeOverlay();
        if (top != null) return top.charTyped(codePoint, modifiers);
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().charTyped(codePoint, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return charTyped((int) codePoint, modifiers);
    }

    @Override
    public boolean capturesKeyboard() {
        ModernOverlay top = activeOverlay();
        if (top != null) return top.capturesKeyboard();
        ModernSubPage current = stack.peek();
        return current != null && current.rootWidget().capturesKeyboard();
    }

    @Override
    public boolean onBack() {
        ModernOverlay top = activeOverlay();
        if (top != null) {
            return top.onBack();
        }
        return pop();
    }

    @Override
    public void onInputCancelled() {
        for (ModernOverlay ov : overlays) ov.onInputCancelled();
        AeroFab fab = resolveActiveFab();
        if (fab != null) fab.onInputCancelled();
        ModernSubPage current = stack.peek();
        if (current != null) current.rootWidget().onInputCancelled();
    }
}

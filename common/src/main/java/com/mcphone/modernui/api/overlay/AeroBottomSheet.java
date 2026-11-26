package com.mcphone.modernui.api.overlay;

import com.mcphone.modernui.api.component.AeroButton;
import com.mcphone.modernui.api.component.AeroLabel;
import com.mcphone.modernui.api.input.ModernKeyCodes;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AeroColumn;
import com.mcphone.modernui.api.widget.AeroScrollView;
import com.mcphone.modernui.api.widget.ModernWidget;
import com.november.mcphone.api.client.ui.IPhonePage;

import java.util.ArrayList;
import java.util.List;

/**
 * Material 3 Modal Bottom Sheet（底部滑出抽屉）。
 *
 * <p>特性：顶部居中拖拽把手（支持鼠标向下拖动手势关闭）、平滑弹性滑入/滑出动画、
 * 超长内容自动滚动、快捷操作项列表以及点击遮罩关闭。</p>
 */
public class AeroBottomSheet implements ModernOverlay {

    private static final int HANDLE_ZONE_H = 12;

    private final String title;
    private String subtitle;
    private ModernWidget customContent;
    private final List<ActionEntry> actions = new ArrayList<>();
    private boolean dismissible = true;
    private Runnable onDismiss;

    private final SmoothValue openProgress = new SmoothValue(0f, 15f);
    private boolean dismissing;
    private boolean finished;
    private boolean built;

    private int screenX;
    private int screenY;
    private int screenW;
    private int screenH;

    private int sheetX;
    private int sheetY;
    private int sheetW;
    private int sheetH;

    private boolean draggingHandle;
    private float dragOffsetY;

    private final AeroColumn contentColumn = new AeroColumn().padding(6).gap(5);
    private AeroScrollView scrollView;

    private record ActionEntry(String label, boolean accent, Runnable onClick) {}

    public AeroBottomSheet(String title) {
        this.title = title == null ? "" : title;
        this.openProgress.setTarget(1f);
    }

    public AeroBottomSheet subtitle(String subtitle) {
        this.subtitle = subtitle;
        return this;
    }

    public AeroBottomSheet content(ModernWidget widget) {
        this.customContent = widget;
        return this;
    }

    /** 添加快捷操作按钮项，点击后自动触发回调并关闭抽屉。 */
    public AeroBottomSheet addAction(String label, Runnable onClick) {
        return addAction(label, false, onClick);
    }

    public AeroBottomSheet addAction(String label, boolean accent, Runnable onClick) {
        actions.add(new ActionEntry(label == null ? "" : label, accent, onClick));
        return this;
    }

    public AeroBottomSheet dismissible(boolean dismissible) {
        this.dismissible = dismissible;
        return this;
    }

    public AeroBottomSheet onDismiss(Runnable onDismiss) {
        this.onDismiss = onDismiss;
        return this;
    }

    private void ensureBuilt() {
        if (built) return;
        built = true;
        contentColumn.clear();
        if (!title.isEmpty()) {
            contentColumn.add(new AeroLabel(title).style(AeroLabel.Style.TITLE));
        }
        if (subtitle != null && !subtitle.isEmpty()) {
            contentColumn.add(new AeroLabel(subtitle).style(AeroLabel.Style.SUBTLE));
        }
        if (customContent != null) {
            contentColumn.add(customContent);
        }
        for (ActionEntry entry : actions) {
            contentColumn.add(new AeroButton(entry.label(), () -> {
                if (entry.onClick() != null) entry.onClick().run();
                dismiss();
            }).accent(entry.accent()));
        }
        scrollView = new AeroScrollView(contentColumn);
    }

    @Override
    public void layout(int screenX, int screenY, int screenWidth, int screenHeight) {
        ensureBuilt();
        this.screenX = screenX;
        this.screenY = screenY;
        this.screenW = Math.max(0, screenWidth);
        this.screenH = Math.max(0, screenHeight);

        this.sheetW = Math.max(40, screenWidth - 4);
        this.sheetX = screenX + (screenWidth - sheetW) / 2;

        int maxSheetH = Math.max(54, (screenHeight * 76) / 100);
        int prefContentH = contentColumn.preferredHeight(sheetW - 4);
        this.sheetH = Math.min(maxSheetH, Math.max(54, HANDLE_ZONE_H + prefContentH + 4));
        this.sheetY = screenY + screenHeight - sheetH;
        layoutContentAt(currentTopY());
    }

    private int currentTopY() {
        float p = Math.max(0f, Math.min(1f, openProgress.value()));
        int slideY = Math.round((1f - p) * (sheetH + 10));
        return sheetY + slideY + Math.round(Math.max(0f, dragOffsetY));
    }

    private void layoutContentAt(int topY) {
        if (scrollView != null) {
            int bodyY = topY + HANDLE_ZONE_H;
            int bodyH = Math.max(0, sheetH - HANDLE_ZONE_H - 2);
            scrollView.layout(sheetX + 2, bodyY, Math.max(0, sheetW - 4), bodyH);
        }
    }

    @Override
    public void render(AeroGraphics g) {
        ensureBuilt();
        float p = openProgress.update(g.deltaSeconds());
        if (!draggingHandle && dragOffsetY > 0.1f) {
            dragOffsetY *= Math.max(0f, 1f - g.deltaSeconds() * 14f);
            if (dragOffsetY < 0.5f) dragOffsetY = 0f;
        }
        if (dismissing && p <= 0.02f) {
            finished = true;
            return;
        }

        float alpha = Math.max(0f, Math.min(1f, p));
        int scrimAlpha = Math.round(alpha * 0x8C);
        g.raw().fill(screenX, screenY, screenX + screenW, screenY + screenH, scrimAlpha << 24);

        int topY = currentTopY();
        layoutContentAt(topY);

        AeroPalette pal = g.palette();
        int radius = g.theme().isMaterialExpressive() ? Math.max(10, g.theme().cornerRadius() + 4) : 4;
        int panelTint = pal.isLightTheme() ? 0xF7F5F8FD : 0xF7181E2A;

        g.clipped(screenX, screenY, screenW, screenH, () -> {
            // 底部抽屉延伸到最底端以隐藏底边圆角，呈现标准 Android Bottom Sheet 贴底形态
            g.drawGlassPanel(sheetX, topY, sheetW, sheetH + radius, radius, panelTint);

            // 顶部居中 Material 3 拖拽药丸把手
            int pillW = Math.min(28, Math.max(16, sheetW / 5));
            int pillH = 3;
            int pillX = sheetX + (sheetW - pillW) / 2;
            int pillY = topY + 5;
            int handleColor = AeroPalette.withAlpha(pal.textSecondary(), draggingHandle ? 0xE8 : 0x99);
            g.fillRounded(pillX, pillY, pillW, pillH, 1, handleColor);

            if (scrollView != null) {
                scrollView.render(g);
            }
        });
    }

    @Override
    public void dismiss() {
        if (dismissing) return;
        dismissing = true;
        draggingHandle = false;
        openProgress.setTarget(0f);
        if (scrollView != null) scrollView.onInputCancelled();
        if (onDismiss != null) onDismiss.run();
    }

    @Override public boolean isFinished() { return finished; }
    @Override public boolean isDismissing() { return dismissing; }

    public void stepAnimation(float dtSeconds) {
        float p = openProgress.update(dtSeconds);
        if (dismissing && p <= 0.02f) {
            finished = true;
        }
    }

    public int sheetTopY() { return currentTopY(); }
    public int sheetHeight() { return sheetH; }

    @Override
    public void tick() {
        if (scrollView != null) scrollView.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dismissing) return true;
        int topY = currentTopY();
        boolean inside = mouseX >= sheetX && mouseX < sheetX + sheetW
                && mouseY >= topY && mouseY < screenY + screenH;
        if (!inside) {
            if (dismissible && button == IPhonePage.BUTTON_LEFT) {
                dismiss();
            }
            return true;
        }
        if (dismissible && button == IPhonePage.BUTTON_LEFT && mouseY < topY + HANDLE_ZONE_H + 4) {
            draggingHandle = true;
            return true;
        }
        if (scrollView != null) {
            scrollView.mouseClicked(mouseX, mouseY, button);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (draggingHandle) {
            dragOffsetY = Math.max(0f, dragOffsetY + (float) dy);
            return true;
        }
        if (scrollView != null) scrollView.mouseDragged(mouseX, mouseY, button, dx, dy);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingHandle) {
            draggingHandle = false;
            if (dragOffsetY > Math.max(22f, sheetH * 0.28f)) {
                dismiss();
            }
            return true;
        }
        if (scrollView != null) scrollView.mouseReleased(mouseX, mouseY, button);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollView != null) scrollView.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModernKeyCodes.isEscape(keyCode, scanCode)) {
            if (dismissible) dismiss();
            return true;
        }
        return scrollView != null && scrollView.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        return scrollView != null && scrollView.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean capturesKeyboard() {
        return scrollView != null && scrollView.capturesKeyboard();
    }

    @Override
    public boolean onBack() {
        if (dismissible) dismiss();
        return true;
    }

    @Override
    public void onInputCancelled() {
        draggingHandle = false;
        if (scrollView != null) scrollView.onInputCancelled();
    }
}

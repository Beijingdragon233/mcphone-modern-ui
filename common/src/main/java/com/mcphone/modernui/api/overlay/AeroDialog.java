package com.mcphone.modernui.api.overlay;

import com.mcphone.modernui.api.component.AeroButton;
import com.mcphone.modernui.api.component.AeroLabel;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.input.ModernKeyCodes;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AeroColumn;
import com.mcphone.modernui.api.widget.AeroRow;
import com.mcphone.modernui.api.widget.AeroScrollView;
import com.mcphone.modernui.api.widget.ModernWidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Material 3 Expressive 模态确认弹窗（兼容 Win7 Aero 玻璃对话框）。
 *
 * <p>支持标题、正文说明、自定义内容组件、主/次操作按钮、暗幕淡入与微上浮弹性过渡动画。</p>
 */
public class AeroDialog implements ModernOverlay {

    private final String title;
    private String message;
    private ModernWidget customContent;
    private String negativeLabel;
    private Runnable onNegative;
    private String positiveLabel;
    private Runnable onPositive;
    private boolean dismissible = true;
    private Runnable onDismiss;

    private final SpringValue progress = SpringValue.spatial(0f);
    private boolean dismissing;
    private boolean finished;
    private boolean built;

    private int screenX;
    private int screenY;
    private int screenW;
    private int screenH;

    private int boxX;
    private int boxY;
    private int boxW;
    private int boxH;

    private final AeroColumn body = new AeroColumn().padding(8).gap(6);
    private ModernWidget contentWrapper;

    public AeroDialog(String title) {
        this.title = title == null ? "" : title;
        this.progress.setTarget(1f);
    }

    public AeroDialog message(String message) {
        this.message = message;
        return this;
    }

    public AeroDialog content(ModernWidget widget) {
        this.customContent = widget;
        return this;
    }

    public AeroDialog positiveButton(String label, Runnable onClick) {
        this.positiveLabel = label;
        this.onPositive = onClick;
        return this;
    }

    public AeroDialog negativeButton(String label, Runnable onClick) {
        this.negativeLabel = label;
        this.onNegative = onClick;
        return this;
    }

    public AeroDialog dismissible(boolean dismissible) {
        this.dismissible = dismissible;
        return this;
    }

    public AeroDialog onDismiss(Runnable onDismiss) {
        this.onDismiss = onDismiss;
        return this;
    }

    private void ensureBuilt() {
        if (built) return;
        built = true;
        body.clear();
        if (!title.isEmpty()) {
            body.add(new AeroLabel(title).style(AeroLabel.Style.TITLE));
        }
        if (message != null && !message.isEmpty()) {
            for (String line : splitMessageLines(message)) {
                body.add(new AeroLabel(line).style(AeroLabel.Style.SUBTLE));
            }
        }
        if (customContent != null) {
            body.add(customContent);
        }

        List<AeroButton> buttons = new ArrayList<>();
        if (negativeLabel != null && !negativeLabel.isEmpty()) {
            buttons.add(new AeroButton(negativeLabel, () -> {
                if (onNegative != null) onNegative.run();
                dismiss();
            }));
        }
        if (positiveLabel != null && !positiveLabel.isEmpty()) {
            buttons.add(new AeroButton(positiveLabel, () -> {
                if (onPositive != null) onPositive.run();
                dismiss();
            }).accent(true));
        }
        if (buttons.isEmpty()) {
            buttons.add(new AeroButton(ModernI18n.tr("mcphonemodernui.common.ok", "确定"), this::dismiss).accent(true));
        }

        if (buttons.size() == 1) {
            body.add(buttons.get(0));
        } else {
            AeroRow row = body.add(new AeroRow().gap(6));
            for (AeroButton btn : buttons) {
                row.add(btn);
            }
        }
        contentWrapper = new AeroScrollView(body);
    }

    private static List<String> splitMessageLines(String text) {
        List<String> out = new ArrayList<>();
        String[] raw = text.split("\n", -1);
        for (String line : raw) {
            if (line.length() <= 20) {
                out.add(line);
                continue;
            }
            int idx = 0;
            while (idx < line.length()) {
                int end = Math.min(line.length(), idx + 20);
                out.add(line.substring(idx, end));
                idx = end;
            }
        }
        return out;
    }

    @Override
    public void layout(int screenX, int screenY, int screenWidth, int screenHeight) {
        ensureBuilt();
        this.screenX = screenX;
        this.screenY = screenY;
        this.screenW = Math.max(0, screenWidth);
        this.screenH = Math.max(0, screenHeight);

        int marginX = Math.max(8, screenWidth / 12);
        this.boxW = Math.max(60, Math.min(screenWidth - marginX * 2, 180));
        int maxH = Math.max(48, screenHeight - 28);
        int prefH = body.preferredHeight(boxW);
        this.boxH = Math.min(maxH, Math.max(48, prefH));
        this.boxX = screenX + (screenWidth - boxW) / 2;
        this.boxY = screenY + (screenHeight - boxH) / 2;
        layoutWithOffset(animatedOffsetY());
    }

    private int animatedOffsetY() {
        float p = Math.max(0f, Math.min(1.1f, progress.value()));
        return Math.round((1f - p) * 10f);
    }

    private void layoutWithOffset(int offsetY) {
        if (contentWrapper != null) {
            contentWrapper.layout(boxX, boxY + offsetY, boxW, boxH);
        }
    }

    @Override
    public void render(AeroGraphics g) {
        ensureBuilt();
        float p = progress.update(g.deltaSeconds());
        if (dismissing && p <= 0.02f) {
            finished = true;
            return;
        }
        float alpha = Math.max(0f, Math.min(1f, p));
        int scrimAlpha = Math.round(alpha * 0x98);
        g.raw().fill(screenX, screenY, screenX + screenW, screenY + screenH, scrimAlpha << 24);

        int offsetY = animatedOffsetY();
        int dy = boxY + offsetY;
        layoutWithOffset(offsetY);

        AeroPalette pal = g.palette();
        int radius = g.theme().isMaterialExpressive() ? Math.max(10, g.theme().cornerRadius() + 3) : 4;
        int panelTint = pal.isLightTheme() ? 0xF5F4F7FC : 0xF51A202C;
        int scaledTint = AeroPalette.scaleAlpha(panelTint, alpha);

        float scale = ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()
                ? Math.max(0.84f, 0.90f + 0.10f * p)
                : 1f;
        g.withTransform(0f, 0f, boxX + boxW * 0.5f, dy + boxH * 0.5f, scale, () -> {
            g.drawGlassPanel(boxX, dy, boxW, boxH, radius, scaledTint);
            if (alpha > 0.2f && contentWrapper != null) {
                g.clipped(boxX + 1, dy + 1, Math.max(0, boxW - 2), Math.max(0, boxH - 2), () -> contentWrapper.render(g));
            }
        });
    }

    @Override
    public void dismiss() {
        if (dismissing) return;
        dismissing = true;
        progress.setTarget(0f);
        if (contentWrapper != null) contentWrapper.onInputCancelled();
        if (onDismiss != null) onDismiss.run();
    }

    @Override public boolean isFinished() { return finished; }
    @Override public boolean isDismissing() { return dismissing; }

    /** 便于无渲染自测推进动画。 */
    public void stepAnimation(float dtSeconds) {
        float p = progress.update(dtSeconds);
        if (dismissing && p <= 0.02f) {
            finished = true;
        }
    }

    public int boxX() { return boxX; }
    public int boxY() { return boxY; }
    public int boxWidth() { return boxW; }
    public int boxHeight() { return boxH; }

    @Override
    public void tick() {
        if (contentWrapper != null) contentWrapper.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dismissing) return true;
        int dy = boxY + animatedOffsetY();
        boolean inside = mouseX >= boxX && mouseX < boxX + boxW && mouseY >= dy && mouseY < dy + boxH;
        if (!inside) {
            if (dismissible && button == ModernWidget.BUTTON_LEFT) {
                dismiss();
            }
            return true;
        }
        if (contentWrapper != null) {
            contentWrapper.mouseClicked(mouseX, mouseY, button);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        if (contentWrapper != null) contentWrapper.mouseDragged(mouseX, mouseY, button, dx, dy);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (contentWrapper != null) contentWrapper.mouseReleased(mouseX, mouseY, button);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (contentWrapper != null) contentWrapper.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ModernKeyCodes.isEscape(keyCode, scanCode)) {
            if (dismissible) dismiss();
            return true;
        }
        return contentWrapper != null && contentWrapper.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        return contentWrapper != null && contentWrapper.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean capturesKeyboard() {
        return contentWrapper != null && contentWrapper.capturesKeyboard();
    }

    @Override
    public boolean onBack() {
        if (dismissible) dismiss();
        return true;
    }

    @Override
    public void onInputCancelled() {
        if (contentWrapper != null) contentWrapper.onInputCancelled();
    }
}

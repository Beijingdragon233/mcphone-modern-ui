package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.input.ModernKeyCodes;
import com.mcphone.modernui.api.input.ModernTextInputBridge;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;

import java.util.function.Consumer;

/**
 * 现代化单行文本输入框。
 *
 * <p>完整支持：光标任意位置编辑、选区高亮、Shift 扩选、Ctrl+A/C/X/V 剪贴板、
 * 长文本随光标平滑横向滚动、密码掩码（{@link #password(boolean)}）、一键清除按钮（{@link #clearable(boolean)}）
 * 以及聚焦时 {@link #capturesKeyboard()} 防误触保护。</p>
 */
public class AeroTextField extends AbstractModernWidget {

    private static String fallbackClipboard = "";

    private final String placeholder;
    private final StringBuilder buffer = new StringBuilder();
    private int maxLength = 128;
    private boolean passwordMode;
    private boolean clearable = true;
    private Consumer<String> onChanged;
    private Consumer<String> onSubmit;

    private int cursor;
    private int selectionAnchor;
    private int scrollX;
    private int cursorTick;
    private long lastClickMs;
    private Font lastFont;

    public AeroTextField(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
    }

    public AeroTextField maxLength(int maxLength) {
        this.maxLength = Math.max(1, maxLength);
        return this;
    }

    public AeroTextField password(boolean passwordMode) {
        this.passwordMode = passwordMode;
        return this;
    }

    public AeroTextField clearable(boolean clearable) {
        this.clearable = clearable;
        return this;
    }

    public AeroTextField onChanged(Consumer<String> onChanged) {
        this.onChanged = onChanged;
        return this;
    }

    public AeroTextField onSubmit(Consumer<String> onSubmit) {
        this.onSubmit = onSubmit;
        return this;
    }

    public String text() { return buffer.toString(); }
    public boolean isPasswordMode() { return passwordMode; }
    public int cursorPosition() { return cursor; }

    public String selectedText() {
        int s = Math.min(cursor, selectionAnchor);
        int e = Math.max(cursor, selectionAnchor);
        return s == e ? "" : buffer.substring(s, e);
    }

    public void setText(String text) {
        buffer.setLength(0);
        if (text != null) {
            String sanitized = text.replace("\r", "").replace("\n", "");
            int limit = Math.min(sanitized.length(), maxLength);
            buffer.append(sanitized, 0, limit);
        }
        cursor = buffer.length();
        selectionAnchor = cursor;
        scrollX = 0;
    }

    public void selectAll() {
        selectionAnchor = 0;
        cursor = buffer.length();
    }

    @Override public int preferredHeight(int availableWidth) { return 18; }
    @Override public boolean focusable() { return enabled; }
    @Override public boolean capturesKeyboard() { return focused && enabled; }
    @Override public void tick() { if (focused) cursorTick++; }

    @Override
    public void onFocusChanged(boolean focused) {
        super.onFocusChanged(focused);
        ModernTextInputBridge.setFocused(this, focused && enabled && visible);
    }

    @Override
    public AbstractModernWidget setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if (!enabled && focused) onFocusChanged(false);
        return this;
    }

    @Override
    public AbstractModernWidget setVisible(boolean visible) {
        super.setVisible(visible);
        if (!visible && focused) onFocusChanged(false);
        return this;
    }

    private String visualString() {
        if (!passwordMode) return buffer.toString();
        int count = buffer.codePointCount(0, buffer.length());
        return "•".repeat(count);
    }

    private int visualIndexOf(int rawIndex) {
        if (!passwordMode) return rawIndex;
        return buffer.codePointCount(0, Math.max(0, Math.min(rawIndex, buffer.length())));
    }

    private int rawIndexFromVisual(int visIndex) {
        if (!passwordMode) return Math.max(0, Math.min(visIndex, buffer.length()));
        int total = buffer.codePointCount(0, buffer.length());
        int clamped = Math.max(0, Math.min(visIndex, total));
        return buffer.offsetByCodePoints(0, clamped);
    }

    private boolean showClearButton() {
        return clearable && enabled && !buffer.isEmpty() && width >= 30;
    }

    private int textAreaWidth() {
        return Math.max(4, width - 8 - (showClearButton() ? 12 : 0));
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        this.lastFont = g.font();
        g.drawInsetBox(x, y, width, height, focused);

        int innerX = x + 4;
        int innerW = textAreaWidth();
        int ty = y + (height - g.font().lineHeight) / 2;

        String visual = visualString();
        boolean showPlaceholder = buffer.isEmpty() && !focused;

        if (showPlaceholder) {
            String ph = g.ellipsize(placeholder, innerW);
            g.drawText(ph, innerX, ty, g.palette().textSecondary());
        } else {
            int visCursor = visualIndexOf(cursor);
            int cursorPx = g.font().width(visual.substring(0, visCursor));
            ensureCursorVisible(cursorPx, innerW);

            g.clipped(innerX, y + 1, innerW, Math.max(1, height - 2), () -> {
                int drawX = innerX - scrollX;

                // 选区高亮底块
                if (focused && cursor != selectionAnchor) {
                    int s = visualIndexOf(Math.min(cursor, selectionAnchor));
                    int e = visualIndexOf(Math.max(cursor, selectionAnchor));
                    int sx = drawX + g.font().width(visual.substring(0, s));
                    int ex = drawX + g.font().width(visual.substring(0, e));
                    int selBg = AeroPalette.withAlpha(g.palette().accentColor(), 0x66);
                    g.raw().fill(sx, ty - 1, ex, ty + g.font().lineHeight, selBg);
                }

                g.drawText(visual, drawX, ty, enabled ? g.palette().textPrimary() : g.palette().textDisabled());

                if (focused) {
                    int cx = drawX + cursorPx;
                    ModernTextInputBridge.updateCursorArea(g, cx, ty, g.font().lineHeight);
                    if ((cursorTick / 10) % 2 == 0) {
                        int cursorColor = g.theme().isMaterialExpressive()
                                ? g.palette().accentColor()
                                : g.palette().glowColor();
                        g.raw().fill(cx, ty - 1, cx + 1, ty + g.font().lineHeight, cursorColor);
                    }
                }
            });
        }

        if (showClearButton()) {
            int cbx = x + width - 13;
            int cby = y + (height - 10) / 2;
            boolean hov = g.hovered(cbx, cby, 10, 10);
            int fg = hov ? g.palette().textPrimary() : g.palette().textSecondary();
            g.drawText("×", cbx + 2, y + (height - g.font().lineHeight) / 2, fg);
        }
    }

    private void ensureCursorVisible(int cursorPx, int innerW) {
        if (cursorPx - scrollX > innerW - 2) {
            scrollX = Math.max(0, cursorPx - innerW + 2);
        } else if (cursorPx - scrollX < 0) {
            scrollX = Math.max(0, cursorPx);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        if (!focused) onFocusChanged(true);
        cursorTick = 0;

        if (showClearButton() && mouseX >= x + width - 14) {
            clearText();
            return true;
        }

        long now = System.currentTimeMillis();
        if (now - lastClickMs < 280L) {
            selectAll();
            lastClickMs = 0L;
            return true;
        }
        lastClickMs = now;

        int relPx = (int) Math.round(mouseX - (x + 4) + scrollX);
        int newVisIdx = findVisualIndexAtPixel(relPx);
        cursor = rawIndexFromVisual(newVisIdx);
        selectionAnchor = cursor;
        return true;
    }

    @Override
    public void onInputCancelled() {
        if (focused) onFocusChanged(false);
    }

    private int findVisualIndexAtPixel(int relPx) {
        String visual = visualString();
        if (relPx <= 0 || visual.isEmpty()) return 0;
        if (lastFont == null) {
            int approx = relPx / 6;
            return Math.max(0, Math.min(visual.length(), approx));
        }
        int best = visual.length();
        for (int i = 0; i <= visual.length(); i++) {
            int w = lastFont.width(visual.substring(0, i));
            if (w >= relPx) {
                if (i > 0) {
                    int prevW = lastFont.width(visual.substring(0, i - 1));
                    best = (relPx - prevW < w - relPx) ? (i - 1) : i;
                } else {
                    best = 0;
                }
                break;
            }
        }
        return best;
    }

    private void clearText() {
        if (buffer.isEmpty()) return;
        buffer.setLength(0);
        cursor = 0;
        selectionAnchor = 0;
        scrollX = 0;
        notifyChanged();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!focused || !enabled) return false;
        boolean shift = ModernKeyCodes.isShiftDown(keyCode, scanCode, modifiers);
        cursorTick = 0;

        if (ModernKeyCodes.isSelectAll(keyCode, scanCode, modifiers)) {
            selectAll();
            return true;
        }
        if (ModernKeyCodes.isCopy(keyCode, scanCode, modifiers)) {
            if (!passwordMode && cursor != selectionAnchor) {
                writeClipboard(selectedText());
            }
            return true;
        }
        if (ModernKeyCodes.isCut(keyCode, scanCode, modifiers)) {
            if (!passwordMode && cursor != selectionAnchor) {
                writeClipboard(selectedText());
                deleteSelection();
                notifyChanged();
            }
            return true;
        }
        if (ModernKeyCodes.isPaste(keyCode, scanCode, modifiers)) {
            String pasted = readClipboard();
            if (pasted != null && !pasted.isEmpty()) {
                insertString(pasted.replace("\r", "").replace("\n", " "));
            }
            return true;
        }

        if (ModernKeyCodes.isLeft(keyCode, scanCode)) {
            moveCursorLeft(shift);
            return true;
        }
        if (ModernKeyCodes.isRight(keyCode, scanCode)) {
            moveCursorRight(shift);
            return true;
        }
        if (ModernKeyCodes.isHome(keyCode, scanCode)) {
            cursor = 0;
            if (!shift) selectionAnchor = cursor;
            return true;
        }
        if (ModernKeyCodes.isEnd(keyCode, scanCode)) {
            cursor = buffer.length();
            if (!shift) selectionAnchor = cursor;
            return true;
        }
        if (ModernKeyCodes.isBackspace(keyCode, scanCode)) {
            if (cursor != selectionAnchor) {
                deleteSelection();
                notifyChanged();
            } else if (cursor > 0) {
                int prev = Character.offsetByCodePoints(buffer, cursor, -1);
                buffer.delete(prev, cursor);
                cursor = prev;
                selectionAnchor = cursor;
                notifyChanged();
            }
            return true;
        }
        if (ModernKeyCodes.isDelete(keyCode, scanCode)) {
            if (cursor != selectionAnchor) {
                deleteSelection();
                notifyChanged();
            } else if (cursor < buffer.length()) {
                int next = Character.offsetByCodePoints(buffer, cursor, 1);
                buffer.delete(cursor, next);
                notifyChanged();
            }
            return true;
        }
        if (ModernKeyCodes.isEnter(keyCode, scanCode)) {
            if (onSubmit != null) onSubmit.accept(buffer.toString());
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        if (!focused || !enabled) return false;
        if (Character.isISOControl(codePoint)) return false;
        cursorTick = 0;
        insertString(new String(Character.toChars(codePoint)));
        return true;
    }

    private void moveCursorLeft(boolean keepSelection) {
        if (!keepSelection && cursor != selectionAnchor) {
            cursor = Math.min(cursor, selectionAnchor);
            selectionAnchor = cursor;
            return;
        }
        if (cursor > 0) {
            cursor = Character.offsetByCodePoints(buffer, cursor, -1);
        }
        if (!keepSelection) selectionAnchor = cursor;
    }

    private void moveCursorRight(boolean keepSelection) {
        if (!keepSelection && cursor != selectionAnchor) {
            cursor = Math.max(cursor, selectionAnchor);
            selectionAnchor = cursor;
            return;
        }
        if (cursor < buffer.length()) {
            cursor = Character.offsetByCodePoints(buffer, cursor, 1);
        }
        if (!keepSelection) selectionAnchor = cursor;
    }

    private void deleteSelection() {
        int s = Math.min(cursor, selectionAnchor);
        int e = Math.max(cursor, selectionAnchor);
        if (s != e) {
            buffer.delete(s, e);
            cursor = s;
            selectionAnchor = s;
        }
    }

    private void insertString(String incoming) {
        if (incoming == null || incoming.isEmpty()) return;
        deleteSelection();
        int currentCp = buffer.codePointCount(0, buffer.length());
        int remain = maxLength - currentCp;
        if (remain <= 0) return;
        StringBuilder filtered = new StringBuilder();
        int added = 0;
        for (int i = 0; i < incoming.length() && added < remain; ) {
            int cp = incoming.codePointAt(i);
            i += Character.charCount(cp);
            if (!Character.isISOControl(cp)) {
                filtered.appendCodePoint(cp);
                added++;
            }
        }
        if (filtered.isEmpty()) return;
        buffer.insert(cursor, filtered);
        cursor += filtered.length();
        selectionAnchor = cursor;
        notifyChanged();
    }

    private void notifyChanged() {
        if (onChanged != null) onChanged.accept(buffer.toString());
    }

    static String readClipboard() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.keyboardHandler != null) {
                String s = mc.keyboardHandler.getClipboard();
                return s == null ? "" : s;
            }
        } catch (Throwable ignored) {
        }
        return fallbackClipboard;
    }

    static void writeClipboard(String value) {
        String safe = value == null ? "" : value;
        fallbackClipboard = safe;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.keyboardHandler != null) {
                mc.keyboardHandler.setClipboard(safe);
            }
        } catch (Throwable ignored) {
        }
    }
}

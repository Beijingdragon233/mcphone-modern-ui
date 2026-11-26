package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.widget.ModernWidget;
import com.mcphone.modernui.api.input.ModernKeyCodes;
import com.mcphone.modernui.api.input.ModernTextInputBridge;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;
import net.minecraft.client.gui.Font;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 现代化多行文本输入框（TextArea）。
 *
 * <p>支持自动按宽度折行与显式换行（Enter）、光标上下左右移动、选区与 Ctrl+A/C/X/V 剪贴板、
 * 内部滚轮纵向滚动与右下角实时字数统计角标，适合笔记、评论、聊天、配置编辑。</p>
 */
public class AeroTextArea extends AbstractModernWidget {

    private final String placeholder;
    private final StringBuilder buffer = new StringBuilder();
    private int maxLength = 300;
    private int fixedHeight = 54;
    private boolean showCounter = true;
    private Consumer<String> onChanged;

    private int cursor;
    private int selectionAnchor;
    private int scrollLine;
    private int cursorTick;

    private record VisualLine(int start, int end, String text) {}

    public AeroTextArea(String placeholder) {
        this.placeholder = placeholder == null ? "" : placeholder;
    }

    public AeroTextArea maxLength(int maxLength) {
        this.maxLength = Math.max(1, maxLength);
        return this;
    }

    public AeroTextArea height(int height) {
        this.fixedHeight = Math.max(32, height);
        return this;
    }

    public AeroTextArea showCounter(boolean showCounter) {
        this.showCounter = showCounter;
        return this;
    }

    public AeroTextArea onChanged(Consumer<String> onChanged) {
        this.onChanged = onChanged;
        return this;
    }

    public String text() { return buffer.toString(); }

    public int cursorPosition() { return cursor; }

    public String selectedText() {
        int s = Math.min(cursor, selectionAnchor);
        int e = Math.max(cursor, selectionAnchor);
        return s == e ? "" : buffer.substring(s, e);
    }

    public void setText(String text) {
        buffer.setLength(0);
        if (text != null) {
            String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
            int limit = Math.min(normalized.length(), maxLength);
            buffer.append(normalized, 0, limit);
        }
        cursor = buffer.length();
        selectionAnchor = cursor;
        scrollLine = 0;
    }

    public void selectAll() {
        selectionAnchor = 0;
        cursor = buffer.length();
    }

    @Override public int preferredHeight(int availableWidth) { return fixedHeight; }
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

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        g.drawInsetBox(x, y, width, height, focused);

        AeroPalette p = g.palette();
        Font font = g.font();
        int lineH = font.lineHeight + 2;
        int innerX = x + 5;
        int innerY = y + 4;
        int innerW = Math.max(8, width - 10);
        int counterReserve = showCounter ? (font.lineHeight + 2) : 2;
        int innerH = Math.max(lineH, height - 6 - counterReserve);
        int visibleLines = Math.max(1, innerH / lineH);

        if (buffer.isEmpty() && !focused) {
            g.drawText(g.ellipsize(placeholder, innerW), innerX, innerY, p.textSecondary());
        } else {
            List<VisualLine> lines = wrapLines(font, innerW);
            int cursorLine = findLineForOffset(lines, cursor);
            if (cursorLine < scrollLine) scrollLine = cursorLine;
            if (cursorLine >= scrollLine + visibleLines) scrollLine = cursorLine - visibleLines + 1;
            int maxScrollLine = Math.max(0, lines.size() - visibleLines);
            scrollLine = Math.max(0, Math.min(maxScrollLine, scrollLine));

            int selStart = Math.min(cursor, selectionAnchor);
            int selEnd = Math.max(cursor, selectionAnchor);

            g.clipped(innerX, innerY - 1, innerW, innerH + 2, () -> {
                for (int i = scrollLine; i < Math.min(lines.size(), scrollLine + visibleLines); i++) {
                    VisualLine line = lines.get(i);
                    int ly = innerY + (i - scrollLine) * lineH;

                    if (focused && selStart != selEnd) {
                        int ls = Math.max(selStart, line.start());
                        int le = Math.min(selEnd, line.end());
                        if (le > ls) {
                            int sx = innerX + font.width(line.text().substring(0, ls - line.start()));
                            int ex = innerX + font.width(line.text().substring(0, le - line.start()));
                            g.raw().fill(sx, ly - 1, ex, ly + font.lineHeight,
                                    AeroPalette.withAlpha(p.accentColor(), 0x66));
                        }
                    }

                    g.drawText(line.text(), innerX, ly, enabled ? p.textPrimary() : p.textDisabled());

                    if (focused && i == cursorLine) {
                        int col = Math.max(0, Math.min(line.text().length(), cursor - line.start()));
                        int cx = innerX + font.width(line.text().substring(0, col));
                        ModernTextInputBridge.updateCursorArea(g, cx, ly, font.lineHeight);
                        if ((cursorTick / 10) % 2 == 0) {
                            int cursorColor = g.theme().isMaterialExpressive() ? p.accentColor() : p.glowColor();
                            g.raw().fill(cx, ly - 1, cx + 1, ly + font.lineHeight, cursorColor);
                        }
                    }
                }
            });
        }

        if (showCounter) {
            int count = buffer.codePointCount(0, buffer.length());
            String counter = count + "/" + maxLength;
            int cw = font.width(counter);
            int counterColor = count >= maxLength ? 0xFFE57373 : p.textSecondary();
            g.drawText(counter, x + width - cw - 5, y + height - font.lineHeight - 3, counterColor);
        }
    }

    private List<VisualLine> wrapLines(Font font, int maxWidth) {
        List<VisualLine> out = new ArrayList<>();
        String full = buffer.toString();
        if (full.isEmpty()) {
            out.add(new VisualLine(0, 0, ""));
            return out;
        }
        int pos = 0;
        int len = full.length();
        while (pos <= len) {
            int nl = full.indexOf('\n', pos);
            int paraEnd = nl == -1 ? len : nl;
            if (paraEnd == pos) {
                out.add(new VisualLine(pos, pos, ""));
            } else {
                int segStart = pos;
                while (segStart < paraEnd) {
                    String rest = full.substring(segStart, paraEnd);
                    String chunk = font != null ? font.plainSubstrByWidth(rest, maxWidth) : rest;
                    if (chunk.isEmpty()) {
                        chunk = rest.substring(0, 1);
                    }
                    int segEnd = segStart + chunk.length();
                    out.add(new VisualLine(segStart, segEnd, chunk));
                    segStart = segEnd;
                }
            }
            if (nl == -1) break;
            pos = nl + 1;
        }
        return out;
    }

    private static int findLineForOffset(List<VisualLine> lines, int offset) {
        for (int i = 0; i < lines.size(); i++) {
            VisualLine line = lines.get(i);
            if (offset >= line.start() && offset <= line.end()) {
                // 若恰好位于自动折行交界，优先落在前一行末尾或后一行开头
                return i;
            }
        }
        return Math.max(0, lines.size() - 1);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || button != ModernWidget.BUTTON_LEFT || !contains(mouseX, mouseY)) return false;
        if (!focused) onFocusChanged(true);
        cursorTick = 0;
        cursor = buffer.length();
        selectionAnchor = cursor;
        return true;
    }

    @Override
    public void onInputCancelled() {
        if (focused) onFocusChanged(false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!contains(mouseX, mouseY)) return false;
        scrollLine = Math.max(0, scrollLine - (int) Math.signum(scrollY));
        return true;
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
            if (cursor != selectionAnchor) AeroTextField.writeClipboard(selectedText());
            return true;
        }
        if (ModernKeyCodes.isCut(keyCode, scanCode, modifiers)) {
            if (cursor != selectionAnchor) {
                AeroTextField.writeClipboard(selectedText());
                deleteSelection();
                notifyChanged();
            }
            return true;
        }
        if (ModernKeyCodes.isPaste(keyCode, scanCode, modifiers)) {
            String pasted = AeroTextField.readClipboard();
            if (pasted != null && !pasted.isEmpty()) {
                insertString(pasted.replace("\r\n", "\n").replace("\r", "\n"));
            }
            return true;
        }

        if (ModernKeyCodes.isLeft(keyCode, scanCode)) {
            if (!shift && cursor != selectionAnchor) {
                cursor = Math.min(cursor, selectionAnchor);
            } else if (cursor > 0) {
                cursor = Character.offsetByCodePoints(buffer, cursor, -1);
            }
            if (!shift) selectionAnchor = cursor;
            return true;
        }
        if (ModernKeyCodes.isRight(keyCode, scanCode)) {
            if (!shift && cursor != selectionAnchor) {
                cursor = Math.max(cursor, selectionAnchor);
            } else if (cursor < buffer.length()) {
                cursor = Character.offsetByCodePoints(buffer, cursor, 1);
            }
            if (!shift) selectionAnchor = cursor;
            return true;
        }
        if (ModernKeyCodes.isUp(keyCode, scanCode) || ModernKeyCodes.isDown(keyCode, scanCode)) {
            moveVertical(ModernKeyCodes.isUp(keyCode, scanCode) ? -1 : 1, shift);
            return true;
        }
        if (ModernKeyCodes.isHome(keyCode, scanCode)) {
            int nl = buffer.lastIndexOf("\n", Math.max(0, cursor - 1));
            cursor = nl == -1 ? 0 : nl + 1;
            if (!shift) selectionAnchor = cursor;
            return true;
        }
        if (ModernKeyCodes.isEnd(keyCode, scanCode)) {
            int nl = buffer.indexOf("\n", cursor);
            cursor = nl == -1 ? buffer.length() : nl;
            if (!shift) selectionAnchor = cursor;
            return true;
        }
        if (ModernKeyCodes.isEnter(keyCode, scanCode)) {
            insertString("\n");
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
        return false;
    }

    private void moveVertical(int deltaLine, boolean keepSelection) {
        String s = buffer.toString();
        int curStart = s.lastIndexOf('\n', Math.max(0, cursor - 1)) + 1;
        int col = cursor - curStart;
        if (deltaLine < 0) {
            if (curStart == 0) {
                cursor = 0;
            } else {
                int prevEnd = curStart - 1;
                int prevStart = s.lastIndexOf('\n', Math.max(0, prevEnd - 1)) + 1;
                cursor = Math.min(prevEnd, prevStart + col);
            }
        } else {
            int nextNl = s.indexOf('\n', cursor);
            if (nextNl == -1) {
                cursor = buffer.length();
            } else {
                int nextStart = nextNl + 1;
                int nextEnd = s.indexOf('\n', nextStart);
                if (nextEnd == -1) nextEnd = buffer.length();
                cursor = Math.min(nextEnd, nextStart + col);
            }
        }
        if (!keepSelection) selectionAnchor = cursor;
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        if (!focused || !enabled) return false;
        if (Character.isISOControl(codePoint)) return false;
        cursorTick = 0;
        insertString(new String(Character.toChars(codePoint)));
        return true;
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
            if (cp == '\n' || !Character.isISOControl(cp)) {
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
}

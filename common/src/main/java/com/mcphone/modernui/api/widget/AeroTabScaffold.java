package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.component.AeroBottomNavBar;
import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.SmoothValue;
import com.mcphone.modernui.api.motion.SpringValue;
import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 响应式多 Tab 导航脚手架容器：
 * <ul>
 *   <li>手机竖屏：底部 {@link AeroBottomNavBar} + 上方内容区</li>
 *   <li>平板横屏（启用 {@link #adaptiveRail(boolean)} 时）：自动切换为 Material 3 左侧竖向导航轨（Navigation Rail）
 *       + 右侧全高工作区，释放完整纵向空间</li>
 * </ul>
 */
public class AeroTabScaffold extends AbstractModernWidget {

    private static final int RAIL_ITEM_H = 22;

    private final AeroBottomNavBar navBar = new AeroBottomNavBar();
    private final List<ModernWidget> pages = new ArrayList<>();
    private final SmoothValue railIndicator = new SmoothValue(0f, 16f);
    private final SpringValue tabSlide = SpringValue.snappy(0f);
    private int lastSelectedIndex;
    private int gap = 4;
    private boolean adaptiveRail;
    private int railWidth = 42;
    private boolean usingRail;

    public AeroTabScaffold() {
        navBar.onSelect(idx -> {
            if (idx != lastSelectedIndex && ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()) {
                float dir = idx > lastSelectedIndex ? 1f : -1f;
                tabSlide.snap(dir * Math.min(28f, Math.max(12f, width * 0.16f)));
                tabSlide.setTarget(0f);
            } else {
                tabSlide.snap(0f);
            }
            lastSelectedIndex = idx;
            railIndicator.setTarget(idx);
            for (int i = 0; i < pages.size(); i++) {
                if (i != idx) pages.get(i).onInputCancelled();
            }
            relayoutChildren();
        });
    }

    public AeroTabScaffold addTab(String id, String icon, String label, ModernWidget pageContent) {
        Objects.requireNonNull(pageContent, "pageContent");
        navBar.addTab(id, icon, label);
        pages.add(pageContent);
        return this;
    }

    public AeroTabScaffold gap(int gap) {
        this.gap = Math.max(0, gap);
        return this;
    }

    /** 启用平板横屏自适应左侧 Navigation Rail（默认关闭以保持完全向后兼容）。 */
    public AeroTabScaffold adaptiveRail(boolean adaptiveRail) {
        this.adaptiveRail = adaptiveRail;
        return this;
    }

    public AeroTabScaffold railWidth(int railWidth) {
        this.railWidth = Math.max(32, railWidth);
        return this;
    }

    public boolean isUsingRail() {
        return usingRail;
    }

    public AeroBottomNavBar navBar() { return navBar; }

    public int selectedIndex() { return navBar.selectedIndex(); }

    public void selectTab(int index) {
        navBar.select(index, true);
        railIndicator.setTarget(navBar.selectedIndex());
    }

    public ModernWidget activePage() {
        int idx = navBar.selectedIndex();
        return (idx >= 0 && idx < pages.size()) ? pages.get(idx) : null;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        ModernWidget active = activePage();
        int bodyH = active != null ? active.preferredHeight(availableWidth) : 0;
        if (usingRail) return bodyH;
        return bodyH + gap + navBar.preferredHeight(availableWidth);
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        this.usingRail = adaptiveRail && AeroResponsiveLayout.isTablet(width, height) && navBar.tabCount() > 0;
        relayoutChildren();
    }

    private void relayoutChildren() {
        ModernWidget active = activePage();
        if (usingRail) {
            int rw = Math.min(railWidth, Math.max(32, width / 5));
            int bodyX = x + rw + gap;
            int bodyW = Math.max(0, width - rw - gap);
            if (active != null) {
                active.layout(bodyX, y, bodyW, height);
            }
            return;
        }
        int navH = navBar.preferredHeight(width);
        int bodyH = Math.max(0, height - navH - gap);
        if (active != null) {
            active.layout(x, y, width, bodyH);
        }
        navBar.layout(x, y + height - navH, width, navH);
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        if (usingRail) {
            renderNavRail(g);
        }
        ModernWidget active = activePage();
        if (active != null && active.visible()) {
            float slideX = tabSlide.update(g.deltaSeconds());
            if (Math.abs(slideX) > 0.25f) {
                int bodyX = usingRail ? x + Math.min(railWidth, Math.max(32, width / 5)) + gap : x;
                int bodyW = usingRail ? Math.max(0, width - (bodyX - x)) : width;
                int bodyH = usingRail ? height : Math.max(0, height - navBar.preferredHeight(width) - gap);
                g.clipped(bodyX, y, bodyW, bodyH, () ->
                        g.withTransform(slideX, 0f, bodyX + bodyW * 0.5f, y + bodyH * 0.5f, 1f, () ->
                                active.render(g)));
            } else {
                active.render(g);
            }
        }
        if (!usingRail) {
            navBar.render(g);
        }
    }

    private void renderNavRail(AeroGraphics g) {
        int count = navBar.tabCount();
        if (count <= 0) return;
        int rw = Math.min(railWidth, Math.max(32, width / 5));
        float pos = railIndicator.update(g.deltaSeconds());
        AeroPalette p = g.palette();

        int radius = g.theme().isMaterialExpressive() ? Math.min(10, g.theme().cornerRadius() + 1) : 3;
        int railBg = p.isLightTheme() ? 0xE6EEF2FA : 0xE6141A24;
        g.drawGlassPanel(x, y, rw, height, radius, railBg);

        int pad = 3;
        int itemGap = 3;
        int itemW = Math.max(12, rw - pad * 2);
        int startY = y + 6;
        int stride = RAIL_ITEM_H + itemGap;

        // 平滑竖向滑动胶囊指示器
        int indY = startY + Math.round(pos * stride);
        int indBg = g.theme().isMaterialExpressive()
                ? AeroPalette.withAlpha(p.accentColor(), p.isLightTheme() ? 0x3A : 0x44)
                : AeroPalette.withAlpha(p.glowColor(), 0x70);
        g.fillRounded(x + pad, indY, itemW, RAIL_ITEM_H,
                g.theme().isMaterialExpressive() ? RAIL_ITEM_H / 2 : 2, indBg);

        int selected = navBar.selectedIndex();
        for (int i = 0; i < count; i++) {
            AeroBottomNavBar.TabItem tab = navBar.tabAt(i);
            if (tab == null) continue;
            int iy = startY + i * stride;
            boolean active = (i == selected);
            boolean hov = g.hovered(x + pad, iy, itemW, RAIL_ITEM_H);
            int color = active ? p.accentColor() : (hov ? p.textPrimary() : p.textSecondary());

            String label = g.ellipsize(tab.label(), Math.max(8, itemW - 4));
            int lw = g.font().width(label);
            g.drawText(label, x + pad + (itemW - lw) / 2, iy + (RAIL_ITEM_H - g.font().lineHeight) / 2, color);
        }
    }

    @Override
    public void tick() {
        ModernWidget active = activePage();
        if (active != null) active.tick();
        navBar.tick();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled) return false;
        if (usingRail) {
            int rw = Math.min(railWidth, Math.max(32, width / 5));
            if (mouseX >= x && mouseX < x + rw && mouseY >= y && mouseY < y + height) {
                if (button == ModernWidget.BUTTON_LEFT) {
                    int startY = y + 6;
                    int stride = RAIL_ITEM_H + 3;
                    int idx = (int) Math.floor((mouseY - startY) / stride);
                    if (idx >= 0 && idx < navBar.tabCount() && mouseY >= startY) {
                        selectTab(idx);
                        ModernWidget active = activePage();
                        if (active != null) active.onFocusChanged(false);
                    }
                }
                return true;
            }
            ModernWidget active = activePage();
            return active != null && active.mouseClicked(mouseX, mouseY, button);
        }

        if (navBar.contains(mouseX, mouseY) && navBar.mouseClicked(mouseX, mouseY, button)) {
            ModernWidget active = activePage();
            if (active != null) active.onFocusChanged(false);
            return true;
        }
        ModernWidget active = activePage();
        return active != null && active.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) {
        ModernWidget active = activePage();
        return active != null && active.mouseDragged(mouseX, mouseY, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        ModernWidget active = activePage();
        return active != null && active.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        ModernWidget active = activePage();
        return active != null && active.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        ModernWidget active = activePage();
        return active != null && active.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(int codePoint, int modifiers) {
        ModernWidget active = activePage();
        return active != null && active.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean focusable() {
        ModernWidget active = activePage();
        return enabled && active != null && active.focusable();
    }

    @Override
    public boolean capturesKeyboard() {
        ModernWidget active = activePage();
        return active != null && active.capturesKeyboard();
    }

    @Override
    public void onFocusChanged(boolean focused) {
        super.onFocusChanged(focused);
        if (!focused) {
            ModernWidget active = activePage();
            if (active != null) active.onFocusChanged(false);
        }
    }

    @Override
    public void onInputCancelled() {
        for (ModernWidget page : pages) page.onInputCancelled();
        navBar.onInputCancelled();
    }
}

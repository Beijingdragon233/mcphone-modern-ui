package com.mcphone.modernui.api.widget;

import com.mcphone.modernui.api.component.AeroBottomNavBar;
import com.mcphone.modernui.api.render.AeroGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 底部导航脚手架容器：将顶部内容区与底部的 {@link AeroBottomNavBar} 自动组合。
 *
 * <p>下游附属只需调用 {@link #addTab(String, String, String, ModernWidget)} 即可快速搭建多 Tab 手机应用。</p>
 */
public class AeroTabScaffold extends AbstractModernWidget {

    private final AeroBottomNavBar navBar = new AeroBottomNavBar();
    private final List<ModernWidget> pages = new ArrayList<>();
    private int gap = 4;

    public AeroTabScaffold() {
        navBar.onSelect(idx -> {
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

    public AeroBottomNavBar navBar() { return navBar; }

    public int selectedIndex() { return navBar.selectedIndex(); }

    public void selectTab(int index) {
        navBar.select(index, true);
    }

    public ModernWidget activePage() {
        int idx = navBar.selectedIndex();
        return (idx >= 0 && idx < pages.size()) ? pages.get(idx) : null;
    }

    @Override
    public int preferredHeight(int availableWidth) {
        ModernWidget active = activePage();
        int bodyH = active != null ? active.preferredHeight(availableWidth) : 0;
        return bodyH + gap + navBar.preferredHeight(availableWidth);
    }

    @Override
    public void layout(int x, int y, int width, int height) {
        super.layout(x, y, width, height);
        relayoutChildren();
    }

    private void relayoutChildren() {
        int navH = navBar.preferredHeight(width);
        int bodyH = Math.max(0, height - navH - gap);
        ModernWidget active = activePage();
        if (active != null) {
            active.layout(x, y, width, bodyH);
        }
        navBar.layout(x, y + height - navH, width, navH);
    }

    @Override
    public void render(AeroGraphics g) {
        if (!visible) return;
        ModernWidget active = activePage();
        if (active != null && active.visible()) {
            active.render(g);
        }
        navBar.render(g);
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

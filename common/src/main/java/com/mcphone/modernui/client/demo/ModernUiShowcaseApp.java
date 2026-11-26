package com.mcphone.modernui.client.demo;

import com.mcphone.modernui.ModernUiMod;
import com.mcphone.modernui.api.i18n.ModernI18n;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.theme.ModernUiTheme;
import com.mcphone.modernui.api.theme.ModernUiThemeRegistry;
import com.mcphone.modernui.client.render.HdSurfaceRenderer;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.november.mcphone.api.client.app.IPhoneApp;
import com.november.mcphone.api.client.ui.IPhonePage;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * 注册到 MCphone 的「现代化UI」主题与组件演示 App。
 *
 * <p>使用程序化 Material You 自适应圆角图标，随当前激活主题动态变色。</p>
 */
public final class ModernUiShowcaseApp implements IPhoneApp {

    private static final Identifier ID = ModernUiPlatform.id(ModernUiMod.MODID, "showcase");

    @Override
    public Identifier getId() {
        return ID;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("app.mcphonemodernui.showcase");
    }

    @Override
    public Identifier getIconTexture() {
        return null;
    }

    @Override
    public void renderIcon(GuiGraphicsExtractor g, int x, int y, int size, float partialTick) {
        ModernUiTheme theme = ModernUiThemeRegistry.active();
        AeroPalette p = theme.palette();

        if (theme.isMaterialExpressive()) {
            // Material You 自适应圆角方砖图标
            int bg = p.glowColor();
            int fg = p.accentColor();
            int r = Math.max(3, size / 4);
            fillRoundedIcon(g, x, y, size, size, r, bg);
            // 居中莫奈几何四叶/双胶囊徽标
            int pad = Math.max(3, size / 4);
            int inner = size - pad * 2;
            int barH = Math.max(2, inner / 3);
            fillRoundedIcon(g, x + pad, y + pad, inner, barH, barH / 2, fg);
            int halfW = Math.max(2, (inner - 2) / 2);
            int botY = y + pad + barH + 2;
            int botH = Math.max(2, inner - barH - 2);
            fillRoundedIcon(g, x + pad, botY, halfW, botH, Math.min(2, botH / 2), fg);
            fillRoundedIcon(g, x + pad + halfW + 2, botY, inner - halfW - 2, botH, Math.min(2, botH / 2),
                    AeroPalette.withAlpha(AeroPalette.contrastText(bg), 0xCC));
            return;
        }

        // 怀旧 Win7 毛玻璃方砖图标
        g.fill(x + 1, y + 1, x + size - 1, y + size - 1, AeroPalette.withAlpha(p.accentColor(), 0xD8));
        int half = Math.max(2, size / 2);
        g.fillGradient(x + 1, y + 1, x + size - 1, y + half, 0x88FFFFFF, 0x1EFFFFFF);
        g.fill(x + 1, y, x + size - 1, y + 1, p.borderOuter());
        g.fill(x + 1, y + size - 1, x + size - 1, y + size, p.borderOuter());
        g.fill(x, y + 1, x + 1, y + size - 1, p.borderOuter());
        g.fill(x + size - 1, y + 1, x + size, y + size - 1, p.borderOuter());
        g.fill(x + 2, y + 1, x + size - 2, y + 2, 0xAAFFFFFF);
        int pad = Math.max(3, size / 4);
        int inner = size - pad * 2;
        int cell = Math.max(2, (inner - 2) / 2);
        int cx = x + pad;
        int cy = y + pad;
        g.fill(cx, cy, cx + cell, cy + cell, 0xE8FFFFFF);
        g.fill(cx + cell + 2, cy, cx + cell * 2 + 2, cy + cell, 0xD0C8F2FF);
        g.fill(cx, cy + cell + 2, cx + cell, cy + cell * 2 + 2, 0xD0C8F2FF);
        g.fill(cx + cell + 2, cy + cell + 2, cx + cell * 2 + 2, cy + cell * 2 + 2, 0xB898E4FF);
    }

    private static void fillRoundedIcon(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int color) {
        if (HdSurfaceRenderer.fillRounded(g, x, y, w, h, radius, color)) {
            return;
        }
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + w, y + h - r, color);
        }
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = Math.max(0, (int) Math.floor(r - Math.sqrt(Math.max(0.0, r * r - dy * dy))));
            int left = x + inset;
            int right = x + w - inset;
            if (right > left) {
                g.fill(left, y + i, right, y + i + 1, color);
                int by = y + h - 1 - i;
                if (by != y + i) g.fill(left, by, right, by + 1, color);
            }
        }
    }

    @Override
    public IPhonePage openPage() {
        return new ModernUiShowcasePage();
    }

    @Override
    public void onPress() {
        // Handled by openPage().
    }

    @Override
    public String getVersion() {
        return "0.1.0";
    }

    @Override
    public String getAuthor() {
        return "Beijingdragon233";
    }

    @Override
    public String getDescription() {
        return ModernI18n.tr("mcphonemodernui.app.description", "Material 3 Expressive 现代化 UI 前置库与全局主题中心。");
    }
}

package com.mcphone.modernui.api.component;

import com.mcphone.modernui.api.render.AeroGraphics;
import com.mcphone.modernui.api.theme.AeroPalette;
import com.mcphone.modernui.api.widget.AbstractModernWidget;
import com.november.mcphone.api.client.ui.IPhonePage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * 高清图片 / 圆形头像 / Minecraft 物品图标组件。
 *
 * <p>支持三种零样板模式：</p>
 * <ul>
 *   <li>{@link #ofTexture(Identifier, int, int)} — 渲染任意纹理或高清动态图片</li>
 *   <li>{@link #ofItem(ItemStack)} — 居中渲染 Minecraft 物品图标及数量/耐久装饰</li>
 *   <li>{@link #ofAvatar(String, int)} — Material 3 风格圆形首字母头像</li>
 * </ul>
 */
public class AeroImage extends AbstractModernWidget {

    public enum Shape { ROUNDED, CIRCLE, SQUARE }

    private Identifier texture;
    private int texWidth = 256;
    private int texHeight = 256;
    private ItemStack itemStack;
    private boolean showItemDecorations = true;
    private String avatarInitials;
    private int tintColor = 0xFFFFFFFF;
    private int backgroundColor;
    private Shape shape = Shape.ROUNDED;
    private int cornerRadius = 6;
    private int preferredSize = 24;
    private Runnable onClick;

    public static AeroImage ofTexture(Identifier texture, int texWidth, int texHeight) {
        AeroImage img = new AeroImage();
        img.texture = texture;
        img.texWidth = Math.max(1, texWidth);
        img.texHeight = Math.max(1, texHeight);
        return img;
    }

    public static AeroImage ofItem(ItemStack stack) {
        AeroImage img = new AeroImage();
        img.itemStack = stack;
        img.preferredSize = 24;
        return img;
    }

    public static AeroImage ofAvatar(String initials, int accentBgArgb) {
        AeroImage img = new AeroImage();
        img.avatarInitials = initials == null ? "?" : initials;
        img.backgroundColor = accentBgArgb;
        img.shape = Shape.CIRCLE;
        img.preferredSize = 24;
        return img;
    }

    public AeroImage size(int size) {
        this.preferredSize = Math.max(12, size);
        return this;
    }

    public AeroImage shape(Shape shape) {
        this.shape = shape == null ? Shape.ROUNDED : shape;
        return this;
    }

    public AeroImage radius(int radius) {
        this.cornerRadius = Math.max(0, radius);
        return this;
    }

    public AeroImage background(int argb) {
        this.backgroundColor = argb;
        return this;
    }

    public AeroImage tint(int argb) {
        this.tintColor = argb;
        return this;
    }

    public AeroImage itemDecorations(boolean show) {
        this.showItemDecorations = show;
        return this;
    }

    public AeroImage onClick(Runnable onClick) {
        this.onClick = onClick;
        return this;
    }

    @Override public int preferredHeight(int availableWidth) { return preferredSize; }

    @Override
    public void render(AeroGraphics g) {
        if (!visible || width <= 0 || height <= 0) return;
        AeroPalette p = g.palette();
        int boxW = Math.min(width, preferredSize);
        int boxH = Math.min(height, preferredSize);
        int bx = x + (width - boxW) / 2;
        int by = y + (height - boxH) / 2;
        int r = switch (shape) {
            case CIRCLE -> Math.min(boxW, boxH) / 2;
            case ROUNDED -> Math.min(cornerRadius, Math.min(boxW, boxH) / 2);
            case SQUARE -> 0;
        };

        int bg = backgroundColor != 0 ? backgroundColor : p.insetBackground();
        if (shape == Shape.CIRCLE) {
            int d = Math.min(boxW, boxH);
            g.fillCircle(bx + (boxW - d) / 2, by + (boxH - d) / 2, d, bg);
        } else {
            g.fillRounded(bx, by, boxW, boxH, r, bg);
        }

        if (texture != null) {
            int pad = shape == Shape.SQUARE ? 0 : 1;
            int iw = Math.max(1, boxW - pad * 2);
            int ih = Math.max(1, boxH - pad * 2);
            g.raw().blit(RenderPipelines.GUI_TEXTURED, texture,
                    bx + pad, by + pad, 0f, 0f, iw, ih, texWidth, texHeight, texWidth, texHeight, tintColor);
        } else if (itemStack != null && !itemStack.isEmpty()) {
            int ix = bx + (boxW - 16) / 2;
            int iy = by + (boxH - 16) / 2;
            g.raw().item(itemStack, ix, iy);
            if (showItemDecorations) {
                g.raw().itemDecorations(g.font(), itemStack, ix, iy);
            }
        } else if (avatarInitials != null && !avatarInitials.isEmpty()) {
            int fg = AeroPalette.contrastText(bg);
            String clipped = g.ellipsize(avatarInitials, Math.max(6, boxW - 4));
            int tw = g.font().width(clipped);
            g.drawText(clipped, bx + (boxW - tw) / 2, by + (boxH - g.font().lineHeight) / 2, fg);
        }

        if (shape != Shape.SQUARE) {
            g.drawRoundedOutline(bx, by, boxW, boxH, r, AeroPalette.scaleAlpha(p.borderOuter(), 0.75f));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!visible || !enabled || onClick == null || button != IPhonePage.BUTTON_LEFT || !contains(mouseX, mouseY)) {
            return false;
        }
        onClick.run();
        return true;
    }
}

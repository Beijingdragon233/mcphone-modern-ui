package com.mcphone.modernui.platform;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * Minecraft 1.21.1 平台兼容实现（GuiGraphics、ResourceLocation、DynamicTexture(NativeImage) 线性过滤）。
 */
public final class ModernUiPlatform {

    private ModernUiPlatform() {}

    public static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }

    public static void drawText(GuiGraphics g, Font font, String text, int x, int y, int color) {
        if (text == null || text.isEmpty()) return;
        g.drawString(font, text, x, y, color, false);
    }

    public static void drawItem(GuiGraphics g, Font font, ItemStack stack, int x, int y, boolean decorations) {
        if (stack == null || stack.isEmpty()) return;
        g.renderItem(stack, x, y);
        if (decorations) {
            g.renderItemDecorations(font, stack, x, y);
        }
    }

    public static void blitTinted(GuiGraphics g, ResourceLocation texture,
                                  int x, int y, float u, float v, int w, int h,
                                  int regionW, int regionH, int texW, int texH, int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float gr = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        RenderSystem.enableBlend();
        g.setColor(r, gr, b, a);
        g.blit(texture, x, y, w, h, u, v, regionW, regionH, texW, texH);
        g.setColor(1f, 1f, 1f, 1f);
    }

    public static void setNativePixelArgb(NativeImage image, int x, int y, int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >>> 16) & 0xFF;
        int gr = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        image.setPixelRGBA(x, y, (a << 24) | (b << 16) | (gr << 8) | r);
    }

    public static void registerLinearTexture(Minecraft mc, ResourceLocation id, NativeImage image) {
        TextureRegistrar.register(mc, id, image);
    }

    /** 释放动态注册的线性纹理；旧版 DynamicTexture 由 TextureManager.release 负责关闭。 */
    public static void releaseTexture(Minecraft mc, ResourceLocation id) {
        if (mc == null || id == null) return;
        mc.getTextureManager().release(id);
    }

    public static Screen currentScreen(Minecraft mc) {
        return mc == null ? null : mc.screen;
    }

    public static boolean triggerBackdropBlur(GuiGraphics g) {
        return false;
    }

    public static void setTextInputFocused(Object owner, boolean focused) {
    }

    public static void updateTextInputArea(GuiGraphics g, int caretX, int caretY, int caretHeight) {
    }

    public static int toPageMouseButton(int nativeButton) {
        return nativeButton;
    }

    public static void pushTransform(GuiGraphics g, float tx, float ty,
                                     float pivotX, float pivotY, float scaleX, float scaleY) {
        if (g == null) return;
        var pose = g.pose();
        pose.pushPose();
        if (tx != 0f || ty != 0f) {
            pose.translate(tx, ty, 0f);
        }
        if (scaleX != 1f || scaleY != 1f) {
            pose.translate(pivotX, pivotY, 0f);
            pose.scale(scaleX, scaleY, 1f);
            pose.translate(-pivotX, -pivotY, 0f);
        }
    }

    public static void popTransform(GuiGraphics g) {
        if (g == null) return;
        g.pose().popPose();
    }

    public static void withTransform(GuiGraphics g, float tx, float ty,
                                     float pivotX, float pivotY, float scaleX, float scaleY, Runnable body) {
        if (body == null) return;
        if (g == null || (Math.abs(tx) < 0.01f && Math.abs(ty) < 0.01f
                && Math.abs(scaleX - 1f) < 0.001f && Math.abs(scaleY - 1f) < 0.001f)) {
            body.run();
            return;
        }
        pushTransform(g, tx, ty, pivotX, pivotY, scaleX, scaleY);
        try {
            body.run();
        } finally {
            popTransform(g);
        }
    }

    private static final class TextureRegistrar {
        static void register(Minecraft mc, ResourceLocation id, NativeImage image) {
            DynamicTexture tex = new DynamicTexture(image);
            tex.setFilter(true, false);
            mc.getTextureManager().register(id, tex);
        }
    }
}

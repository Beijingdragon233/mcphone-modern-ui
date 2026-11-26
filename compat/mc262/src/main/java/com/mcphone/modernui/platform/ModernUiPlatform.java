package com.mcphone.modernui.platform;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.november.mcphone.platform.client.port.PhoneGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Minecraft 26.2 平台兼容实现（PhoneGraphics 包装 GuiGraphicsExtractor、mc.gui.screen()、GPU 背景模糊）。
 */
public final class ModernUiPlatform {

    private ModernUiPlatform() {}

    public static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static void drawText(PhoneGraphics g, Font font, String text, int x, int y, int color) {
        if (text == null || text.isEmpty()) return;
        g.drawString(font, text, x, y, color, false);
    }

    public static void drawItem(PhoneGraphics g, Font font, ItemStack stack, int x, int y, boolean decorations) {
        if (stack == null || stack.isEmpty()) return;
        g.nativeGraphics().item(stack, x, y);
        if (decorations) {
            g.nativeGraphics().itemDecorations(font, stack, x, y);
        }
    }

    public static void blitTinted(PhoneGraphics g, Identifier texture,
                                  int x, int y, float u, float v, int w, int h,
                                  int regionW, int regionH, int texW, int texH, int argb) {
        g.nativeGraphics().blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, regionW, regionH, texW, texH, argb);
    }

    public static void setNativePixelArgb(NativeImage image, int x, int y, int argb) {
        image.setPixel(x, y, argb);
    }

    public static void registerLinearTexture(Minecraft mc, Identifier id, NativeImage image) {
        TextureRegistrar.register(mc, id, image);
    }

    public static Screen currentScreen(Minecraft mc) {
        return (mc == null || mc.gui == null) ? null : mc.gui.screen();
    }

    public static boolean triggerBackdropBlur(PhoneGraphics g) {
        g.nativeGraphics().nextStratum();
        g.nativeGraphics().blurBeforeThisStratum();
        return true;
    }

    public static void setTextInputFocused(Object owner, boolean focused) {
    }

    public static void updateTextInputArea(PhoneGraphics g, int caretX, int caretY, int caretHeight) {
    }

    public static int toPageMouseButton(int nativeButton) {
        return nativeButton;
    }

    private static final class TextureRegistrar {
        static void register(Minecraft mc, Identifier id, NativeImage image) {
            mc.getTextureManager().register(id, new LinearDynamicTexture(id.toString(), image));
        }
    }

    private static final class LinearDynamicTexture extends DynamicTexture {
        LinearDynamicTexture(String label, NativeImage image) {
            super(() -> label, image);
            this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }
}

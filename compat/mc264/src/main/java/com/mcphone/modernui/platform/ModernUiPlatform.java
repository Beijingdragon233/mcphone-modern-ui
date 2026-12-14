package com.mcphone.modernui.platform;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.november.mcphone.platform.client.PhoneScreenBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Minecraft 26.4 平台兼容实现（SDL3 输入、GuiGraphicsExtractor、GuiPipeline.TEXTURED、
 * TextureResources + ExternalTextureProvider 线性过滤纹理、GPU 背景模糊）。
 */
public final class ModernUiPlatform {

    private ModernUiPlatform() {}

    public static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }

    public static void drawText(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color) {
        if (text == null || text.isEmpty()) return;
        g.text(font, text, x, y, color, false);
    }

    public static void drawItem(GuiGraphicsExtractor g, Font font, ItemStack stack, int x, int y, boolean decorations) {
        if (stack == null || stack.isEmpty()) return;
        g.item(stack, x, y);
        if (decorations) {
            g.itemDecorations(font, stack, x, y);
        }
    }

    public static void blitTinted(GuiGraphicsExtractor g, Identifier texture,
                                  int x, int y, float u, float v, int w, int h,
                                  int regionW, int regionH, int texW, int texH, int argb) {
        g.blit(GuiPipeline.TEXTURED, texture, x, y, u, v, w, h, regionW, regionH, texW, texH, argb);
    }

    public static void setNativePixelArgb(NativeImage image, int x, int y, int argb) {
        image.setPixel(x, y, argb);
    }

    public static void registerLinearTexture(Minecraft mc, Identifier id, NativeImage image) {
        TextureRegistrar.register(mc, id, image);
    }

    /**
     * 释放动态注册的线性纹理。26.4 的 TextureManager.release 只解除注册，
     * ExternalTextureProvider.releaseTexture 是空实现，不会关闭底层 GpuTexture/GpuTextureView；
     * 因此必须同时从注册表移除并显式关闭 ExternalTextureProvider 所持有的 TextureResources。
     */
    public static void releaseTexture(Minecraft mc, Identifier id) {
        if (mc == null || id == null) return;
        TextureRegistrar.release(mc, id);
    }

    public static Screen currentScreen(Minecraft mc) {
        return (mc == null || mc.gui == null) ? null : mc.gui.screen();
    }

    public static boolean triggerBackdropBlur(GuiGraphicsExtractor g) {
        g.nextStratum();
        g.blurBeforeThisStratum();
        return true;
    }

    public static void setTextInputFocused(Object owner, boolean focused) {
        if (owner == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.textInputManager() != null) {
                mc.textInputManager().onTextInputFocusChange(owner, focused);
            }
        } catch (Throwable ignored) {
        }
    }

    public static void updateTextInputArea(GuiGraphicsExtractor g, int caretX, int caretY, int caretHeight) {
        if (g == null) return;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.textInputManager() == null) return;
            Matrix3x2fStack pose = g.pose();
            Vector2f tl = pose.transformPosition((float) caretX, (float) caretY, new Vector2f());
            Vector2f br = pose.transformPosition((float) (caretX + 1), (float) (caretY + Math.max(1, caretHeight)), new Vector2f());
            int x0 = Math.round(Math.min(tl.x, br.x));
            int y0 = Math.round(Math.min(tl.y, br.y));
            int x1 = Math.max(x0 + 1, Math.round(Math.max(tl.x, br.x)));
            int y1 = Math.max(y0 + 1, Math.round(Math.max(tl.y, br.y)));
            mc.textInputManager().setTextInputArea(x0, y0, x1, y1);
        } catch (Throwable ignored) {
        }
    }

    public static int toPageMouseButton(int nativeButton) {
        return PhoneScreenBase.pageButton(nativeButton);
    }

    public static void pushTransform(GuiGraphicsExtractor g, float tx, float ty,
                                     float pivotX, float pivotY, float scaleX, float scaleY) {
        if (g == null) return;
        Matrix3x2fStack pose = g.pose();
        pose.pushMatrix();
        if (tx != 0f || ty != 0f) {
            pose.translate(tx, ty);
        }
        if (scaleX != 1f || scaleY != 1f) {
            pose.translate(pivotX, pivotY);
            pose.scale(scaleX, scaleY);
            pose.translate(-pivotX, -pivotY);
        }
    }

    public static void popTransform(GuiGraphicsExtractor g) {
        if (g == null) return;
        g.pose().popMatrix();
    }

    public static void withTransform(GuiGraphicsExtractor g, float tx, float ty,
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
        private static final Map<Identifier, TextureResources> REGISTERED = new ConcurrentHashMap<>();

        static void register(Minecraft mc, Identifier id, NativeImage image) {
            TextureResources resources;
            try (NativeImage owned = image) {
                resources = TextureResources.from2dImage(
                        id::toString,
                        owned,
                        RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
                );
            }
            mc.getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
            TextureResources previous = REGISTERED.put(id, resources);
            if (previous != null) {
                previous.close();
            }
        }

        static void release(Minecraft mc, Identifier id) {
            TextureResources retired = REGISTERED.remove(id);
            mc.getTextureManager().release(id);
            if (retired != null) {
                retired.close();
            }
        }
    }
}

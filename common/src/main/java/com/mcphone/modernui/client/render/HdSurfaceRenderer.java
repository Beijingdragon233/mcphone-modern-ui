package com.mcphone.modernui.client.render;

import com.mcphone.modernui.ModernUiMod;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * 高清抗锯齿（HiDPI SDF）2D 几何渲染器（全版本跨 1.20.1 – 26.3 通用）。
 *
 * <p>在客户端首次渲染时通过有向距离场（SDF）在内存中一次性生成 128x128 线性过滤高清白底透明纹理，
 * 彻底消除高分屏与手机缩放下的锯齿台阶。</p>
 */
public final class HdSurfaceRenderer {

    private static final int TEX_SIZE = 128;
    private static final int HALF = TEX_SIZE / 2;
    private static final int ICON_SIZE = 64;

    private static final Identifier TEX_CIRCLE = ModernUiPlatform.id(ModernUiMod.MODID, "hd_sdf_circle");
    private static final Identifier TEX_RING = ModernUiPlatform.id(ModernUiMod.MODID, "hd_sdf_ring");
    private static final Identifier TEX_SHADOW = ModernUiPlatform.id(ModernUiMod.MODID, "hd_sdf_shadow");
    private static final Identifier TEX_CHEVRON = ModernUiPlatform.id(ModernUiMod.MODID, "hd_sdf_chevron");

    private static volatile boolean initialized;
    private static volatile boolean available;

    private HdSurfaceRenderer() {}

    public static boolean ensureInitialized() {
        if (initialized) return available;
        synchronized (HdSurfaceRenderer.class) {
            if (initialized) return available;
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc == null || mc.getTextureManager() == null) {
                    return false;
                }
                ModernUiPlatform.registerLinearTexture(mc, TEX_CIRCLE, buildSdfCircleImage(TEX_SIZE));
                ModernUiPlatform.registerLinearTexture(mc, TEX_RING, buildSdfRingImage(TEX_SIZE));
                ModernUiPlatform.registerLinearTexture(mc, TEX_SHADOW, buildGaussianShadowImage(TEX_SIZE));
                ModernUiPlatform.registerLinearTexture(mc, TEX_CHEVRON, buildBackChevronImage(ICON_SIZE));
                available = true;
            } catch (Throwable ignored) {
                available = false;
            }
            initialized = true;
            return available;
        }
    }

    /** 绘制高清抗锯齿圆角矩形 / 胶囊（9-slice 无缝圆弧 + 中心实心填充）。 */
    public static boolean fillRounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 0 || h <= 0 || ((argb >>> 24) & 0xFF) == 0) return true;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + h, argb);
            return true;
        }
        if (!ensureInitialized()) return false;

        if (r * 2 >= w && r * 2 >= h) {
            ModernUiPlatform.blitTinted(g, TEX_CIRCLE,
                    x, y, 0f, 0f, w, h, TEX_SIZE, TEX_SIZE, TEX_SIZE, TEX_SIZE, argb);
            return true;
        }

        ModernUiPlatform.blitTinted(g, TEX_CIRCLE,
                x, y, 0f, 0f, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);
        ModernUiPlatform.blitTinted(g, TEX_CIRCLE,
                x + w - r, y, HALF, 0f, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);
        ModernUiPlatform.blitTinted(g, TEX_CIRCLE,
                x, y + h - r, 0f, HALF, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);
        ModernUiPlatform.blitTinted(g, TEX_CIRCLE,
                x + w - r, y + h - r, HALF, HALF, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);

        int midW = w - r * 2;
        int midH = h - r * 2;
        if (midW > 0) {
            g.fill(x + r, y, x + w - r, y + r, argb);
            g.fill(x + r, y + h - r, x + w - r, y + h, argb);
        }
        if (midH > 0) {
            g.fill(x, y + r, x + w, y + h - r, argb);
        }
        return true;
    }

    /** 绘制高清抗锯齿圆形（适合开关圆钮、摄像头微孔、圆点指示器）。 */
    public static boolean fillCircle(GuiGraphicsExtractor g, int x, int y, int diameter, int argb) {
        if (diameter <= 0 || ((argb >>> 24) & 0xFF) == 0) return true;
        if (!ensureInitialized()) return false;
        ModernUiPlatform.blitTinted(g, TEX_CIRCLE,
                x, y, 0f, 0f, diameter, diameter, TEX_SIZE, TEX_SIZE, TEX_SIZE, TEX_SIZE, argb);
        return true;
    }

    /** 绘制高清抗锯齿圆角描边（1px 视觉厚度，角落丝滑无锯齿）。 */
    public static boolean drawRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int radius, int argb) {
        if (w <= 2 || h <= 2 || ((argb >>> 24) & 0xFF) == 0) return true;
        int r = Math.max(0, Math.min(radius, Math.min(w, h) / 2));
        if (r == 0) {
            g.fill(x, y, x + w, y + 1, argb);
            g.fill(x, y + h - 1, x + w, y + h, argb);
            g.fill(x, y + 1, x + 1, y + h - 1, argb);
            g.fill(x + w - 1, y + 1, x + w, y + h - 1, argb);
            return true;
        }
        if (!ensureInitialized()) return false;

        ModernUiPlatform.blitTinted(g, TEX_RING,
                x, y, 0f, 0f, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);
        ModernUiPlatform.blitTinted(g, TEX_RING,
                x + w - r, y, HALF, 0f, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);
        ModernUiPlatform.blitTinted(g, TEX_RING,
                x, y + h - r, 0f, HALF, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);
        ModernUiPlatform.blitTinted(g, TEX_RING,
                x + w - r, y + h - r, HALF, HALF, r, r, HALF, HALF, TEX_SIZE, TEX_SIZE, argb);

        if (w > r * 2) {
            g.fill(x + r, y, x + w - r, y + 1, argb);
            g.fill(x + r, y + h - 1, x + w - r, y + h, argb);
        }
        if (h > r * 2) {
            g.fill(x, y + r, x + 1, y + h - r, argb);
            g.fill(x + w - 1, y + r, x + w, y + h - r, argb);
        }
        return true;
    }

    /** 绘制高清高斯羽化投影（Material 3 Elevation 柔和阴影）。 */
    public static boolean drawSoftShadow(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                         int spread, int offsetY, int maxAlpha) {
        if (w <= 2 || h <= 2 || spread <= 0 || maxAlpha <= 0) return true;
        if (!ensureInitialized()) return false;
        int sx = x - spread;
        int sy = y - spread + offsetY;
        int sw = w + spread * 2;
        int sh = h + spread * 2;
        int color = (Math.max(0, Math.min(255, maxAlpha)) << 24);
        int corner = Math.min(spread * 2, Math.min(sw, sh) / 2);

        ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                sx, sy, 0f, 0f, corner, corner, HALF, HALF, TEX_SIZE, TEX_SIZE, color);
        ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                sx + sw - corner, sy, HALF, 0f, corner, corner, HALF, HALF, TEX_SIZE, TEX_SIZE, color);
        ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                sx, sy + sh - corner, 0f, HALF, corner, corner, HALF, HALF, TEX_SIZE, TEX_SIZE, color);
        ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                sx + sw - corner, sy + sh - corner, HALF, HALF, corner, corner, HALF, HALF, TEX_SIZE, TEX_SIZE, color);

        int midW = sw - corner * 2;
        int midH = sh - corner * 2;
        if (midW > 0) {
            ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                    sx + corner, sy, HALF - 1f, 0f, midW, corner, 2, HALF, TEX_SIZE, TEX_SIZE, color);
            ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                    sx + corner, sy + sh - corner, HALF - 1f, HALF, midW, corner, 2, HALF, TEX_SIZE, TEX_SIZE, color);
        }
        if (midH > 0) {
            ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                    sx, sy + corner, 0f, HALF - 1f, corner, midH, HALF, 2, TEX_SIZE, TEX_SIZE, color);
            ModernUiPlatform.blitTinted(g, TEX_SHADOW,
                    sx + sw - corner, sy + corner, HALF, HALF - 1f, corner, midH, HALF, 2, TEX_SIZE, TEX_SIZE, color);
        }
        if (midW > 0 && midH > 0) {
            g.fill(sx + corner, sy + corner, sx + sw - corner, sy + sh - corner, color);
        }
        return true;
    }

    /** 绘制高清矢量抗锯齿返回箭头（替代像素字符 '<'）。 */
    public static boolean drawBackChevron(GuiGraphicsExtractor g, int x, int y, int size, int argb) {
        if (size <= 2 || !ensureInitialized()) return false;
        ModernUiPlatform.blitTinted(g, TEX_CHEVRON,
                x, y, 0f, 0f, size, size, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, argb);
        return true;
    }

    private static NativeImage buildSdfCircleImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double center = size * 0.5;
        double radius = center - 0.4;
        double aa = 1.4;
        for (int py = 0; py < size; py++) {
            double dy = (py + 0.5) - center;
            for (int px = 0; px < size; px++) {
                double dx = (px + 0.5) - center;
                double dist = Math.hypot(dx, dy) - radius;
                double alpha = clamp01(0.5 - dist / aa);
                int a = (int) Math.round(alpha * 255.0);
                ModernUiPlatform.setNativePixelArgb(img, px, py, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildSdfRingImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double center = size * 0.5;
        double outerR = center - 0.4;
        double stroke = size * 0.085;
        double midR = outerR - stroke * 0.5;
        double halfStroke = stroke * 0.5;
        double aa = 1.4;
        for (int py = 0; py < size; py++) {
            double dy = (py + 0.5) - center;
            for (int px = 0; px < size; px++) {
                double dx = (px + 0.5) - center;
                double d = Math.abs(Math.hypot(dx, dy) - midR) - halfStroke;
                double alpha = clamp01(0.5 - d / aa);
                int a = (int) Math.round(alpha * 255.0);
                ModernUiPlatform.setNativePixelArgb(img, px, py, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildGaussianShadowImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double center = size * 0.5;
        double sigma = size * 0.22;
        for (int py = 0; py < size; py++) {
            double dy = (py + 0.5) - center;
            for (int px = 0; px < size; px++) {
                double dx = (px + 0.5) - center;
                double r = Math.hypot(dx, dy);
                double edgeFade = clamp01((center - r) / (center * 0.35));
                double gauss = Math.exp(-(r * r) / (2.0 * sigma * sigma));
                double alpha = clamp01(gauss * edgeFade);
                int a = (int) Math.round(alpha * 255.0);
                ModernUiPlatform.setNativePixelArgb(img, px, py, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static NativeImage buildBackChevronImage(int size) {
        NativeImage img = new NativeImage(size, size, true);
        double x1 = size * 0.62, y1 = size * 0.24;
        double xm = size * 0.36, ym = size * 0.50;
        double x2 = size * 0.62, y2 = size * 0.76;
        double stroke = size * 0.068;
        double aa = 1.6;
        for (int py = 0; py < size; py++) {
            double y = py + 0.5;
            for (int px = 0; px < size; px++) {
                double x = px + 0.5;
                double d = Math.min(distToSegment(x, y, x1, y1, xm, ym),
                        distToSegment(x, y, xm, ym, x2, y2)) - stroke;
                double alpha = clamp01(0.5 - d / aa);
                int a = (int) Math.round(alpha * 255.0);
                ModernUiPlatform.setNativePixelArgb(img, px, py, (a << 24) | 0x00FFFFFF);
            }
        }
        return img;
    }

    private static double distToSegment(double px, double py, double x1, double y1, double x2, double y2) {
        double vx = x2 - x1;
        double vy = y2 - y1;
        double lenSq = vx * vx + vy * vy;
        double t = lenSq == 0.0 ? 0.0 : clamp01(((px - x1) * vx + (py - y1) * vy) / lenSq);
        double projX = x1 + t * vx;
        double projY = y1 + t * vy;
        return Math.hypot(px - projX, py - projY);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}

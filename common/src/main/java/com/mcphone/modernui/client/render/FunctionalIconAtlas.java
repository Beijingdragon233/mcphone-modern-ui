package com.mcphone.modernui.client.render;

import com.mcphone.modernui.ModernUiMod;
import com.mcphone.modernui.api.render.ModernUiIcon;
import com.mcphone.modernui.platform.ModernUiPlatform;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * 40 枚高清功能图标的单一 512×320（8×5 格，每格 64×64）线性过滤 SDF 图集。
 *
 * <p>严格懒加载：仅在首次客户端实际渲染且 {@code TextureManager} 就绪后生成并上传显存，
 * 保证无头单测与服务端环境零 Minecraft 类加载依赖。</p>
 */
public final class FunctionalIconAtlas {

    public static final int CELL_SIZE = 64;
    public static final int ATLAS_COLS = 8;
    public static final int ATLAS_ROWS = 5;
    public static final int ATLAS_WIDTH = ATLAS_COLS * CELL_SIZE;   // 512
    public static final int ATLAS_HEIGHT = ATLAS_ROWS * CELL_SIZE;  // 320
    private static final int CELL_INSET = 2;
    private static final double AA = 1.55;

    private static volatile boolean initialized;
    private static volatile boolean available;
    private static volatile Identifier atlasId;

    private FunctionalIconAtlas() {}

    public static boolean ensureInitialized() {
        if (initialized) return available;
        synchronized (FunctionalIconAtlas.class) {
            if (initialized) return available;
            try {
                Minecraft mc = Minecraft.getInstance();
                if (mc == null || mc.getTextureManager() == null) {
                    return false;
                }
                Identifier id = ModernUiPlatform.id(ModernUiMod.MODID, "hd_functional_icon_atlas");
                ModernUiPlatform.registerLinearTexture(mc, id, buildAtlasImage());
                atlasId = id;
                available = true;
            } catch (Throwable ignored) {
                available = false;
            }
            initialized = true;
            return available;
        }
    }

    public static void draw(GuiGraphicsExtractor g, ModernUiIcon icon, int x, int y, int size, int argb) {
        if (g == null || icon == null || size <= 0 || ((argb >>> 24) & 0xFF) == 0) return;
        if (!ensureInitialized() || atlasId == null) return;
        int idx = icon.ordinal();
        int col = idx % ATLAS_COLS;
        int row = idx / ATLAS_COLS;
        int region = CELL_SIZE - CELL_INSET * 2;
        float u = col * CELL_SIZE + CELL_INSET;
        float v = row * CELL_SIZE + CELL_INSET;
        ModernUiPlatform.blitTinted(g, atlasId, x, y, u, v, size, size, region, region, ATLAS_WIDTH, ATLAS_HEIGHT, argb);
    }

    /** 供无头自测与图集生成共享的 64×64 像素采样函数（返回 [0..1] 覆盖率）。 */
    public static double sampleIconAlpha(ModernUiIcon icon, double px, double py) {
        double x = (px + 0.5 - CELL_SIZE * 0.5) / (CELL_SIZE * 0.5);
        double y = (py + 0.5 - CELL_SIZE * 0.5) / (CELL_SIZE * 0.5);
        double aa = AA / (CELL_SIZE * 0.5);

        return switch (icon) {
            case SHELF -> sampleShelf(x, y, aa);
            case SEARCH -> sampleSearch(x, y, aa);
            case GLOBE -> sampleGlobe(x, y, aa);
            case RSS -> sampleRss(x, y, aa);
            case LINK -> sampleLink(x, y, aa);
            case GRID -> sampleGrid(x, y, aa);
            case LIST -> sampleList(x, y, aa);
            case MORE -> sampleMore(x, y, aa);
            case BACK -> sampleBack(x, y, aa);
            case CHECK -> sampleCheck(x, y, aa);
            case REFRESH -> sampleRefresh(x, y, aa);
            case IMPORT -> sampleImport(x, y, aa);
            case TOC -> sampleToc(x, y, aa);
            case TYPE -> sampleType(x, y, aa);
            case CONTRAST -> sampleContrast(x, y, aa);
            case CLOSE -> sampleClose(x, y, aa);
            case PLAY -> samplePlay(x, y, aa);
            case CHEVRON_LEFT -> sampleChevronLeft(x, y, aa);
            case CHEVRON_RIGHT -> sampleChevronRight(x, y, aa);
            case TRASH -> sampleTrash(x, y, aa);
            case STOP -> sampleStop(x, y, aa);
            case SHIELD -> sampleShield(x, y, aa);
            case PAUSE -> samplePause(x, y, aa);
            case HOME -> sampleHome(x, y, aa);
            case SETTINGS -> sampleSettings(x, y, aa);
            case PLUS -> samplePlus(x, y, aa);
            case MINUS -> sampleMinus(x, y, aa);
            case EDIT -> sampleEdit(x, y, aa);
            case COPY -> sampleCopy(x, y, aa);
            case SHARE -> sampleShare(x, y, aa);
            case BOOKMARK -> sampleBookmark(x, y, aa);
            case STAR -> sampleStar(x, y, aa);
            case HEART -> sampleHeart(x, y, aa);
            case FOLDER -> sampleFolder(x, y, aa);
            case FILTER -> sampleFilter(x, y, aa);
            case MENU -> sampleMenu(x, y, aa);
            case CHEVRON_UP -> sampleChevronUp(x, y, aa);
            case CHEVRON_DOWN -> sampleChevronDown(x, y, aa);
            case SUN -> sampleSun(x, y, aa);
            case MOON -> sampleMoon(x, y, aa);
        };
    }

    private static NativeImage buildAtlasImage() {
        NativeImage img = new NativeImage(ATLAS_WIDTH, ATLAS_HEIGHT, true);
        ModernUiIcon[] icons = ModernUiIcon.values();
        for (int i = 0; i < icons.length; i++) {
            int ox = (i % ATLAS_COLS) * CELL_SIZE;
            int oy = (i / ATLAS_COLS) * CELL_SIZE;
            ModernUiIcon icon = icons[i];
            for (int py = 0; py < CELL_SIZE; py++) {
                for (int px = 0; px < CELL_SIZE; px++) {
                    double alpha = clamp01(sampleIconAlpha(icon, px, py));
                    int a = (int) Math.round(alpha * 255.0);
                    ModernUiPlatform.setNativePixelArgb(img, ox + px, oy + py, (a << 24) | 0x00FFFFFF);
                }
            }
        }
        return img;
    }

    // ==================== 22 枚核心阅读/通用功能图标 ====================

    private static double sampleShelf(double x, double y, double aa) {
        double b1 = sdRoundedBox(x + 0.44, y - 0.04, 0.14, 0.42, 0.05);
        double b2 = sdRoundedBox(x + 0.04, y + 0.06, 0.15, 0.52, 0.05);
        // 微微倾斜的第三本书，更有书架层次感
        double rx = (x - 0.40) * 0.94 + (y - 0.02) * 0.34;
        double ry = -(x - 0.40) * 0.34 + (y - 0.02) * 0.94;
        double b3 = sdRoundedBox(rx, ry, 0.13, 0.40, 0.05);
        double base = sdRoundedBox(x, y - 0.60, 0.68, 0.075, 0.04);
        return fill(minAll(b1, b2, b3, base), aa);
    }

    private static double sampleSearch(double x, double y, double aa) {
        double ring = sdRing(x + 0.12, y + 0.12, 0.40, 0.085);
        double handle = sdSegment(x, y, 0.18, 0.18, 0.58, 0.58, 0.095);
        return fill(Math.min(ring, handle), aa);
    }

    private static double sampleGlobe(double x, double y, double aa) {
        double outer = sdRing(x, y, 0.62, 0.075);
        double meridian = Math.abs(sdEllipse(x, y, 0.30, 0.62)) - 0.06;
        double eq = sdSegment(x, y, -0.60, 0.0, 0.60, 0.0, 0.06);
        double clip = sdCircle(x, y, 0.64);
        double inner = Math.max(Math.min(meridian, eq), clip);
        return fill(Math.min(outer, inner), aa);
    }

    private static double sampleRss(double x, double y, double aa) {
        double dot = sdCircle(x + 0.46, y - 0.46, 0.14);
        double a1 = sdQuarterArc(x, y, -0.52, 0.52, 0.54, 0.082);
        double a2 = sdQuarterArc(x, y, -0.52, 0.52, 0.96, 0.082);
        return fill(minAll(dot, a1, a2), aa);
    }

    private static double sampleLink(double x, double y, double aa) {
        // 左下圆角方框（右上开口）+ 右上外链箭头
        double boxOuter = sdRoundedBox(x + 0.10, y - 0.10, 0.50, 0.50, 0.14);
        double boxInner = sdRoundedBox(x + 0.10, y - 0.10, 0.36, 0.36, 0.06);
        double cutout = sdRoundedBox(x - 0.38, y + 0.38, 0.34, 0.34, 0.04);
        double box = Math.max(Math.max(boxOuter, -boxInner), -cutout);
        double shaft = sdSegment(x, y, -0.02, 0.02, 0.56, -0.56, 0.075);
        double h1 = sdSegment(x, y, 0.22, -0.56, 0.56, -0.56, 0.075);
        double h2 = sdSegment(x, y, 0.56, -0.22, 0.56, -0.56, 0.075);
        return fill(minAll(box, shaft, h1, h2), aa);
    }

    private static double sampleGrid(double x, double y, double aa) {
        double q1 = sdRoundedBox(x + 0.34, y + 0.34, 0.24, 0.24, 0.09);
        double q2 = sdRoundedBox(x - 0.34, y + 0.34, 0.24, 0.24, 0.09);
        double q3 = sdRoundedBox(x + 0.34, y - 0.34, 0.24, 0.24, 0.09);
        double q4 = sdRoundedBox(x - 0.34, y - 0.34, 0.24, 0.24, 0.09);
        return fill(minAll(q1, q2, q3, q4), aa);
    }

    private static double sampleList(double x, double y, double aa) {
        double d1 = sdCircle(x + 0.48, y + 0.42, 0.105);
        double d2 = sdCircle(x + 0.48, y, 0.105);
        double d3 = sdCircle(x + 0.48, y - 0.42, 0.105);
        double l1 = sdSegment(x, y, -0.16, -0.42, 0.58, -0.42, 0.085);
        double l2 = sdSegment(x, y, -0.16, 0.0, 0.58, 0.0, 0.085);
        double l3 = sdSegment(x, y, -0.16, 0.42, 0.58, 0.42, 0.085);
        return fill(minAll(d1, d2, d3, l1, l2, l3), aa);
    }

    private static double sampleMore(double x, double y, double aa) {
        double d1 = sdCircle(x, y + 0.46, 0.13);
        double d2 = sdCircle(x, y, 0.13);
        double d3 = sdCircle(x, y - 0.46, 0.13);
        return fill(minAll(d1, d2, d3), aa);
    }

    private static double sampleBack(double x, double y, double aa) {
        double shaft = sdSegment(x, y, -0.46, 0.0, 0.56, 0.0, 0.085);
        double top = sdSegment(x, y, -0.48, 0.0, -0.02, -0.44, 0.085);
        double bot = sdSegment(x, y, -0.48, 0.0, -0.02, 0.44, 0.085);
        return fill(minAll(shaft, top, bot), aa);
    }

    private static double sampleCheck(double x, double y, double aa) {
        double s1 = sdSegment(x, y, -0.52, 0.04, -0.14, 0.42, 0.105);
        double s2 = sdSegment(x, y, -0.14, 0.42, 0.56, -0.36, 0.105);
        return fill(Math.min(s1, s2), aa);
    }

    private static double sampleRefresh(double x, double y, double aa) {
        // 270° 圆弧 + 右上箭头
        double ang = Math.atan2(y, x); // -PI..PI, 0=+x, -PI/2=-y
        boolean inGap = ang > -0.25 && ang < 0.72;
        double arc = inGap ? 10.0 : sdRing(x, y, 0.52, 0.085);
        double cap1 = sdCircle(x - Math.cos(0.72) * 0.52, y - Math.sin(0.72) * 0.52, 0.085);
        double head1 = sdSegment(x, y, 0.24, -0.14, 0.56, -0.14, 0.08);
        double head2 = sdSegment(x, y, 0.56, -0.48, 0.56, -0.14, 0.08);
        return fill(minAll(arc, cap1, head1, head2), aa);
    }

    private static double sampleImport(double x, double y, double aa) {
        double shaft = sdSegment(x, y, 0.0, -0.58, 0.0, 0.22, 0.085);
        double l = sdSegment(x, y, -0.30, -0.06, 0.0, 0.24, 0.085);
        double r = sdSegment(x, y, 0.30, -0.06, 0.0, 0.24, 0.085);
        double trayBot = sdSegment(x, y, -0.56, 0.56, 0.56, 0.56, 0.085);
        double trayL = sdSegment(x, y, -0.56, 0.26, -0.56, 0.56, 0.085);
        double trayR = sdSegment(x, y, 0.56, 0.26, 0.56, 0.56, 0.085);
        return fill(minAll(shaft, l, r, trayBot, trayL, trayR), aa);
    }

    private static double sampleToc(double x, double y, double aa) {
        double l1 = sdSegment(x, y, -0.58, -0.42, 0.58, -0.42, 0.085);
        double l2 = sdSegment(x, y, -0.58, 0.0, 0.58, 0.0, 0.085);
        double l3 = sdSegment(x, y, -0.58, 0.42, 0.20, 0.42, 0.085);
        return fill(minAll(l1, l2, l3), aa);
    }

    private static double sampleType(double x, double y, double aa) {
        // 经典 "Aa" 排版图标
        double aLeft = sdSegment(x, y, -0.62, 0.46, -0.28, -0.48, 0.075);
        double aRight = sdSegment(x, y, 0.04, 0.46, -0.28, -0.48, 0.075);
        double aBar = sdSegment(x, y, -0.48, 0.16, -0.08, 0.16, 0.065);
        double smallLoop = sdRing(x - 0.38, y - 0.26, 0.20, 0.065);
        double smallStem = sdSegment(x, y, 0.58, -0.04, 0.58, 0.46, 0.068);
        double smallCap = sdSegment(x, y, 0.22, -0.08, 0.52, -0.08, 0.065);
        return fill(minAll(aLeft, aRight, aBar, smallLoop, smallStem, smallCap), aa);
    }

    private static double sampleContrast(double x, double y, double aa) {
        double ring = sdRing(x, y, 0.58, 0.08);
        double half = Math.max(sdCircle(x, y, 0.52), -x);
        return fill(Math.min(ring, half), aa);
    }

    private static double sampleClose(double x, double y, double aa) {
        double d1 = sdSegment(x, y, -0.48, -0.48, 0.48, 0.48, 0.10);
        double d2 = sdSegment(x, y, 0.48, -0.48, -0.48, 0.48, 0.10);
        return fill(Math.min(d1, d2), aa);
    }

    private static double samplePlay(double x, double y, double aa) {
        double tri = sdTriangle(x, y, -0.36, -0.54, -0.36, 0.54, 0.54, 0.0) - 0.05;
        return fill(tri, aa);
    }

    private static double sampleChevronLeft(double x, double y, double aa) {
        double t = sdSegment(x, y, 0.24, -0.50, -0.26, 0.0, 0.10);
        double b = sdSegment(x, y, 0.24, 0.50, -0.26, 0.0, 0.10);
        return fill(Math.min(t, b), aa);
    }

    private static double sampleChevronRight(double x, double y, double aa) {
        double t = sdSegment(x, y, -0.24, -0.50, 0.26, 0.0, 0.10);
        double b = sdSegment(x, y, -0.24, 0.50, 0.26, 0.0, 0.10);
        return fill(Math.min(t, b), aa);
    }

    private static double sampleTrash(double x, double y, double aa) {
        double lid = sdSegment(x, y, -0.56, -0.38, 0.56, -0.38, 0.075);
        double knob = sdRoundedBox(x, y + 0.52, 0.20, 0.08, 0.05);
        double bodyOuter = sdRoundedBox(x, y - 0.14, 0.44, 0.46, 0.10);
        double bodyInner = sdRoundedBox(x, y - 0.14, 0.31, 0.34, 0.04);
        double can = Math.max(bodyOuter, -bodyInner);
        double barL = sdSegment(x, y, -0.14, -0.10, -0.14, 0.34, 0.055);
        double barR = sdSegment(x, y, 0.14, -0.10, 0.14, 0.34, 0.055);
        return fill(minAll(lid, knob, can, barL, barR), aa);
    }

    private static double sampleStop(double x, double y, double aa) {
        return fill(sdRoundedBox(x, y, 0.48, 0.48, 0.14), aa);
    }

    private static double sampleShield(double x, double y, double aa) {
        double top = sdRoundedBox(x, y + 0.14, 0.52, 0.38, 0.14);
        double tip = sdTriangle(x, y, -0.51, 0.08, 0.51, 0.08, 0.0, 0.68);
        double shield = Math.min(top, tip);
        double c1 = sdSegment(x, y, -0.24, 0.02, -0.05, 0.22, 0.075);
        double c2 = sdSegment(x, y, -0.05, 0.22, 0.28, -0.16, 0.075);
        return fill(Math.max(shield, -Math.min(c1, c2)), aa);
    }

    // ==================== 18 枚通用应用扩展功能图标 ====================

    private static double samplePause(double x, double y, double aa) {
        double l = sdRoundedBox(x + 0.28, y, 0.15, 0.52, 0.07);
        double r = sdRoundedBox(x - 0.28, y, 0.15, 0.52, 0.07);
        return fill(Math.min(l, r), aa);
    }

    private static double sampleHome(double x, double y, double aa) {
        double roof = sdTriangle(x, y, -0.66, -0.04, 0.0, -0.62, 0.66, -0.04);
        double walls = sdRoundedBox(x, y - 0.24, 0.46, 0.36, 0.08);
        double door = sdRoundedBox(x, y - 0.38, 0.16, 0.24, 0.06);
        return fill(Math.max(Math.min(roof, walls), -door), aa);
    }

    private static double sampleSettings(double x, double y, double aa) {
        double r = Math.hypot(x, y);
        double ang = Math.atan2(y, x);
        double outerR = 0.50 + 0.13 * smoothStep(-0.25, 0.35, Math.cos(8.0 * ang));
        double hole = sdCircle(x, y, 0.22);
        return fill(Math.max(r - outerR, -hole), aa);
    }

    private static double samplePlus(double x, double y, double aa) {
        double h = sdSegment(x, y, -0.54, 0.0, 0.54, 0.0, 0.10);
        double v = sdSegment(x, y, 0.0, -0.54, 0.0, 0.54, 0.10);
        return fill(Math.min(h, v), aa);
    }

    private static double sampleMinus(double x, double y, double aa) {
        return fill(sdSegment(x, y, -0.54, 0.0, 0.54, 0.0, 0.10), aa);
    }

    private static double sampleEdit(double x, double y, double aa) {
        // 45° 斜放铅笔 + 底部基线
        double rx = (x + y) * 0.7071;
        double ry = (y - x) * 0.7071;
        double body = sdRoundedBox(rx, ry + 0.10, 0.15, 0.44, 0.05);
        double tip = sdTriangle(x, y, -0.56, 0.56, -0.44, 0.22, -0.22, 0.44);
        double line = sdSegment(x, y, -0.56, 0.62, 0.56, 0.62, 0.06);
        return fill(minAll(body, tip, line), aa);
    }

    private static double sampleCopy(double x, double y, double aa) {
        double front = sdRoundedBox(x - 0.14, y - 0.14, 0.38, 0.44, 0.10);
        double frontIn = sdRoundedBox(x - 0.14, y - 0.14, 0.26, 0.32, 0.04);
        double back = sdRoundedBox(x + 0.16, y + 0.16, 0.38, 0.44, 0.10);
        double backIn = sdRoundedBox(x + 0.16, y + 0.16, 0.26, 0.32, 0.04);
        double frontFrame = Math.max(front, -frontIn);
        double backFrame = Math.max(Math.max(back, -backIn), -(front - 0.04));
        return Math.max(fill(frontFrame, aa), fill(backFrame, aa) * 0.75);
    }

    private static double sampleShare(double x, double y, double aa) {
        double nL = sdCircle(x + 0.42, y, 0.16);
        double nT = sdCircle(x - 0.38, y + 0.42, 0.16);
        double nB = sdCircle(x - 0.38, y - 0.42, 0.16);
        double s1 = sdSegment(x, y, -0.42, 0.0, 0.38, -0.42, 0.07);
        double s2 = sdSegment(x, y, -0.42, 0.0, 0.38, 0.42, 0.07);
        return fill(minAll(nL, nT, nB, s1, s2), aa);
    }

    private static double sampleBookmark(double x, double y, double aa) {
        double body = sdRoundedBox(x, y + 0.02, 0.40, 0.58, 0.10);
        double notch = sdTriangle(x, y, -0.42, 0.64, 0.0, 0.24, 0.42, 0.64);
        return fill(Math.max(body, -notch), aa);
    }

    private static double sampleStar(double x, double y, double aa) {
        // 标准正立 5 角星（顶部单尖朝上）
        double r = Math.hypot(x, y);
        double ang = Math.atan2(x, -y);
        double sector = 2.0 * Math.PI / 5.0;
        double a = Math.abs((((ang + sector * 0.5) % sector) + sector) % sector - sector * 0.5);
        double outer = 0.66;
        double inner = 0.28;
        double px = r * Math.sin(a);
        double py = r * Math.cos(a);
        double x1 = 0.0, y1 = outer;
        double x2 = inner * Math.sin(sector * 0.5), y2 = inner * Math.cos(sector * 0.5);
        double nx = -(y2 - y1), ny = (x2 - x1);
        double nLen = Math.hypot(nx, ny);
        double d = ((px - x1) * nx + (py - y1) * ny) / nLen;
        return fill(d, aa);
    }

    private static double sampleHeart(double x, double y, double aa) {
        double ax = Math.abs(x);
        double l1 = sdCircle(ax - 0.26, y + 0.20, 0.30);
        double tri = sdTriangle(ax, y, 0.0, -0.10, 0.55, -0.10, 0.0, 0.60);
        return fill(Math.min(l1, tri), aa);
    }

    private static double sampleFolder(double x, double y, double aa) {
        double body = sdRoundedBox(x, y - 0.10, 0.62, 0.44, 0.12);
        double tab = sdRoundedBox(x + 0.28, y + 0.38, 0.30, 0.16, 0.08);
        return fill(Math.min(body, tab), aa);
    }

    private static double sampleFilter(double x, double y, double aa) {
        double funnel = sdTriangle(x, y, -0.60, -0.50, 0.60, -0.50, 0.0, 0.24) - 0.04;
        double stem = sdRoundedBox(x, y - 0.34, 0.12, 0.28, 0.05);
        return fill(Math.min(funnel, stem), aa);
    }

    private static double sampleMenu(double x, double y, double aa) {
        double l1 = sdSegment(x, y, -0.58, -0.40, 0.58, -0.40, 0.09);
        double l2 = sdSegment(x, y, -0.58, 0.0, 0.58, 0.0, 0.09);
        double l3 = sdSegment(x, y, -0.58, 0.40, 0.58, 0.40, 0.09);
        return fill(minAll(l1, l2, l3), aa);
    }

    private static double sampleChevronUp(double x, double y, double aa) {
        double l = sdSegment(x, y, -0.50, 0.24, 0.0, -0.26, 0.10);
        double r = sdSegment(x, y, 0.50, 0.24, 0.0, -0.26, 0.10);
        return fill(Math.min(l, r), aa);
    }

    private static double sampleChevronDown(double x, double y, double aa) {
        double l = sdSegment(x, y, -0.50, -0.24, 0.0, 0.26, 0.10);
        double r = sdSegment(x, y, 0.50, -0.24, 0.0, 0.26, 0.10);
        return fill(Math.min(l, r), aa);
    }

    private static double sampleSun(double x, double y, double aa) {
        double core = sdCircle(x, y, 0.30);
        double rays = 10.0;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4.0;
            double c = Math.cos(a), s = Math.sin(a);
            rays = Math.min(rays, sdSegment(x, y, c * 0.46, s * 0.46, c * 0.64, s * 0.64, 0.068));
        }
        return fill(Math.min(core, rays), aa);
    }

    private static double sampleMoon(double x, double y, double aa) {
        double full = sdCircle(x + 0.06, y, 0.56);
        double cut = sdCircle(x - 0.26, y + 0.18, 0.48);
        return fill(Math.max(full, -cut), aa);
    }

    // ==================== 2D SDF 基础数学函数 ====================

    private static double fill(double dist, double aa) {
        return clamp01(0.5 - dist / aa);
    }

    private static double sdCircle(double x, double y, double r) {
        return Math.hypot(x, y) - r;
    }

    private static double sdRing(double x, double y, double r, double halfW) {
        return Math.abs(Math.hypot(x, y) - r) - halfW;
    }

    private static double sdEllipse(double x, double y, double rx, double ry) {
        double len = Math.hypot(x / rx, y / ry);
        return (len - 1.0) * Math.min(rx, ry);
    }

    private static double sdRoundedBox(double x, double y, double hx, double hy, double r) {
        double qx = Math.abs(x) - hx + r;
        double qy = Math.abs(y) - hy + r;
        return Math.hypot(Math.max(qx, 0.0), Math.max(qy, 0.0)) + Math.min(Math.max(qx, qy), 0.0) - r;
    }

    private static double sdSegment(double px, double py, double x1, double y1, double x2, double y2, double halfW) {
        double vx = x2 - x1;
        double vy = y2 - y1;
        double lenSq = vx * vx + vy * vy;
        double t = lenSq == 0.0 ? 0.0 : clamp01(((px - x1) * vx + (py - y1) * vy) / lenSq);
        return Math.hypot(px - (x1 + t * vx), py - (y1 + t * vy)) - halfW;
    }

    private static double sdQuarterArc(double px, double py, double cx, double cy, double r, double halfW) {
        double dx = px - cx;
        double dy = py - cy;
        // 右上第一象限（dx >= 0, dy <= 0）
        if (dx >= 0.0 && dy <= 0.0) {
            return Math.abs(Math.hypot(dx, dy) - r) - halfW;
        }
        double dTop = Math.hypot(dx, dy + r);
        double dRight = Math.hypot(dx - r, dy);
        return Math.min(dTop, dRight) - halfW;
    }

    private static double sdTriangle(double px, double py,
                                     double x0, double y0, double x1, double y1, double x2, double y2) {
        double e0x = x1 - x0, e0y = y1 - y0;
        double e1x = x2 - x1, e1y = y2 - y1;
        double e2x = x0 - x2, e2y = y0 - y2;
        double v0x = px - x0, v0y = py - y0;
        double v1x = px - x1, v1y = py - y1;
        double v2x = px - x2, v2y = py - y2;

        double pq0x = v0x - e0x * clamp01((v0x * e0x + v0y * e0y) / (e0x * e0x + e0y * e0y));
        double pq0y = v0y - e0y * clamp01((v0x * e0x + v0y * e0y) / (e0x * e0x + e0y * e0y));
        double pq1x = v1x - e1x * clamp01((v1x * e1x + v1y * e1y) / (e1x * e1x + e1y * e1y));
        double pq1y = v1y - e1y * clamp01((v1x * e1x + v1y * e1y) / (e1x * e1x + e1y * e1y));
        double pq2x = v2x - e2x * clamp01((v2x * e2x + v2y * e2y) / (e2x * e2x + e2y * e2y));
        double pq2y = v2y - e2y * clamp01((v2x * e2x + v2y * e2y) / (e2x * e2x + e2y * e2y));

        double s = Math.signum(e0x * e2y - e0y * e2x);
        double d0 = pq0x * pq0x + pq0y * pq0y;
        double d1 = pq1x * pq1x + pq1y * pq1y;
        double d2 = pq2x * pq2x + pq2y * pq2y;
        double s0 = s * (v0x * e0y - v0y * e0x);
        double s1 = s * (v1x * e1y - v1y * e1x);
        double s2 = s * (v2x * e2y - v2y * e2x);

        double minD = Math.min(d0, Math.min(d1, d2));
        double minS = Math.min(s0, Math.min(s1, s2));
        return -Math.sqrt(minD) * (minS >= 0.0 ? 1.0 : -1.0);
    }

    private static double minAll(double... vals) {
        double m = vals[0];
        for (int i = 1; i < vals.length; i++) {
            if (vals[i] < m) m = vals[i];
        }
        return m;
    }

    private static double smoothStep(double edge0, double edge1, double x) {
        double t = clamp01((x - edge0) / (edge1 - edge0));
        return t * t * (3.0 - 2.0 * t);
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}

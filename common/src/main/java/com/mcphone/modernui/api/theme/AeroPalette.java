package com.mcphone.modernui.api.theme;

/**
 * 现代化 UI 调色板（ARGB 0xAARRGGBB）。
 *
 * <p>同时支持 Material 3 Expressive 莫奈动态色阶
 * ({@link #fromMaterialSeed(String, String, int, boolean)}) 与经典 Win7 Aero 光学配色
 * ({@link #fromGlassTint(String, String, int, int)})。</p>
 */
public record AeroPalette(
        String id,
        String displayName,
        /** 页面底幕顶部渐变色（Material: surface） */
        int backdropTop,
        /** 页面底幕底部渐变色（Material: surfaceDim） */
        int backdropBottom,
        /** 卡片/容器主体着色（Material: surfaceContainer） */
        int glassTint,
        /** 顶部微高光 / Material tonal overlay */
        int glassHighlightTop,
        /** 下半部微深 / Material containerLow */
        int glassShadeBottom,
        /** 外边框 / Material outlineVariant */
        int borderOuter,
        /** 内高光边 / Material outline */
        int borderInner,
        /** 主文字颜色（Material: onSurface） */
        int textPrimary,
        /** 次要说明文字颜色（Material: onSurfaceVariant） */
        int textSecondary,
        /** 禁用文字颜色 */
        int textDisabled,
        /** 标题文字微光 / 阴影色 */
        int textHalo,
        /** 强调色（Material: primary） */
        int accentColor,
        /** 次级高亮 / 悬停容器色（Material: secondaryContainer / glow） */
        int glowColor,
        /** 输入框/轨道底色（Material: surfaceContainerHighest） */
        int insetBackground
) {

    // ===== Material 3 Expressive 内置莫奈主题 =====

    /** 默认主题：曜石蓝（暗色莫奈） */
    public static final AeroPalette PIXEL_COBALT = fromMaterialSeed(
            "m3_pixel_cobalt", "曜石蓝", 0xFF7CA7F8, false);

    /** 冰川白（浅色莫奈，高对比通透感） */
    public static final AeroPalette GLACIER_LIGHT = fromMaterialSeed(
            "m3_glacier_light", "冰川白", 0xFF3563B8, true);

    /** 莫奈鼠尾草（Pixel 经典生态绿） */
    public static final AeroPalette MONET_SAGE = fromMaterialSeed(
            "m3_monet_sage", "莫奈鼠尾草", 0xFF74C69D, false);

    /** 晚霞珊瑚橙（Material 3 Expressive 活力暖色） */
    public static final AeroPalette EXPRESSIVE_CORAL = fromMaterialSeed(
            "m3_expressive_coral", "晚霞珊瑚橙", 0xFFFF8F7A, false);

    /** 极光薰衣草（Material 3 Expressive 紫韵） */
    public static final AeroPalette AURORA_LAVENDER = fromMaterialSeed(
            "m3_aurora_lavender", "极光薰衣草", 0xFFC5A8FF, false);

    // ===== 兼容与怀旧 Win7 Aero 预设 =====

    /** 经典 Windows 7 天空蓝玻璃 */
    public static final AeroPalette CLASSIC_SKY = fromGlassTint(
            "aero_sky", "经典天空蓝", 0xFF4BA6E8, 0xFF2FA4FF);

    /** 怀旧切换项使用的 Win7 Aero 主题 ID */
    public static final AeroPalette RETRO_AERO_SKY = fromGlassTint(
            "retro_aero_sky", "怀旧 Win7 毛玻璃", 0xFF4BA6E8, 0xFF2FA4FF);

    /** 冰霜银白玻璃 */
    public static final AeroPalette FROST_SILVER = fromGlassTint(
            "aero_frost", "冰霜银白", 0xFF8AA4B8, 0xFF54C0FF);

    /** 石墨暗夜玻璃 */
    public static final AeroPalette GRAPHITE_NIGHT = new AeroPalette(
            "aero_graphite", "石墨暗夜",
            0xD4141D28, 0xE20B1018,
            0x8E1E2B3A, 0x42FFFFFF, 0x56090D14,
            0xCC0A111A, 0x54CBE8FF,
            0xFFF3F8FF, 0xFFC0D2E4, 0xFF7B8B9C,
            0x66000000,
            0xFF39B2FF, 0x9958D5FF,
            0x960F1722
    );

    /** 翡翠晶绿玻璃 */
    public static final AeroPalette EMERALD_GLASS = fromGlassTint(
            "aero_emerald", "翡翠晶绿", 0xFF2FB872, 0xFF38D989);

    /** 暮光紫晶玻璃 */
    public static final AeroPalette TWILIGHT_AMETHYST = fromGlassTint(
            "aero_twilight", "暮光紫晶", 0xFF7E5CE6, 0xFFB085FF);

    /**
     * 仅需一个莫奈种子色与亮/暗模式，按 Material 3 色彩色阶规范（暗色 Tone 80 / 浅色 Tone 40）
     * 自动派生高对比、通透鲜明的 Material 3 Expressive 调色板。
     */
    public static AeroPalette fromMaterialSeed(String id, String displayName, int seedRgb, boolean light) {
        int seed = seedRgb & 0x00FFFFFF;
        float[] hsl = rgbToHsl(seed);
        boolean achromatic = hsl[1] < 0.08f; // 黑、白、纯灰单色种子

        if (light) {
            int surfaceTop = achromatic ? 0xF7F8FA : mixRgb(0xF8FAFF, seed, 0.05f);
            int surfaceBottom = achromatic ? 0xECEFF4 : mixRgb(0xEEF2FA, seed, 0.08f);
            int cardSurface = achromatic ? 0xFFFFFF : mixRgb(0xFFFFFF, seed, 0.06f);
            int surfaceHighest = achromatic ? 0xDFE3EC : mixRgb(0xE1E7F2, seed, 0.14f);
            // 浅色模式主色锁定在 Tone 40（深邃饱和、白字高对比）
            int primary = achromatic
                    ? 0x2B303A
                    : hslToRgb(hsl[0], Math.max(0.55f, Math.min(0.88f, hsl[1])), 0.42f);
            int secondaryContainer = achromatic
                    ? 0xDCE1EA
                    : hslToRgb(hsl[0], Math.max(0.32f, Math.min(0.65f, hsl[1] * 0.75f)), 0.87f);
            int outlineVariant = mixRgb(0xC6CDD9, primary, 0.14f);
            int outline = mixRgb(0x747C8A, primary, 0.14f);
            int onSurface = 0x181B22;
            int onSurfaceVariant = 0x4A5160;
            int disabled = 0x9AA2B0;
            return new AeroPalette(
                    id,
                    displayName,
                    withAlpha(surfaceTop, 0xE8),
                    withAlpha(surfaceBottom, 0xEE),
                    withAlpha(cardSurface, 0xEC),
                    0x20FFFFFF,
                    withAlpha(surfaceHighest, 0x60),
                    withAlpha(outlineVariant, 0xCC),
                    withAlpha(outline, 0xB8),
                    withAlpha(onSurface, 0xFF),
                    withAlpha(onSurfaceVariant, 0xFF),
                    withAlpha(disabled, 0xFF),
                    0x00000000,
                    withAlpha(primary, 0xFF),
                    withAlpha(secondaryContainer, 0xF4),
                    withAlpha(surfaceHighest, 0xE8)
            );
        } else {
            // 暗色模式主色锁定在 Material 3 Tone 80（明亮柔和粉彩，深底极其醒目，配深色文字）
            int primary = achromatic
                    ? 0xD8DEE9
                    : hslToRgb(hsl[0], Math.max(0.60f, Math.min(0.92f, hsl[1])), 0.78f);
            int surfaceTop = achromatic ? 0x111318 : mixRgb(0x111318, primary, 0.06f);
            int surfaceBottom = achromatic ? 0x0B0D12 : mixRgb(0x0B0D12, primary, 0.04f);
            int cardSurface = achromatic ? 0x1D212A : mixRgb(0x1C2029, primary, 0.10f);
            int surfaceHighest = achromatic ? 0x2C313D : mixRgb(0x2A303D, primary, 0.14f);
            int secondaryContainer = achromatic
                    ? 0x353B48
                    : hslToRgb(hsl[0], Math.max(0.32f, Math.min(0.55f, hsl[1] * 0.65f)), 0.28f);
            int outlineVariant = mixRgb(0x434B5D, primary, 0.18f);
            int outline = mixRgb(0x8E98AB, primary, 0.20f);
            int onSurface = 0xF3F6FC;
            int onSurfaceVariant = 0xB8C1D1;
            int disabled = 0x6E7686;
            return new AeroPalette(
                    id,
                    displayName,
                    withAlpha(surfaceTop, 0xE2),
                    withAlpha(surfaceBottom, 0xEC),
                    withAlpha(cardSurface, 0xE2),
                    0x18FFFFFF,
                    withAlpha(surfaceBottom, 0x52),
                    withAlpha(outlineVariant, 0xC4),
                    withAlpha(outline, 0xA8),
                    withAlpha(onSurface, 0xFF),
                    withAlpha(onSurfaceVariant, 0xFF),
                    withAlpha(disabled, 0xFF),
                    0x00000000,
                    withAlpha(primary, 0xFF),
                    withAlpha(secondaryContainer, 0xF0),
                    withAlpha(surfaceHighest, 0xE4)
            );
        }
    }

    private static float[] rgbToHsl(int rgb) {
        float r = ((rgb >>> 16) & 0xFF) / 255f;
        float g = ((rgb >>> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float h = 0f, s;
        float l = (max + min) * 0.5f;
        float d = max - min;
        if (d < 1e-5f) {
            s = 0f;
        } else {
            s = l > 0.5f ? d / (2f - max - min) : d / (max + min);
            if (max == r) h = (g - b) / d + (g < b ? 6f : 0f);
            else if (max == g) h = (b - r) / d + 2f;
            else h = (r - g) / d + 4f;
            h /= 6f;
        }
        return new float[]{h, s, l};
    }

    private static int hslToRgb(float h, float s, float l) {
        float r, g, b;
        if (s < 1e-5f) {
            r = g = b = l;
        } else {
            float q = l < 0.5f ? l * (1f + s) : l + s - l * s;
            float p = 2f * l - q;
            r = hueToRgb(p, q, h + 1f / 3f);
            g = hueToRgb(p, q, h);
            b = hueToRgb(p, q, h - 1f / 3f);
        }
        int ri = Math.max(0, Math.min(255, Math.round(r * 255f)));
        int gi = Math.max(0, Math.min(255, Math.round(g * 255f)));
        int bi = Math.max(0, Math.min(255, Math.round(b * 255f)));
        return (ri << 16) | (gi << 8) | bi;
    }

    private static float hueToRgb(float p, float q, float t) {
        if (t < 0f) t += 1f;
        if (t > 1f) t -= 1f;
        if (t < 1f / 6f) return p + (q - p) * 6f * t;
        if (t < 1f / 2f) return q;
        if (t < 2f / 3f) return p + (q - p) * (2f / 3f - t) * 6f;
        return p;
    }

    /**
     * 仅需一个玻璃主色和强调色，自动派生整套 Win7 Aero 光学配色。
     */
    public static AeroPalette fromGlassTint(String id, String displayName, int tintRgb, int accentRgb) {
        int base = tintRgb & 0x00FFFFFF;
        int accent = accentRgb & 0x00FFFFFF;
        int deepTop = mixRgb(base, 0x0D1B2A, 0.58f);
        int deepBottom = mixRgb(base, 0x07101C, 0.72f);
        int glassBody = mixRgb(base, 0x162638, 0.36f);
        int glassShade = mixRgb(base, 0x08131F, 0.62f);
        int outerBorder = mixRgb(base, 0x040A12, 0.78f);
        int innerBorder = mixRgb(base, 0xFFFFFF, 0.78f);
        int glow = mixRgb(accent, 0xA8ECFF, 0.45f);
        int inset = mixRgb(base, 0x09131E, 0.74f);
        return new AeroPalette(
                id,
                displayName,
                withAlpha(deepTop, 0xD2),
                withAlpha(deepBottom, 0xE2),
                withAlpha(glassBody, 0x8A),
                0x4CFFFFFF,
                withAlpha(glassShade, 0x4E),
                withAlpha(outerBorder, 0xC8),
                withAlpha(innerBorder, 0x6E),
                0xFFF5FAFF,
                0xFFCBE0F2,
                0xFF8396A8,
                0x66081422,
                withAlpha(accent, 0xFF),
                withAlpha(glow, 0x9C),
                withAlpha(inset, 0x92)
        );
    }

    /** 判断当前调色板是否属于浅色主题。 */
    public boolean isLightTheme() {
        return isLightColor(backdropTop);
    }

    /** 根据背景亮度自动返回高对比度文字色（Material 3 onPrimary / onContainer 保障可读性）。 */
    public static int contrastText(int bgArgb) {
        return isLightColor(bgArgb) ? 0xFF101824 : 0xFFF8FAFF;
    }

    public static boolean isLightColor(int argb) {
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;
        float luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f;
        return luminance > 0.56f;
    }

    public static int withAlpha(int argb, int alpha) {
        int a = Math.max(0, Math.min(255, alpha));
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    public static int scaleAlpha(int argb, float factor) {
        int a = (argb >>> 24) & 0xFF;
        return withAlpha(argb, Math.round(a * Math.max(0f, Math.min(1f, factor))));
    }

    public static int mixRgb(int rgbA, int rgbB, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int r1 = (rgbA >>> 16) & 0xFF, g1 = (rgbA >>> 8) & 0xFF, b1 = rgbA & 0xFF;
        int r2 = (rgbB >>> 16) & 0xFF, g2 = (rgbB >>> 8) & 0xFF, b2 = rgbB & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (r << 16) | (g << 8) | b;
    }

    public static int lerpArgb(int argbA, int argbB, float t) {
        float k = Math.max(0f, Math.min(1f, t));
        int a1 = (argbA >>> 24) & 0xFF, r1 = (argbA >>> 16) & 0xFF, g1 = (argbA >>> 8) & 0xFF, b1 = argbA & 0xFF;
        int a2 = (argbB >>> 24) & 0xFF, r2 = (argbB >>> 16) & 0xFF, g2 = (argbB >>> 8) & 0xFF, b2 = argbB & 0xFF;
        int a = Math.round(a1 + (a2 - a1) * k);
        int r = Math.round(r1 + (r2 - r1) * k);
        int g = Math.round(g1 + (g2 - g1) * k);
        int b = Math.round(b1 + (b2 - b1) * k);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}

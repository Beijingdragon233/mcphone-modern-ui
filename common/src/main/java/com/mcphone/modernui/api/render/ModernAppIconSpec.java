package com.mcphone.modernui.api.render;

import com.mcphone.modernui.api.theme.ModernIconStyle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * 面向下游附属 App 的「三套统一桌面图标风格」声明规范。
 *
 * <p>附属模组只需创建一份 {@code ModernAppIconSpec} 并通过 {@link ModernAppIconRegistry#register}
 * 或 {@link ModernAppIconProvider}（SPI）注册，即可原生融入 MCphone 现代化 UI 的全部三种统一风格：</p>
 * <ul>
 *   <li>{@link ModernIconStyle#MATERIAL_YOU}（莫奈统一）：自动随当前主题深浅色与莫奈主色渲染圆角底板与高对比前景；</li>
 *   <li>{@link ModernIconStyle#COLORFUL_MODERN}（多彩现代）：自动渲染柔和投影、品牌双色竖向渐变底板、顶部高光与纯白符号；</li>
 *   <li>{@link ModernIconStyle#GLASS_AERO}（液态毛玻璃）：自动渲染半透明磨砂底板、顶部玻璃反光、亮边与微染高对比符号。</li>
 * </ul>
 *
 * <p>同时完全兼容玩家在设置中为单个应用开启「使用原本图标」——开启后会自动跳过此规范并直接调用应用原本的
 * {@code IPhoneApp#renderIcon}。</p>
 */
public final class ModernAppIconSpec {

    /**
     * 前景符号自定义绘制回调：调用前系统已按当前风格画好统一圆角底板，并给出适配的高对比前景色 {@code suggestedGlyphArgb}。
     */
    @FunctionalInterface
    public interface GlyphDrawer {
        void draw(GuiGraphicsExtractor g, int x, int y, int size, int suggestedGlyphArgb, ModernIconStyle style);
    }

    /**
     * 完全自定义三风格渲染回调：需要针对三种风格各自完全手绘（如动态时钟、自定义多图层贴图）时使用。
     */
    @FunctionalInterface
    public interface StyleRenderer {
        void render(ModernIconStyle style, GuiGraphicsExtractor g, int x, int y, int size, float partialTick);
    }

    /** 贴图区域描述符（用于单色前景遮罩或分风格独立贴图）。 */
    public record TextureAsset(Identifier texture, int texWidth, int texHeight) {
        public TextureAsset {
            Objects.requireNonNull(texture, "texture");
            texWidth = Math.max(1, texWidth);
            texHeight = Math.max(1, texHeight);
        }
    }

    public static final int DEFAULT_TOP_RGB = 0x5B7CFA;
    public static final int DEFAULT_BOTTOM_RGB = 0x3B5BDB;
    public static final int DEFAULT_COLORFUL_GLYPH_ARGB = 0xFFFFFFFF;
    public static final float DEFAULT_BUILTIN_ICON_PADDING = 0.18f;

    private final int topRgb;
    private final int bottomRgb;
    private final int colorfulGlyphArgb;
    private final ModernUiIcon builtinIcon;
    private final TextureAsset glyphTexture;
    private final float glyphPaddingRatio;
    private final GlyphDrawer glyphDrawer;
    private final Map<ModernIconStyle, TextureAsset> styleTextures;
    private final StyleRenderer styleRenderer;

    private ModernAppIconSpec(Builder b) {
        this.topRgb = b.topRgb & 0x00FFFFFF;
        this.bottomRgb = b.bottomRgb & 0x00FFFFFF;
        this.colorfulGlyphArgb = b.colorfulGlyphArgb;
        this.builtinIcon = b.builtinIcon;
        this.glyphTexture = b.glyphTexture;
        this.glyphPaddingRatio = Math.max(0f, Math.min(0.4f, b.glyphPaddingRatio));
        this.glyphDrawer = b.glyphDrawer;
        this.styleTextures = b.styleTextures.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new EnumMap<>(b.styleTextures));
        this.styleRenderer = b.styleRenderer;
    }

    /** 一行接入：复用内置 40 枚高清 64×64 SDF 矢量图标并指定多彩/毛玻璃配色。 */
    public static ModernAppIconSpec ofIcon(ModernUiIcon icon, int topRgb, int bottomRgb) {
        Objects.requireNonNull(icon, "icon");
        return builder()
                .colors(topRgb, bottomRgb)
                .builtinIcon(icon)
                .build();
    }

    /**
     * 一行接入：提供一张纯白透明底（Alpha 遮罩）前景符号 PNG，自动适配莫奈统一 / 多彩现代 / 液态毛玻璃三套着色。
     */
    public static ModernAppIconSpec ofGlyphTexture(Identifier texture, int texWidth, int texHeight,
                                                   int topRgb, int bottomRgb) {
        return builder()
                .colors(topRgb, bottomRgb)
                .glyphTexture(texture, texWidth, texHeight)
                .build();
    }

    /**
     * 一行接入：使用统一底板 + 自定义前景绘制回调（适合动态/程序化矢量前景）。
     */
    public static ModernAppIconSpec ofGlyphDrawer(GlyphDrawer drawer, int topRgb, int bottomRgb) {
        Objects.requireNonNull(drawer, "drawer");
        return builder()
                .colors(topRgb, bottomRgb)
                .glyphDrawer(drawer)
                .build();
    }

    /** 一行接入：针对三种风格提供完全自定义的绘制实现。 */
    public static ModernAppIconSpec ofStyleRenderer(StyleRenderer renderer) {
        Objects.requireNonNull(renderer, "renderer");
        return builder()
                .styleRenderer(renderer)
                .build();
    }

    public static Builder builder() {
        return new Builder();
    }

    public int topRgb() { return topRgb; }
    public int bottomRgb() { return bottomRgb; }
    public int colorfulGlyphArgb() { return colorfulGlyphArgb; }
    public ModernUiIcon builtinIcon() { return builtinIcon; }
    public TextureAsset glyphTexture() { return glyphTexture; }
    public float glyphPaddingRatio() { return glyphPaddingRatio; }
    public GlyphDrawer glyphDrawer() { return glyphDrawer; }
    public StyleRenderer styleRenderer() { return styleRenderer; }

    public TextureAsset styleTexture(ModernIconStyle style) {
        return style == null ? null : styleTextures.get(style);
    }

    public Map<ModernIconStyle, TextureAsset> styleTextures() {
        return styleTextures;
    }

    public static final class Builder {
        private int topRgb = DEFAULT_TOP_RGB;
        private int bottomRgb = DEFAULT_BOTTOM_RGB;
        private int colorfulGlyphArgb = DEFAULT_COLORFUL_GLYPH_ARGB;
        private ModernUiIcon builtinIcon;
        private TextureAsset glyphTexture;
        private float glyphPaddingRatio = -1f;
        private GlyphDrawer glyphDrawer;
        private final EnumMap<ModernIconStyle, TextureAsset> styleTextures = new EnumMap<>(ModernIconStyle.class);
        private StyleRenderer styleRenderer;

        private Builder() {}

        /** 设置「多彩现代」竖向渐变顶底色（0xRRGGBB）与「液态毛玻璃」微染色基色。 */
        public Builder colors(int topRgb, int bottomRgb) {
            this.topRgb = topRgb & 0x00FFFFFF;
            this.bottomRgb = bottomRgb & 0x00FFFFFF;
            return this;
        }

        /** 设置「多彩现代」风格下前景符号的 ARGB 颜色（默认纯白 {@code 0xFFFFFFFF}）。 */
        public Builder colorfulGlyphColor(int argb) {
            this.colorfulGlyphArgb = argb;
            return this;
        }

        /** 使用内置 40 枚高清 64×64 SDF 矢量图标作为前景符号。 */
        public Builder builtinIcon(ModernUiIcon icon) {
            this.builtinIcon = icon;
            return this;
        }

        /**
         * 使用自定义白色透明底 Alpha 遮罩贴图作为前景符号，三种统一风格均自动着色并贴合底板。
         */
        public Builder glyphTexture(Identifier texture, int texWidth, int texHeight) {
            this.glyphTexture = texture == null ? null : new TextureAsset(texture, texWidth, texHeight);
            return this;
        }

        /**
         * 设置前景符号相对于图标总尺寸的内边距比例（0.0 – 0.40）。
         * <p>未显式设置时：{@link #builtinIcon} 默认 {@code 0.18f}，{@link #glyphTexture} 默认 {@code 0.0f}。</p>
         */
        public Builder glyphPaddingRatio(float ratio) {
            this.glyphPaddingRatio = Math.max(0f, Math.min(0.4f, ratio));
            return this;
        }

        /** 自定义前景绘制回调（统一风格底板会自动先绘制，随后传入推荐高对比前景色）。 */
        public Builder glyphDrawer(GlyphDrawer drawer) {
            this.glyphDrawer = drawer;
            return this;
        }

        /**
         * 为指定统一风格绑定独立整图 PNG（按原色满幅绘制，适合美术为三种风格分别精绘的贴图）。
         * 未绑定的风格会自动回退到底板 + 前景符号配置。
         */
        public Builder styleTexture(ModernIconStyle style, Identifier texture, int texWidth, int texHeight) {
            if (style != null && style.isStyled() && texture != null) {
                this.styleTextures.put(style, new TextureAsset(texture, texWidth, texHeight));
            }
            return this;
        }

        /** 完全接管三种统一风格的绘制逻辑。 */
        public Builder styleRenderer(StyleRenderer renderer) {
            this.styleRenderer = renderer;
            return this;
        }

        public ModernAppIconSpec build() {
            if (this.glyphPaddingRatio < 0f) {
                this.glyphPaddingRatio = (this.glyphTexture == null && this.builtinIcon != null)
                        ? DEFAULT_BUILTIN_ICON_PADDING
                        : 0f;
            }
            return new ModernAppIconSpec(this);
        }
    }
}

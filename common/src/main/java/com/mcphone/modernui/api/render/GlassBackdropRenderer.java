package com.mcphone.modernui.api.render;

import com.november.mcphone.api.client.ui.PhoneCanvas;

/**
 * 可选的真背景模糊（Backdrop Blur）扩展点。
 *
 * <p>默认实现为空操作，依赖 {@link AeroGraphics} 的纯 2D 光学毛玻璃层（零光影冲突、全版本稳定）。
 * 未来在 26.3 平台层或外部着色器插件中可通过 {@link #setActive(GlassBackdropRenderer)} 挂载真实模糊。</p>
 */
@FunctionalInterface
public interface GlassBackdropRenderer {

    GlassBackdropRenderer NONE = (canvas, x, y, width, height, radius) -> {};

    void renderBackdropBlur(PhoneCanvas canvas, int x, int y, int width, int height, int radius);

    final class Holder {
        private static volatile GlassBackdropRenderer active = NONE;

        private Holder() {}

        public static GlassBackdropRenderer active() {
            return active;
        }

        public static void setActive(GlassBackdropRenderer renderer) {
            active = renderer == null ? NONE : renderer;
        }
    }
}

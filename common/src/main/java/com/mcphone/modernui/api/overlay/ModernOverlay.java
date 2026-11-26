package com.mcphone.modernui.api.overlay;

import com.mcphone.modernui.api.render.AeroGraphics;

/**
 * 挂载在 {@link com.mcphone.modernui.api.page.ModernPhonePage} 顶层的模态覆层（如弹窗、底部抽屉）。
 *
 * <p>覆层渲染在当前子页面之上、Toast 之下，自动拦截鼠标与键盘事件，并在手机返回键触发时优先关闭。</p>
 */
public interface ModernOverlay {

    /** 按宿主手机屏幕矩形重新布局。 */
    void layout(int screenX, int screenY, int screenWidth, int screenHeight);

    /** 绘制覆层（含半透明背景遮罩与进出场动画）。 */
    void render(AeroGraphics g);

    /** 请求关闭覆层（触发平滑退场动画）。 */
    void dismiss();

    /** 退场动画是否已完全结束，可由宿主移除。 */
    boolean isFinished();

    /** 是否正在退场中（退场中不再拦截已失效操作或响应重复关闭）。 */
    default boolean isDismissing() { return false; }

    default void tick() {}

    default boolean mouseClicked(double mouseX, double mouseY, int button) { return true; }
    default boolean mouseDragged(double mouseX, double mouseY, int button, double dx, double dy) { return true; }
    default boolean mouseReleased(double mouseX, double mouseY, int button) { return true; }
    default boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) { return true; }
    default boolean keyPressed(int keyCode, int scanCode, int modifiers) { return false; }
    default boolean charTyped(int codePoint, int modifiers) { return false; }
    default boolean capturesKeyboard() { return false; }
    default void onInputCancelled() {}

    /** 响应手机返回键 / ESC，返回 true 表示已消费。 */
    default boolean onBack() {
        dismiss();
        return true;
    }
}

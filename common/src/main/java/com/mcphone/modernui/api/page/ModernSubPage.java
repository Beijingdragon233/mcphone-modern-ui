package com.mcphone.modernui.api.page;

import com.mcphone.modernui.api.component.AeroFab;
import com.mcphone.modernui.api.widget.ModernWidget;

/**
 * 可被推入 {@link ModernPhonePage} 路由栈的子页面。
 *
 * <p>二级/三级附属只需提供一个 {@code ModernSubPage} 即可无缝嵌入宿主 App 的返回栈，
 * 并自动享有平滑页面转场动画与可选的右下角悬浮操作按钮（FAB）。</p>
 */
public interface ModernSubPage {

    String title();

    ModernWidget rootWidget();

    /** 可选：该子页面专属的右下角悬浮操作按钮（FAB），切页时自动随之切换。 */
    default AeroFab floatingActionButton() { return null; }

    default void onEnter() {}

    default void onLeave() {}
}

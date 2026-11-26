package com.mcphone.modernui.api.theme;

import java.util.List;

/**
 * 主题扩展 SPI 接口。
 *
 * <p>附属或“附属的附属”只需实现此接口并在
 * {@code META-INF/services/com.mcphone.modernui.api.theme.ModernUiThemeProvider}
 * 中声明实现类，即可向全局主题列表注册新的毛玻璃配色或主题。</p>
 */
public interface ModernUiThemeProvider {
    List<ModernUiTheme> provideThemes();
}

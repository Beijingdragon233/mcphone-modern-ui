package com.mcphone.modernui.api.render;

/**
 * 桌面 App 三风格图标扩展 SPI 接口。
 *
 * <p>附属模组只需实现此接口，并在资源目录添加
 * {@code META-INF/services/com.mcphone.modernui.api.render.ModernAppIconProvider}
 * 写入实现类全限定名，即可在客户端自动注册自定义应用的三套统一风格图标，无需关心模组加载顺序。</p>
 */
public interface ModernAppIconProvider {

    @FunctionalInterface
    interface Registrar {
        void register(String appId, ModernAppIconSpec spec);
    }

    /** 注册本附属模组的所有桌面 App 三风格图标规范。 */
    void registerIcons(Registrar registrar);
}

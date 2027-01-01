package com.mcphone.modernui.mixin;

/**
 * 纯逻辑条件 Mixin 启用判定（不依赖 SpongePowered Mixin 接口，供 {@link ModernUiMixinPlugin} 与跨平台自测共用）。
 */
public final class ModernUiMixinPolicy {

    private ModernUiMixinPolicy() {}

    /** 根据宿主 MCphone 类结构判定条件 Mixin 是否应启用。 */
    public static boolean shouldApply(String mixinClassName, boolean hasHomeDragIcon, boolean hasFolderPanel) {
        if (mixinClassName == null) return true;
        if (mixinClassName.endsWith(".HomeDragIconMixin")) {
            // MCphone 1.13.0 移除了 HomeDragIcon，旧版宿主仍保留该类
            return hasHomeDragIcon;
        }
        if (mixinClassName.endsWith(".HomeGridLegacyFolderMixin")) {
            // MCphone 1.12.x 专属 6 参文件夹底板接管；1.13.0+ 改由 HomeGridV13FolderMixin 7 参入口接管
            return !hasFolderPanel;
        }
        if (mixinClassName.endsWith(".FolderPanelMixin")
                || mixinClassName.endsWith(".HomeBackdropV13Mixin")
                || mixinClassName.endsWith(".HomeGridV13FolderMixin")) {
            // MCphone 1.13.0+ 新增 FolderPanel、3 参 drawFrostedPanel 与 7 参 drawFolderImage
            return hasFolderPanel;
        }
        return true;
    }
}

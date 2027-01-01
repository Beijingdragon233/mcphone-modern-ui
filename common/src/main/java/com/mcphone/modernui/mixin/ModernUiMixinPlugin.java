package com.mcphone.modernui.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Mixin 配置插件：按宿主 MCphone 实际类结构跳过已移除的可选目标，避免控制台出现无害但令人困惑的警告。
 */
public final class ModernUiMixinPlugin implements IMixinConfigPlugin {

    private static final String HOME_DRAG_ICON_RESOURCE = "com/november/mcphone/core/client/HomeDragIcon.class";
    private static final String FOLDER_PANEL_RESOURCE = "com/november/mcphone/core/client/home/FolderPanel.class";

    private boolean hasHomeDragIcon;
    private boolean hasFolderPanel;

    @Override
    public void onLoad(String mixinPackage) {
        ClassLoader loader = ModernUiMixinPlugin.class.getClassLoader();
        this.hasHomeDragIcon = loader != null && loader.getResource(HOME_DRAG_ICON_RESOURCE) != null;
        this.hasFolderPanel = loader != null && loader.getResource(FOLDER_PANEL_RESOURCE) != null;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return ModernUiMixinPolicy.shouldApply(mixinClassName, this.hasHomeDragIcon, this.hasFolderPanel);
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

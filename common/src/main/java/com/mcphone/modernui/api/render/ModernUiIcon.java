package com.mcphone.modernui.api.render;

import com.mcphone.modernui.client.render.FunctionalIconAtlas;

import java.util.Locale;

/**
 * MCphone 现代化 UI 内置高清矢量功能图标库（40 枚 64×64 抗锯齿 SDF 图标）。
 *
 * <p>单张 512×320 线性过滤 SDF 图集懒加载生成，支持任意尺寸（7px – 48px）无锯齿缩放与任意主题着色，
 * 供主控中心、{@code mcphone-online-reader}、{@code mcphone-browser} 及所有下游附属直接调用。</p>
 */
public enum ModernUiIcon {
    // 书架 / 阅读 / 书源 / 通用导航（完整覆盖在线阅读全部 22 枚功能图标）
    SHELF,
    SEARCH,
    GLOBE,
    RSS,
    LINK,
    GRID,
    LIST,
    MORE,
    BACK,
    CHECK,
    REFRESH,
    IMPORT,
    TOC,
    TYPE,
    CONTRAST,
    CLOSE,
    PLAY,
    CHEVRON_LEFT,
    CHEVRON_RIGHT,
    TRASH,
    STOP,
    SHIELD,

    // 通用应用功能扩展图标（18 枚）
    PAUSE,
    HOME,
    SETTINGS,
    PLUS,
    MINUS,
    EDIT,
    COPY,
    SHARE,
    BOOKMARK,
    STAR,
    HEART,
    FOLDER,
    FILTER,
    MENU,
    CHEVRON_UP,
    CHEVRON_DOWN,
    SUN,
    MOON;

    /** 默认标准小图标尺寸（9px，与 MCphone 紧凑移动端控件对齐）。 */
    public static final int DEFAULT_SIZE = 9;

    /** 在 {@code (x, y)} 处以默认尺寸（9×9）绘制图标。 */
    public void draw(AeroGraphics g, int x, int y, int argb) {
        draw(g, x, y, DEFAULT_SIZE, argb);
    }

    /** 在 {@code (x, y)} 处以指定 {@code size × size} 绘制高清抗锯齿图标。 */
    public void draw(AeroGraphics g, int x, int y, int size, int argb) {
        if (g == null) return;
        FunctionalIconAtlas.draw(g.raw(), this, x, y, size, argb);
    }

    /** 以 {@code (cx, cy)} 为中心绘制指定尺寸图标。 */
    public void drawCentered(AeroGraphics g, int cx, int cy, int size, int argb) {
        draw(g, cx - size / 2, cy - size / 2, size, argb);
    }

    /** 按名称安全查找图标（支持忽略大小写与 {@code CHEV_L}/{@code CHEV_R} 简写别名）。 */
    public static ModernUiIcon byName(String raw) {
        if (raw == null || raw.isBlank()) return null;
        String norm = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        if ("CHEV_L".equals(norm)) return CHEVRON_LEFT;
        if ("CHEV_R".equals(norm)) return CHEVRON_RIGHT;
        for (ModernUiIcon icon : values()) {
            if (icon.name().equals(norm)) {
                return icon;
            }
        }
        return null;
    }
}

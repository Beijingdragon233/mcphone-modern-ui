package com.mcphone.modernui.api.compat;

/**
 * 从真正的 Modern UI 模组（{@code icyllis.modernui} / {@code modernui}）同步读取的只读数据快照。
 *
 * <p>供 MCphone 现代化UI 本体以及所有下游附属/多级子附属查询，无需对 Modern UI 建立编译期硬依赖。</p>
 */
public record ExternalModernUiData(
        /** 运行时是否检测到 Modern UI (icyllis.modernui) 模组类 */
        boolean modLoaded,
        /** 是否成功读取到 Modern UI 的运行时字段或配置文件数据 */
        boolean dataAvailable,
        /** 数据来源说明（runtime / config / none） */
        String source,
        /** 是否开启背景模糊 */
        boolean blurEnabled,
        /** 模糊半径（Modern UI 默认约 7..12） */
        int blurRadius,
        /** 是否开启圆角形状 */
        boolean roundedShapes,
        /** 提取的主强调色（ARGB，来自 Modern UI 的边框色/强调色） */
        int accentColor,
        /** 提取的背景色（ARGB，来自 Modern UI 的背景色配置） */
        int backgroundColor,
        /** Modern UI 配置的首选 TrueType 字体名称（若可用） */
        String primaryFontFamily
) {
    public static final ExternalModernUiData UNAVAILABLE = new ExternalModernUiData(
            false, false, "none",
            true, 8, true,
            0xFF7CA7F8, 0xE0111318,
            ""
    );

    /** 是否处于可用联动状态（装了 Modern UI 或本地存在 Modern UI 配置文件）。 */
    public boolean isLinked() {
        return modLoaded || dataAvailable;
    }

    /** 以十六进制字符串格式返回主色（如 #7CA7F8）。 */
    public String accentHex() {
        return String.format("#%06X", accentColor & 0x00FFFFFF);
    }
}

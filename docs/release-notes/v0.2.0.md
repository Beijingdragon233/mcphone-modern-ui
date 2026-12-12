## Highlights / 更新亮点

- **Minecraft 26.4 Support (Fabric & NeoForge)** / **新增 Minecraft 26.4 双端支持**：
  - Added `26.4-fabric` (Fabric Loader `0.20.1`, Fabric API `0.169.3+26.4`, Loom `1.19.7`) and `26.4-neoforge` (NeoForge `26.4.0.0-beta`, ModDevGradle `2.0.150`).
  - Added `compat/mc264` platform adapter using `GuiPipeline.TEXTURED` and `TextureResources.from2dImage` + `ExternalTextureProvider` with linear `GpuSampler` filtering for HiDPI SDF surfaces.
  - Added `org.lwjgl:lwjgl-bom` `prefer` resolution rule in `gradle/modernui-neoforge.gradle` for Gradle 9 compatibility.
- **Built-in Home App Icon Styles (18 HiDPI SDF Icons × 4 Styles)** / **内置 18 套高清 SDF 桌面图标样式（含在线阅读与浏览器）**：
  - Added 4 switchable icon styles (`MATERIAL_YOU`, `COLORFUL_MODERN`, `GLASS_AERO`, `VANILLA`) with persisted config and live dropdown switcher in the control center.
  - Covers all 15 built-in MCphone apps plus `mcphone-online-reader`, `mcphone-browser`, `mcphone-modern-ui`, modern folder plates, and adaptive framing for third-party addons.
- **Built-in Functional UI Icon Library (`ModernUiIcon`, 40 Icons)** / **内置 40 枚应用通用高清功能图标库 (`ModernUiIcon`)**：
  - Single 512×320 linear-filtered 64×64 SDF atlas covering all 22 reader/bookshelf/source icons (`SHELF`, `SEARCH`, `GLOBE`, `RSS`, `LINK`, `GRID`, `LIST`, `MORE`, `BACK`, `CHECK`, `REFRESH`, `IMPORT`, `TOC`, `TYPE`, `CONTRAST`, `CLOSE`, `PLAY`, `CHEVRON_LEFT`, `CHEVRON_RIGHT`, `TRASH`, `STOP`, `SHIELD`) plus 18 general app UI icons (`PAUSE`, `HOME`, `SETTINGS`, `PLUS`, `MINUS`, `EDIT`, `COPY`, `SHARE`, `BOOKMARK`, `STAR`, `HEART`, `FOLDER`, `FILTER`, `MENU`, `CHEVRON_UP`, `CHEVRON_DOWN`, `SUN`, `MOON`).
  - Exposed via `ModernUiIcon`, `AeroGraphics.drawIcon(...)`, and `AeroButton.icon(...)`.
- **Automated CurseForge / Modrinth Host Dependencies** / **自动声明主模组必选前置**：
  - Updated `release.yml` and `publish-existing.yml` to declare `mcphone-more-versions(required)` / `F3K6x4sG(required)` for `26.1.2-fabric`, `26.2-*`, `26.3-*`, and `26.4-*`, and `mcphone(required)` for upstream targets (`1.20.1-*`, `1.21.1-*`, `1.21.11-*`, `26.1.2-neoforge`).

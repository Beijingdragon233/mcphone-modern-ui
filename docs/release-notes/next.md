## Highlights / 更新亮点

- **Minecraft 26.4 Support (Fabric & NeoForge)** / **新增 Minecraft 26.4 双端支持**：
  - Added `26.4-fabric` (Fabric Loader `0.20.1`, Fabric API `0.169.3+26.4`, Loom `1.19.7`) and `26.4-neoforge` (NeoForge `26.4.0.0-beta`, ModDevGradle `2.0.150`).
  - Added `compat/mc264` platform adapter using `GuiPipeline.TEXTURED` and `TextureResources.from2dImage` + `ExternalTextureProvider` with linear `GpuSampler` filtering for HiDPI SDF surfaces.
  - Added `org.lwjgl:lwjgl-bom` `prefer` resolution rule in `gradle/modernui-neoforge.gradle` for Gradle 9 compatibility.
- **Automated CurseForge / Modrinth Host Dependencies** / **自动声明主模组必选前置**：
  - Updated `release.yml` and `publish-existing.yml` to declare `mcphone-more-versions(required)` / `F3K6x4sG(required)` for `26.1.2-fabric`, `26.2-*`, `26.3-*`, and `26.4-*`, and `mcphone(required)` for upstream targets (`1.20.1-*`, `1.21.1-*`, `1.21.11-*`, `26.1.2-neoforge`).

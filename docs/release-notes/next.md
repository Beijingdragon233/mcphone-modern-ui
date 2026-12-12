## Highlights / 更新亮点

- **Review-Safe Core (`SystemAccentProvider` SPI)** / **核心零外部进程调用，拆离系统探针**：
  - Removed all `ProcessBuilder` / OS CLI (`reg` / `defaults` / `gsettings`) calls from `SystemAccentBridge` and replaced them with a pure-Java `SystemAccentProvider` SPI (`ServiceLoader` + `registerProvider(...)`).
  - OS accent color & dark/light theme sync is now provided optionally by **325的神秘妙妙库 (`lib325`)**; without it, `mcphone-modern-ui` stays 100% pure JVM with zero subprocesses.
- **Cleaner Optional Reflection** / **精简软联动反射**：
  - Removed unnecessary `setAccessible(true)` calls in `ModernUiExternalBridge` and `ImBlockerBridge` in favor of public API lookups (`getField` / `getMethod`).
- **Metadata Hygiene** / **完善模组元数据**：
  - Added open-source `homepage`, `sources`, and `issues` links across `fabric.mod.json`, `neoforge.mods.toml`, and `mods.toml`, plus optional `lib325` suggestion.

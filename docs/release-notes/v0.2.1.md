## Highlights / 更新亮点

- **Per-App Original Icon Override** / **新增按应用单独使用原本图标功能**：
  - Added `originalIconApps` persistence in `ModernUiConfigStore` and runtime management APIs in `ModernUiHostConfig` (`getOriginalIconApps`, `isOriginalIconApp`, `setOriginalIconApp`, `toggleOriginalIconApp`, `setOriginalIconApps`, `clearOriginalIconApps`).
  - Added a dedicated **"单独应用原本图标" / "Per-App Original Icons"** management sub-page in the Modern UI control center with live per-app icon previews, instant tap-to-toggle switches, and one-tap **Follow All / All Original** actions.
  - Added `HomeDragIconMixin` (`require = 0`) so dragging icons on the home screen stays consistent with both global icon styles and per-app original icon settings.
- **Public 3-Style Unified Icon API for Addons** / **新增面向第三方附属的三套统一桌面图标风格公开 API**：
  - Added `ModernAppIconSpec`, `ModernAppIconRegistry`, and `ModernAppIconProvider` (SPI via `META-INF/services/com.mcphone.modernui.api.render.ModernAppIconProvider`) in `com.mcphone.modernui.api.render`.
  - Supports 4 zero-boilerplate integration modes: built-in 40 HiDPI SDF icons (`ofIcon`), single white alpha-mask PNG (`ofGlyphTexture`), per-style bespoke PNGs (`styleTexture`), and dynamic foreground drawers (`ofGlyphDrawer` / `ofStyleRenderer`).
  - Exposed unified plate & icon helpers directly on `ModernAppIconRegistry` (`drawStyledPlate`, `resolveGlyphColor`, `renderSpec`, `renderAppIcon`) and `AeroGraphics` (`drawStyledIcon`, `drawStyledIconPlate`, `drawAppIcon`), automatically respecting per-app original icon overrides.

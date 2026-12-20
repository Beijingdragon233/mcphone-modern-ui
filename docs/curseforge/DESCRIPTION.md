<!--
========================================================================
CurseForge 后台快速填写参考（不要把这段注释贴进 Description 正文）
========================================================================
Project Name:     MCphone Modern UI
Short Summary (EN, 114 chars):
  Material 3 Expressive & Aero frosted-glass UI library and non-invasive chrome engine for MCphone add-ons (1.20.1–26.4.1).
Short Summary (Bilingual, 134 chars):
  Material 3 Expressive & Aero glass UI SDK and non-invasive host chrome for MCphone | MCphone 现代化 UI 前置组件库与全局外观引擎
Primary Category: Library / API (or Cosmetic / Utility & QoL)
Secondary:        Addons, Cosmetic
License:          MIT
Source URL:       https://github.com/Beijingdragon233/mcphone-modern-ui
Issues URL:       https://github.com/Beijingdragon233/mcphone-modern-ui/issues
Avatar File:      docs/curseforge/avatar-512.png  (512×512 PNG)
Gallery Files:
  1. docs/curseforge/gallery-01-hero.png      — Hero Overview (Phone + Tablet Chrome & SDK)
  2. docs/curseforge/gallery-02-themes.png    — 5 Monet Dynamic Themes + Classic Win7 Aero Glass
  3. docs/curseforge/gallery-03-sdk.png       — Responsive UI Components, Adaptive Rail & IME Support
  4. docs/curseforge/gallery-04-versions.png  — Full 12-Target Compatibility Matrix (MC 1.20.1–26.3)
========================================================================
以下正文可直接整体复制粘贴到 CurseForge 的 Project Description（Markdown 模式）
========================================================================
-->

# MCphone Modern UI

![MCphone Modern UI Hero](https://raw.githubusercontent.com/Beijingdragon233/mcphone-modern-ui/main/docs/curseforge/gallery-01-hero.png)

A standalone **client-side UI library** and **non-invasive visual chrome engine** for the **MCphone** add-on ecosystem (`MCphone >= 1.12.0`).

Built around **Material 3 Expressive** dynamic Monet color palettes (with a nostalgic **Windows 7 Aero frosted-glass** preset), **MCphone Modern UI** upgrades the look and feel of your in-game phone and tablet while giving add-on authors a complete, responsive UI SDK — with **zero modifications to MCphone's source code**.

> **Client-side only** — safe to install on clients playing on any server running MCphone `1.12.0+`.

---

## For Players: Non-Invasive Visual Upgrade

All host enhancements use optional (`require = 0`) client mixins and automatically stay out of the way in off-hand HUD and Alt-interact modes:

- **Refined Phone & Tablet Chrome** — Matte titanium frame, frosted Monet status bar, subtle bottom gesture bar, and soft wallpaper ambient vignette.
- **Pull-Down Quick Control Center** — Click or pull down from the status bar (in full-screen device mode) to switch themes, toggle frosted glass blur, adjust ambient glow, surface solidity, corner radius, or sync system / Modern UI accent colors on the fly.
- **5 Built-in Monet Themes + Classic Win7 Aero** — *Pixel Cobalt*, *Glacier Light*, *Monet Sage*, *Expressive Coral*, *Aurora Lavender*, plus *Retro Win7 Aero Glass* and custom theme extensions via SPI.
- **Elevated Notifications & Folders** — Rounded floating Monet toast cards and frosted-glass home-screen folder backdrops.
- **Seamless CJK / IME Typing** — Built-in **IMBlocker 7.x** native `FocusContainer` linkage (with automatic fallback for older IMBlocker / IngameIME) and MC 26.3 SDL3 `TextInputManager` support, so Chinese/Japanese/Korean input works cleanly inside modern add-on text fields without manual whitelist edits.
- **Modern UI (icyllis) Soft Integration** — Automatically syncs accent colors when Modern UI is installed (including Modern UI 3.14 compatibility).

![Built-in Monet & Aero Themes](https://raw.githubusercontent.com/Beijingdragon233/mcphone-modern-ui/main/docs/curseforge/gallery-02-themes.png)

---

## For Add-on Developers: Complete Responsive UI SDK

Build polished, multi-version MCphone add-ons once without rewriting rendering, scrolling, scaling, or input code for each Minecraft version:

- **Pages, Routing & Overlays** — `ModernPhonePage` & `ModernSubPage` with animated push/pop transitions, `AeroDialog`, draggable `AeroBottomSheet`, `AeroFab`, and inverse-pill toasts.
- **Phone & Tablet Responsive Layouts** — `AeroColumn`, `AeroRow`, `AeroScrollView` (damped inertia + crisp scissor clipping at 75%–300% UI scale), `AeroTabScaffold` (automatically switches between Phone Bottom Nav Bar and Tablet Side Navigation Rail via `.adaptiveRail(true)`), `AeroSplitPane`, and `AeroResponsiveLayout`.
- **Rich Component Library** — `AeroCard`, `AeroLabel`, `AeroButton`, `AeroSwitch`, `AeroSlider`, `AeroProgressBar`, `AeroBottomNavBar`, `AeroSegmentedButton`, `AeroChip` / `AeroChipGroup`, `AeroListTile`, `AeroDropdown`, `AeroImage`, `AeroTextField`, and multiline `AeroTextArea`.
- **Cross-Version Input & Theme SPI** — Unified `ModernKeyCodes` (GLFW + MC 26.3 SDL3), `ModernTextInputBridge`, `ImBlockerBridge`, and zero-coupling custom theme registration via `META-INF/services/com.mcphone.modernui.api.theme.ModernUiThemeProvider`.

![Responsive UI SDK & Native IME](https://raw.githubusercontent.com/Beijingdragon233/mcphone-modern-ui/main/docs/curseforge/gallery-03-sdk.png)

---

## Supported Minecraft Versions (14 Targets)

![14 MC 1.20+ Targets](https://raw.githubusercontent.com/Beijingdragon233/mcphone-modern-ui/main/docs/curseforge/gallery-04-versions.png)

| Minecraft | Loaders | Java |
|---|---|---|
| **26.4.1** | NeoForge, Fabric | Java 25 |
| **26.3** | NeoForge, Fabric | Java 25 |
| **26.2** | NeoForge, Fabric | Java 25 |
| **26.1.2** | NeoForge, Fabric | Java 25 |
| **1.21.11** | NeoForge, Fabric | Java 21 |
| **1.21.1** | NeoForge, Fabric | Java 21 |
| **1.20.1** | Fabric, Forge | Java 17 |

### Requirements
- **Required:** [MCphone](https://www.curseforge.com/minecraft/mc-mods/mcphone) `>= 1.12.0` (or [MCphone - More Versions](https://www.curseforge.com/minecraft/mc-mods/mcphone-more-versions) for MC `26.2` / `26.3` / `26.4.1` & `26.1.2-fabric`)
- **Required on Fabric:** Fabric API
- **Optional:** IMBlocker (native IME focus integration), Modern UI (accent sync)

---

## Installation

1. Download the JAR matching your exact **Minecraft version** and **mod loader** (NeoForge / Fabric / Forge).
2. Place it in your client's `mods/` folder alongside `MCphone >= 1.12.0`.
3. Launch Minecraft — open your phone or tablet and pull down from the status bar to customize your theme!

## Source, License & Credits
- **Source Code & Developer Docs:** [github.com/Beijingdragon233/mcphone-modern-ui](https://github.com/Beijingdragon233/mcphone-modern-ui)
- **License:** MIT
- **Built for:** [MCphone](https://github.com/november521/mcphone) by **november521**

---

# MCphone 现代化UI（简体中文）

面向 **MCphone** 附属生态（及多级子附属）的**独立客户端 UI 前置组件库与全局外观引擎**。

默认采用 **Material 3 Expressive 莫奈动态视觉**（兼顾怀旧 **Win7 Aero 毛玻璃** 预设），**零修改 MCphone 本体源码**，最低仅需 `MCphone >= 1.12.0`。仅需安装在**客户端**即可生效。

## 面向玩家：非侵入式整机视觉升级
- **哑光金属中框与高清系统栏**：自定义圆角外壳、莫奈磨砂状态栏、底部手势小白条、壁纸上下柔光氛围渐变。
- **顶部下拉快捷控制中心**：在全屏手机/平板界面中点击或下拉状态栏即可滑出控制面板，实时调节主题、毛玻璃模糊、氛围光晕、系统/Modern UI 取色、实体度与圆角弧度。
- **内置 5 套莫奈主题 + 经典 Win7 Aero**：曜石蓝、冰川白、莫奈鼠尾草、晚霞珊瑚橙、极光薰衣草、怀旧 Win7 毛玻璃，并支持附属通过 SPI 扩展自定义主题。
- **通知卡片与桌面文件夹美化**：悬浮莫奈圆角通知卡片与毛玻璃文件夹面板；副手 HUD 与 Alt 原地交互态自动隔离保护，不干扰游戏视野。
- **输入法与生态零配置联动**：原生对接 **IMBlocker 7.x**（自动回退兼容旧版 IMBlocker / IngameIME）与 MC 26.3 SDL3 输入法桥接，无需手动改白名单即可在现代附属输入框内顺畅输入中文；安装 **Modern UI** 时自动同步配色（兼容 3.14）。

## 面向附属开发者：开箱即用的跨版本 UI SDK
- **页面路由与模态覆层**：`ModernPhonePage` / `ModernSubPage`（平滑视差转场）、`AeroDialog`、`AeroBottomSheet`、`AeroFab` 与胶囊 Toast。
- **手机/平板自适应布局**：`AeroColumn`、`AeroRow`、`AeroScrollView`（阻尼惯性滚动 + 75%–300% 缩放精准裁剪）、`AeroTabScaffold`（支持手机底部导航栏与平板侧边导航轨自动切换）、`AeroSplitPane`、`AeroResponsiveLayout`。
- **完整控件体系**：卡片、按钮、开关、滑块、进度条、分段按钮、流式标签组、列表项、下拉抽屉、图标/物品图组件、单行/多行文本框与跨版本键码抽象。

## 支持版本与前置要求
- **覆盖全部 14 个 MC 1.20+ 目标**：`26.4.1` / `26.3` / `26.2` / `26.1.2`（NeoForge & Fabric，Java 25）、`1.21.11` / `1.21.1`（NeoForge & Fabric，Java 21）、`1.20.1`（Fabric & Forge，Java 17）。
- **必需前置**：`MCphone >= 1.12.0`（Fabric 端需安装对应版本 Fabric API）。
- **可选联动**：`IMBlocker`、`Modern UI`。
- **源码与开发文档**：[github.com/Beijingdragon233/mcphone-modern-ui](https://github.com/Beijingdragon233/mcphone-modern-ui)（MIT 开源协议）。

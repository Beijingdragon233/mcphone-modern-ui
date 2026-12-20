# MCphone 现代化UI (`mcphone-modern-ui`)

![MCphone Modern UI](docs/curseforge/gallery-01-hero.png)

[![Build & Test](https://github.com/Beijingdragon233/mcphone-modern-ui/actions/workflows/build.yml/badge.svg)](https://github.com/Beijingdragon233/mcphone-modern-ui/actions/workflows/build.yml)
[![CurseForge](https://img.shields.io/badge/CurseForge-1851403-F16436?logo=curseforge&logoColor=white)](https://www.curseforge.com/projects/1851403)

面向 **MCphone** 附属生态（以及“附属的附属”多级扩展）的独立客户端 UI 前置组件库与全局外观引擎。  
默认采用 **Material 3 Expressive 莫奈动态视觉**（兼顾怀旧 **Win7 Aero 毛玻璃** 预设），**零修改 MCphone 本体源码**，最低仅需 `MCphone >= 1.12.0`。

---

## 多版本支持矩阵（共 14 个官方 / 社区 MC 1.20+ 目标）

所有目标共享同一套 `common/` 组件库、主题系统、动画引擎、国际化和非侵入宿主 Mixin，通过 `compat/<version>` 适配层与 `loaders/<loader>` 入口统一编译并通过 `ModernUiSelfTest` 自测：

| Minecraft | 加载器 | Java | 兼容层 | Gradle 目录 | Maven Artifact ID |
|---|---|---|---|---|---|
| `26.4.1` | NeoForge | 25 | `mc264` | `platforms/26.4-neoforge` | `mcphone-modern-ui-26.4.1-neoforge` |
| `26.4.1` | Fabric | 25 | `mc264` | `platforms/26.4-fabric` | `mcphone-modern-ui-26.4.1-fabric` |
| `26.3` | NeoForge | 25 | `mc263` | `platforms/26.3-neoforge` | `mcphone-modern-ui-26.3-neoforge` |
| `26.3` | Fabric | 25 | `mc263` | `platforms/26.3-fabric` | `mcphone-modern-ui-26.3-fabric` |
| `26.2` | NeoForge | 25 | `mc262` | `platforms/26.2-neoforge` | `mcphone-modern-ui-26.2-neoforge` |
| `26.2` | Fabric | 25 | `mc262` | `platforms/26.2-fabric` | `mcphone-modern-ui-26.2-fabric` |
| `26.1.2` | NeoForge | 25 | `mc261` | `platforms/26.1.2-neoforge` | `mcphone-modern-ui-26.1.2-neoforge` |
| `26.1.2` | Fabric | 25 | `mc261` | `platforms/26.1.2-fabric` | `mcphone-modern-ui-26.1.2-fabric` |
| `1.21.11` | NeoForge | 21 | `mc12111` | `platforms/1.21.11-neoforge` | `mcphone-modern-ui-1.21.11-neoforge` |
| `1.21.11` | Fabric | 21 | `mc12111` | `platforms/1.21.11-fabric` | `mcphone-modern-ui-1.21.11-fabric` |
| `1.21.1` | NeoForge | 21 | `mc1211` | `platforms/1.21.1-neoforge` | `mcphone-modern-ui-1.21.1-neoforge` |
| `1.21.1` | Fabric | 21 | `mc1211` | `platforms/1.21.1-fabric` | `mcphone-modern-ui-1.21.1-fabric` |
| `1.20.1` | Fabric | 17 | `mc1201` | `platforms/1.20.1-fabric` | `mcphone-modern-ui-1.20.1-fabric` |
| `1.20.1` | Forge | 17 | `mc1201` | `platforms/1.20.1-forge` | `mcphone-modern-ui-1.20.1-forge` |

> 目标清单元数据位于 [`targets.json`](targets.json)。

---

## 核心特性

### 1. 宿主外观增强（非侵入 `require = 0` Mixin）
- **哑光金属中框与高清系统栏**：自定义圆角外壳、莫奈磨砂状态栏、底部手势小白条、壁纸上下柔光氛围渐变。
- **顶部下拉快捷控制中心**：在非 HUD 模式下点击状态栏或从状态栏向下拖动即可滑出控制面板，随时调节莫奈主题、毛玻璃模糊、氛围光晕、系统/Modern UI 取色、界面实体度与圆角弧度。
- **消息通知与桌面文件夹美化**：`PhoneToast` 悬浮莫奈圆角通知卡片（自动适配 `drawToast` 与 `draw` 双签名，弹簧弹性滑入/退场）与 `HomeBackdrop` 毛玻璃文件夹面板。
- **系统级物理弹簧动效引擎**：
  - 桌面与文件夹图标悬停轻浮与按压回弹；
  - 点开 App 从精确图标位置在虚拟屏幕内空间放大展开（桌面立即退场不残留），退出应用时当前显示窗口实时缩回对应桌面/文件夹图标并伴随底层桌面景深浮现；
  - 聊天底部导航栏（`聊天 / 联系人 / 发现 / 我`）同级切换时底栏原地锚定不动，上方内容按左右方位轻滑；应用内子页区分右进压栈与左退出栈；
  - 支持在「现代化UI → 外观设置」中切换四档动效风格（**灵动弹簧** / **柔和顺滑** / **疾速干脆** / **减弱动效**）并自动持久化。
- **HUD 隔离保护与安全降级**：副手 HUD 与 Alt 原地交互态自动跳过全屏 GPU 模糊，所有宿主 Mixin 均标记 `require = 0`，不破坏 MCphone 升级兼容性。
- **完整客户端国际化（i18n）**：完整对称的 `zh_cn.json` / `en_us.json` 词条，无头单测环境下自动降级。

### 2. 面向下游附属的完整 UI SDK
- **页面宿主与路由转场**：`ModernPhonePage` + `ModernSubPage` 开箱提供标题栏、多级路由栈（`push`/`pop` 平滑滑入视差动画）、模态覆层栈（`showDialog`/`showBottomSheet`/`showOverlay`）、悬浮操作按钮（`setFab` / `floatingActionButton()`）与反色胶囊 Toast（`showToast`）。
- **完整组件库**：
  - **布局容器**：`AeroColumn`、`AeroRow`、`AeroScrollView`（阻尼惯性滚动 + 严格裁剪适配 75%–300% 缩放）、`AeroTabScaffold`（支持手机底部导航栏与平板侧边导航轨 `adaptiveRail` 自动切换）、`AeroSplitPane`（主从双栏切分）、`AeroResponsiveLayout`（手机竖屏 / 平板横屏自适应容器）
  - **基础控件**：`AeroCard`、`AeroLabel`、`AeroButton`（支持窄按钮自适应内边距）、`AeroSwitch`、`AeroSlider`、`AeroProgressBar`
  - **高频组件**：`AeroBottomNavBar`（滑动选中胶囊 + 未读角标）、`AeroSegmentedButton`、`AeroChip` / `AeroChipGroup`（流式自动换行，单选/多选）、`AeroFab`（方圆/胶囊扩展悬浮按钮，按压回弹 + 水波纹）、`AeroListTile`（按压反馈 + 水波纹）、`AeroDropdown`（弹出底部抽屉单选）、`AeroImage`（贴图 / `ItemStack` 物品图标 / 圆形首字母头像）、`AeroShimmer`（流光骨架屏加载占位）
  - **动效物理 API**：`SpringValue`（二阶阻尼弹簧引擎）、`MotionProfile`（四档全局动效预设）、`RippleEffect`（点击扩散水波纹）、`MotionEasing`（Material 3 Emphasized 缓动曲线）、`SmoothValue`（自动响应减弱动效）、`AeroGraphics#withTransform`（跨版本 2D 位移/缩放矩阵封装）
  - **文本输入**：`AeroTextField`（光标定位、双击全选、Shift 选区、Ctrl+A/C/X/V 剪贴板、密码掩码、一键清空）、`AeroTextArea`（多行编辑、自动折行、Enter 换行、滚轮滚动、字数统计）
  - **模态覆层**：`AeroDialog`（确认弹窗）、`AeroBottomSheet`（可向下拖动把手关闭的底部抽屉）、`ModernOverlay`（自定义覆层接口）
- **跨版本输入、MC 26.3 SDL3 与 IMBlocker 完整兼容**：
  - `ModernKeyCodes`：跨版本无歧义识别 MC 26.3 SDL3 与传统 GLFW 键码及修饰位。
  - `ModernTextInputBridge`：聚焦时自动激活 MC 26.3 `TextInputManager`（`SDL_StartTextInput`）并上报光标屏幕区域，确保中英文输入与系统输入法候选框跟随光标。
  - `ImBlockerBridge`：零配置对接 **IMBlocker 7.x** 原生 `FocusContainer` / `FocusableWidget`（并自动回退兼容旧版 IMBlocker / IngameIME），无需玩家手动改白名单即可在 `AeroTextField` / `AeroTextArea` 内正常呼出中文输入法。
- **全局主题与软联动**：
  - 内置 5 套 Material 3 Expressive 莫奈主题 + 怀旧 Win7 Aero 预设，支持通过 `META-INF/services/com.mcphone.modernui.api.theme.ModernUiThemeProvider` SPI 扩展自定义主题。
  - `SystemAccentBridge` 提供零进程调用的 `SystemAccentProvider` SPI（安装可选扩展 **325的神秘妙妙库 (`lib325`)** 后自动读取系统主题色与明暗模式）；`ModernUiExternalBridge` 在安装 Modern UI (icyllis) 时自动联动配色与配置（含客户端就绪守卫与 Modern UI 3.14 兼容）。

---

## 仓库目录结构

```text
mcphone-modern-ui/
├── common/                 # 跨版本共享的 API、组件、主题、i18n、Mixin 与无头自测
├── compat/                 # MC 版本渲染/输入/贴图适配层 (mc264/mc263/mc262/mc261/mc12111/mc1211/mc1201)
├── loaders/                # 加载器客户端入口 (neoforge/fabric/forge)
├── gradle/                 # 共享构建脚本与模组元数据模板
├── platforms/              # 14 个独立目标构建工程（本地 MCphone jar 放入各自 libs/）
├── targets.json            # 14 个目标的版本与编译配置清单
└── build-all.ps1           # Windows 一键全版本构建、自测并收集产物到 dist/
```

---

## 下游附属快速接入

### 1. 发布到本地 Maven 或直接引入 Jar
先将对应版本的 `mcphone-*.jar`（`>= 1.12.0`）放入 `platforms/<target>/libs/`，然后构建并发布到本地 Maven：

```powershell
# 构建单个目标（例如 26.3-neoforge 或 1.21.1-fabric）
cd platforms\26.3-neoforge
.\gradlew.bat check build publishToMavenLocal

# 或一键构建全部 14 个目标（自动选择 JDK 17 / 21 / 25）
.\build-all.ps1 -PublishMavenLocal
```

下游附属 `build.gradle` 示例（将 `<target>` 替换为表中的目标名，如 `26.3-neoforge`、`1.21.1-fabric`、`1.20.1-forge`）：

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    compileOnly "com.mcphone.modernui:mcphone-modern-ui-<target>:0.3.0"
    localRuntime "com.mcphone.modernui:mcphone-modern-ui-<target>:0.3.0"
}
```

模组依赖声明示例：

- **NeoForge** (`META-INF/neoforge.mods.toml`) / **Forge** (`META-INF/mods.toml`)：
```toml
[[dependencies.${mod_id}]]
modId = "mcphonemodernui"
type = "required"
versionRange = "[0.3.0,)"
ordering = "AFTER"
side = "CLIENT"
```
- **Fabric** (`fabric.mod.json`)：
```json
"depends": {
  "mcphonemodernui": ">=0.3.0"
}
```

---

## 代码示例

### 1. 多 Tab 页面 + FAB + 弹窗 / 底部抽屉

```java
package com.example.myaddon;

import com.mcphone.modernui.api.component.*;
import com.mcphone.modernui.api.overlay.AeroBottomSheet;
import com.mcphone.modernui.api.overlay.AeroDialog;
import com.mcphone.modernui.api.page.ModernPhonePage;
import com.mcphone.modernui.api.page.ModernSubPage;
import com.mcphone.modernui.api.widget.*;

import java.util.List;

public final class MyAddonPage extends ModernPhonePage {

    public MyAddonPage() {
        super();
        setRoot(buildHome());
    }

    private ModernSubPage buildHome() {
        AeroTabScaffold scaffold = new AeroTabScaffold();

        AeroColumn homeCol = new AeroColumn().padding(2).gap(6);
        AeroCard card = homeCol.add(new AeroCard());
        card.add(new AeroLabel("我的附属主页").style(AeroLabel.Style.TITLE));
        card.add(new AeroDropdown("模式", List.of("标准", "精简", "高级"), 0)
                .host(this)
                .onSelected((idx, val) -> showToast("已选: " + val)));
        card.add(new AeroButton("弹出确认框", () -> showDialog(
                new AeroDialog("确认操作")
                        .message("点击确认后立即生效。")
                        .negativeButton("取消", null)
                        .positiveButton("确认", () -> showToast("操作成功"))
        )).accent(true));

        AeroColumn noteCol = new AeroColumn().padding(2).gap(6);
        AeroCard noteCard = noteCol.add(new AeroCard());
        AeroTextField titleField = noteCard.add(new AeroTextField("标题...").clearable(true));
        AeroTextArea bodyArea = noteCard.add(new AeroTextArea("正文内容...").maxLength(300).height(64));
        noteCard.add(new AeroButton("保存", () -> showToast("已保存 " + titleField.text() + " (" + bodyArea.text().length() + "字)"))
                .accent(true));

        scaffold.addTab("home", "◎", "主页", new AeroScrollView(homeCol));
        scaffold.addTab("note", "✎", "编辑", new AeroScrollView(noteCol));

        AeroFab fab = new AeroFab("+", "新建", () -> showBottomSheet(
                new AeroBottomSheet("快捷操作")
                        .addAction("切到编辑页", true, () -> scaffold.selectTab(1))
                        .addAction("提示消息", () -> showToast("来自底部抽屉"))
        ));

        return new ModernSubPage() {
            @Override public String title() { return "示例附属"; }
            @Override public ModernWidget rootWidget() { return scaffold; }
            @Override public AeroFab floatingActionButton() { return fab; }
        };
    }
}
```

### 2. 通过 SPI 注册自定义主题（适合多级子附属）

1. 实现 `ModernUiThemeProvider`：
```java
package com.example.myaddon;

import com.mcphone.modernui.api.theme.*;
import java.util.List;

public final class MyThemeProvider implements ModernUiThemeProvider {
    @Override
    public List<ModernUiTheme> provideThemes() {
        AeroPalette sakura = AeroPalette.fromMaterialSeed("myaddon_sakura", "樱花粉", 0xFFFF8FB1, false);
        return List.of(ModernUiTheme.of(sakura));
    }
}
```
2. 在资源目录新增 `META-INF/services/com.mcphone.modernui.api.theme.ModernUiThemeProvider`，写入实现类全限定名即可自动被主题注册表发现。

### 3. 附属 App 接入三套统一桌面图标风格（莫奈统一 / 多彩现代 / 液态毛玻璃）

下游附属可通过 `ModernAppIconRegistry`（或在 `META-INF/services/com.mcphone.modernui.api.render.ModernAppIconProvider` 中声明 SPI）为自家 App 注册三风格统一图标，且自动兼容玩家在「现代化UI → 单独应用原本图标」中为单个应用切回原本图标：

```java
import com.mcphone.modernui.api.render.ModernAppIconRegistry;
import com.mcphone.modernui.api.render.ModernAppIconSpec;
import com.mcphone.modernui.api.render.ModernUiIcon;
import com.mcphone.modernui.api.theme.ModernIconStyle;

// 方式 A（零贴图）：直接复用内置 40 枚 64×64 高清 SDF 矢量图标 + 品牌渐变色
ModernAppIconRegistry.register("myaddon:bookmarks",
        ModernAppIconSpec.ofIcon(ModernUiIcon.BOOKMARK, 0x38BDF8, 0x2563EB));

// 方式 B（单张白色透明底遮罩 PNG）：自动适配莫奈统一 / 多彩现代 / 液态毛玻璃三种底板与前景色
ModernAppIconRegistry.register("myaddon:calc",
        ModernAppIconSpec.ofGlyphTexture(CALC_GLYPH_PNG, 64, 64, 0x34D399, 0x059669));

// 方式 C（三风格各自精绘独立 PNG）
ModernAppIconRegistry.register("myaddon:art_app",
        ModernAppIconSpec.builder()
                .styleTexture(ModernIconStyle.MATERIAL_YOU, TEX_MONET, 64, 64)
                .styleTexture(ModernIconStyle.COLORFUL_MODERN, TEX_COLORFUL, 64, 64)
                .styleTexture(ModernIconStyle.GLASS_AERO, TEX_GLASS, 64, 64)
                .build());

// 方式 D（统一底板 + 动态/自定义前景）：系统画好当前风格底板并传入高对比前景色 fgArgb
ModernAppIconRegistry.register("myaddon:live_clock",
        ModernAppIconSpec.ofGlyphDrawer((g, x, y, size, fgArgb, style) -> {
            // 使用 fgArgb 在 (x, y, size, size) 内绘制动态前景
        }, 0x468EF7, 0x1E4ED8));
```

若需在附属页面内部直接绘制统一风格底板或图标，也可直接调用 `AeroGraphics#drawStyledIcon`、`AeroGraphics#drawStyledIconPlate` 或 `ModernAppIconRegistry#drawStyledPlate`。

### 4. 自定义业务组件（跨附属复用）
继承 `AbstractModernWidget`（或实现 `ModernWidget`）即可放进任意 `AeroColumn` / `AeroRow` / `AeroScrollView` / `AeroCard`，如涉及自定义键盘快捷键，推荐使用 `ModernKeyCodes` 兼容 MC 26.3 SDL3 与 GLFW。

---

## API 包结构速查

| 包名 | 职责 |
|---|---|
| `com.mcphone.modernui.api.page` | `ModernPhonePage`、`ModernSubPage` |
| `com.mcphone.modernui.api.widget` | `ModernWidget`、`AbstractModernWidget`、`AeroColumn`、`AeroRow`、`AeroScrollView`、`AeroTabScaffold`、`AeroSplitPane`、`AeroResponsiveLayout` |
| `com.mcphone.modernui.api.component` | `AeroCard`、`AeroLabel`、`AeroButton`、`AeroSwitch`、`AeroSlider`、`AeroProgressBar`、`AeroTextField`、`AeroTextArea`、`AeroBottomNavBar`、`AeroSegmentedButton`、`AeroChip`、`AeroChipGroup`、`AeroFab`、`AeroListTile`、`AeroDropdown`、`AeroImage`、`AeroShimmer` |
| `com.mcphone.modernui.api.overlay` | `ModernOverlay`、`AeroDialog`、`AeroBottomSheet` |
| `com.mcphone.modernui.api.input` | `ModernKeyCodes`、`ModernTextInputBridge` |
| `com.mcphone.modernui.api.i18n` | `ModernI18n`（客户端多语言翻译与无头降级辅助） |
| `com.mcphone.modernui.api.theme` | `ModernUiTheme`、`AeroPalette`、`VisualStyle`、`ModernIconStyle`、`ModernUiThemeRegistry`、`ModernUiThemeProvider` |
| `com.mcphone.modernui.api.render` | `AeroGraphics`、`GlassBackdropRenderer`、`ModernUiIcon`、`ModernAppIconSpec`、`ModernAppIconRegistry`、`ModernAppIconProvider` |
| `com.mcphone.modernui.api.motion` | `SpringValue`、`MotionProfile`、`RippleEffect`、`MotionEasing`、`SmoothValue` |
| `com.mcphone.modernui.api.config` | `ModernUiHostConfig`、`ModernUiConfigStore` |
| `com.mcphone.modernui.api.compat` | `SystemAccentBridge`、`ModernUiExternalBridge`、`ImBlockerBridge` |

---

## 本地构建与自测

```powershell
# 一键全版本构建 + 自测（产物收集至 dist/）
.\build-all.ps1

# 仅构建指定版本（例如 26.3-neoforge 与 1.20.1-forge）
.\build-all.ps1 -Targets @('26.3-neoforge', '1.20.1-forge')
```

> JDK 要求：`26.x` 需要 JDK 25；`1.21.x` 与 `1.20.1-fabric`（Gradle JVM）需要 JDK 21；`1.20.1-forge`（Gradle 8.8）需要 JDK 17。可通过环境变量 `JAVA_HOME_17` / `JAVA_HOME_21` / `JAVA_HOME_25` 指定路径。

---

## GitHub Actions 自动构建与发版

- **持续集成（[`.github/workflows/build.yml`](.github/workflows/build.yml)）**：每次推送或 PR 到 `main` 时自动校验 `targets.json` 与版本脚本，并行构建并运行全部 14 个目标的 `ModernUiSelfTest` 自测，自动从 `november521/mcphone` / `Beijingdragon233/mcphone_fabric` 的最新 Release（或上游源码回退）获取对应 MCphone 前置包。
- **一键发版（[`.github/workflows/release.yml`](.github/workflows/release.yml)）**：在 GitHub Actions 页面手动触发 `Release`，可选 `current` / `patch` / `minor` / `major` / `promote` / `custom` 与渠道 `release` / `beta` / `alpha`（支持 `dry_run` 试跑），并行编译打包全部 14 个目标并自动打 Tag、创建 GitHub Release；若配置了 `MODRINTH_ID` / `MODRINTH_TOKEN` 或 `CURSEFORGE_ID` / `CURSEFORGE_TOKEN`，还会自动同步发布到对应平台。

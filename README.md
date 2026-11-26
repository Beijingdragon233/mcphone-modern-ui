# MCphone 现代化UI (`mcphone-modern-ui`)

面向 **MCphone** 附属生态（以及“附属的附属”多级扩展）的独立客户端 UI 前置组件库与全局外观引擎。  
默认采用 **Material 3 Expressive 莫奈动态视觉**（兼顾怀旧 **Win7 Aero 毛玻璃** 预设），**零修改 MCphone 本体源码**。

---

## 核心特性

### 1. 宿主外观增强（非侵入 `require = 0` Mixin）
- **哑光金属中框与高清系统栏**：自定义圆角外壳、莫奈磨砂状态栏、底部手势小白条、壁纸上下柔光氛围渐变。
- **顶部下拉快捷控制中心**：在非 HUD 模式下点击状态栏或从状态栏向下拖动即可滑出控制面板，随时调节莫奈主题、毛玻璃模糊、氛围光晕、系统/Modern UI 取色、界面实体度与圆角弧度。
- **消息通知与桌面文件夹美化**：`PhoneToast` 悬浮莫奈圆角通知卡片与 `HomeBackdrop` 毛玻璃文件夹面板。
- **HUD 隔离保护与安全降级**：副手 HUD 与 Alt 原地交互态自动跳过全屏 GPU 模糊，所有宿主 Mixin 均标记 `require = 0`，不破坏 MCphone 升级兼容性。

### 2. 面向下游附属的完整 UI SDK
- **页面宿主与路由转场**：`ModernPhonePage` + `ModernSubPage` 开箱提供标题栏、多级路由栈（`push`/`pop` 平滑滑入视差动画）、模态覆层栈（`showDialog`/`showBottomSheet`/`showOverlay`）、悬浮操作按钮（`setFab` / `floatingActionButton()`）与反色胶囊 Toast（`showToast`）。
- **完整组件库**：
  - **布局容器**：`AeroColumn`、`AeroRow`、`AeroScrollView`（阻尼惯性滚动 + 严格裁剪适配 75%–300% 缩放）、`AeroTabScaffold`（内容区 + 底部导航栏一体化脚手架）
  - **基础控件**：`AeroCard`、`AeroLabel`、`AeroButton`、`AeroSwitch`、`AeroSlider`、`AeroProgressBar`
  - **高频组件**：`AeroBottomNavBar`（滑动选中胶囊 + 未读角标）、`AeroSegmentedButton`、`AeroChip` / `AeroChipGroup`（流式自动换行，单选/多选）、`AeroFab`（方圆/胶囊扩展悬浮按钮）、`AeroListTile`、`AeroDropdown`（弹出底部抽屉单选）、`AeroImage`（贴图 / `ItemStack` 物品图标 / 圆形首字母头像）
  - **文本输入**：`AeroTextField`（光标定位、双击全选、Shift 选区、Ctrl+A/C/X/V 剪贴板、密码掩码、一键清空）、`AeroTextArea`（多行编辑、自动折行、Enter 换行、滚轮滚动、字数统计）
  - **模态覆层**：`AeroDialog`（确认弹窗）、`AeroBottomSheet`（可向下拖动把手关闭的底部抽屉）、`ModernOverlay`（自定义覆层接口）
- **MC 26.3 SDL3 输入完整兼容**：
  - `ModernKeyCodes`：跨版本无歧义识别 MC 26.3 SDL3 与传统 GLFW 键码及修饰位。
  - `ModernTextInputBridge`：聚焦时自动激活 MC 26.3 `TextInputManager`（`SDL_StartTextInput`）并上报光标屏幕区域，确保中英文输入与系统输入法候选框跟随光标。
- **全局主题与软联动**：
  - 内置 5 套 Material 3 Expressive 莫奈主题 + 怀旧 Win7 Aero 预设，支持通过 `META-INF/services/com.mcphone.modernui.api.theme.ModernUiThemeProvider` SPI 扩展自定义主题。
  - `SystemAccentBridge` 自动读取系统主题色与明暗模式；`ModernUiExternalBridge` 在安装 Modern UI (icyllis) 时自动联动配色与配置。

---

## 下游附属快速接入（Minecraft 26.3 NeoForge）

### 1. 发布或引入依赖
在本仓库执行以下命令发布到本地 Maven 仓库（或直接将 `platforms/26.3-neoforge/build/libs/mcphone-modern-ui-26.3-neoforge-0.1.0.jar` 放入下游 `libs/`）：

```powershell
cd platforms\26.3-neoforge
.\gradlew.bat check build publishToMavenLocal
```

下游附属 `build.gradle` 示例：

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    compileOnly "com.mcphone.modernui:mcphone-modern-ui-26.3-neoforge:0.1.0"
    localRuntime "com.mcphone.modernui:mcphone-modern-ui-26.3-neoforge:0.1.0"
}
```

下游附属 `neoforge.mods.toml` 声明依赖：

```toml
[[dependencies.${mod_id}]]
modId = "mcphonemodernui"
type = "required"
versionRange = "[0.1.0,)"
ordering = "AFTER"
side = "CLIENT"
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

### 3. 自定义业务组件（跨附属复用）
继承 `AbstractModernWidget`（或实现 `ModernWidget`）即可放进任意 `AeroColumn` / `AeroRow` / `AeroScrollView` / `AeroCard`，如涉及自定义键盘快捷键，推荐使用 `ModernKeyCodes` 兼容 MC 26.3 SDL3 与 GLFW。

---

## API 包结构速查

| 包名 | 职责 |
|---|---|
| `com.mcphone.modernui.api.page` | `ModernPhonePage`、`ModernSubPage` |
| `com.mcphone.modernui.api.widget` | `ModernWidget`、`AbstractModernWidget`、`AeroColumn`、`AeroRow`、`AeroScrollView`、`AeroTabScaffold` |
| `com.mcphone.modernui.api.component` | `AeroCard`、`AeroLabel`、`AeroButton`、`AeroSwitch`、`AeroSlider`、`AeroProgressBar`、`AeroTextField`、`AeroTextArea`、`AeroBottomNavBar`、`AeroSegmentedButton`、`AeroChip`、`AeroChipGroup`、`AeroFab`、`AeroListTile`、`AeroDropdown`、`AeroImage` |
| `com.mcphone.modernui.api.overlay` | `ModernOverlay`、`AeroDialog`、`AeroBottomSheet` |
| `com.mcphone.modernui.api.input` | `ModernKeyCodes`、`ModernTextInputBridge` |
| `com.mcphone.modernui.api.i18n` | `ModernI18n`（客户端多语言翻译与无头降级辅助） |
| `com.mcphone.modernui.api.theme` | `ModernUiTheme`、`AeroPalette`、`VisualStyle`、`ModernUiThemeRegistry`、`ModernUiThemeProvider` |
| `com.mcphone.modernui.api.render` | `AeroGraphics`、`GlassBackdropRenderer` |
| `com.mcphone.modernui.api.motion` | `SmoothValue` |
| `com.mcphone.modernui.api.config` | `ModernUiHostConfig`、`ModernUiConfigStore` |
| `com.mcphone.modernui.api.compat` | `SystemAccentBridge`、`ModernUiExternalBridge` |

---

## 本地构建与自测

```powershell
cd platforms\26.3-neoforge
.\gradlew.bat check build --offline
```

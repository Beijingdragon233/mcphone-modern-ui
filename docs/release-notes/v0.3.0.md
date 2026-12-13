## ✨ 新增：物理弹簧动效引擎（Motion Engine）

### 1. 系统级手机空间动效（非侵入 `require = 0`）
- **桌面与文件夹图标触感**：悬停轻微浮起缩放（1.08×），按下弹性回弹（0.88×），松手自然回位。
- **App 图标原点放大展开**：点开桌面或文件夹内应用时，桌面立即退场不残留，新页面从被点击图标的精确位置平滑放大展开，全程严格裁剪在虚拟手机屏幕内，零越界溢出。
- **退出应用实时缩回图标**：返回或按下 Home 退出应用时，当前显示的应用窗口在约 230ms 内实时缩回对应的桌面图标（从文件夹内启动的应用自动缩回对应桌面文件夹图标），同时底层真实桌面伴随景深平滑浮现；动画中途若玩家立即发起新操作，自动零延迟落位，不吃输入、不污染会话状态。
- **底部导航栏锚定与子页方向感知**：
  - 聊天底部导航栏（`聊天 / 联系人 / 发现 / 我`）同级切换时底栏本身原地锚定不动、不缩放，仅上方内容区按标签左右方位轻滑切换；
  - 应用内深层子页区分「右进压栈」与「左退出栈」，符合真实手机直觉；
  - `PhoneToast` 通知卡片与文件夹展开/收起全面接入弹性动效。
- **四档全局动效预设**：可在「现代化UI → 外观设置」下拉菜单中自由切换 **灵动弹簧（Expressive）** / **柔和顺滑（Gentle）** / **疾速干脆（Snappy）** / **减弱动效（Reduced）**，自动持久化保存。

### 2. 面向下游附属的公开动效与微交互 API
- 新增 `com.mcphone.modernui.api.motion` 完整物理动效工具：`SpringValue`（无条件稳定二阶阻尼弹簧）、`MotionProfile`、`RippleEffect`（点击位置扩散水波纹）、`MotionEasing`（Material 3 Emphasized 缓动曲线），`SmoothValue` 同步支持减弱动效模式。
- 新增 `AeroShimmer` 流光骨架屏加载占位组件（并在内置「组件实验室」中提供实时预览）。
- 新增跨全版本（1.20.1–26.4）的 `AeroGraphics#withTransform` / `pushTransform` / `popTransform` 2D 变换封装。
- 全面升级 `AeroButton`、`AeroListTile`、`AeroFab`（按压回弹 + 水波纹）、`AeroDialog`、`AeroBottomSheet`、`AeroTabScaffold` 与 `ModernPhonePage`（弹性展开/退场与路由转场）。

## 🐛 修复与稳定性
- 修复附属页面（如在线阅读等 `ADDON_PAGE`）在页面转场外层裁剪激活时，与 MCphone `healLeakedScissor` 兜底机制冲突导致 `Scissor stack underflow` 崩溃的问题。
- 补全无头自测套件 `ModernUiSelfTest`（覆盖弹簧物理、水波纹、骨架屏、图标原点展开/缩回、文件夹图标缩回、底栏左右切换及子页压栈/出栈断言），全部 14 个版本目标编译自测通过。

package com.mcphone.modernui.client.host;

import com.mcphone.modernui.api.config.ModernUiHostConfig;
import com.mcphone.modernui.api.motion.MotionProfile;
import com.mcphone.modernui.api.motion.SpringValue;

import java.util.HashMap;
import java.util.Map;

/**
 * MCphone 系统级动效协调器：
 * <ul>
 *   <li>桌面/文件夹图标悬停浮起与按压回弹；</li>
 *   <li>App 从精确图标位置空间放大展开（{@link TransitionKind#APP_OPEN}），桌面景深微退；</li>
 *   <li>退出 App 时当前显示窗口实时缩回对应桌面图标（{@link TransitionKind#APP_CLOSE}），桌面同步浮现；</li>
 *   <li>底部导航栏同级标签页按左右方向轻滑切换（{@link TransitionKind#TAB_SWITCH}），底部栏原地锚定不动；</li>
 *   <li>应用内子页按层级区分右进（{@link TransitionKind#SUB_PAGE_PUSH}）与左退（{@link TransitionKind#SUB_PAGE_POP}）；</li>
 *   <li>文件夹弹性展开/收起。</li>
 * </ul>
 *
 * <p>所有转场输出均自带严格限制在虚拟屏幕内容区内的动态裁剪矩形（{@link ClipRect}），
 * 确保任意弹簧进度（含过冲阶段）都不会超出手机虚拟屏幕边界。</p>
 *
 * <p>纯数学物理状态机，无任何 Minecraft GUI 类依赖，可直接参与无头自测。</p>
 */
public final class PhoneMotionController {

    public enum TransitionKind {
        NONE,
        APP_OPEN,
        APP_CLOSE,
        RETURN_HOME,
        FOLDER_OPEN,
        FOLDER_CLOSE,
        TAB_SWITCH,
        SUB_PAGE_PUSH,
        SUB_PAGE_POP
    }

    /** 虚拟屏幕本地坐标系下的裁剪矩形，始终保证落在虚拟屏幕内容区内。 */
    public record ClipRect(int left, int top, int right, int bottom) {
        public boolean isValid() {
            return right > left && bottom > top;
        }
    }

    /**
     * 单帧页面空间变换与配套裁剪框（均为虚拟屏幕本地坐标）。
     *
     * @param tx            水平平移
     * @param ty            垂直平移
     * @param pivotX        缩放支点 X
     * @param pivotY        缩放支点 Y
     * @param scale         缩放系数
     * @param clip          虚拟屏幕内裁剪框
     * @param progress      归一化动效进度 {@code [0, 1]}（展开为 0→1，关闭缩回也为 0→1）
     * @param kind          当前生效的转场类型
     */
    public record Transform(float tx, float ty, float pivotX, float pivotY, float scale,
                            ClipRect clip, float progress, TransitionKind kind) {
        public static final Transform IDENTITY = new Transform(0f, 0f, 0f, 0f, 1f, null, 1f, TransitionKind.NONE);

        public Transform(float tx, float ty, float pivotX, float pivotY, float scale, ClipRect clip) {
            this(tx, ty, pivotX, pivotY, scale, clip, 1f, TransitionKind.NONE);
        }

        public boolean isIdentity() {
            return Math.abs(tx) < 0.01f
                    && Math.abs(ty) < 0.01f
                    && Math.abs(scale - 1f) < 0.001f
                    && clip == null;
        }

        public boolean hasClip() {
            return clip != null && clip.isValid();
        }

        /** 是否需要在转场窗口下方渲染真实桌面作为景深底层（仅退出应用缩回图标阶段需要，点开图标时桌面立即退场不残留）。 */
        public boolean needsDesktopBackdrop() {
            return kind == TransitionKind.APP_CLOSE;
        }

        /** 底层桌面景深缩放：退出应用缩回图标时桌面平滑浮回（0.94→1.0）。 */
        public float desktopBackdropScale() {
            float pc = clamp(progress, 0f, 1f);
            if (kind == TransitionKind.APP_CLOSE) {
                return lerp(0.94f, 1.0f, pc);
            }
            return 1.0f;
        }

        /** 底层桌面压暗遮罩透明度（0..1），帮助缩回中的前景 App 窗口清晰分离。 */
        public float desktopDimAlpha() {
            float pc = clamp(progress, 0f, 1f);
            if (kind == TransitionKind.APP_CLOSE) {
                return (1f - pc) * 0.28f;
            }
            return 0f;
        }

        /** 前景缩回窗口毛玻璃底托不透明度（仅 APP_CLOSE 使用，防止半透明应用在缩回过程中透出底下桌面图标）。 */
        public float windowSurfaceAlpha() {
            float pc = clamp(progress, 0f, 1f);
            if (kind == TransitionKind.APP_CLOSE) {
                float exit = 1f - Math.max(0f, (pc - 0.72f) / 0.28f);
                return exit * 0.90f;
            }
            return 0f;
        }
    }

    /** 记录的图标起点有效时间窗口（1.8 秒内有效，防止快捷键或控制中心误用陈旧点击位置）。 */
    private static final long ORIGIN_FRESH_NANOS = 1_800_000_000L;

    /** 关闭缩回判定完成阈值：临界阻尼在 ~230ms 抵达 0.962，避免尾部漫长拖延。 */
    private static final float CLOSE_FINISH_THRESHOLD = 0.962f;

    private static volatile boolean globalPointerDown;
    private static volatile float globalPointerX = -10000f;
    private static volatile float globalPointerY = -10000f;

    // 最近悬停的桌面/文件夹图标精确矩形（虚拟屏幕本地坐标）
    private static volatile float hoveredIconX = Float.NaN;
    private static volatile float hoveredIconY = Float.NaN;
    private static volatile float hoveredIconSize = Float.NaN;
    private static volatile boolean hoveredIconIsDesktop;

    // 最近一次点击锁定的启动原点（桌面图标或文件夹内图标）
    private static volatile float lastLaunchOriginX = Float.NaN;
    private static volatile float lastLaunchOriginY = Float.NaN;
    private static volatile float lastLaunchOriginSize = Float.NaN;
    private static volatile long lastLaunchOriginNanos;

    // 最近一次点击锁定的桌面网格原点（桌面 App 图标或桌面文件夹图标），用于退出应用时精准缩回桌面图标
    private static volatile float lastDesktopOriginX = Float.NaN;
    private static volatile float lastDesktopOriginY = Float.NaN;
    private static volatile float lastDesktopOriginSize = Float.NaN;
    private static volatile long lastDesktopOriginNanos;

    // 当前帧底部导航栏抵消水平位移（仅在 TAB_SWITCH 帧内非零，使底部栏原地锚定不动）
    private static volatile float activeTabCounterTx;

    private static final Map<String, SpringValue> ICON_SCALES = new HashMap<>();
    private static long lastIconFrameNanos;
    private static float lastIconDt = 0.016f;

    /** 展开类弹性弹簧（带细腻过冲，用于 APP_OPEN / FOLDER_OPEN）。 */
    private final SpringValue openSpring = SpringValue.spatial(1f);
    /** 临界阻尼平滑弹簧（无回弹拖尾，用于 APP_CLOSE / TAB_SWITCH / SUB_PAGE）。 */
    private final SpringValue crispSpring = new SpringValue(1f, 430f, 0.97f);

    private TransitionKind transitionKind = TransitionKind.NONE;
    private boolean useCrispSpring;
    private int tabSlideDirection = 1;

    // 当前正在播放的转场的起点/终点图标坐标
    private float transitionOriginX;
    private float transitionOriginY;
    private float transitionOriginSize;
    private boolean hasTransitionOrigin;

    // 当前打开文件夹在桌面上的图标原点（用于从文件夹内打开 App 后，退出时缩回该桌面文件夹图标）
    private float activeFolderOriginX;
    private float activeFolderOriginY;
    private float activeFolderOriginSize;
    private boolean hasActiveFolderOrigin;

    // 当前已打开 App 对应的桌面图标原点（跨 App 内子页持久保留，直到退出回桌面）
    private float activeAppCloseOriginX;
    private float activeAppCloseOriginY;
    private float activeAppCloseOriginSize;
    private boolean hasActiveAppCloseOrigin;

    private String lastModeName;
    private boolean lastFolderOpen;
    private long lastFrameNanos;
    private boolean hostHandlesAppTransitions;
    private boolean hostHandlesFolderTransitions;

    private static final boolean DEFAULT_HOST_APP_TRANSITIONS =
            hasClassResource("com/november/mcphone/core/client/AppTransitionRenderer.class");
    private static final boolean DEFAULT_HOST_FOLDER_TRANSITIONS =
            hasClassResource("com/november/mcphone/core/client/anim/FolderTransition.class");

    private static boolean hasClassResource(String resourcePath) {
        ClassLoader loader = PhoneMotionController.class.getClassLoader();
        return loader != null && loader.getResource(resourcePath) != null;
    }

    /** 宿主 MCphone 是否自带原生应用开合动画（如 1.13.0+ 的 AppTransitionRenderer）。 */
    public static boolean hostHasNativeAppTransitions() {
        return DEFAULT_HOST_APP_TRANSITIONS;
    }

    /** 宿主 MCphone 是否自带原生文件夹展开/收起动画（如 1.13.0+ 的 FolderTransition）。 */
    public static boolean hostHasNativeFolderTransitions() {
        return DEFAULT_HOST_FOLDER_TRANSITIONS;
    }

    /** 按当前运行环境自动同步宿主原生动画标记。 */
    public void detectHostNativeTransitions() {
        setHostNativeTransitions(DEFAULT_HOST_APP_TRANSITIONS, DEFAULT_HOST_FOLDER_TRANSITIONS);
    }

    public static void updatePointer(double localX, double localY) {
        globalPointerX = (float) localX;
        globalPointerY = (float) localY;
    }

    /** 记录当前帧鼠标悬停的图标精确边界（默认视为桌面图标）。 */
    public static void recordHoveredIcon(int x, int y, int size) {
        recordHoveredIcon(x, y, size, true);
    }

    /** 记录当前帧鼠标悬停的桌面/文件夹内图标精确边界。 */
    public static void recordHoveredIcon(int x, int y, int size, boolean onDesktop) {
        if (size <= 0) return;
        hoveredIconX = x;
        hoveredIconY = y;
        hoveredIconSize = size;
        hoveredIconIsDesktop = onDesktop;
    }

    /** 直接锁定指定图标矩形作为启动原点（默认视为桌面图标）。 */
    public static void recordLaunchOriginRect(int x, int y, int size) {
        recordLaunchOriginRect(x, y, size, true);
    }

    /**
     * 直接锁定指定 App/文件夹图标矩形作为启动/缩回原点。
     *
     * @param onDesktop {@code true} 表示位于主屏桌面网格（同步刷新关闭缩回目标）；
     *                  {@code false} 表示位于展开文件夹内（仅作为展开起点，保留原桌面文件夹图标作为关闭缩回目标）。
     */
    public static void recordLaunchOriginRect(int x, int y, int size, boolean onDesktop) {
        if (size <= 0) return;
        float cx = x + size * 0.5f;
        float cy = y + size * 0.5f;
        long now = System.nanoTime();
        lastLaunchOriginX = cx;
        lastLaunchOriginY = cy;
        lastLaunchOriginSize = size;
        lastLaunchOriginNanos = now;
        if (onDesktop) {
            lastDesktopOriginX = cx;
            lastDesktopOriginY = cy;
            lastDesktopOriginSize = size;
            lastDesktopOriginNanos = now;
        }
    }

    public static void setPointerDown(boolean down, double localX, double localY) {
        globalPointerDown = down;
        globalPointerX = (float) localX;
        globalPointerY = (float) localY;
        if (down) {
            float lx = (float) localX;
            float ly = (float) localY;
            if (!Float.isNaN(hoveredIconX) && !Float.isNaN(hoveredIconY) && hoveredIconSize > 0f
                    && lx >= hoveredIconX - 4f && lx <= hoveredIconX + hoveredIconSize + 4f
                    && ly >= hoveredIconY - 4f && ly <= hoveredIconY + hoveredIconSize + 4f) {
                recordLaunchOriginRect(
                        Math.round(hoveredIconX), Math.round(hoveredIconY),
                        Math.round(hoveredIconSize), hoveredIconIsDesktop);
            }
        }
    }

    public static void setActiveTabCounterTx(float counterTx) {
        activeTabCounterTx = counterTx;
    }

    public static float activeTabCounterTx() {
        return activeTabCounterTx;
    }

    public static void clearPointerState() {
        globalPointerDown = false;
        globalPointerX = -10000f;
        globalPointerY = -10000f;
        hoveredIconX = Float.NaN;
        hoveredIconY = Float.NaN;
        hoveredIconSize = Float.NaN;
        hoveredIconIsDesktop = false;
        lastLaunchOriginX = Float.NaN;
        lastLaunchOriginY = Float.NaN;
        lastLaunchOriginSize = Float.NaN;
        lastLaunchOriginNanos = 0L;
        lastDesktopOriginX = Float.NaN;
        lastDesktopOriginY = Float.NaN;
        lastDesktopOriginSize = Float.NaN;
        lastDesktopOriginNanos = 0L;
        activeTabCounterTx = 0f;
        ICON_SCALES.clear();
        lastIconFrameNanos = 0L;
    }

    public static boolean isPointerDown() {
        return globalPointerDown;
    }

    public static float pointerX() {
        return globalPointerX;
    }

    public static float pointerY() {
        return globalPointerY;
    }

    /** 在每帧开始渲染桌面网格时调用一次，刷新本帧图标弹簧步长。 */
    public static void beginIconFrame() {
        long now = System.nanoTime();
        lastIconDt = lastIconFrameNanos == 0L
                ? 0.016f
                : Math.max(0.001f, Math.min(0.05f, (now - lastIconFrameNanos) / 1_000_000_000f));
        lastIconFrameNanos = now;
    }

    /** 计算桌面或文件夹内单个图标/文件夹底板的弹性缩放系数（悬停 1.08× 微浮，按下 0.88× 回弹）。 */
    public static float updateIconScale(String key, boolean hovered, boolean pressed) {
        MotionProfile profile = ModernUiHostConfig.getMotionProfile();
        if (!ModernUiHostConfig.isHostAeroEnabled() || !profile.isRichEffectsEnabled() || key == null) {
            return 1f;
        }
        if (ICON_SCALES.size() > 128) {
            ICON_SCALES.clear();
        }
        SpringValue spring = ICON_SCALES.computeIfAbsent(key, k -> SpringValue.snappy(1f));
        float target = pressed ? 0.88f : (hovered ? 1.08f : 1.0f);
        spring.setTarget(target);
        return spring.update(lastIconDt);
    }

    /** 图标悬停轻微上浮像素（与缩放同步呈现立体悬浮感）。 */
    public static float iconLiftY(float scale) {
        if (scale <= 1.001f) return 0f;
        return -Math.min(1.4f, (scale - 1f) * 12f);
    }

    /** 判断两个页面模式是否同属底部导航栏的平级标签页（如聊天 App 的 聊天 / 联系人 / 发现 / 我）。 */
    public static int bottomTabIndex(String modeName) {
        if (modeName == null) return -1;
        return switch (modeName) {
            case "CHAT" -> 0;
            case "CHAT_CONTACTS" -> 1;
            case "CHAT_DISCOVER" -> 2;
            case "CHAT_PROFILE" -> 3;
            default -> -1;
        };
    }

    /** 返回各内置页面的导航层级深度，用于判断应用内子页是「右进压栈」还是「左退出栈」。 */
    public static int pageHierarchyDepth(String modeName) {
        if (modeName == null || "MAIN".equals(modeName)) return 0;
        return switch (modeName) {
            // 三级子页
            case "APP_MANAGER_DETAIL", "CHAT_GROUP_DETAILS", "CHAT_PHOTO_PICKER", "CHAT_STICKER_PICKER" -> 3;
            // 二级子页
            case "WALLPAPER_PICKER", "FONT_COLOR_PICKER", "UI_SCALE", "HUD", "APP_MANAGER",
                    "ABOUT", "CHANGELOG", "DEVICE_NAME", "VAULT", "AUTHOR_KEY",
                    "APP_DETAIL", "COMPANION_APPS",
                    "CHAT_CONVERSATION", "CHAT_GROUP_CONVERSATION", "CHAT_ADD_CONTACT",
                    "CHAT_NEW_FRIENDS", "CHAT_GROUP_CREATE", "CHAT_PLAYER_PROFILE",
                    "NOTE_EDIT", "TXT_BOOK" -> 2;
            // 一级 App 根页
            default -> 1;
        };
    }

    /**
     * 启动「退出应用 → 窗口缩回图标」实时转场。
     * 调用方（{@code PhoneScreenMixin}）在动画期间保持原页面存活，并在底下渲染真实桌面；
     * 待 {@link #stepAppClose} 返回 {@link Transform#IDENTITY} 且 {@link #isClosingApp()} 为 {@code false} 后提交真正切换至 {@code MAIN}。
     */
    /**
     * 声明宿主 MCphone 是否已自带原生应用/文件夹开合动效（如 MCphone 1.13.0+），
     * 启用时避让开合与文件夹缩放，避免双重叠加，同时保留应用内标签切换与子页滑入滑出。
     */
    public void setHostNativeTransitions(boolean appTransitions, boolean folderTransitions) {
        this.hostHandlesAppTransitions = appTransitions;
        this.hostHandlesFolderTransitions = folderTransitions;
    }

    public boolean beginAppClose(int contentLeft, int contentTop, int contentW, int contentH) {
        if (this.hostHandlesAppTransitions
                || !ModernUiHostConfig.isHostAeroEnabled()
                || !ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()
                || contentW <= 0 || contentH <= 0) {
            return false;
        }
        this.transitionKind = TransitionKind.APP_CLOSE;
        this.useCrispSpring = true;
        this.crispSpring.snap(0f);
        this.crispSpring.setTarget(1f);
        this.lastFrameNanos = System.nanoTime();

        if (this.hasActiveAppCloseOrigin
                && isInsidePadded(this.activeAppCloseOriginX, this.activeAppCloseOriginY,
                contentLeft, contentTop, contentW, contentH)) {
            this.transitionOriginX = this.activeAppCloseOriginX;
            this.transitionOriginY = this.activeAppCloseOriginY;
            this.transitionOriginSize = this.activeAppCloseOriginSize;
            this.hasTransitionOrigin = true;
        } else {
            this.hasTransitionOrigin = false;
            this.transitionOriginSize = Float.NaN;
        }
        return true;
    }

    public boolean isClosingApp() {
        return transitionKind == TransitionKind.APP_CLOSE;
    }

    /** 步进「退出应用缩回图标」转场（自动计算帧间隔）。 */
    public Transform stepAppClose(int contentLeft, int contentTop, int contentW, int contentH) {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L
                ? 0.016f
                : Math.max(0.001f, Math.min(0.05f, (now - lastFrameNanos) / 1_000_000_000f));
        lastFrameNanos = now;
        return stepAppClose(contentLeft, contentTop, contentW, contentH, dt);
    }

    /** 显式传入 dt（秒）的缩回步进重载，便于无头确定性自测。 */
    public Transform stepAppClose(int contentLeft, int contentTop, int contentW, int contentH, float dtSeconds) {
        if (transitionKind != TransitionKind.APP_CLOSE
                || !ModernUiHostConfig.isHostAeroEnabled()
                || !ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()
                || contentW <= 0 || contentH <= 0) {
            finishAppClose();
            return Transform.IDENTITY;
        }
        float p = crispSpring.update(dtSeconds);
        if (crispSpring.isSettled() || p >= CLOSE_FINISH_THRESHOLD) {
            finishAppClose();
            return Transform.IDENTITY;
        }
        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;
        float cx = contentLeft + contentW * 0.5f;
        float cy = contentTop + contentH * 0.5f;
        float pc = clamp(p, 0f, 1f);
        return buildOriginShrinkTransform(
                pc, contentLeft, contentTop, contentRight, contentBottom, contentW, contentH, cx, cy, 0.20f);
    }

    /** 结束或提前提交关闭缩回转场，同步状态为 {@code MAIN}，避免再误触发 {@link TransitionKind#RETURN_HOME}。 */
    public void finishAppClose() {
        if (transitionKind == TransitionKind.APP_CLOSE) {
            transitionKind = TransitionKind.NONE;
        }
        crispSpring.snap(1f);
        openSpring.snap(1f);
        lastModeName = "MAIN";
        lastFolderOpen = false;
        hasActiveAppCloseOrigin = false;
        hasActiveFolderOrigin = false;
    }

    /** 取消正在进行的关闭缩回（例如关闭中途页面自行跳转到其他非 MAIN 模式）。 */
    public void cancelAppClose() {
        if (transitionKind == TransitionKind.APP_CLOSE) {
            transitionKind = TransitionKind.NONE;
            crispSpring.snap(1f);
        }
    }

    /**
     * 每帧观察 MCphone 的页面模式与文件夹开关变化，自动触发对应空间转场弹簧，
     * 并返回应施加到页面内容层的 2D 变换与虚拟屏幕内裁剪框（已收敛时返回 {@link Transform#IDENTITY}）。
     */
    public Transform stepPageTransition(String modeName, boolean folderOpen,
                                        int contentLeft, int contentTop, int contentW, int contentH) {
        long now = System.nanoTime();
        float dt = lastFrameNanos == 0L
                ? 0.016f
                : Math.max(0.001f, Math.min(0.05f, (now - lastFrameNanos) / 1_000_000_000f));
        lastFrameNanos = now;
        return stepPageTransition(modeName, folderOpen, contentLeft, contentTop, contentW, contentH, dt);
    }

    /** 显式传入 dt（秒）的步进重载，便于无头确定性自测。 */
    public Transform stepPageTransition(String modeName, boolean folderOpen,
                                        int contentLeft, int contentTop, int contentW, int contentH,
                                        float dtSeconds) {
        if (!ModernUiHostConfig.isHostAeroEnabled()
                || !ModernUiHostConfig.getMotionProfile().isRichEffectsEnabled()
                || contentW <= 0 || contentH <= 0) {
            lastModeName = modeName;
            lastFolderOpen = folderOpen;
            transitionKind = TransitionKind.NONE;
            openSpring.snap(1f);
            crispSpring.snap(1f);
            return Transform.IDENTITY;
        }

        if (lastModeName != null) {
            boolean modeChanged = modeName != null && !modeName.equals(lastModeName);
            boolean folderChanged = folderOpen != lastFolderOpen;
            if (modeChanged) {
                boolean wasMain = "MAIN".equals(lastModeName);
                boolean isMain = "MAIN".equals(modeName);
                if (wasMain && !isMain) {
                    if (this.hostHandlesAppTransitions) {
                        clearHoveredIconState();
                        this.transitionKind = TransitionKind.NONE;
                    } else {
                        captureActiveAppCloseOrigin(lastFolderOpen, contentLeft, contentTop, contentW, contentH);
                        startTransition(TransitionKind.APP_OPEN, false, 1, contentLeft, contentTop, contentW, contentH);
                    }
                } else if (!wasMain && isMain) {
                    hasActiveAppCloseOrigin = false;
                    if (this.hostHandlesAppTransitions) {
                        this.transitionKind = TransitionKind.NONE;
                    } else {
                        startTransition(TransitionKind.RETURN_HOME, true, 1, contentLeft, contentTop, contentW, contentH);
                    }
                } else {
                    int fromTab = bottomTabIndex(lastModeName);
                    int toTab = bottomTabIndex(modeName);
                    if (fromTab >= 0 && toTab >= 0 && fromTab != toTab) {
                        int dir = toTab > fromTab ? 1 : -1;
                        startTransition(TransitionKind.TAB_SWITCH, true, dir, contentLeft, contentTop, contentW, contentH);
                    } else {
                        int fromDepth = pageHierarchyDepth(lastModeName);
                        int toDepth = pageHierarchyDepth(modeName);
                        TransitionKind subKind = toDepth < fromDepth
                                ? TransitionKind.SUB_PAGE_POP
                                : TransitionKind.SUB_PAGE_PUSH;
                        startTransition(subKind, true, 1, contentLeft, contentTop, contentW, contentH);
                    }
                }
            } else if (folderChanged && "MAIN".equals(modeName)) {
                if (this.hostHandlesFolderTransitions) {
                    this.transitionKind = TransitionKind.NONE;
                } else if (folderOpen) {
                    captureActiveFolderOrigin(contentLeft, contentTop, contentW, contentH);
                    startTransition(TransitionKind.FOLDER_OPEN, false, 1, contentLeft, contentTop, contentW, contentH);
                } else {
                    hasActiveFolderOrigin = false;
                    startTransition(TransitionKind.FOLDER_CLOSE, true, 1, contentLeft, contentTop, contentW, contentH);
                }
            }
        }
        lastModeName = modeName;
        lastFolderOpen = folderOpen;

        if (transitionKind == TransitionKind.NONE) {
            return Transform.IDENTITY;
        }

        SpringValue activeSpring = useCrispSpring ? crispSpring : openSpring;
        float p = activeSpring.update(dtSeconds);
        if (activeSpring.isSettled()) {
            transitionKind = TransitionKind.NONE;
            return Transform.IDENTITY;
        }

        int contentRight = contentLeft + contentW;
        int contentBottom = contentTop + contentH;
        ClipRect fullContentClip = new ClipRect(contentLeft, contentTop, contentRight, contentBottom);

        float cx = contentLeft + contentW * 0.5f;
        float cy = contentTop + contentH * 0.5f;
        float pc = clamp(p, 0f, 1f);
        float rem = 1f - pc;

        return switch (transitionKind) {
            case APP_OPEN -> buildOriginZoomTransform(
                    p, pc, rem, contentLeft, contentTop, contentRight, contentBottom, contentW, contentH, cx, cy,
                    0.20f, TransitionKind.APP_OPEN);
            case APP_CLOSE -> buildOriginShrinkTransform(
                    pc, contentLeft, contentTop, contentRight, contentBottom, contentW, contentH, cx, cy, 0.20f);
            case FOLDER_OPEN -> buildOriginZoomTransform(
                    p, pc, rem, contentLeft, contentTop, contentRight, contentBottom, contentW, contentH, cx, cy,
                    0.24f, TransitionKind.FOLDER_OPEN);
            case RETURN_HOME -> {
                float scale = clamp(0.94f + 0.06f * p, 0.92f, 1.005f);
                yield new Transform(0f, 1.5f * rem, cx, cy, scale, fullContentClip, pc, TransitionKind.RETURN_HOME);
            }
            case FOLDER_CLOSE -> {
                float scale = clamp(0.96f + 0.04f * p, 0.94f, 1.005f);
                yield new Transform(0f, 0f, cx, cy, scale, fullContentClip, pc, TransitionKind.FOLDER_CLOSE);
            }
            case TAB_SWITCH -> {
                // 底部导航同级切换：仅按目标标签左右方位轻滑内容区，不缩放不弹跳；底部导航栏由 ChatNavigationBarMixin 原地锚定
                float slide = Math.min(13f, contentW * 0.115f);
                yield new Transform(tabSlideDirection * slide * rem, 0f, cx, cy, 1.0f,
                        fullContentClip, pc, TransitionKind.TAB_SWITCH);
            }
            case SUB_PAGE_PUSH -> {
                float slide = Math.min(24f, contentW * 0.21f);
                float scale = clamp(0.985f + 0.015f * pc, 0.98f, 1.0f);
                yield new Transform(slide * rem, 0f, cx, cy, scale, fullContentClip, pc, TransitionKind.SUB_PAGE_PUSH);
            }
            case SUB_PAGE_POP -> {
                float slide = Math.min(20f, contentW * 0.18f);
                float scale = clamp(0.985f + 0.015f * pc, 0.98f, 1.0f);
                yield new Transform(-slide * rem, 0f, cx, cy, scale, fullContentClip, pc, TransitionKind.SUB_PAGE_POP);
            }
            case NONE -> Transform.IDENTITY;
        };
    }

    /**
     * 构造仿手机原生的「从 App / 文件夹图标精确位置放大展开」变换（严格限制在虚拟屏幕内容区内）。
     */
    private Transform buildOriginZoomTransform(float p, float pc, float rem,
                                               int contentLeft, int contentTop, int contentRight, int contentBottom,
                                               int contentW, int contentH, float cx, float cy,
                                               float minStartScale, TransitionKind kind) {
        OriginMetrics origin = resolveOriginMetrics(contentLeft, contentTop, contentRight, contentBottom, contentW, contentH, cx, cy);
        float startScale = clamp(origin.iconSize / (float) Math.max(1, contentW), minStartScale, 0.36f);
        float scale = clamp(startScale + (1f - startScale) * p, startScale * 0.92f, 1.015f);

        float tx = (origin.ox - cx) * rem;
        float ty = (origin.oy - cy) * rem;

        // 裁剪窗口从图标矩形平滑扩张至虚拟屏幕内容区
        float clipP = 1f - rem * rem;
        ClipRect clip = interpolateIconClip(origin, contentLeft, contentTop, contentRight, contentBottom, clipP);
        return new Transform(tx, ty, cx, cy, scale, clip, pc, kind);
    }

    /**
     * 构造仿手机原生的「退出应用时当前窗口缩回桌面对应图标」变换：
     * <ul>
     *   <li>起始时刻（pc = 0）：窗口维持完整 1.0× 与全内容区裁剪（与退出前帧零跳变无缝衔接）；</li>
     *   <li>缩回过程（0 → 1）：窗口持续缩小并向目标桌面图标中心收拢，动态裁剪框同步从全屏收敛至图标矩形；</li>
     *   <li>全程严格钳制在虚拟屏幕内容区内，零越界。</li>
     * </ul>
     */
    private Transform buildOriginShrinkTransform(float pc,
                                                 int contentLeft, int contentTop, int contentRight, int contentBottom,
                                                 int contentW, int contentH, float cx, float cy,
                                                 float minEndScale) {
        OriginMetrics origin = resolveOriginMetrics(contentLeft, contentTop, contentRight, contentBottom, contentW, contentH, cx, cy);
        float endScale = clamp(origin.iconSize / (float) Math.max(1, contentW), minEndScale, 0.36f);
        float scale = lerp(1.0f, endScale, pc);

        // pc = 0 时居中 (cx, cy)，pc = 1 时窗口中心精准收拢至图标中心 (ox, oy)
        float tx = (origin.ox - cx) * pc;
        float ty = (origin.oy - cy) * pc;

        // 裁剪框从全屏（1.0）平滑收拢到图标矩形（0.0），略带缓入让窗口主体先缩窄再融入图标
        float openRatio = 1f - pc * pc;
        ClipRect clip = interpolateIconClip(origin, contentLeft, contentTop, contentRight, contentBottom, openRatio);
        return new Transform(tx, ty, cx, cy, scale, clip, pc, TransitionKind.APP_CLOSE);
    }

    private record OriginMetrics(float ox, float oy, float iconSize, float halfIcon) {}

    private OriginMetrics resolveOriginMetrics(int contentLeft, int contentTop, int contentRight, int contentBottom,
                                               int contentW, int contentH, float cx, float cy) {
        float defaultIcon = clamp(contentW * 0.185f, 16f, 28f);
        float iconSize = (hasTransitionOrigin && transitionOriginSize > 0f)
                ? clamp(transitionOriginSize, 12f, Math.min(contentW, contentH) * 0.45f)
                : defaultIcon;
        float halfIcon = iconSize * 0.5f;

        float ox = hasTransitionOrigin
                ? clamp(transitionOriginX, contentLeft + halfIcon, contentRight - halfIcon)
                : cx;
        float oy = hasTransitionOrigin
                ? clamp(transitionOriginY, contentTop + halfIcon, contentBottom - halfIcon)
                : cy;
        return new OriginMetrics(ox, oy, iconSize, halfIcon);
    }

    private static ClipRect interpolateIconClip(OriginMetrics origin,
                                                int contentLeft, int contentTop, int contentRight, int contentBottom,
                                                float openRatio) {
        float t = clamp(openRatio, 0f, 1f);
        float iconL = origin.ox - origin.halfIcon;
        float iconT = origin.oy - origin.halfIcon;
        float iconR = origin.ox + origin.halfIcon;
        float iconB = origin.oy + origin.halfIcon;

        int clipL = Math.max(contentLeft, (int) Math.floor(lerp(iconL, contentLeft, t)));
        int clipT = Math.max(contentTop, (int) Math.floor(lerp(iconT, contentTop, t)));
        int clipR = Math.min(contentRight, (int) Math.ceil(lerp(iconR, contentRight, t)));
        int clipB = Math.min(contentBottom, (int) Math.ceil(lerp(iconB, contentBottom, t)));
        if (clipR <= clipL) clipR = Math.min(contentRight, clipL + 1);
        if (clipB <= clipT) clipB = Math.min(contentBottom, clipT + 1);
        return new ClipRect(clipL, clipT, clipR, clipB);
    }

    private void captureActiveFolderOrigin(int contentLeft, int contentTop, int contentW, int contentH) {
        if (isOriginFresh(lastDesktopOriginNanos)
                && isInsidePadded(lastDesktopOriginX, lastDesktopOriginY, contentLeft, contentTop, contentW, contentH)) {
            this.activeFolderOriginX = lastDesktopOriginX;
            this.activeFolderOriginY = lastDesktopOriginY;
            this.activeFolderOriginSize = lastDesktopOriginSize;
            this.hasActiveFolderOrigin = true;
        } else {
            this.hasActiveFolderOrigin = false;
            this.activeFolderOriginSize = Float.NaN;
        }
    }

    private void captureActiveAppCloseOrigin(boolean launchedFromFolder,
                                             int contentLeft, int contentTop, int contentW, int contentH) {
        if (launchedFromFolder && this.hasActiveFolderOrigin) {
            // 从展开文件夹内打开的 App，退出回到已关闭的桌面时缩回该桌面文件夹图标
            this.activeAppCloseOriginX = this.activeFolderOriginX;
            this.activeAppCloseOriginY = this.activeFolderOriginY;
            this.activeAppCloseOriginSize = this.activeFolderOriginSize;
            this.hasActiveAppCloseOrigin = true;
            return;
        }
        if (isOriginFresh(lastDesktopOriginNanos)
                && isInsidePadded(lastDesktopOriginX, lastDesktopOriginY, contentLeft, contentTop, contentW, contentH)) {
            this.activeAppCloseOriginX = lastDesktopOriginX;
            this.activeAppCloseOriginY = lastDesktopOriginY;
            this.activeAppCloseOriginSize = lastDesktopOriginSize;
            this.hasActiveAppCloseOrigin = true;
        } else {
            this.hasActiveAppCloseOrigin = false;
            this.activeAppCloseOriginSize = Float.NaN;
        }
    }

    private void startTransition(TransitionKind kind, boolean crisp, int tabDir,
                                 int contentLeft, int contentTop, int contentW, int contentH) {
        this.transitionKind = kind;
        this.useCrispSpring = crisp;
        this.tabSlideDirection = tabDir >= 0 ? 1 : -1;
        SpringValue spring = crisp ? this.crispSpring : this.openSpring;
        spring.snap(0f);
        spring.setTarget(1f);

        if ((kind == TransitionKind.APP_OPEN || kind == TransitionKind.FOLDER_OPEN)
                && isOriginFresh(lastLaunchOriginNanos)
                && isInsidePadded(lastLaunchOriginX, lastLaunchOriginY, contentLeft, contentTop, contentW, contentH)) {
            this.transitionOriginX = lastLaunchOriginX;
            this.transitionOriginY = lastLaunchOriginY;
            this.transitionOriginSize = lastLaunchOriginSize;
            this.hasTransitionOrigin = true;
        } else {
            this.hasTransitionOrigin = false;
            this.transitionOriginSize = Float.NaN;
        }
        if (kind == TransitionKind.APP_OPEN) {
            clearHoveredIconState();
        }
    }

    private static void clearHoveredIconState() {
        // 离开主屏后清空桌面图标悬停态，避免应用内任意点击误命中残留的桌面图标坐标
        hoveredIconX = Float.NaN;
        hoveredIconY = Float.NaN;
        hoveredIconSize = Float.NaN;
        hoveredIconIsDesktop = false;
    }

    private static boolean isOriginFresh(long originNanos) {
        return originNanos != 0L && (System.nanoTime() - originNanos) <= ORIGIN_FRESH_NANOS;
    }

    private static boolean isInsidePadded(float x, float y, int left, int top, int w, int h) {
        return !Float.isNaN(x) && !Float.isNaN(y)
                && x >= left - 8f && x <= left + w + 8f
                && y >= top - 8f && y <= top + h + 8f;
    }

    public TransitionKind activeTransition() {
        return transitionKind;
    }

    public boolean hasActiveAppCloseOrigin() {
        return hasActiveAppCloseOrigin;
    }

    public void reset() {
        transitionKind = TransitionKind.NONE;
        useCrispSpring = false;
        openSpring.snap(1f);
        crispSpring.snap(1f);
        hasTransitionOrigin = false;
        hasActiveFolderOrigin = false;
        hasActiveAppCloseOrigin = false;
        lastModeName = null;
        lastFolderOpen = false;
        lastFrameNanos = 0L;
        activeTabCounterTx = 0f;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}

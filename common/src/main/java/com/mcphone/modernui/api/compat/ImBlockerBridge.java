package com.mcphone.modernui.api.compat;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;

/**
 * 与 IMBlocker（{@code io.github.reserveword.imblocker}）及 IngameIME 等输入法控制模组的零侵入桥接。
 *
 * <p>采用分级兼容策略，无任何硬依赖，也不要求玩家手动修改 {@code imblocker.json}：</p>
 * <ul>
 *   <li><strong>主通道（IMBlocker 7.x 原生 {@code FocusContainer} + {@code FocusableWidget}）</strong>：
 *       当检测到 IMBlocker 7.x 的 {@code FocusContainer.MINECRAFT} 与 {@code FocusableWidget} 时，
 *       通过动态代理注册一个永久可渲染的 {@code FocusableWidget}（不继承 {@code MinecraftTextFieldWidget}，
 *       不会被 {@code checkFocusCandidatesVisibility} 在 1 帧后撤销焦点），聚焦/失焦分别调用
 *       {@code FocusContainer.MINECRAFT.requestFocus/removeFocus}，光标移动时调用无参
 *       {@code IMManager.updateCaretPosition()}，并完全跳过未挂载 {@code EditBox} 代理。</li>
 *   <li><strong>回退通道（IngameIME / 旧版 IMBlocker 4.x–5.x）</strong>：
 *       当不存在 IMBlocker 7.x {@code FocusContainer} 时，启用未挂载原生 {@code EditBox} 焦点代理
 *       （Layer A）与旧版 {@code IMManager} 反射（Layer B：{@code makeOn()/makeOff()} / {@code setState(boolean)}
 *       / 可选光标坐标上报）。</li>
 * </ul>
 *
 * <p>通过 {@link #imActivatedByBridge} 严格追踪激活归属：仅在确实由本桥开启 IME 时才会关闭，
 * 绝不干扰原版聊天框或其他模组界面。</p>
 */
public final class ImBlockerBridge {

    private static final String IM_MANAGER_CLASS = "io.github.reserveword.imblocker.common.IMManager";
    private static final String FOCUS_CONTAINER_CLASS = "io.github.reserveword.imblocker.common.gui.FocusContainer";
    private static final String FOCUSABLE_WIDGET_CLASS = "io.github.reserveword.imblocker.common.gui.FocusableWidget";
    private static final String RECTANGLE_CLASS = "io.github.reserveword.imblocker.common.gui.Rectangle";
    private static final String POINT_CLASS = "io.github.reserveword.imblocker.common.gui.Point";

    private static volatile boolean probed;
    private static FocusContainerBridge focusContainerBridge;

    // 回退通道（旧版 IMBlocker 4.x/5.x）缓存句柄
    private static BoundMethod makeOnMethod;
    private static BoundMethod makeOffMethod;
    private static BoundMethod setStateMethod;
    private static BoundMethod setPreeditRectMethod;
    private static BoundMethod updateCompPosMethod;

    private static boolean imActivatedByBridge;
    private static volatile int currentCaretX;
    private static volatile int currentCaretY;
    private static volatile int currentCaretHeight = 9;
    private static int lastCaretX = Integer.MIN_VALUE;
    private static int lastCaretY = Integer.MIN_VALUE;
    private static int lastCaretHeight = Integer.MIN_VALUE;

    private ImBlockerBridge() {
    }

    /**
     * 检测当前 JVM 中是否加载了 IMBlocker 模组。
     *
     * <p>使用 {@code Class.forName(name, false, loader)} 仅探测类存在性，绝不触发 {@code <clinit>}。</p>
     */
    public static boolean isImBlockerLoaded() {
        return classExists(IM_MANAGER_CLASS) || classExists(FOCUS_CONTAINER_CLASS);
    }

    /**
     * 通知 IMBlocker / IngameIME 文本输入框的焦点变化。
     *
     * <p>在无头自测环境或客户端早期初始化阶段自动静默返回，永不抛异常。</p>
     */
    public static synchronized void setTextInputFocused(boolean focused) {
        resetCaretCache();
        if (!isClientReady()) {
            if (!focused) {
                imActivatedByBridge = false;
            }
            return;
        }

        ensureProbed();

        // 主通道：IMBlocker 7.x 原生 FocusContainer.MINECRAFT + FocusableWidget（完全跳过 EditBoxProxy）
        if (focusContainerBridge != null) {
            if (focused) {
                if (focusContainerBridge.requestFocus()) {
                    imActivatedByBridge = true;
                }
            } else if (imActivatedByBridge) {
                imActivatedByBridge = false;
                focusContainerBridge.removeFocus();
            }
            return;
        }

        // 回退通道 Layer A：未挂载原生 EditBox 代理（兼容 IngameIME / 旧版 IMBlocker）
        try {
            EditBoxProxy.setFocused(focused);
        } catch (Throwable ignored) {
        }

        // 回退通道 Layer B：旧版 IMBlocker IMManager 反射直连
        if (focused) {
            if (invokeLegacyImState(true)) {
                imActivatedByBridge = true;
            }
        } else if (imActivatedByBridge) {
            imActivatedByBridge = false;
            invokeLegacyImState(false);
        }
    }

    /**
     * 向输入法代理同步当前光标区域（GUI 缩放坐标）。
     *
     * <p>在无头自测环境或客户端未就绪时自动静默返回，永不抛异常。</p>
     */
    public static synchronized void updateCursorArea(int caretX, int caretY, int caretHeight) {
        if (!isClientReady()) {
            return;
        }
        int safeH = Math.max(1, caretHeight);
        if (caretX == lastCaretX && caretY == lastCaretY && safeH == lastCaretHeight) {
            return;
        }
        lastCaretX = caretX;
        lastCaretY = caretY;
        lastCaretHeight = safeH;
        currentCaretX = caretX;
        currentCaretY = caretY;
        currentCaretHeight = safeH;

        ensureProbed();

        // 主通道：IMBlocker 7.x 无参 IMManager.updateCaretPosition()（从 FocusableWidget 实时读取坐标）
        if (focusContainerBridge != null) {
            if (imActivatedByBridge) {
                focusContainerBridge.updateCaretPosition();
            }
            return;
        }

        // 回退通道 Layer A：同步虚拟 EditBox 的 GUI 坐标
        try {
            EditBoxProxy.updateCursorArea(caretX, caretY);
        } catch (Throwable ignored) {
        }

        // 回退通道 Layer B：旧版 IMBlocker 可选候选框像素坐标同步
        if (!imActivatedByBridge) {
            return;
        }
        if (setPreeditRectMethod == null && updateCompPosMethod == null) {
            return;
        }
        try {
            double scale = getGuiScale();
            int px = (int) Math.round(caretX * scale);
            int py = (int) Math.round(caretY * scale);
            int ph = Math.max(1, (int) Math.round(safeH * scale));
            if (setPreeditRectMethod != null) {
                setPreeditRectMethod.invoke(px, py, 1, ph);
            } else if (updateCompPosMethod != null) {
                updateCompPosMethod.invoke(px, py);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void resetCaretCache() {
        lastCaretX = Integer.MIN_VALUE;
        lastCaretY = Integer.MIN_VALUE;
        lastCaretHeight = Integer.MIN_VALUE;
    }

    /**
     * 判断 Minecraft 客户端实例、窗口与字体是否均已完成初始化。
     *
     * <p>遵循 {@link ModernUiExternalBridge} 的客户端就绪守卫模式，避免无头自测或模组构造早期触发崩溃。</p>
     */
    private static boolean isClientReady() {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            return mc != null && mc.getWindow() != null && mc.font != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static double getGuiScale() {
        try {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc != null && mc.getWindow() != null) {
                double scale = mc.getWindow().getGuiScale();
                if (scale > 0.0) {
                    return scale;
                }
            }
        } catch (Throwable ignored) {
        }
        return 1.0;
    }

    private static void ensureProbed() {
        if (probed) {
            return;
        }
        probed = true;
        if (!isImBlockerLoaded()) {
            return;
        }

        // 1. 优先探测 IMBlocker 7.x 原生 FocusContainer + FocusableWidget API
        focusContainerBridge = probeFocusContainerBridge();
        if (focusContainerBridge != null) {
            return;
        }

        // 2. 回退探测旧版 IMBlocker IMManager 反射 API
        try {
            Class<?> cls = Class.forName(IM_MANAGER_CLASS);
            Object instance = resolveManagerInstance(cls);

            BoundMethod on = findMethod(cls, instance, "makeOn");
            BoundMethod off = findMethod(cls, instance, "makeOff");
            if (on != null && off != null) {
                makeOnMethod = on;
                makeOffMethod = off;
            }
            setStateMethod = findMethod(cls, instance, "setState", boolean.class);
            setPreeditRectMethod = findMethod(cls, instance, "setPreeditCursorRectangle",
                    int.class, int.class, int.class, int.class);
            updateCompPosMethod = findMethod(cls, instance, "updateCompositionWindowPos",
                    int.class, int.class);
        } catch (Throwable ignored) {
        }
    }

    private static FocusContainerBridge probeFocusContainerBridge() {
        if (!classExists(FOCUS_CONTAINER_CLASS) || !classExists(FOCUSABLE_WIDGET_CLASS)) {
            return null;
        }
        try {
            Class<?> focusContainerCls = Class.forName(FOCUS_CONTAINER_CLASS);
            Class<?> focusableWidgetCls = Class.forName(FOCUSABLE_WIDGET_CLASS);
            if (!focusableWidgetCls.isInterface()) {
                return null;
            }

            Field minecraftField = focusContainerCls.getField("MINECRAFT");
            Object minecraftContainer = minecraftField.get(null);
            if (minecraftContainer == null) {
                return null;
            }

            BoundMethod requestFocus = findMethod(focusContainerCls, minecraftContainer,
                    "requestFocus", focusableWidgetCls);
            BoundMethod removeFocus = findMethod(focusContainerCls, minecraftContainer,
                    "removeFocus", focusableWidgetCls);
            if (requestFocus == null || removeFocus == null) {
                return null;
            }

            BoundMethod containerGetGuiScale = findMethod(focusContainerCls, minecraftContainer, "getGuiScale");

            Constructor<?> rectCtor = null;
            try {
                Class<?> rectCls = Class.forName(RECTANGLE_CLASS);
                rectCtor = rectCls.getConstructor(
                        double.class, double.class, double.class, double.class, double.class);
            } catch (Throwable ignored) {
            }

            Object pointTopLeft = null;
            try {
                Class<?> pointCls = Class.forName(POINT_CLASS);
                Field topLeftField = pointCls.getField("TOP_LEFT");
                pointTopLeft = topLeftField.get(null);
            } catch (Throwable ignored) {
            }

            BoundMethod updateCaretPos = null;
            try {
                Class<?> imManagerCls = Class.forName(IM_MANAGER_CLASS);
                Object imManagerInstance = resolveManagerInstance(imManagerCls);
                updateCaretPos = findMethod(imManagerCls, imManagerInstance, "updateCaretPosition");
            } catch (Throwable ignored) {
            }

            final Constructor<?> finalRectCtor = rectCtor;
            final Object finalPointTopLeft = pointTopLeft;
            InvocationHandler handler = new InvocationHandler() {
                @Override
                public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                    String name = method.getName();
                    int paramCount = method.getParameterCount();
                    if (paramCount == 0) {
                        if ("hashCode".equals(name)) {
                            return System.identityHashCode(proxy);
                        }
                        if ("toString".equals(name)) {
                            return "McPhoneModernUiFocusableWidget";
                        }
                        if ("getFocusContainer".equals(name)) {
                            return minecraftContainer;
                        }
                        if ("getPreferredState".equals(name)) {
                            return Boolean.TRUE;
                        }
                        if ("getPreferredEnglishState".equals(name)) {
                            return Boolean.FALSE;
                        }
                        if ("isRenderable".equals(name)) {
                            return Boolean.TRUE;
                        }
                        if ("getBoundsAbs".equals(name)) {
                            if (finalRectCtor != null) {
                                double scale = resolveContainerGuiScale(containerGetGuiScale);
                                int cx = currentCaretX;
                                int cy = currentCaretY;
                                int ch = Math.max(1, currentCaretHeight);
                                return finalRectCtor.newInstance(scale, (double) cx, (double) cy, 1.0, (double) ch);
                            }
                            return null;
                        }
                        if ("getCaretPos".equals(name)) {
                            return finalPointTopLeft;
                        }
                        if ("getFontHeight".equals(name)) {
                            return Math.max(1, currentCaretHeight);
                        }
                        if ("getGuiScale".equals(name)) {
                            return resolveContainerGuiScale(containerGetGuiScale);
                        }
                    } else if (paramCount == 1 && "equals".equals(name)) {
                        return proxy == args[0];
                    }

                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args == null ? new Object[0] : args);
                    }
                    return defaultReturnValue(method.getReturnType());
                }
            };

            Object widgetProxy = Proxy.newProxyInstance(
                    focusableWidgetCls.getClassLoader(),
                    new Class<?>[]{ focusableWidgetCls },
                    handler
            );
            return new FocusContainerBridge(requestFocus, removeFocus, updateCaretPos, widgetProxy);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static double resolveContainerGuiScale(BoundMethod containerGetGuiScale) {
        if (containerGetGuiScale != null) {
            try {
                Object val = containerGetGuiScale.invokeWithResult();
                if (val instanceof Number n) {
                    double s = n.doubleValue();
                    if (s > 0.0) {
                        return s;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return getGuiScale();
    }

    private static Object defaultReturnValue(Class<?> returnType) {
        if (returnType == boolean.class) return Boolean.FALSE;
        if (returnType == int.class) return 0;
        if (returnType == long.class) return 0L;
        if (returnType == double.class) return 0.0;
        if (returnType == float.class) return 0.0f;
        if (returnType == short.class) return (short) 0;
        if (returnType == byte.class) return (byte) 0;
        if (returnType == char.class) return '\0';
        return null;
    }

    private static boolean invokeLegacyImState(boolean on) {
        try {
            if (makeOnMethod != null && makeOffMethod != null) {
                if (on) {
                    makeOnMethod.invoke();
                } else {
                    makeOffMethod.invoke();
                }
                return true;
            }
            if (setStateMethod != null) {
                setStateMethod.invoke(on);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Object resolveManagerInstance(Class<?> cls) {
        try {
            Field f = cls.getDeclaredField("INSTANCE");
            if (Modifier.isStatic(f.getModifiers())) {
                f.setAccessible(true);
                Object val = f.get(null);
                if (val != null) {
                    return val;
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            Method m = cls.getDeclaredMethod("getInstance");
            if (Modifier.isStatic(m.getModifiers())) {
                m.setAccessible(true);
                return m.invoke(null);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static BoundMethod findMethod(Class<?> cls, Object instance, String name, Class<?>... paramTypes) {
        BoundMethod direct = findMethodOnClass(cls, instance, name, paramTypes);
        if (direct != null) {
            return direct;
        }
        if (instance != null && instance.getClass() != cls) {
            return findMethodOnClass(instance.getClass(), instance, name, paramTypes);
        }
        return null;
    }

    private static BoundMethod findMethodOnClass(Class<?> targetClass, Object instance,
                                                 String name, Class<?>... paramTypes) {
        Method m;
        try {
            m = targetClass.getMethod(name, paramTypes);
        } catch (Throwable ignored) {
            try {
                m = targetClass.getDeclaredMethod(name, paramTypes);
            } catch (Throwable ignored2) {
                return null;
            }
        }
        boolean isStatic = Modifier.isStatic(m.getModifiers());
        if (!isStatic && instance == null) {
            return null;
        }
        try {
            m.setAccessible(true);
        } catch (Throwable ignored) {
        }
        return new BoundMethod(m, isStatic ? null : instance);
    }

    private static boolean classExists(String className) {
        try {
            Class.forName(className, false, ImBlockerBridge.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class FocusContainerBridge {
        private final BoundMethod requestFocusMethod;
        private final BoundMethod removeFocusMethod;
        private final BoundMethod updateCaretPosMethod;
        private final Object widgetProxy;

        private FocusContainerBridge(BoundMethod requestFocusMethod,
                                     BoundMethod removeFocusMethod,
                                     BoundMethod updateCaretPosMethod,
                                     Object widgetProxy) {
            this.requestFocusMethod = requestFocusMethod;
            this.removeFocusMethod = removeFocusMethod;
            this.updateCaretPosMethod = updateCaretPosMethod;
            this.widgetProxy = widgetProxy;
        }

        private boolean requestFocus() {
            try {
                requestFocusMethod.invoke(widgetProxy);
                return true;
            } catch (Throwable ignored) {
                return false;
            }
        }

        private void removeFocus() {
            try {
                removeFocusMethod.invoke(widgetProxy);
            } catch (Throwable ignored) {
            }
        }

        private void updateCaretPosition() {
            if (updateCaretPosMethod == null) {
                return;
            }
            try {
                updateCaretPosMethod.invoke();
            } catch (Throwable ignored) {
            }
        }
    }

    private static final class BoundMethod {
        private final Method method;
        private final Object target;

        private BoundMethod(Method method, Object target) {
            this.method = method;
            this.target = target;
        }

        private void invoke(Object... args) throws Exception {
            method.invoke(target, args);
        }

        private Object invokeWithResult(Object... args) throws Exception {
            return method.invoke(target, args);
        }
    }

    /**
     * 独立静态内部类持有 {@code EditBox} 引用，确保无头自测、早期模组加载以及 IMBlocker 7.x 主通道启用时
     * 都不会构造或触发未挂载 {@code EditBox}。
     */
    private static final class EditBoxProxy {
        private static net.minecraft.client.gui.components.EditBox proxy;
        private static boolean proxyFocused;

        private static void setFocused(boolean focused) {
            if (focused) {
                net.minecraft.client.gui.components.EditBox box = getOrCreate();
                if (box != null) {
                    box.setFocused(true);
                    proxyFocused = true;
                }
            } else if (proxyFocused) {
                proxyFocused = false;
                if (proxy != null) {
                    proxy.setFocused(false);
                }
            }
        }

        private static void updateCursorArea(int caretX, int caretY) {
            net.minecraft.client.gui.components.EditBox box = proxy;
            if (box != null && proxyFocused) {
                box.setX(caretX);
                box.setY(caretY);
            }
        }

        private static net.minecraft.client.gui.components.EditBox getOrCreate() {
            if (proxy == null) {
                net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
                if (mc == null || mc.font == null) {
                    return null;
                }
                proxy = new net.minecraft.client.gui.components.EditBox(
                        mc.font, 0, 0, 120, 18, net.minecraft.network.chat.Component.empty()
                );
            }
            return proxy;
        }
    }
}

package com.mcphone.modernui.api.input;

/**
 * 跨版本键盘事件识别工具：同时兼容 Minecraft 26.3 (SDL3) 与传统 GLFW 键码与修饰位。
 *
 * <p>在 Minecraft 26.3 中，原版窗口底层从 GLFW 切换为 SDL3，{@code InputConstants.KEY_*} 为 SDL 物理扫描码，
 * {@code InputConstants.KEYCODE_*} 为 SDL 虚拟键码，修饰位也与 GLFW 不同（例如 SDL 的 Right Shift 为 {@code 0x2}，
 * 而 GLFW 的 Ctrl 为 {@code 0x2}）。本工具通过键码/扫描码配对与修饰位特征无歧义地识别两套协议，
 * 同时兼容宿主不同参数顺序（{@code (keycode, key)} 与 {@code (key, keycode)}）。</p>
 */
public final class ModernKeyCodes {

    // GLFW 键码与修饰位
    private static final int GLFW_KEY_ESCAPE = 256;
    private static final int GLFW_KEY_ENTER = 257;
    private static final int GLFW_KEY_BACKSPACE = 259;
    private static final int GLFW_KEY_DELETE = 261;
    private static final int GLFW_KEY_RIGHT = 262;
    private static final int GLFW_KEY_LEFT = 263;
    private static final int GLFW_KEY_DOWN = 264;
    private static final int GLFW_KEY_UP = 265;
    private static final int GLFW_KEY_HOME = 268;
    private static final int GLFW_KEY_END = 269;
    private static final int GLFW_KEY_KP_ENTER = 335;
    private static final int GLFW_KEY_A = 65;
    private static final int GLFW_KEY_C = 67;
    private static final int GLFW_KEY_V = 86;
    private static final int GLFW_KEY_X = 88;
    private static final int GLFW_MOD_SHIFT = 0x1;
    private static final int GLFW_MOD_CTRL_OR_CMD = 0x2 | 0x8;

    // SDL3 扫描码（MC 26.3 InputConstants.KEY_*）
    private static final int SDL_SCANCODE_A = 4;
    private static final int SDL_SCANCODE_C = 6;
    private static final int SDL_SCANCODE_V = 25;
    private static final int SDL_SCANCODE_X = 27;
    private static final int SDL_SCANCODE_RETURN = 40;
    private static final int SDL_SCANCODE_ESCAPE = 41;
    private static final int SDL_SCANCODE_BACKSPACE = 42;
    private static final int SDL_SCANCODE_HOME = 74;
    private static final int SDL_SCANCODE_DELETE = 76;
    private static final int SDL_SCANCODE_END = 77;
    private static final int SDL_SCANCODE_RIGHT = 79;
    private static final int SDL_SCANCODE_LEFT = 80;
    private static final int SDL_SCANCODE_DOWN = 81;
    private static final int SDL_SCANCODE_UP = 82;
    private static final int SDL_SCANCODE_KP_ENTER = 88;

    // SDL3 虚拟键码（MC 26.3 InputConstants.KEYCODE_*）
    private static final int SDL_KEYCODE_BACKSPACE = 8;
    private static final int SDL_KEYCODE_RETURN = 13;
    private static final int SDL_KEYCODE_ESCAPE = 27;
    private static final int SDL_KEYCODE_DELETE = 127;
    private static final int SDL_KEYCODE_A = 97;
    private static final int SDL_KEYCODE_C = 99;
    private static final int SDL_KEYCODE_V = 118;
    private static final int SDL_KEYCODE_X = 120;
    private static final int SDL_KEYCODE_HOME = 1073741898;
    private static final int SDL_KEYCODE_END = 1073741901;
    private static final int SDL_KEYCODE_RIGHT = 1073741903;
    private static final int SDL_KEYCODE_LEFT = 1073741904;
    private static final int SDL_KEYCODE_DOWN = 1073741905;
    private static final int SDL_KEYCODE_UP = 1073741906;
    private static final int SDL_KEYCODE_KP_ENTER = 1073741912;
    private static final int SDL_KEYCODE_MASK = 1 << 30;

    // SDL3 修饰位（MC 26.3 InputConstants.MOD_*）
    private static final int SDL_MOD_SHIFT = 0x0003;
    private static final int SDL_MOD_CTRL_OR_CMD = 0x00C0 | 0x0C00;

    private ModernKeyCodes() {
    }

    private static boolean matchesPair(int keyCode, int scanCode, int a, int b) {
        return (keyCode == a && scanCode == b) || (keyCode == b && scanCode == a);
    }

    private static boolean isSdlEvent(int keyCode, int scanCode, int modifiers) {
        if ((modifiers & ~0x3F) != 0) return true;
        if ((keyCode & SDL_KEYCODE_MASK) != 0 || (scanCode & SDL_KEYCODE_MASK) != 0) return true;
        if ((keyCode >= 97 && keyCode <= 122) || (scanCode >= 97 && scanCode <= 122)) return true;
        return matchesPair(keyCode, scanCode, SDL_KEYCODE_BACKSPACE, SDL_SCANCODE_BACKSPACE)
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_DELETE, SDL_SCANCODE_DELETE)
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_RETURN, SDL_SCANCODE_RETURN)
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_ESCAPE, SDL_SCANCODE_ESCAPE);
    }

    public static boolean isShiftDown(int keyCode, int scanCode, int modifiers) {
        return isSdlEvent(keyCode, scanCode, modifiers)
                ? (modifiers & SDL_MOD_SHIFT) != 0
                : (modifiers & GLFW_MOD_SHIFT) != 0;
    }

    public static boolean isCtrlOrCmdDown(int keyCode, int scanCode, int modifiers) {
        return isSdlEvent(keyCode, scanCode, modifiers)
                ? (modifiers & SDL_MOD_CTRL_OR_CMD) != 0
                : (modifiers & GLFW_MOD_CTRL_OR_CMD) != 0;
    }

    public static boolean isBackspace(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_BACKSPACE
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_BACKSPACE, SDL_SCANCODE_BACKSPACE);
    }

    public static boolean isDelete(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_DELETE
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_DELETE, SDL_SCANCODE_DELETE);
    }

    public static boolean isEnter(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_ENTER
                || keyCode == GLFW_KEY_KP_ENTER
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_RETURN, SDL_SCANCODE_RETURN)
                || keyCode == SDL_KEYCODE_KP_ENTER
                || scanCode == SDL_KEYCODE_KP_ENTER
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_KP_ENTER, SDL_SCANCODE_KP_ENTER);
    }

    public static boolean isEscape(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_ESCAPE
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_ESCAPE, SDL_SCANCODE_ESCAPE);
    }

    public static boolean isLeft(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_LEFT
                || keyCode == SDL_KEYCODE_LEFT
                || scanCode == SDL_KEYCODE_LEFT
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_LEFT, SDL_SCANCODE_LEFT);
    }

    public static boolean isRight(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_RIGHT
                || keyCode == SDL_KEYCODE_RIGHT
                || scanCode == SDL_KEYCODE_RIGHT
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_RIGHT, SDL_SCANCODE_RIGHT);
    }

    public static boolean isUp(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_UP
                || keyCode == SDL_KEYCODE_UP
                || scanCode == SDL_KEYCODE_UP
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_UP, SDL_SCANCODE_UP);
    }

    public static boolean isDown(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_DOWN
                || keyCode == SDL_KEYCODE_DOWN
                || scanCode == SDL_KEYCODE_DOWN
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_DOWN, SDL_SCANCODE_DOWN);
    }

    public static boolean isHome(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_HOME
                || keyCode == SDL_KEYCODE_HOME
                || scanCode == SDL_KEYCODE_HOME
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_HOME, SDL_SCANCODE_HOME);
    }

    public static boolean isEnd(int keyCode, int scanCode) {
        return keyCode == GLFW_KEY_END
                || keyCode == SDL_KEYCODE_END
                || scanCode == SDL_KEYCODE_END
                || matchesPair(keyCode, scanCode, SDL_KEYCODE_END, SDL_SCANCODE_END);
    }

    private static boolean matchesLetter(int keyCode, int scanCode, int glfwKey, int sdlKeycode, int sdlScancode) {
        return keyCode == glfwKey
                || keyCode == sdlKeycode
                || matchesPair(keyCode, scanCode, sdlKeycode, sdlScancode);
    }

    public static boolean isSelectAll(int keyCode, int scanCode, int modifiers) {
        return isCtrlOrCmdDown(keyCode, scanCode, modifiers)
                && matchesLetter(keyCode, scanCode, GLFW_KEY_A, SDL_KEYCODE_A, SDL_SCANCODE_A);
    }

    public static boolean isCopy(int keyCode, int scanCode, int modifiers) {
        return isCtrlOrCmdDown(keyCode, scanCode, modifiers)
                && matchesLetter(keyCode, scanCode, GLFW_KEY_C, SDL_KEYCODE_C, SDL_SCANCODE_C);
    }

    public static boolean isCut(int keyCode, int scanCode, int modifiers) {
        return isCtrlOrCmdDown(keyCode, scanCode, modifiers)
                && matchesLetter(keyCode, scanCode, GLFW_KEY_X, SDL_KEYCODE_X, SDL_SCANCODE_X);
    }

    public static boolean isPaste(int keyCode, int scanCode, int modifiers) {
        return isCtrlOrCmdDown(keyCode, scanCode, modifiers)
                && matchesLetter(keyCode, scanCode, GLFW_KEY_V, SDL_KEYCODE_V, SDL_SCANCODE_V);
    }
}

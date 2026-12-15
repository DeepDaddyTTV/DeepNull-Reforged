package dev.deepdaddyttv.deepnullreforged.client.gui;

import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;

/** A key press or release, as the newer screen calls pass it. */
public record KeyEvent(int key, int scancode, int modifiers) {
    public boolean isEscape() {
        return key == GLFW.GLFW_KEY_ESCAPE;
    }

    public boolean isConfirmation() {
        return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE;
    }

    public boolean hasShiftDown() {
        return (modifiers & GLFW.GLFW_MOD_SHIFT) != 0 || Screen.hasShiftDown();
    }

    public boolean hasControlDown() {
        return (modifiers & GLFW.GLFW_MOD_CONTROL) != 0 || Screen.hasControlDown();
    }
}

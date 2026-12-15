package dev.deepdaddyttv.deepnullreforged.client.gui;

import net.minecraft.client.gui.screens.Screen;

/** A mouse press, release or drag at {@code x}, {@code y} with {@code button}, as the newer screen calls pass it. */
public record MouseButtonEvent(double x, double y, int button) {
    public boolean hasShiftDown() {
        return Screen.hasShiftDown();
    }

    public boolean hasControlDown() {
        return Screen.hasControlDown();
    }
}

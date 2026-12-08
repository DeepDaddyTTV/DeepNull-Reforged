package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Builder for 1.19 buttons, shaped like the later Button.builder. */
public final class ButtonBuilder {
    private final Component message;
    private final Button.OnPress onPress;
    private int x;
    private int y;
    private int width = 150;
    private int height = 20;

    private ButtonBuilder(Component message, Button.OnPress onPress) {
        this.message = message;
        this.onPress = onPress;
    }

    public static ButtonBuilder builder(Component message, Button.OnPress onPress) {
        return new ButtonBuilder(message, onPress);
    }

    public ButtonBuilder pos(int x, int y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public ButtonBuilder size(int width, int height) {
        this.width = width;
        this.height = height;
        return this;
    }

    public ButtonBuilder bounds(int x, int y, int width, int height) {
        return pos(x, y).size(width, height);
    }

    public Button build() {
        return new Button(x, y, width, height, message, onPress);
    }
}

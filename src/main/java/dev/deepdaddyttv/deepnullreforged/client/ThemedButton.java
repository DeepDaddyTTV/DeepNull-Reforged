package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** A button drawn in the screen's theme (sprite and label colour) instead of the vanilla widget art. */
public class ThemedButton extends Button {
    private final Supplier<NullTheme> theme;

    public ThemedButton(int x, int y, int width, int height, Component message, OnPress onPress, Supplier<NullTheme> theme) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.theme = theme;
    }

    @Override
    protected void renderWidget(net.minecraft.client.gui.GuiGraphics raw, int mouseX, int mouseY, float partialTick) {
        extractContents(new GuiGraphicsExtractor(raw), mouseX, mouseY, partialTick);
    }

    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        ThemedParts.button(graphics, theme.get(), Minecraft.getInstance().font, getX(), getY(), getWidth(), getHeight(),
                getMessage().getString(), isLit(), active);
    }

    /** Focus only shows for keyboard users: a clicked button keeps the focus, and would look switched on. */
    protected boolean isLit() {
        return isHovered() || isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
    }
}

package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.Font;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Main-line selection HUD: a corner panel shown for {@code hudDisplayMs} after the held Null's
 * selection or selected stack changes. Extraction, placement and tag lines arrive with those features.
 */
final class DeepNullHud {
    private static final int PANEL_WIDTH = 146;
    private static final int HEADER_HEIGHT = 14;
    private static final int PADDING = 6;
    private static final int LINE_HEIGHT = 10;

    private static int lastKey;
    private static long visibleUntil;

    private DeepNullHud() {
    }

    static void tick(ClientHeldNull held) {
        int key = held == null ? 0 : Objects.hash(held.inventorySlot, held.selectedSlot(), stackHash(held.handler.getStackInSlot(held.selectedSlot())));
        boolean active = held != null && !held.handler.getStackInSlot(held.selectedSlot()).isEmpty();
        if (key != lastKey) {
            lastKey = key;
            visibleUntil = active ? System.currentTimeMillis() + DeepNullConfig.getHudDisplayMs() : 0L;
        }
    }

    static void clear() {
        lastKey = 0;
        visibleUntil = 0L;
    }

    static boolean visible() {
        return DeepNullConfig.isHudEnabled() && visibleUntil > System.currentTimeMillis();
    }

    static void render(PoseStack matrix, Minecraft minecraft, ClientHeldNull held) {
        if (held == null || minecraft.screen != null || !visible()) return;
        int selected = held.selectedSlot();
        ItemStack stack = held.handler.getStackInSlot(selected);
        if (stack.isEmpty()) return;

        Font font = minecraft.font;
        int textWidth = PANEL_WIDTH - 34;
        List<FormattedCharSequence> nameLines = font.split(stack.getHoverName(), textWidth);
        List<FormattedCharSequence> details = new ArrayList<FormattedCharSequence>();
        details.addAll(font.split(new TranslatableComponent("dn.slot.desc").append(" " + (selected + 1)), textWidth));
        details.addAll(font.split(label("dn.count.desc", new TextComponent(Integer.toString(stack.getCount()))), textWidth));

        int lines = nameLines.size() + details.size();
        int height = HEADER_HEIGHT + PADDING + Math.max(16, lines * LINE_HEIGHT) + PADDING;
        int x = Math.max(8, minecraft.getWindow().getGuiScaledWidth() - PANEL_WIDTH - 8 + DeepNullConfig.getHudOffsetX());
        int y = Math.max(8, minecraft.getWindow().getGuiScaledHeight() - height - 8 + DeepNullConfig.getHudOffsetY());
        float opacity = DeepNullConfig.getHudBackgroundOpacity();
        int body = withOpacity(0x121720, opacity);
        int outline = withOpacity(0x697487, Math.min(1.0F, opacity + 0.18F));
        int header = withOpacity(0x1A2230, Math.min(1.0F, opacity + 0.05F));

        GuiComponent.fill(matrix, x, y, x + PANEL_WIDTH, y + height, body);
        GuiComponent.fill(matrix, x, y, x + PANEL_WIDTH, y + 1, outline);
        GuiComponent.fill(matrix, x, y + height - 1, x + PANEL_WIDTH, y + height, outline);
        GuiComponent.fill(matrix, x, y, x + 1, y + height, outline);
        GuiComponent.fill(matrix, x + PANEL_WIDTH - 1, y, x + PANEL_WIDTH, y + height, outline);
        GuiComponent.fill(matrix, x + 1, y + 1, x + PANEL_WIDTH - 1, y + HEADER_HEIGHT - 1, header);
        font.draw(matrix, held.stack.getHoverName(), x + PADDING, y + 4, 0xFFFFFF);

        ItemStack icon = stack.copy();
        icon.setCount(1);
        minecraft.getItemRenderer().renderAndDecorateItem(icon, x + PADDING, y + HEADER_HEIGHT + PADDING);

        int textX = x + 28;
        int textY = y + HEADER_HEIGHT + PADDING;
        for (FormattedCharSequence line : nameLines) {
            font.draw(matrix, line, textX, textY, 0xFFFFFF);
            textY += LINE_HEIGHT;
        }
        for (FormattedCharSequence line : details) {
            font.draw(matrix, line, textX, textY, 0xE8EDF5);
            textY += LINE_HEIGHT;
        }
    }

    private static Component label(String key, Component value) {
        return new TranslatableComponent(key).append(": ").append(value);
    }

    private static int stackHash(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return Objects.hash(stack.getItem(), stack.getTag(), stack.getCount());
    }

    static int withOpacity(int rgb, float opacity) {
        int alpha = Math.max(0, Math.min(255, Math.round(opacity * 255.0F)));
        return (alpha << 24) | (rgb & 0x00FFFFFF);
    }
}

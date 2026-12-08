package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.ITextProperties;
import net.minecraft.util.text.StringTextComponent;

import java.util.ArrayList;
import java.util.List;

/** Client-only: splits a long tooltip line the way newer Minecraft versions wrap item tooltips. */
public final class TooltipWrap {
    public static final int WIDTH = 200;

    private TooltipWrap() {
    }

    public static void add(List<ITextComponent> tooltip, ITextComponent line) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.font == null) {
            tooltip.add(line);
            return;
        }
        List<ITextProperties> parts = minecraft.font.getSplitter().splitLines(line, WIDTH, line.getStyle());
        if (parts.size() <= 1) {
            tooltip.add(line);
            return;
        }
        for (ITextProperties part : parts) tooltip.add(new StringTextComponent(part.getString()).setStyle(line.getStyle()));
    }

    /** A copy of {@code lines} with each line wrapped to {@link #WIDTH}; used for screen tooltips. */
    public static List<ITextComponent> wrap(List<ITextComponent> lines) {
        List<ITextComponent> wrapped = new ArrayList<ITextComponent>();
        for (ITextComponent line : lines) add(wrapped, line);
        return wrapped;
    }
}

package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.util.HashMap;
import java.util.Map;

/**
 * The circuit-line decoration in the title bar of the DeepNull and DampNull screens. It sits at a fixed spot in
 * every tier's texture, so a long title (the Docking Station's, for one) would run under it. Such titles get a
 * plain stretch of the same title bar drawn over the decoration instead, so the title reads cleanly.
 */
final class TitleBarDecoration {
    /** Where the decoration starts in the standard textures, and in the wider integrated-energy ones. */
    static final int STANDARD_X = 64;
    static final int WIDE_X = 113;
    static final int Y = 3;
    static final int LINE_Y = 15;
    static final int WIDTH = 45;
    static final int HEIGHT = LINE_Y - Y;
    private static final Map<String, int[]> LINE_ENDS = new HashMap<String, int[]>();
    /** A plain part of the same title bar, base line included, copied over the decoration. */
    private static final int PLAIN_X = 14;
    /** A title may reach this far into the decoration's thin left end; past it, it runs under the main body. */
    static final int CLEAR_INSET = 20;

    private TitleBarDecoration() {
    }

    static boolean titleCrosses(int decorationX, int titleX, int titleWidth) {
        return titleX + titleWidth > decorationX + CLEAR_INSET;
    }

    /** Draws plain title bar over the decoration when the title would run under it. The texture must be bound. */
    static void coverForTitle(PoseStack matrix, ResourceLocation texture, int left, int top, int decorationX,
                              int titleX, int titleWidth) {
        if (!titleCrosses(decorationX, titleX, titleWidth)) return;
        GuiComponent.blit(matrix, left + decorationX, top + Y, PLAIN_X, Y, WIDTH, HEIGHT, 256, 256);
        // The base line brightens along its length, so it is drawn as a blend of the colours either side.
        String key = texture + "@" + decorationX;
        int[] ends = LINE_ENDS.get(key);
        if (ends == null) {
            ends = readLineEnds(texture, decorationX);
            LINE_ENDS.put(key, ends);
        }
        for (int column = 0; column < WIDTH; column++) {
            int x = left + decorationX + column;
            GuiComponent.fill(matrix, x, top + LINE_Y, x + 1, top + LINE_Y + 1, blend(ends[0], ends[1], (column + 1F) / (WIDTH + 1F)));
        }
    }

    private static int[] readLineEnds(ResourceLocation texture, int decorationX) {
        try (Resource resource = Minecraft.getInstance().getResourceManager().getResource(texture);
             NativeImage image = NativeImage.read(resource.getInputStream())) {
            return new int[]{argb(image.getPixelRGBA(decorationX - 1, LINE_Y)), argb(image.getPixelRGBA(decorationX + WIDTH, LINE_Y))};
        } catch (Exception exception) {
            return new int[]{0xFF808080, 0xFF808080};
        }
    }

    /** NativeImage pixels are ABGR in memory order; fills take ARGB. */
    private static int argb(int abgr) {
        return (abgr & 0xFF00FF00) | ((abgr & 0xFF) << 16) | ((abgr >>> 16) & 0xFF);
    }

    static int blend(int from, int to, float t) {
        int result = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int a = (from >>> shift) & 0xFF;
            int b = (to >>> shift) & 0xFF;
            result |= Math.round(a + (b - a) * t) << shift;
        }
        return result;
    }
}

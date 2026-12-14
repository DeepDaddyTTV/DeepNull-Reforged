package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.block.DockFace;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Dock Sides popup on a docked Null's screen: the dock's six faces in a cross (Front in the middle, Top, Bottom,
 * Left and Right around it, Back at the bottom right), each in its mode's colour with the block touching that face.
 * Left-click steps a face forward through the modes, right-click steps it back. Holding the mouse on a face shows
 * which face it is, its mode and what it touches.
 */
public final class DockSidesPanel {
    private static final int TILE = 26;
    private static final int GAP = 3;
    private static final int GRID_Y = 26;
    private static final long TOOLTIP_DELAY_MS = 500L;
    private static final int[][] CELLS = new int[DockFace.values().length][];
    static {
        CELLS[DockFace.TOP.ordinal()] = new int[]{1, 0};
        CELLS[DockFace.LEFT.ordinal()] = new int[]{0, 1};
        CELLS[DockFace.FRONT.ordinal()] = new int[]{1, 1};
        CELLS[DockFace.RIGHT.ordinal()] = new int[]{2, 1};
        CELLS[DockFace.BOTTOM.ordinal()] = new int[]{1, 2};
        CELLS[DockFace.BACK.ordinal()] = new int[]{2, 2};
    }
    private static final DockSideMode[] LEGEND = {DockSideMode.PULL, DockSideMode.PUSH, DockSideMode.PUSH_PULL, DockSideMode.NEUTRAL, DockSideMode.BLOCKED};

    private @Nullable DockFace hovered;
    private long hoverStart;

    private static int gridX(int panelX, int panelWidth) {
        return panelX + (panelWidth - (3 * TILE + 2 * GAP)) / 2;
    }

    private static int tileX(int panelX, int panelWidth, DockFace face) {
        return gridX(panelX, panelWidth) + CELLS[face.ordinal()][0] * (TILE + GAP);
    }

    private static int tileY(int panelY, DockFace face) {
        return panelY + GRID_Y + CELLS[face.ordinal()][1] * (TILE + GAP);
    }

    private static @Nullable DeepNullDockBlockEntity dock(@Nullable BlockPos dockPos) {
        Minecraft minecraft = Minecraft.getInstance();
        return dockPos != null && minecraft.level != null && minecraft.level.getBlockEntity(dockPos) instanceof DeepNullDockBlockEntity dock ? dock : null;
    }

    private @Nullable DockFace faceAt(int panelX, int panelY, int panelWidth, double mouseX, double mouseY) {
        for (DockFace face : DockFace.values()) {
            int x = tileX(panelX, panelWidth, face);
            int y = tileY(panelY, face);
            if (mouseX >= x && mouseX < x + TILE && mouseY >= y && mouseY < y + TILE) {
                return face;
            }
        }
        return null;
    }

    /** Draws everything below the popup's title and close box. */
    public void render(GuiGraphicsExtractor graphics, NullTheme theme, Font font, @Nullable BlockPos dockPos,
                       int panelX, int panelY, int panelWidth, int mouseX, int mouseY) {
        DeepNullDockBlockEntity dock = dock(dockPos);
        if (dock == null) {
            return;
        }
        var level = Minecraft.getInstance().level;
        DockFace over = faceAt(panelX, panelY, panelWidth, mouseX, mouseY);
        if (over != hovered) {
            hovered = over;
            hoverStart = System.currentTimeMillis();
        }
        for (DockFace face : DockFace.values()) {
            int x = tileX(panelX, panelWidth, face);
            int y = tileY(panelY, face);
            DockSideMode mode = dock.getSideMode(face);
            if (theme.isLegacy()) {
                graphics.fill(x, y, x + TILE, y + TILE, 0xFF262626);
                graphics.outline(x, y, TILE, TILE, 0xFF7C7C7C);
            } else {
                theme.blit(graphics, "slot", x, y, TILE, TILE);
            }
            graphics.fill(x + 1, y + 1, x + TILE - 1, y + TILE - 1, mode.color());
            graphics.fill(x + 3, y + 3, x + TILE - 3, y + TILE - 3, darken(mode.color()));
            ItemStack touching = touching(dock, face);
            if (!touching.isEmpty()) {
                graphics.item(touching, x + (TILE - 16) / 2, y + (TILE - 16) / 2);
            }
            if (mode == DockSideMode.BLOCKED) {
                cross(graphics, x + 5, y + 5, TILE - 10, 0xFFE03C3C);
            }
            if (face == over) {
                graphics.outline(x - 1, y - 1, TILE + 2, TILE + 2, 0xFFFFFFFF);
            }
        }

        int legendY = panelY + GRID_Y + 3 * (TILE + GAP) + 3;
        for (int i = 0; i < LEGEND.length; i++) {
            int lx = panelX + 14 + (i % 2) * 64;
            int ly = legendY + (i / 2) * 11;
            DockSideMode mode = LEGEND[i];
            graphics.fill(lx, ly, lx + 7, ly + 7, mode.color());
            graphics.outline(lx, ly, 7, 7, 0xFF151515);
            if (mode == DockSideMode.BLOCKED) {
                cross(graphics, lx + 1, ly + 1, 5, 0xFFE03C3C);
            }
            graphics.text(font, Component.translatable(mode.translationKey()), lx + 10, ly, theme.bodyColor(), false);
        }
        int helpY = legendY + 36;
        for (FormattedCharSequence line : font.split(Component.translatable("dn.dock_side.help"), panelWidth - 18)) {
            graphics.text(font, line, panelX + 14, helpY, theme.faintColor(), false);
            helpY += font.lineHeight;
        }

        if (over != null && System.currentTimeMillis() - hoverStart >= TOOLTIP_DELAY_MS && level != null) {
            Direction direction = dock.directionOf(over);
            DockSideMode mode = dock.getSideMode(over);
            BlockState state = level.getBlockState(dock.getBlockPos().relative(direction));
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable(over.translationKey()).append(" (")
                    .append(Component.translatable("dn.dock_side.direction." + direction.getSerializedName())).append(")"));
            lines.add(Component.translatable(mode.translationKey()).withColor(mode == DockSideMode.BLOCKED ? 0xE03C3C : mode.color() & 0xFFFFFF));
            lines.add((state.isAir() ? Component.translatable("dn.dock_side.nothing") : state.getBlock().getName())
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
            graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    /** Left-click steps the face forward, right-click back. True when the click hit a face. */
    public boolean click(@Nullable BlockPos dockPos, int panelX, int panelY, int panelWidth, double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) {
            return false;
        }
        DockFace face = faceAt(panelX, panelY, panelWidth, mouseX, mouseY);
        if (face == null || dock(dockPos) == null) {
            return false;
        }
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuDockSidePayload(face.ordinal(), button == 0));
        hoverStart = System.currentTimeMillis();
        return true;
    }

    private static ItemStack touching(DeepNullDockBlockEntity dock, DockFace face) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return ItemStack.EMPTY;
        }
        BlockState state = level.getBlockState(dock.getBlockPos().relative(dock.directionOf(face)));
        if (state.isAir()) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(state.getBlock().asItem());
    }

    private static int darken(int color) {
        int r = ((color >> 16) & 0xFF) * 45 / 100;
        int g = ((color >> 8) & 0xFF) * 45 / 100;
        int b = (color & 0xFF) * 45 / 100;
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    private static void cross(GuiGraphicsExtractor graphics, int x, int y, int size, int color) {
        int thick = size >= 10 ? 2 : 1;
        for (int i = 0; i < size; i++) {
            graphics.fill(x + i, y + i, x + i + thick, y + i + thick, color);
            graphics.fill(x + size - 1 - i, y + i, x + size - 1 - i + thick, y + i + thick, color);
        }
    }
}

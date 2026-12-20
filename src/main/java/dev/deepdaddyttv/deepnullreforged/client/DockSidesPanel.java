package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.block.DockFace;
import dev.deepdaddyttv.deepnullreforged.block.DockSideMode;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import dev.deepdaddyttv.deepnullreforged.client.gui.ClientPacketDistributor;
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
    private static final DockSideMode[] LEGEND = DockSideMode.CYCLE;

    private @Nullable DockFace hovered;
    private long hoverStart;
    // The transfer limit field: typing replaces the shown value until Enter, a click elsewhere, or Escape.
    private boolean editing;
    private String typed = "";
    private static final int RATE_LABEL_W = 74;
    private static final int RATE_BUTTON = 12;
    private static final int RATE_FIELD_W = 28;

    private static int rateY(int panelY) {
        return panelY + GRID_Y + 3 * (TILE + GAP) + 3 + 36;
    }

    private static int minusX(int panelX) {
        return panelX + 12 + RATE_LABEL_W;
    }

    private static int fieldX(int panelX) {
        return minusX(panelX) + RATE_BUTTON + 1;
    }

    private static int plusX(int panelX) {
        return fieldX(panelX) + RATE_FIELD_W + 1;
    }

    private static boolean within(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public boolean isEditing() {
        return editing;
    }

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
        int rateY = rateY(panelY);
        boolean fluid = dock.hasFluidNull();
        int limit = fluid ? dock.fluidTransferLimit() : dock.getTransferLimit();
        int min = fluid ? DeepNullDockBlockEntity.MIN_FLUID_TRANSFER_LIMIT : DeepNullDockBlockEntity.MIN_TRANSFER_LIMIT;
        int max = fluid ? DeepNullDockBlockEntity.MAX_FLUID_TRANSFER_LIMIT : DeepNullDockBlockEntity.MAX_TRANSFER_LIMIT;
        graphics.text(font, Component.translatable("dn.dock_side.rate"), panelX + 12, rateY + 2, theme.bodyColor(), false);
        dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts.button(graphics, theme, font, minusX(panelX), rateY, RATE_BUTTON, RATE_BUTTON, "-",
                within(mouseX, mouseY, minusX(panelX), rateY, RATE_BUTTON, RATE_BUTTON), limit > min);
        dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts.button(graphics, theme, font, plusX(panelX), rateY, RATE_BUTTON, RATE_BUTTON, "+",
                within(mouseX, mouseY, plusX(panelX), rateY, RATE_BUTTON, RATE_BUTTON), limit < max);
        int fx = fieldX(panelX);
        if (theme.isLegacy()) {
            graphics.fill(fx, rateY, fx + RATE_FIELD_W, rateY + RATE_BUTTON, 0xFF262626);
            graphics.outline(fx, rateY, RATE_FIELD_W, RATE_BUTTON, editing ? 0xFFFFFFFF : 0xFF7C7C7C);
        } else {
            theme.blit(graphics, "slot", fx, rateY, RATE_FIELD_W, RATE_BUTTON);
            if (editing) {
                graphics.outline(fx, rateY, RATE_FIELD_W, RATE_BUTTON, 0xFFFFFFFF);
            }
        }
        String shown = editing ? typed + ((System.currentTimeMillis() / 400) % 2 == 0 ? "_" : "") : Integer.toString(limit);
        graphics.text(font, shown, fx + (RATE_FIELD_W - font.width(editing ? typed : shown)) / 2, rateY + 2, theme.textColor(), theme.isDark());
        if (within(mouseX, mouseY, minusX(panelX), rateY, plusX(panelX) + RATE_BUTTON - minusX(panelX), RATE_BUTTON)) {
            graphics.setTooltipForNextFrame(font, font.split(Component.translatable(
                    fluid ? "dn.dock_side.rate.tooltip.fluid" : "dn.dock_side.rate.tooltip.items", limit), 180), mouseX, mouseY);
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

    /** Left-click steps the face forward, right-click back; the rate row's buttons and field. True when handled. */
    public boolean click(@Nullable BlockPos dockPos, int panelX, int panelY, int panelWidth, double mouseX, double mouseY, int button) {
        DeepNullDockBlockEntity rateDock = dock(dockPos);
        int rateY = rateY(panelY);
        if (rateDock != null && button == 0) {
            if (within(mouseX, mouseY, fieldX(panelX), rateY, RATE_FIELD_W, RATE_BUTTON)) {
                if (!editing) {
                    editing = true;
                    typed = Integer.toString(rateOf(rateDock));
                }
                return true;
            }
            if (editing) {
                commit(rateDock);
            }
            // Shift jumps straight to the minimum or maximum.
            boolean shift = net.minecraft.client.gui.screens.Screen.hasShiftDown();
            int step = shift ? 100_000 : (rateDock.hasFluidNull() ? 10 : 1);
            if (within(mouseX, mouseY, minusX(panelX), rateY, RATE_BUTTON, RATE_BUTTON)) {
                sendLimit(rateDock, rateOf(rateDock) - step);
                return true;
            }
            if (within(mouseX, mouseY, plusX(panelX), rateY, RATE_BUTTON, RATE_BUTTON)) {
                sendLimit(rateDock, rateOf(rateDock) + step);
                return true;
            }
        } else if (editing && rateDock != null) {
            commit(rateDock);
        }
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

    /** Typing in the rate field: digits, Backspace, Enter to apply, Escape to cancel. True when the key was used. */
    public boolean keyPressed(@Nullable BlockPos dockPos, dev.deepdaddyttv.deepnullreforged.client.gui.KeyEvent event) {
        if (!editing) {
            return false;
        }
        if (event.isEscape()) {
            editing = false;
        } else if (event.isConfirmation()) {
            DeepNullDockBlockEntity dock = dock(dockPos);
            if (dock != null) {
                commit(dock);
            }
            editing = false;
        } else if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE && !typed.isEmpty()) {
            typed = typed.substring(0, typed.length() - 1);
        }
        return true;
    }

    public boolean charTyped(dev.deepdaddyttv.deepnullreforged.client.gui.CharacterEvent event) {
        if (!editing) {
            return false;
        }
        int c = event.codepoint();
        if (c >= '0' && c <= '9' && typed.length() < 4) {
            typed = typed + (char) c;
        }
        return true;
    }

    /** Ends typing without applying, e.g. when the panel closes. */
    public void stopEditing() {
        editing = false;
    }

    private void commit(DeepNullDockBlockEntity dock) {
        editing = false;
        if (typed.isEmpty()) {
            return;
        }
        int value;
        try {
            value = Integer.parseInt(typed);
        } catch (NumberFormatException e) {
            return;
        }
        if (value != rateOf(dock)) {
            sendLimit(dock, value);
        }
    }

    private static int rateOf(DeepNullDockBlockEntity dock) {
        return dock.hasFluidNull() ? dock.fluidTransferLimit() : dock.getTransferLimit();
    }

    private static void sendLimit(DeepNullDockBlockEntity dock, int value) {
        int clamped = dock.hasFluidNull()
                ? Math.clamp(value, DeepNullDockBlockEntity.MIN_FLUID_TRANSFER_LIMIT, DeepNullDockBlockEntity.MAX_FLUID_TRANSFER_LIMIT)
                : Math.clamp(value, DeepNullDockBlockEntity.MIN_TRANSFER_LIMIT, DeepNullDockBlockEntity.MAX_TRANSFER_LIMIT);
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.MenuDockLimitPayload(clamped));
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

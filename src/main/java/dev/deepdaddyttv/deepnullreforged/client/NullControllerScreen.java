package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerMemberView;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.Action;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The Null Controller: linked docks and the docks it found, with priority, extract switch, link and unlink. */
public class NullControllerScreen extends AbstractContainerScreen<ControllerMenu> {
    private static final int LIST_X = 8;
    private static final int LIST_Y = 18;
    private static final int LIST_WIDTH = 196;
    private static final int ROW_HEIGHT = 22;
    private static final int VISIBLE_ROWS = 5;
    private static final int SCROLL_X = 206;
    private static final int BAR_Y = 132;
    private static final int BAR_HEIGHT = 14;
    private static final int RESCAN_WIDTH = 46;
    private static final int ACCESS_X = 58;
    private static final int ACCESS_WIDTH = 84;
    // Row controls, relative to the row's left edge.
    private static final int MINUS_X = 120;
    private static final int PLUS_X = 152;
    private static final int EXTRACT_X = 166;
    private static final int UNLINK_X = 182;
    private static final int CONTROL_SIZE = 12;

    private final NullTheme theme;
    private int scroll;
    private @Nullable EditBox renameBox;
    private @Nullable BlockPos renaming;

    public NullControllerScreen(ControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ControllerMenu.WIDTH, ControllerMenu.HEIGHT);
        NullTheme current = NullTheme.current();
        // The legacy theme has baked textures for the older screens only; this screen draws with the dark sprites.
        this.theme = current.isLegacy() ? NullTheme.VANILLA_DARK : current.forTier(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.DIAMOND);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = ControllerMenu.INVENTORY_X;
        this.inventoryLabelY = ControllerMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        renameBox = addRenderableWidget(new EditBox(font, leftPos + LIST_X + 4, topPos + BAR_Y + 3, 136, 10,
                Component.translatable("screen.deepnullreforged.controller.rename")));
        renameBox.setMaxLength(32);
        renameBox.setBordered(false);
        renameBox.setTextColor(theme.bodyColor());
        renameBox.setVisible(false);
    }

    private List<ControllerMemberView> rows() {
        return menu.getMembers();
    }

    private int maxScroll() {
        return Math.max(0, rows().size() - VISIBLE_ROWS);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        scroll = Mth.clamp(scroll, 0, maxScroll());
        theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + font.width(title));
        for (Slot slot : menu.slots) {
            theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
        }
        renderRows(graphics, mouseX, mouseY);
        renderScrollbar(graphics);
        renderBar(graphics, mouseX, mouseY);
        super.extractContents(graphics, mouseX, mouseY, partialTick);
    }

    private void renderRows(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<ControllerMemberView> rows = rows();
        int x = leftPos + LIST_X;
        theme.well(graphics, x - 1, topPos + LIST_Y - 1, LIST_WIDTH + 2, VISIBLE_ROWS * ROW_HEIGHT + 2);
        if (rows.isEmpty()) {
            String text = Component.translatable("screen.deepnullreforged.controller.empty").getString();
            graphics.text(font, text, x + (LIST_WIDTH - font.width(text)) / 2, topPos + LIST_Y + 48, theme.mutedColor(), false);
            return;
        }
        for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
            ControllerMemberView row = rows.get(scroll + i);
            int y = topPos + LIST_Y + i * ROW_HEIGHT;
            if (inside(mouseX, mouseY, x, y, LIST_WIDTH, ROW_HEIGHT)) {
                graphics.fill(x, y, x + LIST_WIDTH, y + ROW_HEIGHT, 0x20FFFFFF);
            }
            if (!row.icon().isEmpty()) {
                graphics.item(row.icon(), x + 3, y + 3);
            }
            int textColor = row.linked() ? theme.bodyColor() : theme.mutedColor();
            graphics.text(font, font.plainSubstrByWidth(displayName(row), MINUS_X - 26), x + 22, y + 3, textColor, false);
            graphics.text(font, font.plainSubstrByWidth(statusLine(row), MINUS_X - 26), x + 22, y + 12, statusColor(row), false);
            if (row.linked()) {
                control(graphics, mouseX, mouseY, x + MINUS_X, y, "-", true);
                String priority = Integer.toString(row.priority());
                int middle = x + (MINUS_X + CONTROL_SIZE + PLUS_X) / 2;
                graphics.text(font, priority, middle - font.width(priority) / 2, y + 7, theme.bodyColor(), false);
                control(graphics, mouseX, mouseY, x + PLUS_X, y, "+", true);
                control(graphics, mouseX, mouseY, x + EXTRACT_X, y, "\u2191", row.mayExtract());
                control(graphics, mouseX, mouseY, x + UNLINK_X, y, "\u00d7", true);
            } else {
                control(graphics, mouseX, mouseY, x + UNLINK_X, y, "+", true);
            }
        }
    }

    private void control(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int rowY, String label, boolean active) {
        int y = rowY + (ROW_HEIGHT - CONTROL_SIZE) / 2;
        theme.button(graphics, x, y, CONTROL_SIZE, CONTROL_SIZE, inside(mouseX, mouseY, x, y, CONTROL_SIZE, CONTROL_SIZE), active);
        graphics.text(font, label, x + (CONTROL_SIZE - font.width(label) + 1) / 2, y + 2, active ? theme.bodyColor() : theme.faintColor(), false);
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics) {
        int x = leftPos + SCROLL_X;
        int y = topPos + LIST_Y;
        int height = VISIBLE_ROWS * ROW_HEIGHT;
        theme.well(graphics, x, y - 1, 6, height + 2);
        int total = rows().size();
        if (total > VISIBLE_ROWS) {
            int thumb = Math.max(10, height * VISIBLE_ROWS / total);
            int thumbY = y + (height - thumb) * scroll / Math.max(1, maxScroll());
            graphics.fill(x + 1, thumbY, x + 5, thumbY + thumb, theme.mutedColor());
        }
    }

    private void renderBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        boolean renamingNow = renaming != null;
        if (renameBox != null) {
            renameBox.setVisible(renamingNow);
        }
        int y = topPos + BAR_Y;
        if (renamingNow) {
            theme.well(graphics, leftPos + LIST_X, y, 144, BAR_HEIGHT);
        } else {
            button(graphics, mouseX, mouseY, leftPos + LIST_X, y, RESCAN_WIDTH,
                    Component.translatable("screen.deepnullreforged.controller.rescan").getString(), true);
            button(graphics, mouseX, mouseY, leftPos + ACCESS_X, y, ACCESS_WIDTH, accessLabel(), menu.isOwner());
        }
        String range = Component.translatable("screen.deepnullreforged.controller.range", menu.getRange()).getString();
        graphics.text(font, range, leftPos + LIST_X + LIST_WIDTH - font.width(range), y + 3, theme.mutedColor(), false);
    }

    private void button(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y, int width, String label, boolean active) {
        theme.button(graphics, x, y, width, BAR_HEIGHT, inside(mouseX, mouseY, x, y, width, BAR_HEIGHT), active);
        graphics.text(font, label, x + (width - font.width(label)) / 2, y + 3, active ? theme.bodyColor() : theme.faintColor(), false);
    }

    private String accessLabel() {
        return Component.translatable("screen.deepnullreforged.controller.access",
                Component.translatable("screen.deepnullreforged.controller.access." + menu.getAccessMode().name().toLowerCase(java.util.Locale.ROOT)))
                .getString();
    }

    private String displayName(ControllerMemberView row) {
        if (!row.name().isEmpty()) {
            return row.name();
        }
        if (!row.icon().isEmpty()) {
            return row.icon().getHoverName().getString();
        }
        return Component.translatable("block.deepnullreforged.deepnull_dock").getString();
    }

    private String statusLine(ControllerMemberView row) {
        BlockPos pos = row.pos();
        BlockPos here = menu.getControllerPos();
        int distance = (int) Math.round(Math.sqrt(pos.distSqr(here)));
        String state = row.linked()
                ? Component.translatable("screen.deepnullreforged.controller.state."
                        + NullControllerBlockEntity.MemberState.values()[row.state()].name().toLowerCase(java.util.Locale.ROOT)).getString()
                : Component.translatable("screen.deepnullreforged.controller.state.unlinked").getString();
        return state + " · " + distance + "m";
    }

    private int statusColor(ControllerMemberView row) {
        if (!row.linked()) {
            return theme.faintColor();
        }
        return row.active() ? theme.text(0xFF55FF55) : theme.text(0xFFFFAA00);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, theme.titleColor(), false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, theme.titleColor(), false);
        String rangeLabel = Component.translatable("screen.deepnullreforged.controller.range_slot").getString();
        String enderLabel = Component.translatable("screen.deepnullreforged.controller.ender_slot").getString();
        graphics.text(font, rangeLabel, ControllerMenu.UPGRADE_X + 8 - font.width(rangeLabel) / 2, ControllerMenu.RANGE_Y - 10, theme.mutedColor(), false);
        graphics.text(font, enderLabel, ControllerMenu.UPGRADE_X + 8 - font.width(enderLabel) / 2, ControllerMenu.ENDER_Y - 10, theme.mutedColor(), false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        Component tooltip = tooltipAt(mouseX, mouseY);
        if (tooltip != null) {
            graphics.setTooltipForNextFrame(font, font.split(tooltip, 200), mouseX, mouseY);
        }
    }

    private @Nullable Component tooltipAt(int mouseX, int mouseY) {
        int x = leftPos + LIST_X;
        if (inside(mouseX, mouseY, leftPos + ACCESS_X, topPos + BAR_Y, ACCESS_WIDTH, BAR_HEIGHT) && renaming == null) {
            return Component.translatable(menu.isOwner()
                    ? "screen.deepnullreforged.controller.access.tooltip" : "screen.deepnullreforged.controller.access.owner_only");
        }
        if (renaming == null && inside(mouseX, mouseY, leftPos + LIST_X, topPos + BAR_Y, RESCAN_WIDTH, BAR_HEIGHT)) {
            return Component.translatable("screen.deepnullreforged.controller.rescan.tooltip");
        }
        int index = rowAt(mouseX, mouseY);
        if (index < 0) {
            return null;
        }
        ControllerMemberView row = rows().get(index);
        int y = topPos + LIST_Y + (index - scroll) * ROW_HEIGHT;
        int controlY = y + (ROW_HEIGHT - CONTROL_SIZE) / 2;
        if (row.linked()) {
            if (inside(mouseX, mouseY, x + MINUS_X, controlY, PLUS_X + CONTROL_SIZE - MINUS_X, CONTROL_SIZE)) {
                return Component.translatable("screen.deepnullreforged.controller.priority.tooltip");
            }
            if (inside(mouseX, mouseY, x + EXTRACT_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
                return Component.translatable(row.mayExtract()
                        ? "screen.deepnullreforged.controller.extract.on" : "screen.deepnullreforged.controller.extract.off");
            }
            if (inside(mouseX, mouseY, x + UNLINK_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
                return Component.translatable("screen.deepnullreforged.controller.unlink");
            }
            return Component.translatable(row.active()
                    ? "screen.deepnullreforged.controller.row.tooltip" : "screen.deepnullreforged.controller.row.inactive");
        }
        if (inside(mouseX, mouseY, x + UNLINK_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            return Component.translatable("screen.deepnullreforged.controller.link");
        }
        return null;
    }

    private int rowAt(double mouseX, double mouseY) {
        if (!inside(mouseX, mouseY, leftPos + LIST_X, topPos + LIST_Y, LIST_WIDTH, VISIBLE_ROWS * ROW_HEIGHT)) {
            return -1;
        }
        int index = scroll + (int) ((mouseY - topPos - LIST_Y) / ROW_HEIGHT);
        return index < rows().size() ? index : -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            if (renaming != null && !inside(event.x(), event.y(), leftPos + LIST_X, topPos + BAR_Y, 144, BAR_HEIGHT)) {
                finishRename(true);
            }
            if (renaming == null && inside(event.x(), event.y(), leftPos + LIST_X, topPos + BAR_Y, RESCAN_WIDTH, BAR_HEIGHT)) {
                send(Action.RESCAN, BlockPos.ZERO, 0, "");
                return true;
            }
            if (renaming == null && menu.isOwner() && inside(event.x(), event.y(), leftPos + ACCESS_X, topPos + BAR_Y, ACCESS_WIDTH, BAR_HEIGHT)) {
                send(Action.ACCESS, BlockPos.ZERO, 0, "");
                return true;
            }
            int index = rowAt(event.x(), event.y());
            if (index >= 0) {
                clickRow(rows().get(index), index, event);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void clickRow(ControllerMemberView row, int index, MouseButtonEvent event) {
        int x = leftPos + LIST_X;
        int controlY = topPos + LIST_Y + (index - scroll) * ROW_HEIGHT + (ROW_HEIGHT - CONTROL_SIZE) / 2;
        int step = event.hasShiftDown() ? 10 : 1;
        if (!row.linked()) {
            if (inside(event.x(), event.y(), x + UNLINK_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
                send(Action.LINK, row.pos(), 0, "");
            }
            return;
        }
        if (inside(event.x(), event.y(), x + MINUS_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.PRIORITY, row.pos(), row.priority() - step, "");
        } else if (inside(event.x(), event.y(), x + PLUS_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.PRIORITY, row.pos(), row.priority() + step, "");
        } else if (inside(event.x(), event.y(), x + EXTRACT_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.EXTRACT, row.pos(), row.mayExtract() ? 0 : 1, "");
        } else if (inside(event.x(), event.y(), x + UNLINK_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.UNLINK, row.pos(), 0, "");
        } else if (event.hasShiftDown()) {
            startRename(row);
        } else if (row.active()) {
            send(Action.OPEN, row.pos(), 0, "");
        }
    }

    private void startRename(ControllerMemberView row) {
        if (renameBox == null) {
            return;
        }
        renaming = row.pos();
        renameBox.setValue(row.name());
        renameBox.setVisible(true);
        setFocused(renameBox);
        renameBox.setFocused(true);
    }

    private void finishRename(boolean save) {
        if (renaming != null && renameBox != null && save) {
            send(Action.RENAME, renaming, 0, renameBox.getValue());
        }
        renaming = null;
        if (renameBox != null) {
            renameBox.setFocused(false);
            renameBox.setVisible(false);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (renaming != null && renameBox != null) {
            if (event.isEscape()) {
                finishRename(false);
                return true;
            }
            if (event.isConfirmation()) {
                finishRename(true);
                return true;
            }
            renameBox.keyPressed(event);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(mouseX, mouseY, leftPos + LIST_X, topPos + LIST_Y, LIST_WIDTH + 12, VISIBLE_ROWS * ROW_HEIGHT)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void send(Action action, BlockPos pos, int value, String text) {
        ClientPacketDistributor.sendToServer(new ControllerPayloads.ControllerActionPayload(menu.containerId, action, pos, value, text));
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }
}

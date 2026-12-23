package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.UiTheme;

import dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerMemberView;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerMenu;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads;
import dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.Action;
import dev.deepdaddyttv.deepnullreforged.controller.NullControllerBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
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
    private static final int LIST_Y = 21;
    private static final int LIST_WIDTH = 196;
    private static final int ROW_HEIGHT = 21;
    private static final int VISIBLE_ROWS = 5;
    private static final int SCROLL_X = 206;
    private static final int BAR_Y = 129;
    private static final int BAR_HEIGHT = 15;
    private static final int RESCAN_WIDTH = 50;
    private static final int ACCESS_X = 61;
    private static final int ACCESS_WIDTH = 94;
    // Row controls, relative to the row's left edge.
    private static final int PENCIL_X = 104;
    private static final int MINUS_X = 120;
    private static final int PLUS_X = 152;
    private static final int EXTRACT_X = 166;
    private static final int UNLINK_X = 182;
    private static final int CONTROL_SIZE = 12;
    private static final int OUTLINE_X = 158;
    // Card view
    private static final int CARD_COLUMNS = 10;
    private static final int CARD_ROWS = 4;
    private static final int CARD_GRID_Y = 16;
    private static final int TAKE_ALL_WIDTH = 50;
    private static final int PREV_X = 61;
    private static final int TARGET_X = 75;
    private static final int TARGET_WIDTH = 68;
    private static final int NEXT_X = 145;
    private static final int MOVE_X = 160;
    private static final int MOVE_WIDTH = 44;
    private static final String PENCIL = "pencil";
    private static final String BOX = "box";

    private final NullTheme theme;
    private int scroll;
    private @Nullable EditBox renameBox;
    private static final net.minecraft.core.GlobalPos NONE = net.minecraft.core.GlobalPos.of(net.minecraft.world.level.Level.OVERWORLD, BlockPos.ZERO);
    private @Nullable net.minecraft.core.GlobalPos renaming;
    private boolean cardDismissed;
    private @Nullable java.util.UUID shownCard;
    private int cardScroll;
    private int cardTarget;

    public NullControllerScreen(ControllerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, ControllerMenu.WIDTH, menu.height());
        NullTheme current = NullTheme.current();
        this.theme = menu.isLegacyLook() ? NullTheme.LEGACY
                : current.isLegacy() ? NullTheme.VANILLA_DARK : current.forTier(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.DIAMOND);
        this.titleLabelX = menu.isLegacyLook() ? 7 : 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = menu.isLegacyLook() ? 8 : menu.inventoryX();
        this.inventoryLabelY = menu.inventoryY() - 11;
    }

    @Override
    protected void init() {
        super.init();
        renameBox = addRenderableWidget(new EditBox(font, leftPos + LIST_X + 22, topPos + LIST_Y + 3, PENCIL_X - 26, 10,
                Component.translatable("screen.deepnullreforged.controller.rename")));
        renameBox.setMaxLength(dev.deepdaddyttv.deepnullreforged.controller.ControllerPayloads.ControllerActionPayload.MAX_TEXT);
        renameBox.setBordered(false);
        renameBox.setTextColor(usesVanillaTextField() ? 0xFFFFFFFF : theme.textColor());
        renameBox.setVisible(false);
    }

    private List<ControllerMemberView> rows() {
        return menu.getMembers();
    }

    private int maxScroll() {
        return Math.max(0, rows().size() - VISIBLE_ROWS);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        scroll = Math.clamp(scroll, 0, maxScroll());
        if (menu.isLegacyLook()) {
            renderLegacyPanel(graphics);
            for (Slot slot : menu.slots) {
                // One legacy slot cell with its corner ticks, cut from the filter screen's art.
                graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, LEGACY_TEXTURE, leftPos + slot.x - 2, topPos + slot.y - 2, 7, 17, 21, 21, 256, 256);
            }
        } else {
            theme.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
            dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts.circuitHeader(graphics, theme, leftPos, topPos, imageWidth, leftPos + titleLabelX + font.width(title));
            for (Slot slot : menu.slots) {
                theme.slot(graphics, leftPos + slot.x, topPos + slot.y);
            }
        }
        if (cardView()) {
            renderCard(graphics, mouseX, mouseY);
            renderCardBar(graphics, mouseX, mouseY);
        } else {
            renderRows(graphics, mouseX, mouseY);
            renderScrollbar(graphics);
            renderBar(graphics, mouseX, mouseY);
        }
        super.extractContents(graphics);
    }

    private void renderRows(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        List<ControllerMemberView> rows = rows();
        int x = leftPos + LIST_X;
        well(graphics, x - 1, topPos + LIST_Y - 1, LIST_WIDTH + 2, VISIBLE_ROWS * ROW_HEIGHT + 2);
        if (rows.isEmpty()) {
            String text = Component.translatable("screen.deepnullreforged.controller.empty").getString();
            java.util.List<String> lines = wrap(text, LIST_WIDTH - 12);
            int lineY = topPos + LIST_Y + (VISIBLE_ROWS * ROW_HEIGHT - lines.size() * 10) / 2;
            for (String line : lines) {
                graphics.text(font, line, x + (LIST_WIDTH - font.width(line)) / 2, lineY, theme.mutedColor(), false);
                lineY += 10;
            }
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
            boolean editing = row.dock().equals(renaming);
            if (editing && renameBox != null) {
                textField(graphics, x + 20, y + 1, PENCIL_X - 22, 12);
                renameBox.setX(x + 22);
                renameBox.setY(y + 3);
            } else {
                fitRowText(graphics, displayName(row), x + 22, y + 3, PENCIL_X - 26, textColor);
            }
            fitRowText(graphics, statusLine(row), x + 22, y + 12, PENCIL_X - 26, statusColor(row));
            control(graphics, mouseX, mouseY, x + PENCIL_X, y, PENCIL, !row.icon().isEmpty());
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

    /** Shrinks a long row label (down to 0.6) so it fits, then cuts it with an ellipsis only if it still doesn't. */
    private void fitRowText(GuiGraphicsExtractor graphics, String text, int x, int y, int width, int color) {
        float minScale = 0.6F;
        String shown = text;
        if (font.width(shown) * minScale > width) {
            shown = font.plainSubstrByWidth(shown, (int) (width / minScale) - font.width("\u2026")) + "\u2026";
        }
        InfoPanelScroll.fittedText(graphics, font, Component.literal(shown), x, y, width, color);
    }

    private void control(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int rowY, String label, boolean active) {
        int y = rowY + (ROW_HEIGHT - CONTROL_SIZE) / 2;
        theme.button(graphics, x, y, CONTROL_SIZE, CONTROL_SIZE, inside(mouseX, mouseY, x, y, CONTROL_SIZE, CONTROL_SIZE), active);
        if (menu.isLegacyLook() || label.length() > 1) {
            legacyGlyph(graphics, x, y, label, theme.buttonTextColor(active));
            return;
        }
        graphics.text(font, label, x + (CONTROL_SIZE - font.width(label) + 1) / 2, y + 2, theme.buttonTextColor(active), false);
    }

    private static final Identifier LEGACY_TEXTURE = dev.deepdaddyttv.deepnullreforged.DeepNullReforged.id("textures/gui/deepnull_filter.png");

    /** 5x5 (edit: 7x7) symbols for the small Legacy buttons, centred on the face (inside the rim, left of / above the shadow). */
    private static final java.util.Map<String, String[]> LEGACY_GLYPHS = java.util.Map.of(
            "-", new String[]{".....", ".....", "#####", ".....", "....."},
            "+", new String[]{"..#..", "..#..", "#####", "..#..", "..#.."},
            "\u2191", new String[]{"..#..", ".###.", "#.#.#", "..#..", "..#.."},
            "\u00d7", new String[]{"#...#", ".#.#.", "..#..", ".#.#.", "#...#"},
            // Edit: a box open at its top-right corner with a pen stroke running into the gap (from the design sketch).
            PENCIL, new String[]{"####..#", "#....#.", "#...#..", "#..#...", "#.....#", "#.....#", "#######"},
            BOX, new String[]{"#.#.#", ".....", "#...#", ".....", "#.#.#"},
            "<", new String[]{"...#.", "..#..", ".#...", "..#..", "...#."},
            ">", new String[]{".#...", "..#..", "...#.", "..#..", ".#..."});

    private void legacyGlyph(GuiGraphicsExtractor graphics, int x, int y, String label, int color) {
        String[] rows = LEGACY_GLYPHS.get(label);
        if (rows == null) {
            return;
        }
        int size = rows.length;
        int gx = x + 1 + (CONTROL_SIZE - 3 - size) / 2;
        int gy = y + 1 + (CONTROL_SIZE - 3 - size) / 2;
        for (int j = 0; j < size; j++) {
            for (int i = 0; i < size; i++) {
                if (rows[j].charAt(i) == '#') {
                    graphics.fill(gx + i, gy + j, gx + i + 1, gy + j + 1, color);
                }
            }
        }
    }

    /**
     * The rename box. The vanilla themes' list is itself drawn as a slot well, so a well there vanishes into it: they
     * get vanilla's own text field (black with a grey border) instead.
     */
    private void textField(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (!usesVanillaTextField()) {
            well(graphics, x, y, width, height);
            return;
        }
        graphics.fill(x, y, x + width, y + height, 0xFFA0A0A0);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, 0xFF000000);
    }

    private boolean usesVanillaTextField() {
        if (menu.isLegacyLook()) {
            return false;
        }
        UiTheme ui = theme.theme();
        return ui == UiTheme.VANILLA || ui == UiTheme.VANILLA_DARK || ui == UiTheme.VANILLA_EXTRA_DARK;
    }

    /** A sunken box: the theme's well, or for Legacy a dark box with a white outline and corner ticks like its slots. */
    private void well(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        if (!menu.isLegacyLook()) {
            theme.well(graphics, x, y, width, height);
            return;
        }
        graphics.fill(x, y, x + width, y + height, 0xFF262626);
        graphics.outline(x, y, width, height, 0xFFFFFFFF);
        graphics.fill(x - 1, y - 1, x, y, 0xFF7C7C7C);
        graphics.fill(x + width, y - 1, x + width + 1, y, 0xFF7C7C7C);
        graphics.fill(x - 1, y + height, x, y + height + 1, 0xFF7C7C7C);
        graphics.fill(x + width, y + height, x + width + 1, y + height + 1, 0xFF7C7C7C);
    }

    /**
     * The Legacy panel, from the original filter screen art (202 px wide) widened to this screen: each band is drawn
     * in five pieces, the two plain columns either side of the header traces stretched, so the traces, the title line
     * and its fade keep the original pixels.
     */
    private void renderLegacyPanel(GuiGraphicsExtractor graphics) {
        legacyBand(graphics, 0, 17, topPos);
        int y = topPos + 17;
        int bodyEnd = topPos + imageHeight - 7;
        while (y < bodyEnd) {
            int h = Math.min(6, bodyEnd - y);
            legacyBand(graphics, 81, h, y);
            y += h;
        }
        legacyBand(graphics, 176, 7, bodyEnd);
    }

    private void legacyBand(GuiGraphicsExtractor graphics, int v, int h, int y) {
        int extra = imageWidth - 202;
        int left = extra / 2;
        int x = leftPos;
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, LEGACY_TEXTURE, x, y, 0, v, 40, h, 256, 256);
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, LEGACY_TEXTURE, x + 40, y, 39, v, left, h, 1, h, 256, 256);
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, LEGACY_TEXTURE, x + 40 + left, y, 40, v, 110, h, 256, 256);
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, LEGACY_TEXTURE, x + 150 + left, y, 150, v, extra - left, h, 1, h, 256, 256);
        graphics.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, LEGACY_TEXTURE, x + 150 + extra, y, 150, v, 52, h, 256, 256);
    }

    private void renderScrollbar(GuiGraphicsExtractor graphics) {
        int x = leftPos + SCROLL_X;
        int y = topPos + LIST_Y;
        int height = VISIBLE_ROWS * ROW_HEIGHT;
        well(graphics, x, y - 1, 6, height + 2);
        int total = rows().size();
        if (total > VISIBLE_ROWS) {
            int thumb = Math.max(10, height * VISIBLE_ROWS / total);
            int thumbY = y + (height - thumb) * scroll / Math.max(1, maxScroll());
            graphics.fill(x + 1, thumbY, x + 5, thumbY + thumb, theme.lineColor());
        }
    }

    private void renderBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (renameBox != null) {
            renameBox.setVisible(renaming != null && renamingRowVisible());
        }
        int y = topPos + BAR_Y;
        button(graphics, mouseX, mouseY, leftPos + LIST_X, y, RESCAN_WIDTH,
                Component.translatable("screen.deepnullreforged.controller.rescan").getString(), true);
        button(graphics, mouseX, mouseY, leftPos + ACCESS_X, y, ACCESS_WIDTH, accessLabel(), menu.isOwner());
        int boxX = leftPos + OUTLINE_X;
        theme.button(graphics, boxX, y, BAR_HEIGHT, BAR_HEIGHT, inside(mouseX, mouseY, boxX, y, BAR_HEIGHT, BAR_HEIGHT), true);
        legacyGlyph(graphics, boxX + 1, y + 1, BOX, menu.showsOutline() ? theme.text(0xFF55FF55) : theme.buttonTextColor(true));
    }

    private void button(GuiGraphicsExtractor graphics, int mouseX, int mouseY, int x, int y, int width, String label, boolean active) {
        dev.deepdaddyttv.deepnullreforged.client.theme.ThemedParts.button(graphics, theme, font, x, y, width, BAR_HEIGHT, label, inside(mouseX, mouseY, x, y, width, BAR_HEIGHT), active);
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
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        boolean sameDimension = minecraft.level == null || row.dock().dimension().equals(minecraft.level.dimension());
        String where = sameDimension ? (int) Math.round(Math.sqrt(pos.distSqr(here))) + "m" : dimensionName(row.dock().dimension());
        String state = row.linked()
                ? Component.translatable("screen.deepnullreforged.controller.state."
                        + NullControllerBlockEntity.MemberState.values()[row.state()].name().toLowerCase(java.util.Locale.ROOT)).getString()
                : Component.translatable("screen.deepnullreforged.controller.state.unlinked").getString();
        return state + " · " + where;
    }

    /** A short name for a dimension: the vanilla three by name, others from their id's path. */
    private static String dimensionName(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension) {
        String key = "dimension.deepnullreforged." + dimension.identifier().getPath();
        if (net.minecraft.locale.Language.getInstance().has(key)) {
            return Component.translatable(key).getString();
        }
        String path = dimension.identifier().getPath().replace('_', ' ');
        return path.isEmpty() ? path : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    private int statusColor(ControllerMemberView row) {
        if (!row.linked()) {
            return theme.mutedColor();
        }
        return row.active() ? theme.text(0xFF55FF55) : theme.text(0xFFFFAA00);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        graphics.text(font, title, titleLabelX, titleLabelY, theme.titleColor(), false);
        graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, theme.titleColor(), false);
        String rangeLabel = Component.translatable("screen.deepnullreforged.controller.range_slot").getString();
        String enderLabel = Component.translatable("screen.deepnullreforged.controller.ender_slot").getString();
        graphics.text(font, rangeLabel, ControllerMenu.UPGRADE_X + 8 - font.width(rangeLabel) / 2, ControllerMenu.RANGE_Y - 10, theme.mutedColor(), false);
        graphics.text(font, enderLabel, ControllerMenu.UPGRADE_X + 8 - font.width(enderLabel) / 2, ControllerMenu.ENDER_Y - 10, theme.mutedColor(), false);
        String rangeTitle = Component.translatable("screen.deepnullreforged.controller.range_title").getString();
        String rangeValue = menu.getRange() < 0
                ? Component.translatable("screen.deepnullreforged.controller.range_value_any").getString()
                : Integer.toString(menu.getRange());
        graphics.text(font, rangeTitle, ControllerMenu.UPGRADE_X + 8 - font.width(rangeTitle) / 2, ControllerMenu.ENDER_Y + 24, theme.mutedColor(), false);
        graphics.text(font, rangeValue, ControllerMenu.UPGRADE_X + 8 - font.width(rangeValue) / 2, ControllerMenu.ENDER_Y + 34, theme.bodyColor(), false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        float partialTick = graphics.partialTicks();
        super.extractRenderState(graphics);
        Component tooltip = tooltipAt(mouseX, mouseY);
        if (tooltip != null) {
            graphics.setTooltipForNextFrame(font, font.split(tooltip, 200), mouseX, mouseY);
        }
    }

    private @Nullable Component tooltipAt(int mouseX, int mouseY) {
        int x = leftPos + LIST_X;
        if (cardView()) {
            return cardTooltip(mouseX, mouseY);
        }
        if (inside(mouseX, mouseY, leftPos + OUTLINE_X, topPos + BAR_Y, BAR_HEIGHT, BAR_HEIGHT)) {
            return Component.translatable(menu.showsOutline()
                    ? "screen.deepnullreforged.controller.outline.on" : "screen.deepnullreforged.controller.outline.off");
        }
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
        if (inside(mouseX, mouseY, x + PENCIL_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            return Component.translatable("screen.deepnullreforged.controller.rename.tooltip");
        }
        String name = displayName(row);
        if (font.width(name) > PENCIL_X - 26 && inside(mouseX, mouseY, x + 20, y, PENCIL_X - 22, ROW_HEIGHT)) {
            // A shortened name shows in full on hover, like the card view's title.
            return Component.literal(name);
        }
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
        if (ClientModEvents.containerClickButton(event.button()) == 0 && cardView()) {
            if (clickCard(event)) {
                return true;
            }
        } else if (ClientModEvents.containerClickButton(event.button()) == 0) {
            if (renaming != null && renameBox != null && !renameBox.isMouseOver(event.x(), event.y())) {
                finishRename(true);
            }
            if (inside(event.x(), event.y(), leftPos + OUTLINE_X, topPos + BAR_Y, BAR_HEIGHT, BAR_HEIGHT)) {
                send(Action.OUTLINE, NONE, 0, "");
                return true;
            }
            if (renaming == null && inside(event.x(), event.y(), leftPos + LIST_X, topPos + BAR_Y, RESCAN_WIDTH, BAR_HEIGHT)) {
                send(Action.RESCAN, NONE, 0, "");
                return true;
            }
            if (renaming == null && menu.isOwner() && inside(event.x(), event.y(), leftPos + ACCESS_X, topPos + BAR_Y, ACCESS_WIDTH, BAR_HEIGHT)) {
                send(Action.ACCESS, NONE, 0, "");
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
        if (inside(event.x(), event.y(), x + PENCIL_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            if (!row.icon().isEmpty()) {
                startRename(row);
            }
            return;
        }
        if (!row.linked()) {
            if (inside(event.x(), event.y(), x + UNLINK_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
                send(Action.LINK, row.dock(), 0, "");
            }
            return;
        }
        if (inside(event.x(), event.y(), x + MINUS_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.PRIORITY, row.dock(), row.priority() - step, "");
        } else if (inside(event.x(), event.y(), x + PLUS_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.PRIORITY, row.dock(), row.priority() + step, "");
        } else if (inside(event.x(), event.y(), x + EXTRACT_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.EXTRACT, row.dock(), row.mayExtract() ? 0 : 1, "");
        } else if (inside(event.x(), event.y(), x + UNLINK_X, controlY, CONTROL_SIZE, CONTROL_SIZE)) {
            send(Action.UNLINK, row.dock(), 0, "");
        } else if (row.active()) {
            send(Action.OPEN, row.dock(), 0, "");
        }
    }

    private void startRename(ControllerMemberView row) {
        if (renameBox == null) {
            return;
        }
        renaming = row.dock();
        renameBox.setValue(row.icon().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? row.icon().getHoverName().getString() : "");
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
        if (cardView() && inside(mouseX, mouseY, leftPos + LIST_X, topPos + LIST_Y, LIST_WIDTH + 12, VISIBLE_ROWS * ROW_HEIGHT)) {
            cardScroll = Math.clamp(cardScroll - (int) Math.signum(scrollY), 0, cardMaxScroll());
            return true;
        }
        if (inside(mouseX, mouseY, leftPos + LIST_X, topPos + LIST_Y, LIST_WIDTH + 12, VISIBLE_ROWS * ROW_HEIGHT)) {
            scroll = Math.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
            if (renaming != null && !renamingRowVisible()) {
                finishRename(true);
            }
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void send(Action action, net.minecraft.core.GlobalPos pos, int value, String text) {
        // Never hand the codec more than it carries: an oversized string kicks the player.
        String safe = text.length() > ControllerPayloads.ControllerActionPayload.MAX_TEXT
                ? text.substring(0, ControllerPayloads.ControllerActionPayload.MAX_TEXT) : text;
        ClientPacketDistributor.sendToServer(new ControllerPayloads.ControllerActionPayload(menu.containerId, action, pos, value, safe));
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    private boolean renamingRowVisible() {
        List<ControllerMemberView> rows = rows();
        for (int i = 0; i < VISIBLE_ROWS && scroll + i < rows.size(); i++) {
            if (rows.get(scroll + i).dock().equals(renaming)) {
                return true;
            }
        }
        return false;
    }

    // ---- Card view: an Ender card in the Card slot shows its channel's items in place of the list ----

    private net.minecraft.world.item.ItemStack cardStack() {
        return menu.getSlot(NullControllerBlockEntity.CARD_SLOT).getItem();
    }

    private boolean cardView() {
        java.util.UUID channel = dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.getChannel(cardStack());
        if (channel == null) {
            shownCard = null;
            cardDismissed = false;
            return false;
        }
        if (!channel.equals(shownCard)) {
            shownCard = channel;
            cardDismissed = false;
            cardScroll = 0;
            if (renaming != null) {
                finishRename(false);
            }
        }
        return !cardDismissed;
    }

    private List<ControllerMemberView> moveTargets() {
        return rows().stream().filter(ControllerMemberView::active).toList();
    }

    private int cardMaxScroll() {
        int rowsNeeded = (menu.getCard().size() + CARD_COLUMNS - 1) / CARD_COLUMNS;
        return Math.max(0, rowsNeeded - CARD_ROWS);
    }

    private void renderCard(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int x = leftPos + LIST_X;
        int y = topPos + LIST_Y;
        well(graphics, x - 1, y - 1, LIST_WIDTH + 2, VISIBLE_ROWS * ROW_HEIGHT + 2);
        net.minecraft.world.item.ItemStack card = cardStack();
        java.util.UUID channel = dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.getChannel(card);
        String tierName = dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.linkedTier(card).name().toLowerCase(java.util.Locale.ROOT);
        String tier = Character.toUpperCase(tierName.charAt(0)) + tierName.substring(1);
        String header = Component.translatable("screen.deepnullreforged.controller.card.title",
                channel == null ? "" : dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.shortChannelCode(channel), tier).getString();
        fitRowText(graphics, header, x + 4, y + 4, LIST_WIDTH - 48, theme.bodyColor());
        if (inside(mouseX, mouseY, x + 4, y + 2, LIST_WIDTH - 48, 12) && font.width(header) > LIST_WIDTH - 48) {
            graphics.setTooltipForNextFrame(font, Component.literal(header), mouseX, mouseY);
        }
        button(graphics, mouseX, mouseY, x + LIST_WIDTH - 40, y + 1, 38,
                Component.translatable("screen.deepnullreforged.controller.back").getString(), true);
        cardScroll = Math.clamp(cardScroll, 0, cardMaxScroll());
        List<dev.deepdaddyttv.deepnullreforged.controller.ControllerCards.Entry> entries = menu.getCard();
        int gridX = x + (LIST_WIDTH - CARD_COLUMNS * 18) / 2;
        for (int r = 0; r < CARD_ROWS; r++) {
            for (int c = 0; c < CARD_COLUMNS; c++) {
                int itemX = gridX + c * 18 + 1;
                int itemY = y + CARD_GRID_Y + r * 18 + 1;
                if (menu.isLegacyLook()) {
                    graphics.fill(itemX - 1, itemY - 1, itemX + 17, itemY + 17, 0xFF8B8B8B);
                    graphics.fill(itemX, itemY, itemX + 16, itemY + 16, 0xFF373737);
                } else {
                    theme.slot(graphics, itemX, itemY);
                }
                int index = (cardScroll + r) * CARD_COLUMNS + c;
                if (index < entries.size()) {
                    var entry = entries.get(index);
                    graphics.item(entry.item(), itemX, itemY);
                    String count = DeepNullCountFormatter.formatCompact(entry.count());
                    int textWidth = font.width(count);
                    float scale = Math.min(count.length() <= 3 ? 0.75F : 0.6F, 16.0F / Math.max(1, textWidth));
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(itemX + 16 - Math.round(textWidth * scale), itemY + 16 - Math.round(font.lineHeight * scale));
                    graphics.pose().scale(scale, scale);
                    graphics.text(font, count, 0, 0, 0xFFFFFFFF, true);
                    graphics.pose().popMatrix();
                    if (inside(mouseX, mouseY, itemX, itemY, 16, 16)) {
                        graphics.fill(itemX, itemY, itemX + 16, itemY + 16, 0x80FFFFFF);
                    }
                }
            }
        }
        String hint = entries.isEmpty()
                ? Component.translatable("screen.deepnullreforged.controller.card.empty").getString()
                : Component.translatable("screen.deepnullreforged.controller.card.hint").getString();
        int hintY = y + CARD_GRID_Y + CARD_ROWS * 18 + 3;
        fitRowText(graphics, hint, x + 4, hintY, LIST_WIDTH - 8, theme.mutedColor());
        if (font.width(hint) > LIST_WIDTH - 8 && inside(mouseX, mouseY, x + 4, hintY, LIST_WIDTH - 8, 9)) {
            graphics.setTooltipForNextFrame(font, font.split(Component.literal(hint), 200), mouseX, mouseY);
        }
    }

    private void renderCardBar(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (renameBox != null) {
            renameBox.setVisible(false);
        }
        int y = topPos + BAR_Y;
        List<ControllerMemberView> targets = moveTargets();
        cardTarget = targets.isEmpty() ? 0 : Math.floorMod(cardTarget, targets.size());
        boolean hasItems = !menu.getCard().isEmpty();
        button(graphics, mouseX, mouseY, leftPos + LIST_X, y, TAKE_ALL_WIDTH,
                Component.translatable("screen.deepnullreforged.controller.card.take_all").getString(), hasItems);
        control(graphics, mouseX, mouseY, leftPos + PREV_X, y + 1 - (ROW_HEIGHT - CONTROL_SIZE) / 2, "<", targets.size() > 1);
        well(graphics, leftPos + TARGET_X, y, TARGET_WIDTH, BAR_HEIGHT);
        if (targets.isEmpty()) {
            graphics.text(font, font.plainSubstrByWidth(Component.translatable("screen.deepnullreforged.controller.card.no_target").getString(),
                    TARGET_WIDTH - 4), leftPos + TARGET_X + 3, y + 4, theme.faintColor(), false);
        } else {
            ControllerMemberView target = targets.get(cardTarget);
            String targetName = displayName(target);
            fitRowText(graphics, targetName, leftPos + TARGET_X + 3, y + 4, TARGET_WIDTH - 6, theme.bodyColor());
            if (inside(mouseX, mouseY, leftPos + TARGET_X, y, TARGET_WIDTH, BAR_HEIGHT)) {
                graphics.setTooltipForNextFrame(font, Component.literal(targetName), mouseX, mouseY);
            }
        }
        control(graphics, mouseX, mouseY, leftPos + NEXT_X, y + 1 - (ROW_HEIGHT - CONTROL_SIZE) / 2, ">", targets.size() > 1);
        button(graphics, mouseX, mouseY, leftPos + MOVE_X, y, MOVE_WIDTH,
                Component.translatable("screen.deepnullreforged.controller.card.move").getString(), hasItems && !targets.isEmpty());
    }

    private int cardEntryAt(double mouseX, double mouseY) {
        int x = leftPos + LIST_X + (LIST_WIDTH - CARD_COLUMNS * 18) / 2;
        int y = topPos + LIST_Y + CARD_GRID_Y;
        if (!inside(mouseX, mouseY, x, y, CARD_COLUMNS * 18, CARD_ROWS * 18)) {
            return -1;
        }
        int index = (cardScroll + (int) ((mouseY - y) / 18)) * CARD_COLUMNS + (int) ((mouseX - x) / 18);
        return index < menu.getCard().size() ? index : -1;
    }

    private boolean clickCard(MouseButtonEvent event) {
        int x = leftPos + LIST_X;
        int y = topPos + BAR_Y;
        if (inside(event.x(), event.y(), x + LIST_WIDTH - 40, topPos + LIST_Y + 1, 38, BAR_HEIGHT)) {
            cardDismissed = true;
            return true;
        }
        int index = cardEntryAt(event.x(), event.y());
        if (index >= 0) {
            send(Action.CARD_TAKE, NONE, menu.getCard().get(index).slot(), event.hasShiftDown() ? "fill" : "");
            return true;
        }
        List<ControllerMemberView> targets = moveTargets();
        if (inside(event.x(), event.y(), x, y, TAKE_ALL_WIDTH, BAR_HEIGHT)) {
            send(Action.CARD_TAKE_ALL, NONE, 0, "");
            return true;
        }
        if (inside(event.x(), event.y(), leftPos + PREV_X, y, CONTROL_SIZE, BAR_HEIGHT) && !targets.isEmpty()) {
            cardTarget = Math.floorMod(cardTarget - 1, targets.size());
            return true;
        }
        if (inside(event.x(), event.y(), leftPos + NEXT_X, y, CONTROL_SIZE, BAR_HEIGHT) && !targets.isEmpty()) {
            cardTarget = Math.floorMod(cardTarget + 1, targets.size());
            return true;
        }
        if (inside(event.x(), event.y(), leftPos + MOVE_X, y, MOVE_WIDTH, BAR_HEIGHT) && !targets.isEmpty()) {
            send(Action.CARD_MOVE, targets.get(Math.floorMod(cardTarget, targets.size())).dock(), 0, "");
            return true;
        }
        return false;
    }

    private @Nullable Component cardTooltip(int mouseX, int mouseY) {
        int index = cardEntryAt(mouseX, mouseY);
        if (index >= 0) {
            var entry = menu.getCard().get(index);
            return entry.item().getHoverName().copy().append(" \u00d7 " + entry.count());
        }
        int y = topPos + BAR_Y;
        if (inside(mouseX, mouseY, leftPos + LIST_X, y, TAKE_ALL_WIDTH, BAR_HEIGHT)) {
            return Component.translatable("screen.deepnullreforged.controller.card.take_all.tooltip");
        }
        if (inside(mouseX, mouseY, leftPos + MOVE_X, y, MOVE_WIDTH, BAR_HEIGHT)) {
            return Component.translatable("screen.deepnullreforged.controller.card.move.tooltip");
        }
        if (inside(mouseX, mouseY, leftPos + LIST_X + LIST_WIDTH - 40, topPos + LIST_Y + 1, 38, BAR_HEIGHT)) {
            return Component.translatable("screen.deepnullreforged.controller.card.back.tooltip");
        }
        return null;
    }

    /** Word-wraps a message so it stays inside the list box. */
    private java.util.List<String> wrap(String text, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && font.width(next) > maxWidth) {
                lines.add(line.toString());
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(next);
            }
        }
        if (!line.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }
}

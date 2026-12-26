package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import dev.deepdaddyttv.deepnullreforged.client.gui.KeyEvent;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

final class NullShortcutController {
    static final int CHIP_WIDTH = 42;
    static final int CHIP_HEIGHT = 15;
    /** Legacy chips wear a small copy of the legacy panel frame, so they are taller to keep the text clear of it. */
    static final int LEGACY_CHIP_HEIGHT = 19;
    private static int chipHeight = CHIP_HEIGHT;
    private static boolean wideChips;
    static final int CHIP_GAP = 3;
    static final int EDGE_GAP = 11;
    /** Room a rail on the left side needs beside the screen. */
    static final int LEFT_RAIL_WIDTH = CHIP_WIDTH + EDGE_GAP;
    /** Extra room Right and Gap chips leave on both Null screens, to stay clear of the side tabs. */
    static final int RIGHT_TAB_CLEARANCE = 8;
    static final int HEADER_TITLE_GAP = 4;
    private static final int ARROW_SIZE = 7;
    private static final int[][] LEFT_ARROW_PIXELS = {
            {2, 0},
            {1, 1}, {2, 1},
            {0, 2}, {1, 2}, {2, 2}, {3, 2}, {4, 2}, {5, 2}, {6, 2},
            {0, 3}, {1, 3}, {2, 3}, {3, 3}, {4, 3}, {5, 3}, {6, 3},
            {0, 4}, {1, 4}, {2, 4}, {3, 4}, {4, 4}, {5, 4}, {6, 4},
            {1, 5}, {2, 5},
            {2, 6}
    };

    private final Map<Action, NullShortcutLegendState> states = new EnumMap<>(Action.class);
    private final Map<Action, Bounds> bounds = new EnumMap<>(Action.class);
    private final EnumSet<Action> eventHeldActions = EnumSet.noneOf(Action.class);
    private @Nullable Action armedAction;
    static final Anchor DEFAULT_ANCHOR = Anchor.TOP;
    private Anchor anchor = Anchor.fromConfig(DeepNullConfig.getShortcutRailPosition());
    private Anchor displayedAnchor = anchor;
    private Anchor nextAnchor = anchor.next();
    private boolean clickConsumed;

    /** Width of a side tab column on the panel's left (tabs that overflow a short screen), kept clear by Left chips. */
    private int leftTabClearance;

    NullShortcutController() {
        for (Action action : Action.values()) {
            states.put(action, new NullShortcutLegendState());
        }
    }

    boolean isActive(Action action) {
        return !selectSuppresses(action) && NullShortcutLegendState.isInteractionActive(isKeyHeld(action), armedAction == action);
    }

    boolean isArmed(Action action) {
        return armedAction == action;
    }

    @Nullable Action activeAction(List<Action> actions) {
        for (Action action : actions) {
            if (!selectSuppresses(action) && isKeyHeld(action)) {
                return action;
            }
        }
        if (armedAction != null && actions.contains(armedAction) && !selectSuppresses(armedAction)) {
            return armedAction;
        }
        return null;
    }

    boolean matchesShortcut(KeyEvent event, List<Action> actions) {
        return handleKeyPressed(event, actions) != null;
    }

    @Nullable Action handleKeyPressed(KeyEvent event, List<Action> actions) {
        for (Action action : actions) {
            if (action.keyMapping().matches(event.key(), event.scancode())) {
                eventHeldActions.add(action);
                return action;
            }
        }
        return null;
    }

    void handleKeyReleased(KeyEvent event, List<Action> actions) {
        for (Action action : actions) {
            if (action.keyMapping().matches(event.key(), event.scancode())) {
                eventHeldActions.remove(action);
            }
        }
    }

    boolean isKeyHeld(Action action) {
        Minecraft minecraft = Minecraft.getInstance();
        return switch (action) {
            case SELECT -> eventHeldActions.contains(action) || action.keyMapping().isDown() || net.minecraft.client.gui.screens.Screen.hasAltDown();
            case CYCLE -> eventHeldActions.contains(action) || action.keyMapping().isDown() || net.minecraft.client.gui.screens.Screen.hasControlDown();
            default -> eventHeldActions.contains(action) || action.keyMapping().isDown();
        };
    }

    @Nullable Action handleClick(double mouseX, double mouseY, int button, List<Action> actions) {
        clickConsumed = false;
        if (!ClientModEvents.isPrimaryGuiButton(button)) {
            return null;
        }
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            if (bound != null && bound.contains(mouseX, mouseY)) {
                armedAction = armedAction == action ? null : action;
                clickConsumed = true;
                return action;
            }
        }
        Bounds anchorBounds = anchorBounds(actions);
        if (anchorBounds != null && anchorBounds.contains(mouseX, mouseY)) {
            anchor = nextAnchor;
            DeepNullConfig.setShortcutRailPosition(anchor.configName());
            bounds.clear();
            clickConsumed = true;
        }
        return null;
    }

    boolean consumedLastClick() {
        return clickConsumed;
    }

    boolean handleEscape(int keyCode) {
        if (keyCode != org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE || armedAction == null) {
            return false;
        }
        armedAction = null;
        return true;
    }

    void clearArmed(Action action) {
        if (armedAction == action) {
            armedAction = null;
        }
    }

    void clearAll() {
        armedAction = null;
        eventHeldActions.clear();
    }

    boolean shouldCancelPendingOnRelease(Action action) {
        return !isKeyHeld(action) && armedAction != action;
    }

    Anchor anchor() {
        return anchor;
    }

    private dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme chipTheme;
    private dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier chipTier = dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier.GOLD;

    /** The theme the chips are drawn in: themed buttons, or for Legacy, slot-style boxes in the tier's colours. */
    void setLeftTabClearance(int clearance) {
        leftTabClearance = Math.max(0, clearance);
    }

    void setTheme(dev.deepdaddyttv.deepnullreforged.client.theme.NullTheme theme, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier tier) {
        this.chipTheme = theme;
        this.chipTier = tier;
        boolean legacy = theme != null && theme.isLegacy();
        chipHeight = legacy ? LEGACY_CHIP_HEIGHT : CHIP_HEIGHT;
        wideChips = legacy;
    }

    /** One chip: the theme's look, a 1 px underline in the action colour, and the action colour fading in on reveal. */
    private void drawChip(GuiGraphicsExtractor graphics, Bounds bound, int actionColor, float reveal, float active, boolean hovered) {
        int x = bound.x();
        int y = bound.y();
        int w = bound.width();
        int h = bound.height();
        if (chipTheme == null) {
            graphics.fill(x, y, x + w, y + h, blend(0xCC17202A, actionColor == 0 ? 0xCC17202A : actionColor, reveal));
            graphics.outline(x, y, w, h, blend(0xFF607080, 0xFFFFFFFF, active));
            return;
        }
        if (chipTheme.isLegacy()) {
            chipTheme.blit(graphics, "chip", x, y, w, h);
            if (actionColor != 0) {
                if (reveal > 0.0F) {
                    graphics.fill(x + 3, y + 4, x + w - 4, y + h - 3, withAlpha(actionColor, Math.round(reveal * 0x99)));
                }
                graphics.fill(x + 3, y + h - 3, x + w - 4, y + h - 2, 0xFF000000 | (actionColor & 0xFFFFFF));
            }
            if (active > 0.5F) {
                graphics.outline(x, y, w, h, 0xFFFFFFFF);
            }
            return;
        } else {
            chipTheme.button(graphics, x, y, w, h, hovered || active > 0.5F, true);
        }
        if (actionColor != 0) {
            if (reveal > 0.0F) {
                graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, withAlpha(actionColor, Math.round(reveal * 0x99)));
            }
            graphics.fill(x + 2, y + h - 3, x + w - 2, y + h - 2, 0xFF000000 | (actionColor & 0xFFFFFF));
        }
    }

    /** The bright outline and dark fill the legacy screens use for slots, per tier. */
    private static int[] legacySlotColors(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier tier) {
        return switch (tier) {
            case REDSTONE -> new int[]{0xFFA60808, 0xFF3C0505};
            case LAPIS -> new int[]{0xFF0852A6, 0xFF070B19};
            case IRON -> new int[]{0xFF8C8B8B, 0xFF292929};
            case GOLD -> new int[]{0xFFB4AA07, 0xFF3F4007};
            case DIAMOND -> new int[]{0xFF0EEDF0, 0xFF07403C};
            case EMERALD -> new int[]{0xFF0EF088, 0xFF074028};
            case CREATIVE -> new int[]{0xFFB50EF0, 0xFF2B1036};
        };
    }

    void render(
            GuiGraphicsExtractor graphics,
            Font font,
            int mouseX,
            int mouseY,
            int left,
            int top,
            int screenWidth,
            int screenHeight,
            List<Action> actions,
            @Nullable Rect2i panel, java.util.function.Predicate<Action> pending
    ) {
        displayedAnchor = visibleAnchor(anchor, left, top, screenWidth, screenHeight, actions, panel);
        nextAnchor = displayedAnchor.next();
        while (nextAnchor != displayedAnchor
                && visibleAnchor(nextAnchor, left, top, screenWidth, screenHeight, actions, panel) != nextAnchor) {
            nextAnchor = nextAnchor.next();
        }
        layout(left, top, screenWidth, screenHeight, actions);
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            boolean hovered = bound.contains(mouseX, mouseY);
            boolean keyDown = isKeyHeld(action);
            boolean isPending = pending.test(action);
            NullShortcutLegendState.Frame frame = states.get(action).advance(hovered, keyDown, armedAction == action, isPending, 0.24F);
            drawChip(graphics, bound, action.color(), Math.max(frame.reveal(), frame.active()), frame.active(), hovered);
            String key = ClientUiText.shortcutKeyToken(action.keyMapping());
            String label = Component.translatable(action.shortLabelKey()).getString();
            if (frame.keyVisibility() > 0.0F) {
                drawCentered(graphics, font, key, bound, withAlpha(0xFFFFFFFF, Math.round(frame.keyVisibility() * 255.0F)));
            }
            if (frame.actionVisibility() > 0.0F) {
                drawCentered(graphics, font, label, bound, withAlpha(0xFFFFFFFF, Math.round(frame.actionVisibility() * 255.0F)));
            }
        }
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null) {
            drawChip(graphics, anchorBound, 0, 0.0F, 0.0F, anchorBound.contains(mouseX, mouseY));
            drawAnchorArrow(graphics, anchorBound, displayedAnchor);
        }
    }

    void renderTooltip(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY, List<Action> actions) {
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            if (bound != null && bound.contains(mouseX, mouseY)) {
                graphics.setComponentTooltipForNextFrame(font, List.of(Component.translatable(action.tooltipKey())), mouseX, mouseY);
                return;
            }
        }
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null && anchorBound.contains(mouseX, mouseY)) {
            graphics.setTooltipForNextFrame(font, Component.translatable("dn.shortcut_anchor.tooltip"), mouseX, mouseY);
        }
    }

    private void layout(int left, int top, int screenWidth, int screenHeight, List<Action> actions) {
        for (int i = 0; i < actions.size(); i++) {
            bounds.put(actions.get(i), chipBounds(displayedAnchor, left, top, screenWidth, screenHeight, actions.size(), i, RIGHT_TAB_CLEARANCE, leftTabClearance));
        }
    }

    private static Bounds chipBounds(Anchor anchor, int left, int top, int screenWidth, int screenHeight, int count, int index, int rightTabClearance, int leftTabClearance) {
        boolean header = anchor == Anchor.TOP && usesHeaderRail(top);
        int titleWidth = header ? headerTitleWidth(screenWidth) + HEADER_TITLE_GAP : 0;
        int available = screenWidth - titleWidth;
        boolean wide = wideChips && !header;
        int chipWidth = anchor == Anchor.TOP && !wide ? Math.min(CHIP_WIDTH, (available - 18) / count - CHIP_GAP) : CHIP_WIDTH;
        int totalWidth = count * (chipWidth + CHIP_GAP) + 18;
        // With no room above the panel the rail shares the title bar, where the tall legacy chips would cover the slots.
        int h = header ? CHIP_HEIGHT : chipHeight;
        int totalHeight = count * h + (count - 1) * CHIP_GAP;
        int x = switch (anchor) {
            case LEFT -> left - CHIP_WIDTH - EDGE_GAP - leftTabClearance;
            case TOP -> wide
                    // Legacy chips sit centred over the panel itself, even when the row is wider than the panel.
                    ? Math.max(0, left + (screenWidth - totalWidth) / 2)
                    : Math.max(0, left + titleWidth + Math.max(0, (available - totalWidth) / 2));
            case RIGHT, GAP -> left + screenWidth + EDGE_GAP + rightTabClearance;
        };
        int y = switch (anchor) {
            // Side columns sit centred on the screen's height, anchor button included.
            case LEFT, RIGHT -> top + Math.max(0, (screenHeight - (totalHeight + CHIP_GAP + 12)) / 2);
            case TOP -> header ? Math.max(0, top + 1) : Math.max(4, top - h - EDGE_GAP);
            case GAP -> Math.min(top + screenHeight - totalHeight - 8, top + Math.max(54, screenHeight / 2));
        };
        return new Bounds(anchor == Anchor.TOP ? x + index * (chipWidth + CHIP_GAP) : x,
                anchor == Anchor.TOP ? y : y + index * (h + CHIP_GAP), chipWidth, h);
    }

    /**
     * True when the screen sits too high for a Top rail with its normal gap above the panel. Squeezed into less
     * room, the chips would sit on the panel's header (Legacy at GUI scale 3), so they go to the left instead,
     * or share the title bar when there is no room on the left either.
     */
    static boolean usesHeaderRail(int top) {
        return top - chipHeight - EDGE_GAP < 4;
    }

    /** Width reserved for the title when the Top rail shares the title bar. */
    static int headerTitleWidth(int screenWidth) {
        return screenWidth * 2 / 5;
    }

    /** Widest the title may draw from {@code titleX} so it keeps clear of a Top rail in the title bar. */
    static int titleFitWidth(int top, int screenWidth, int titleX) {
        return usesHeaderRail(top)
                ? headerTitleWidth(screenWidth) - titleX - HEADER_TITLE_GAP
                : screenWidth - titleX;
    }

    /**
     * Widest the title may draw from {@code titleX} (relative to {@code left}) without running under the rail
     * as it is actually laid out: whichever anchor shows, and however high the screen sits.
     */
    int titleWidthClearOfRail(int left, int top, int width, int height, List<Action> actions, @Nullable Rect2i panel,
                              int titleX, int titleY, int lineHeight) {
        if (actions.isEmpty()) {
            return titleFitWidth(top, width, titleX);
        }
        boolean header = visibleAnchor(anchor, left, top, width, height, actions, panel) == Anchor.TOP && usesHeaderRail(top);
        int fit = header ? titleFitWidth(top, width, titleX) : width - titleX;
        Rect2i rail = railArea(left, top, width, height, actions, panel);
        int titleTop = top + titleY;
        boolean sharesRow = rail.getY() < titleTop + lineHeight && titleTop < rail.getY() + rail.getHeight();
        int titleLeft = left + titleX;
        if (sharesRow && rail.getX() + rail.getWidth() > titleLeft) {
            fit = Math.min(fit, rail.getX() - titleLeft - HEADER_TITLE_GAP);
        }
        return Math.max(1, fit);
    }

    private Anchor visibleAnchor(Anchor anchor, int left, int top, int width, int height, List<Action> actions, @Nullable Rect2i panel) {
        return visibleAnchor(anchor, left, top, width, height, actions.size(), RIGHT_TAB_CLEARANCE, panel);
    }

    /**
     * The anchor the rail actually uses. A screen that sits too high for a Top rail above it (GUI scale 3) would
     * have to share the title bar, covering the title decoration, so the rail moves to the left side when there
     * is room for it there. A rail that would land on the open Info panel goes to the top instead.
     */
    static Anchor visibleAnchor(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance,
                                @Nullable Rect2i panel) {
        // With no room above the screen the rail goes to the left in every theme, even under an open side popup,
        // which draws over it while it is open (hidden by a dialogue is fine, hidden behind the screen
        // is not). Only a screen with room above it trades a covered rail for the Top row.
        boolean cramped = usesHeaderRail(top);
        boolean roomOnLeft = left >= LEFT_RAIL_WIDTH;
        if (anchor == Anchor.TOP && cramped && roomOnLeft) {
            return Anchor.LEFT;
        }
        // A screen that moved left for its side panel can leave no room for a rail on the left, and puts the panel
        // where a rail on the right would be.
        if (anchor == Anchor.LEFT && !roomOnLeft) {
            return Anchor.TOP;
        }
        if ((anchor == Anchor.RIGHT || anchor == Anchor.GAP) && cramped && roomOnLeft
                && overlaps(railArea(anchor, left, top, width, height, count, rightTabClearance), panel)) {
            return Anchor.LEFT;
        }
        if (!cramped && overlaps(railArea(anchor, left, top, width, height, count, rightTabClearance), panel)) {
            return Anchor.TOP;
        }
        return anchor;
    }

    private static boolean overlaps(Rect2i rail, @Nullable Rect2i panel) {
        return panel != null && rail.getX() < panel.getX() + panel.getWidth() && panel.getX() < rail.getX() + rail.getWidth()
                && rail.getY() < panel.getY() + panel.getHeight() && panel.getY() < rail.getY() + rail.getHeight();
    }

    Rect2i railArea(int left, int top, int width, int height, List<Action> actions, @Nullable Rect2i panel) {
        return railArea(visibleAnchor(anchor, left, top, width, height, actions, panel), left, top, width, height, actions.size(), RIGHT_TAB_CLEARANCE, leftTabClearance);
    }

    static Rect2i railArea(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance) {
        return railArea(anchor, left, top, width, height, count, rightTabClearance, 0);
    }

    static Rect2i railArea(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance, int leftTabClearance) {
        Bounds first = chipBounds(anchor, left, top, width, height, count, 0, rightTabClearance, leftTabClearance);
        Bounds last = anchorButton(anchor, chipBounds(anchor, left, top, width, height, count, count - 1, rightTabClearance, leftTabClearance));
        return new Rect2i(first.x(), first.y(), last.x() + last.width() - first.x(),
                last.y() + last.height() - first.y());
    }

    private @Nullable Bounds anchorBounds(List<Action> actions) {
        if (actions.isEmpty() || !bounds.containsKey(actions.get(actions.size() - 1))) {
            return null;
        }
        return anchorButton(displayedAnchor, bounds.get(actions.getLast()));
    }

    private static Bounds anchorButton(Anchor anchor, Bounds last) {
        return anchor == Anchor.TOP
                ? new Bounds(last.x() + last.width() + CHIP_GAP, last.y(), 18, last.height())
                : new Bounds(last.x(), last.y() + last.height() + CHIP_GAP, CHIP_WIDTH, 12);
    }

    private boolean selectSuppresses(Action action) {
        return action == Action.MERGE && (Action.SELECT.keyMapping().isDown() || net.minecraft.client.gui.screens.Screen.hasAltDown());
    }

    private static void drawCentered(GuiGraphicsExtractor graphics, Font font, String text, Bounds bound, int color) {
        float scale = Math.min(1F, (bound.width() - 2F) / Math.max(1, font.width(text)));
        graphics.pose().pushMatrix();
        graphics.pose().translate(bound.x() + (bound.width() - font.width(text) * scale) / 2F,
                bound.y() + (bound.height() - font.lineHeight * scale) / 2F);
        graphics.pose().scale(scale, scale);
        graphics.text(font, text, 0, 0, color, false);
        graphics.pose().popMatrix();
    }

    private static void drawAnchorArrow(GuiGraphicsExtractor graphics, Bounds bound, Anchor anchor) {
        int originX = bound.x() + (bound.width() - ARROW_SIZE) / 2;
        int originY = bound.y() + (bound.height() - ARROW_SIZE) / 2;
        for (int[] pixel : LEFT_ARROW_PIXELS) {
            int x = pixel[0];
            int y = pixel[1];
            int rotatedX = switch (anchor) {
                case LEFT -> x;
                case TOP -> ARROW_SIZE - 1 - y;
                case RIGHT -> ARROW_SIZE - 1 - x;
                case GAP -> y;
            };
            int rotatedY = switch (anchor) {
                case LEFT -> y;
                case TOP -> x;
                case RIGHT -> ARROW_SIZE - 1 - y;
                case GAP -> ARROW_SIZE - 1 - x;
            };
            graphics.fill(originX + rotatedX, originY + rotatedY, originX + rotatedX + 1, originY + rotatedY + 1, 0xFFFFFFFF);
        }
    }

    private static int blend(int from, int to, float progress) {
        float t = Mth.clamp(progress, 0.0F, 1.0F);
        int a = Math.round(((from >>> 24) & 0xFF) + ((((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t));
        int r = Math.round(((from >>> 16) & 0xFF) + ((((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t));
        int g = Math.round(((from >>> 8) & 0xFF) + ((((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t));
        int b = Math.round((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int withAlpha(int color, int alpha) {
        return (Mth.clamp(alpha, 0, 255) << 24) | (color & 0xFFFFFF);
    }

    enum Action {
        SWAP(ClientModEvents.NULL_SHORTCUT_SWAP, 0xFF7256C7, "dn.shortcut_legend.swap.short", "dn.shortcut_legend.swap.tooltip"),
        MERGE(ClientModEvents.NULL_SHORTCUT_MERGE, 0xFF2F9A62, "dn.shortcut_legend.merge.short", "dn.shortcut_legend.merge.tooltip"),
        CLEAR(ClientModEvents.NULL_SHORTCUT_CLEAR, 0xFFC94545, "dn.shortcut_legend.clear.short", "dn.shortcut_legend.clear.tooltip"),
        SELECT(ClientModEvents.NULL_SHORTCUT_SELECT, 0xFF397DCC, "dn.shortcut_legend.select.short", "dn.shortcut_legend.select.tooltip"),
        CYCLE(ClientModEvents.NULL_SHORTCUT_CYCLE, 0xFFD9822B, "dn.shortcut_legend.cycle.short", "dn.shortcut_legend.cycle.tooltip");

        private final KeyMapping keyMapping;
        private final int color;
        private final String shortLabelKey;
        private final String tooltipKey;

        Action(KeyMapping keyMapping, int color, String shortLabelKey, String tooltipKey) {
            this.keyMapping = keyMapping;
            this.color = color;
            this.shortLabelKey = shortLabelKey;
            this.tooltipKey = tooltipKey;
        }

        KeyMapping keyMapping() { return keyMapping; }
        int color() { return color; }
        String shortLabelKey() { return shortLabelKey; }
        String tooltipKey() { return tooltipKey; }
    }

    enum Anchor {
        LEFT, TOP, RIGHT, GAP;

        Anchor next() { return values()[(ordinal() + 1) % values().length]; }

        String configName() { return name().toLowerCase(java.util.Locale.ROOT); }

        static Anchor fromConfig(String name) {
            for (Anchor value : values()) {
                if (value.configName().equals(name)) {
                    return value;
                }
            }
            return DEFAULT_ANCHOR;
        }
    }

    private record Bounds(int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}

package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import dev.deepdaddyttv.deepnullreforged.client.compat.GuiGraphics;
import dev.deepdaddyttv.deepnullreforged.client.input.KeyEvent;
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
    static final int CHIP_GAP = 3;
    static final int EDGE_GAP = 11;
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
    private Anchor anchor = DEFAULT_ANCHOR;
    private Anchor displayedAnchor = DEFAULT_ANCHOR;
    private Anchor nextAnchor = DEFAULT_ANCHOR.next();
    private boolean clickConsumed;

    private final int rightTabClearance;

    NullShortcutController(int rightTabClearance) {
        this.rightTabClearance = rightTabClearance;
        for (Action action : Action.values()) {
            states.put(action, new NullShortcutLegendState());
        }
        // The rail opens where it was last left, on every DeepNull and DampNull screen.
        anchor = Anchor.parse(dev.deepdaddyttv.deepnullreforged.DeepNullConfig.shortcutRailPosition());
        displayedAnchor = anchor;
        nextAnchor = anchor.next();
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
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setShortcutRailPosition(anchor.name());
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

    void render(
            GuiGraphics graphics,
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
            int background = blend(0xCC17202A, action.color(), Math.max(frame.reveal(), frame.active()));
            graphics.fill(bound.x(), bound.y(), bound.x() + bound.width(), bound.y() + bound.height(), background);
            graphics.renderOutline(bound.x(), bound.y(), bound.width(), bound.height(), blend(0xFF607080, 0xFFFFFFFF, frame.active()));
            String key = ClientUiText.shortcutKeyToken(action.keyMapping());
            String label = Components.translatable(action.shortLabelKey()).getString();
            if (frame.keyVisibility() > 0.0F) {
                drawCentered(graphics, font, key, bound, withAlpha(0xFFFFFFFF, Math.round(frame.keyVisibility() * 255.0F)));
            }
            if (frame.actionVisibility() > 0.0F) {
                drawCentered(graphics, font, label, bound, withAlpha(0xFFFFFFFF, Math.round(frame.actionVisibility() * 255.0F)));
            }
        }
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null) {
            graphics.fill(anchorBound.x(), anchorBound.y(), anchorBound.x() + anchorBound.width(), anchorBound.y() + anchorBound.height(), 0xCC10161D);
            graphics.renderOutline(anchorBound.x(), anchorBound.y(), anchorBound.width(), anchorBound.height(), 0xFF607080);
            drawAnchorArrow(graphics, anchorBound, displayedAnchor);
        }
    }

    void renderTooltip(GuiGraphics graphics, Font font, int mouseX, int mouseY, List<Action> actions) {
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            if (bound != null && bound.contains(mouseX, mouseY)) {
                graphics.renderComponentTooltip(font, List.of(Components.translatable(action.tooltipKey())), mouseX, mouseY);
                return;
            }
        }
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null && anchorBound.contains(mouseX, mouseY)) {
            graphics.renderTooltip(font, Components.translatable("dn.shortcut_anchor.tooltip"), mouseX, mouseY);
        }
    }

    private void layout(int left, int top, int screenWidth, int screenHeight, List<Action> actions) {
        for (int i = 0; i < actions.size(); i++) {
            bounds.put(actions.get(i), chipBounds(displayedAnchor, left, top, screenWidth, screenHeight, actions.size(), i, rightTabClearance));
        }
    }

    private static Bounds chipBounds(Anchor anchor, int left, int top, int screenWidth, int screenHeight, int count, int index, int rightTabClearance) {
        boolean header = anchor == Anchor.TOP && usesHeaderRail(top);
        int titleWidth = header ? headerTitleWidth(screenWidth) + HEADER_TITLE_GAP : 0;
        int available = screenWidth - titleWidth;
        int chipWidth = anchor == Anchor.TOP ? Math.min(CHIP_WIDTH, (available - 18) / count - CHIP_GAP) : CHIP_WIDTH;
        int totalWidth = count * (chipWidth + CHIP_GAP) + 18;
        int totalHeight = count * CHIP_HEIGHT + (count - 1) * CHIP_GAP;
        int x = switch (anchor) {
            case LEFT -> left - CHIP_WIDTH - EDGE_GAP;
            case TOP -> Math.max(0, left + titleWidth + Math.max(0, (available - totalWidth) / 2));
            case RIGHT, GAP -> left + screenWidth + EDGE_GAP + rightTabClearance;
        };
        int y = switch (anchor) {
            case LEFT, RIGHT -> top + 19;
            case TOP -> header ? Math.max(0, top + 1) : Math.max(4, top - CHIP_HEIGHT - EDGE_GAP);
            case GAP -> Math.min(top + screenHeight - totalHeight - 8, top + Math.max(54, screenHeight / 2));
        };
        return new Bounds(anchor == Anchor.TOP ? x + index * (chipWidth + CHIP_GAP) : x,
                anchor == Anchor.TOP ? y : y + index * (CHIP_HEIGHT + CHIP_GAP), chipWidth, CHIP_HEIGHT);
    }

    /** True when the screen sits so high that a Top rail has to share the title bar. */
    static boolean usesHeaderRail(int top) {
        return top < CHIP_HEIGHT + 4;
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
        return visibleAnchor(anchor, left, top, width, height, actions.size(), rightTabClearance, panel);
    }

    /**
     * The anchor the rail actually uses. A screen that sits too high for a Top rail above it (GUI scale 3) would
     * have to share the title bar, covering the title decoration, so the rail moves to the left side when there
     * is room for it there. A rail that would land on the open Info panel goes to the top instead.
     */
    static Anchor visibleAnchor(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance,
                                @Nullable Rect2i panel) {
        if (anchor == Anchor.TOP && usesHeaderRail(top) && left >= CHIP_WIDTH + EDGE_GAP
                && !overlaps(railArea(Anchor.LEFT, left, top, width, height, count, rightTabClearance), panel)) {
            return Anchor.LEFT;
        }
        if (overlaps(railArea(anchor, left, top, width, height, count, rightTabClearance), panel)) {
            return Anchor.TOP;
        }
        return anchor;
    }

    private static boolean overlaps(Rect2i rail, @Nullable Rect2i panel) {
        return panel != null && rail.getX() < panel.getX() + panel.getWidth() && panel.getX() < rail.getX() + rail.getWidth()
                && rail.getY() < panel.getY() + panel.getHeight() && panel.getY() < rail.getY() + rail.getHeight();
    }

    Rect2i railArea(int left, int top, int width, int height, List<Action> actions, @Nullable Rect2i panel) {
        return railArea(visibleAnchor(anchor, left, top, width, height, actions, panel), left, top, width, height, actions.size(), rightTabClearance);
    }

    static Rect2i railArea(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance) {
        Bounds first = chipBounds(anchor, left, top, width, height, count, 0, rightTabClearance);
        Bounds last = anchorButton(anchor, chipBounds(anchor, left, top, width, height, count, count - 1, rightTabClearance));
        return new Rect2i(first.x(), first.y(), last.x() + last.width() - first.x(),
                last.y() + last.height() - first.y());
    }

    private @Nullable Bounds anchorBounds(List<Action> actions) {
        if (actions.isEmpty() || !bounds.containsKey(actions.get(actions.size() - 1))) {
            return null;
        }
        return anchorButton(displayedAnchor, bounds.get(actions.get(actions.size() - 1)));
    }

    private static Bounds anchorButton(Anchor anchor, Bounds last) {
        return anchor == Anchor.TOP
                ? new Bounds(last.x() + last.width() + CHIP_GAP, last.y(), 18, CHIP_HEIGHT)
                : new Bounds(last.x(), last.y() + last.height() + CHIP_GAP, CHIP_WIDTH, 12);
    }

    private boolean selectSuppresses(Action action) {
        return action == Action.MERGE && (Action.SELECT.keyMapping().isDown() || net.minecraft.client.gui.screens.Screen.hasAltDown());
    }

    private static void drawCentered(GuiGraphics graphics, Font font, String text, Bounds bound, int color) {
        float scale = Math.min(1F, (bound.width() - 2F) / Math.max(1, font.width(text)));
        graphics.pose().pushPose();
        graphics.pose().translate(bound.x() + (bound.width() - font.width(text) * scale) / 2F,
                bound.y() + (bound.height() - font.lineHeight * scale) / 2F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    private static void drawAnchorArrow(GuiGraphics graphics, Bounds bound, Anchor anchor) {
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

        static Anchor parse(@Nullable String name) {
            for (Anchor value : values()) {
                if (value.name().equals(name)) {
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

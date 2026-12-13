package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** The storage screen's shortcut rail: Swap, Merge, Clear, Select and Cycle chips (main line). */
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
    @Nullable
    private Action armedAction;
    static final Anchor DEFAULT_ANCHOR = Anchor.TOP;
    private Anchor anchor = savedAnchor();
    private Anchor displayedAnchor = anchor;
    private Anchor nextAnchor = anchor.next();
    private boolean clickConsumed;
    private final int rightTabClearance;
    /** An open side panel ({x, y, width, height}) the rail must not land on, or null. */
    @Nullable
    private int[] avoid;

    NullShortcutController(int rightTabClearance) {
        this.rightTabClearance = rightTabClearance;
        for (Action action : Action.values()) states.put(action, new NullShortcutLegendState());
    }

    void setAvoid(@Nullable int[] panel) {
        this.avoid = panel;
    }

    boolean isActive(Action action) {
        return !selectSuppresses(action) && NullShortcutLegendState.isInteractionActive(isKeyHeld(action), armedAction == action);
    }

    boolean isArmed(Action action) {
        return armedAction == action;
    }

    @Nullable
    Action activeAction(List<Action> actions) {
        for (Action action : actions) {
            if (!selectSuppresses(action) && isKeyHeld(action)) return action;
        }
        if (armedAction != null && actions.contains(armedAction) && !selectSuppresses(armedAction)) return armedAction;
        return null;
    }

    @Nullable
    Action handleKeyPressed(int keyCode, int scanCode, List<Action> actions) {
        for (Action action : actions) {
            if (action.keyBinding().matches(keyCode, scanCode)) {
                eventHeldActions.add(action);
                return action;
            }
        }
        return null;
    }

    void handleKeyReleased(int keyCode, int scanCode, List<Action> actions) {
        for (Action action : actions) {
            if (action.keyBinding().matches(keyCode, scanCode)) eventHeldActions.remove(action);
        }
    }

    boolean isKeyHeld(Action action) {
        boolean held = eventHeldActions.contains(action) || isPhysicallyDown(action.keyBinding());
        switch (action) {
            case SELECT:
                return held || Screen.hasAltDown();
            case CYCLE:
                return held || Screen.hasControlDown();
            default:
                return held;
        }
    }

    /** Key bindings are not updated while a screen is open on 1.16, so read the key itself. */
    private static boolean isPhysicallyDown(KeyBinding binding) {
        InputMappings.Input key = binding.getKey();
        if (key.getValue() == InputMappings.UNKNOWN.getValue()) return false;
        long window = Minecraft.getInstance().getWindow().getWindow();
        if (key.getType() == InputMappings.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return key.getType() == InputMappings.Type.KEYSYM && InputMappings.isKeyDown(window, key.getValue());
    }

    @Nullable
    Action handleClick(double mouseX, double mouseY, int button, List<Action> actions) {
        clickConsumed = false;
        if (button != 0) return null;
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
        if (keyCode != GLFW.GLFW_KEY_ESCAPE || armedAction == null) return false;
        armedAction = null;
        return true;
    }

    void clearArmed(Action action) {
        if (armedAction == action) armedAction = null;
    }

    void clearAll() {
        armedAction = null;
        eventHeldActions.clear();
    }

    boolean shouldCancelPendingOnRelease(Action action) {
        return !isKeyHeld(action) && armedAction != action;
    }

    void render(MatrixStack matrix, FontRenderer font, int mouseX, int mouseY, int left, int top, int screenWidth,
                int screenHeight, List<Action> actions, Predicate<Action> pending) {
        displayedAnchor = visibleAnchor(anchor, left, top, screenWidth, screenHeight, actions.size(), rightTabClearance, avoid);
        nextAnchor = displayedAnchor.next();
        while (nextAnchor != displayedAnchor
                && visibleAnchor(nextAnchor, left, top, screenWidth, screenHeight, actions.size(), rightTabClearance, avoid) != nextAnchor) {
            nextAnchor = nextAnchor.next();
        }
        for (int i = 0; i < actions.size(); i++) {
            bounds.put(actions.get(i), chipBounds(displayedAnchor, left, top, screenWidth, screenHeight, actions.size(), i, rightTabClearance));
        }
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            boolean hovered = bound.contains(mouseX, mouseY);
            NullShortcutLegendState.Frame frame = states.get(action).advance(hovered, isKeyHeld(action),
                    armedAction == action, pending.test(action), 0.24F);
            int background = blend(0xCC17202A, action.color(), Math.max(frame.reveal, frame.active));
            AbstractGui.fill(matrix, bound.x, bound.y, bound.x + bound.width, bound.y + bound.height, background);
            outline(matrix, bound.x, bound.y, bound.width, bound.height, blend(0xFF607080, 0xFFFFFFFF, frame.active));
            if (frame.keyVisibility > 0.0F) {
                drawCentered(matrix, font, keyToken(action.keyBinding()), bound, withAlpha(0xFFFFFFFF, Math.round(frame.keyVisibility * 255.0F)));
            }
            if (frame.actionVisibility > 0.0F) {
                drawCentered(matrix, font, new TranslationTextComponent(action.shortLabelKey()).getString(), bound,
                        withAlpha(0xFFFFFFFF, Math.round(frame.actionVisibility * 255.0F)));
            }
        }
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null) {
            AbstractGui.fill(matrix, anchorBound.x, anchorBound.y, anchorBound.x + anchorBound.width, anchorBound.y + anchorBound.height, 0xCC10161D);
            outline(matrix, anchorBound.x, anchorBound.y, anchorBound.width, anchorBound.height, 0xFF607080);
            drawAnchorArrow(matrix, anchorBound, displayedAnchor);
        }
    }

    /** The tooltip for the chip or anchor button under the mouse, or null. */
    @Nullable
    ITextComponent tooltipAt(int mouseX, int mouseY, List<Action> actions) {
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            if (bound != null && bound.contains(mouseX, mouseY)) return new TranslationTextComponent(action.tooltipKey());
        }
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null && anchorBound.contains(mouseX, mouseY)) return new TranslationTextComponent("dn.shortcut_anchor.tooltip");
        return null;
    }

    /** The area the rail last drew in (chips and anchor button), for JEI to keep clear; null before the first frame. */
    @Nullable
    int[] drawnRailArea(List<Action> actions) {
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;
        List<Bounds> all = new java.util.ArrayList<Bounds>();
        for (Action action : actions) if (bounds.get(action) != null) all.add(bounds.get(action));
        Bounds anchorBound = anchorBounds(actions);
        if (anchorBound != null) all.add(anchorBound);
        if (all.isEmpty()) return null;
        for (Bounds bound : all) {
            minX = Math.min(minX, bound.x);
            minY = Math.min(minY, bound.y);
            maxX = Math.max(maxX, bound.x + bound.width);
            maxY = Math.max(maxY, bound.y + bound.height);
        }
        return new int[]{minX, minY, maxX - minX, maxY - minY};
    }

    boolean isOverRail(double mouseX, double mouseY, List<Action> actions) {
        for (Action action : actions) {
            Bounds bound = bounds.get(action);
            if (bound != null && bound.contains(mouseX, mouseY)) return true;
        }
        Bounds anchorBound = anchorBounds(actions);
        return anchorBound != null && anchorBound.contains(mouseX, mouseY);
    }

    private static Bounds chipBounds(Anchor anchor, int left, int top, int screenWidth, int screenHeight, int count, int index, int rightTabClearance) {
        boolean header = anchor == Anchor.TOP && usesHeaderRail(top);
        int titleWidth = header ? headerTitleWidth(screenWidth) + HEADER_TITLE_GAP : 0;
        int available = screenWidth - titleWidth;
        int chipWidth = anchor == Anchor.TOP ? Math.min(CHIP_WIDTH, (available - 18) / count - CHIP_GAP) : CHIP_WIDTH;
        int totalWidth = count * (chipWidth + CHIP_GAP) + 18;
        int totalHeight = count * CHIP_HEIGHT + (count - 1) * CHIP_GAP;
        int x;
        int y;
        switch (anchor) {
            case LEFT:
                x = left - CHIP_WIDTH - EDGE_GAP;
                y = top + 19;
                break;
            case TOP:
                x = Math.max(0, left + titleWidth + Math.max(0, (available - totalWidth) / 2));
                y = header ? Math.max(0, top + 1) : Math.max(4, top - CHIP_HEIGHT - EDGE_GAP);
                break;
            case RIGHT:
                x = left + screenWidth + EDGE_GAP + rightTabClearance;
                y = top + 19;
                break;
            default:
                x = left + screenWidth + EDGE_GAP + rightTabClearance;
                y = Math.min(top + screenHeight - totalHeight - 8, top + Math.max(54, screenHeight / 2));
                break;
        }
        return new Bounds(anchor == Anchor.TOP ? x + index * (chipWidth + CHIP_GAP) : x,
                anchor == Anchor.TOP ? y : y + index * (CHIP_HEIGHT + CHIP_GAP), chipWidth, CHIP_HEIGHT);
    }

    /** True when the screen sits so high that a Top rail has to share the title bar. */
    static boolean usesHeaderRail(int top) {
        return top < CHIP_HEIGHT + 4;
    }

    static int headerTitleWidth(int screenWidth) {
        return screenWidth * 2 / 5;
    }

    /** Widest the title may draw from {@code titleX} without running under the rail as laid out. */
    int titleWidthClearOfRail(int left, int top, int width, int height, int count, int titleX, int titleY, int lineHeight) {
        Anchor visible = visibleAnchor(anchor, left, top, width, height, count, rightTabClearance, avoid);
        boolean header = visible == Anchor.TOP && usesHeaderRail(top);
        int fit = header ? headerTitleWidth(width) - titleX - HEADER_TITLE_GAP : width - titleX;
        Bounds first = chipBounds(visible, left, top, width, height, count, 0, rightTabClearance);
        int titleTop = top + titleY;
        boolean sharesRow = first.y < titleTop + lineHeight && titleTop < first.y + first.height;
        int titleLeft = left + titleX;
        if (sharesRow && first.x + first.width > titleLeft && first.x > titleLeft) {
            fit = Math.min(fit, first.x - titleLeft - HEADER_TITLE_GAP);
        }
        return Math.max(1, fit);
    }

    /**
     * The anchor the rail actually uses. A screen too high for a Top rail above it moves the rail to the left side
     * when there is room, and a rail that would land on the open Info panel goes to the top instead.
     */
    static Anchor visibleAnchor(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance,
                                @Nullable int[] panel) {
        if (anchor == Anchor.TOP && usesHeaderRail(top) && left >= CHIP_WIDTH + EDGE_GAP
                && !overlaps(railArea(Anchor.LEFT, left, top, width, height, count, rightTabClearance), panel)) {
            return Anchor.LEFT;
        }
        if (overlaps(railArea(anchor, left, top, width, height, count, rightTabClearance), panel)) return Anchor.TOP;
        return anchor;
    }

    private static boolean overlaps(int[] rail, @Nullable int[] panel) {
        return panel != null && rail[0] < panel[0] + panel[2] && panel[0] < rail[0] + rail[2]
                && rail[1] < panel[1] + panel[3] && panel[1] < rail[1] + rail[3];
    }

    static int[] railArea(Anchor anchor, int left, int top, int width, int height, int count, int rightTabClearance) {
        Bounds first = chipBounds(anchor, left, top, width, height, count, 0, rightTabClearance);
        Bounds last = anchorButton(anchor, chipBounds(anchor, left, top, width, height, count, count - 1, rightTabClearance));
        return new int[]{first.x, first.y, last.x + last.width - first.x, last.y + last.height - first.y};
    }

    @Nullable
    private Bounds anchorBounds(List<Action> actions) {
        if (actions.isEmpty() || !bounds.containsKey(actions.get(actions.size() - 1))) return null;
        return anchorButton(displayedAnchor, bounds.get(actions.get(actions.size() - 1)));
    }

    private static Bounds anchorButton(Anchor anchor, Bounds last) {
        return anchor == Anchor.TOP
                ? new Bounds(last.x + last.width + CHIP_GAP, last.y, 18, CHIP_HEIGHT)
                : new Bounds(last.x, last.y + last.height + CHIP_GAP, CHIP_WIDTH, 12);
    }

    private boolean selectSuppresses(Action action) {
        return action == Action.MERGE && (isPhysicallyDown(Action.SELECT.keyBinding()) || Screen.hasAltDown());
    }

    static String keyToken(KeyBinding binding) {
        String raw = binding == null ? "" : binding.getTranslatedKeyMessage().getString().trim();
        if (raw.isEmpty()) return "?";
        switch (raw.toLowerCase(Locale.ROOT)) {
            case "grave accent": case "`": return "`";
            case "delete": return "Del";
            case "escape": return "Esc";
            case "backspace": return "Bksp";
            case "left control": case "right control": case "control": return "Ctrl";
            case "left alt": case "right alt": case "alt": return "Alt";
            case "left shift": case "right shift": case "shift": return "Shift";
            case "page up": return "PgUp";
            case "page down": return "PgDn";
            case "caps lock": return "Caps";
            case "insert": return "Ins";
            default: return raw.length() == 1 ? raw.toUpperCase(Locale.ROOT) : raw;
        }
    }

    private static void drawCentered(MatrixStack matrix, FontRenderer font, String text, Bounds bound, int color) {
        if ((color >>> 24) < 8) return;
        float scale = Math.min(1F, (bound.width - 2F) / Math.max(1, font.width(text)));
        matrix.pushPose();
        matrix.translate(bound.x + (bound.width - font.width(text) * scale) / 2F, bound.y + (bound.height - font.lineHeight * scale) / 2F, 0.0F);
        matrix.scale(scale, scale, 1.0F);
        font.draw(matrix, text, 0, 0, color);
        matrix.popPose();
    }

    private static void drawAnchorArrow(MatrixStack matrix, Bounds bound, Anchor anchor) {
        int originX = bound.x + (bound.width - ARROW_SIZE) / 2;
        int originY = bound.y + (bound.height - ARROW_SIZE) / 2;
        for (int[] pixel : LEFT_ARROW_PIXELS) {
            int x = pixel[0];
            int y = pixel[1];
            int rx;
            int ry;
            switch (anchor) {
                case LEFT: rx = x; ry = y; break;
                case TOP: rx = ARROW_SIZE - 1 - y; ry = x; break;
                case RIGHT: rx = ARROW_SIZE - 1 - x; ry = ARROW_SIZE - 1 - y; break;
                default: rx = y; ry = ARROW_SIZE - 1 - x; break;
            }
            AbstractGui.fill(matrix, originX + rx, originY + ry, originX + rx + 1, originY + ry + 1, 0xFFFFFFFF);
        }
    }

    static void outline(MatrixStack matrix, int x, int y, int width, int height, int color) {
        AbstractGui.fill(matrix, x, y, x + width, y + 1, color);
        AbstractGui.fill(matrix, x, y + height - 1, x + width, y + height, color);
        AbstractGui.fill(matrix, x, y + 1, x + 1, y + height - 1, color);
        AbstractGui.fill(matrix, x + width - 1, y + 1, x + width, y + height - 1, color);
    }

    private static int blend(int from, int to, float progress) {
        float t = MathHelper.clamp(progress, 0.0F, 1.0F);
        int a = Math.round(((from >>> 24) & 0xFF) + ((((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t));
        int r = Math.round(((from >>> 16) & 0xFF) + ((((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t));
        int g = Math.round(((from >>> 8) & 0xFF) + ((((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t));
        int b = Math.round((from & 0xFF) + (((to & 0xFF) - (from & 0xFF)) * t));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int withAlpha(int color, int alpha) {
        return (MathHelper.clamp(alpha, 0, 255) << 24) | (color & 0xFFFFFF);
    }

    enum Action {
        SWAP(0xFF7256C7, "dn.shortcut_legend.swap.short", "dn.shortcut_legend.swap.tooltip"),
        MERGE(0xFF2F9A62, "dn.shortcut_legend.merge.short", "dn.shortcut_legend.merge.tooltip"),
        CLEAR(0xFFC94545, "dn.shortcut_legend.clear.short", "dn.shortcut_legend.clear.tooltip"),
        SELECT(0xFF397DCC, "dn.shortcut_legend.select.short", "dn.shortcut_legend.select.tooltip"),
        CYCLE(0xFFD9822B, "dn.shortcut_legend.cycle.short", "dn.shortcut_legend.cycle.tooltip");

        private final int color;
        private final String shortLabelKey;
        private final String tooltipKey;

        Action(int color, String shortLabelKey, String tooltipKey) {
            this.color = color;
            this.shortLabelKey = shortLabelKey;
            this.tooltipKey = tooltipKey;
        }

        KeyBinding keyBinding() {
            switch (this) {
                case SWAP: return ClientKeys.NULL_SHORTCUT_SWAP;
                case MERGE: return ClientKeys.NULL_SHORTCUT_MERGE;
                case CLEAR: return ClientKeys.NULL_SHORTCUT_CLEAR;
                case SELECT: return ClientKeys.NULL_SHORTCUT_SELECT;
                default: return ClientKeys.NULL_SHORTCUT_CYCLE;
            }
        }

        int color() { return color; }
        String shortLabelKey() { return shortLabelKey; }
        String tooltipKey() { return tooltipKey; }
    }

    /** The rail position the player last picked, so every Null screen opens with it. */
    static Anchor savedAnchor() {
        return Anchor.parse(dev.deepdaddyttv.deepnullreforged.DeepNullConfig.shortcutRailPosition());
    }

    enum Anchor {
        LEFT, TOP, RIGHT, GAP;

        static Anchor parse(String name) {
            for (Anchor value : values()) if (value.name().equalsIgnoreCase(name == null ? "" : name.trim())) return value;
            return DEFAULT_ANCHOR;
        }

        Anchor next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private static final class Bounds {
        final int x;
        final int y;
        final int width;
        final int height;

        Bounds(int x, int y, int width, int height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
        }

        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }
}

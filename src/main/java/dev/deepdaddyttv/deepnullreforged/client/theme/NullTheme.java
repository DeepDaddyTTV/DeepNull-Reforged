package dev.deepdaddyttv.deepnullreforged.client.theme;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.UiTheme;
import dev.deepdaddyttv.deepnullreforged.menu.NullLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * Everything a DeepNull screen needs to know about the chosen look: the slot layout, the sprites and the text colours.
 * The legacy theme keeps drawing the original baked textures; the vanilla and vanilla dark themes draw nine-slice
 * sprites from {@code textures/gui/sprites/theme/<theme>/}, which resource packs can replace.
 */
public final class NullTheme {
    public static final NullTheme LEGACY = new NullTheme(UiTheme.LEGACY, "legacy",
            0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFC9D0DB, 0xFF8A97A5);
    public static final NullTheme VANILLA = new NullTheme(UiTheme.VANILLA, "vanilla",
            0xFF404040, 0xFF404040, 0xFF404040, 0xFF555555, 0xFF707070);
    public static final NullTheme VANILLA_DARK = new NullTheme(UiTheme.VANILLA_DARK, "vanilla_dark",
            0xFFAAAAAA, 0xFFAAAAAA, 0xFFCCCCCC, 0xFFAAAAAA, 0xFF888888);

    /** Rail tabs: legacy buttons are 13x19 and sit 1 px into the panel; themed tabs are 22x20 with 18 px showing. */
    public static final int LEGACY_RAIL_WIDTH = 13;
    public static final int LEGACY_RAIL_HEIGHT = 19;
    public static final int RAIL_WIDTH = 18;
    public static final int RAIL_HEIGHT = 20;
    private static final int RAIL_DRAWN_WIDTH = 22;
    private static final int RAIL_TUCK = 4;

    private final UiTheme theme;
    private final String folder;
    private final int titleColor;
    private final int labelColor;
    private final int bodyColor;
    private final int mutedColor;
    private final int faintColor;

    private NullTheme(UiTheme theme, String folder, int titleColor, int labelColor, int bodyColor, int mutedColor, int faintColor) {
        this.theme = theme;
        this.folder = folder;
        this.titleColor = titleColor;
        this.labelColor = labelColor;
        this.bodyColor = bodyColor;
        this.mutedColor = mutedColor;
        this.faintColor = faintColor;
    }

    public static NullTheme current() {
        return of(DeepNullConfig.getRenderedUiTheme());
    }

    public static NullTheme of(UiTheme theme) {
        return switch (theme) {
            case LEGACY -> LEGACY;
            case VANILLA -> VANILLA;
            case VANILLA_DARK -> VANILLA_DARK;
        };
    }

    public UiTheme theme() {
        return theme;
    }

    public boolean isLegacy() {
        return theme == UiTheme.LEGACY;
    }

    public boolean isDark() {
        return theme == UiTheme.VANILLA_DARK;
    }

    public NullLayout layout() {
        return NullLayout.of(theme);
    }

    /** Screen titles and the Inventory label. */
    public int titleColor() {
        return titleColor;
    }

    /** Headings inside panels. */
    public int labelColor() {
        return labelColor;
    }

    /** Ordinary text inside panels. */
    public int bodyColor() {
        return bodyColor;
    }

    /** Secondary text inside panels, such as field names. */
    public int mutedColor() {
        return mutedColor;
    }

    /** Hints and disabled text. */
    public int faintColor() {
        return faintColor;
    }

    /**
     * The colour to draw text with that the legacy screens draw in {@code legacyColor}. Legacy returns it unchanged.
     * The vanilla themes keep strongly coloured text and map the light greys of the legacy panels to readable greys.
     */
    public int text(int legacyColor) {
        if (isLegacy()) {
            return legacyColor;
        }
        int r = (legacyColor >> 16) & 0xFF;
        int g = (legacyColor >> 8) & 0xFF;
        int b = legacyColor & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max - min > 48) {
            return isDark() ? legacyColor : darken(legacyColor);
        }
        if (max >= 0xF0) {
            return bodyColor;
        }
        if (max >= 0xC0) {
            return mutedColor;
        }
        return faintColor;
    }

    /** Coloured legacy text is pale, for a dark panel; on the light vanilla panel it is darkened to stay readable. */
    private static int darken(int color) {
        int r = ((color >> 16) & 0xFF) * 55 / 100;
        int g = ((color >> 8) & 0xFF) * 55 / 100;
        int b = (color & 0xFF) * 55 / 100;
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    public Identifier sprite(String name) {
        return DeepNullReforged.id("theme/" + folder + "/" + name);
    }

    public Identifier glyph(String name) {
        return sprite("glyph/" + name);
    }

    public void blit(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(name), x, y, width, height);
    }

    public void blit(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(name), x, y, width, height, color);
    }

    public void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        blit(graphics, "panel", x, y, width, height);
    }

    /** The 18x18 slot frame behind an item drawn at {@code itemX, itemY}. */
    public void slot(GuiGraphicsExtractor graphics, int itemX, int itemY) {
        blit(graphics, "slot", itemX - 1, itemY - 1, 18, 18);
    }

    /** A sunken box, the same art as a slot, at any size. */
    public void well(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        blit(graphics, "slot", x, y, width, height);
    }

    public void button(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean hovered, boolean active) {
        blit(graphics, !active ? "button_disabled" : hovered ? "button_highlighted" : "button", x, y, width, height);
    }

    /** Draws a glyph centred in the given box. */
    public void glyph(GuiGraphicsExtractor graphics, String name, int width, int height, int boxX, int boxY, int boxWidth, int boxHeight) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, glyph(name), boxX + (boxWidth - width) / 2, boxY + (boxHeight - height) / 2, width, height);
    }

    // ---- side rail ----

    public int railWidth() {
        return isLegacy() ? LEGACY_RAIL_WIDTH : RAIL_WIDTH;
    }

    public int railHeight() {
        return isLegacy() ? LEGACY_RAIL_HEIGHT : RAIL_HEIGHT;
    }

    /** Left edge of the clickable rail tabs for a screen whose panel is {@code panelWidth} wide. */
    public int railX(int leftPos, int panelWidth) {
        return isLegacy() ? leftPos + panelWidth - 1 : leftPos + panelWidth;
    }

    /** Draws a themed rail tab behind the panel's right edge, then its glyph. Call before drawing the panel. */
    public void railTab(GuiGraphicsExtractor graphics, int railX, int y, RailGlyph glyph) {
        blit(graphics, "rail_tab", railX - RAIL_TUCK, y, RAIL_DRAWN_WIDTH, RAIL_HEIGHT);
        glyph(graphics, glyph.sprite(), glyph.width(), glyph.height(), railX, y, RAIL_WIDTH - 1, RAIL_HEIGHT);
    }

    /** Glyph sprite sizes, as cut from the legacy buttons. */
    public enum RailGlyph {
        INFO("info", 2, 9),
        LOCK_OFF("lock_off", 8, 10),
        LOCK_ON("lock_on", 8, 10),
        UPGRADE("upgrade", 8, 8),
        CHARGING_OFF("charging_off", 8, 10),
        CHARGING_ON("charging_on", 8, 10),
        STONEWORKS("stoneworks", 8, 10),
        STONE_GENERATOR("stone_generator", 8, 8),
        THEME("theme", 8, 8),
        FUZZY("fuzzy", 8, 8),
        PLUS("plus", 10, 9),
        MINUS("minus", 10, 3);

        private final String sprite;
        private final int width;
        private final int height;

        RailGlyph(String sprite, int width, int height) {
            this.sprite = sprite;
            this.width = width;
            this.height = height;
        }

        public String sprite() {
            return sprite;
        }

        public int width() {
            return width;
        }

        public int height() {
            return height;
        }
    }

    /** Energy fill tint per tier for the vanilla themes (the legacy textures carry their own colour). */
    public static int energyTint(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier tier) {
        return switch (tier) {
            case EMERALD -> 0xFF29AC4A;
            case CREATIVE -> 0xFF692980;
            default -> 0xFF1BA3A3;
        };
    }
}

package dev.deepdaddyttv.deepnullreforged.client.theme;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.UiTheme;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.menu.NullLayout;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import dev.deepdaddyttv.deepnullreforged.client.gui.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

/**
 * Everything a DeepNull screen needs to know about the chosen look: the slot layout, the sprites and the text colours.
 * The legacy theme keeps drawing the original baked textures; every other theme draws nine-slice sprites from
 * {@code textures/gui/sprites/theme/<folder>/}, which resource packs can replace. Legacy Reimagined keeps the legacy
 * layout and has one sprite folder per tier ({@code reimagined_<tier>}), so its slots and lines take the tier colour.
 */
public final class NullTheme {
    public static final NullTheme LEGACY = new NullTheme(UiTheme.LEGACY, "legacy",
            0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFFFFF, 0xFFC9D0DB, 0xFF8A97A5);
    public static final NullTheme VANILLA = new NullTheme(UiTheme.VANILLA, "vanilla",
            0xFF404040, 0xFF404040, 0xFF404040, 0xFF555555, 0xFF707070);
    public static final NullTheme VANILLA_DARK = new NullTheme(UiTheme.VANILLA_DARK, "vanilla_dark",
            0xFFCCCCCC, 0xFFAAAAAA, 0xFFCCCCCC, 0xFFAAAAAA, 0xFF888888);
    public static final NullTheme MODERN = new NullTheme(UiTheme.MODERN, "modern",
            0xFFE6F7F9, 0xFFB8C7D0, 0xFFC9D0DB, 0xFF7F8C99, 0xFF5F6B77);
    /** Vanilla Dark in charcoal tones (its sprites are Vanilla Dark's with the greys taken down). */
    public static final NullTheme VANILLA_EXTRA_DARK = new NullTheme(UiTheme.VANILLA_EXTRA_DARK, "vanilla_extra_dark",
            0xFFB4B4B4, 0xFF969696, 0xFFB4B4B4, 0xFF969696, 0xFF6E6E6E);
    private static final java.util.Map<DeepNullTier, NullTheme> REIMAGINED_BY_TIER = new java.util.EnumMap<>(DeepNullTier.class);
    static {
        for (DeepNullTier tier : DeepNullTier.values()) {
            REIMAGINED_BY_TIER.put(tier, new NullTheme(UiTheme.REIMAGINED, "reimagined_" + tier.name().toLowerCase(java.util.Locale.ROOT),
                    0xFFF2F4F7, 0xFFD0D6DE, 0xFFC9D0DB, 0xFF8E99A6, 0xFF6E7884));
        }
    }
    /** Legacy Reimagined in the gold colours; screens switch to their own tier with {@link #forTier}. */
    public static final NullTheme REIMAGINED = REIMAGINED_BY_TIER.get(DeepNullTier.GOLD);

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
    /** The Null's Style glass colour (RGB) this theme's accents follow, or -1 for the theme's own colours. */
    private final int accentRgb;

    private NullTheme(UiTheme theme, String folder, int titleColor, int labelColor, int bodyColor, int mutedColor, int faintColor) {
        this(theme, folder, titleColor, labelColor, bodyColor, mutedColor, faintColor, -1);
    }

    private NullTheme(UiTheme theme, String folder, int titleColor, int labelColor, int bodyColor, int mutedColor, int faintColor,
                      int accentRgb) {
        this.accentRgb = accentRgb;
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
            case REIMAGINED -> REIMAGINED;
            case LEGACY -> LEGACY;
            case MODERN -> MODERN;
            case VANILLA -> VANILLA;
            case VANILLA_DARK -> VANILLA_DARK;
            case VANILLA_EXTRA_DARK -> VANILLA_EXTRA_DARK;
        };
    }

    /** This theme in a tier's colours. Only Legacy Reimagined changes; every other theme returns itself. */
    public NullTheme forTier(DeepNullTier tier) {
        return theme == UiTheme.REIMAGINED && tier != null ? REIMAGINED_BY_TIER.get(tier) : this;
    }

    /**
     * This theme with its accents (slot rings, panel border, header traces, rail icons) in a Null's Style glass colour.
     * Only Modern and Legacy Reimagined have accents of their own; the other themes, and {@code glassRgb < 0} (a Null
     * with the default glass), return this theme unchanged. Very dark glass is lifted so the outlines stay readable.
     */
    public NullTheme withAccent(int glassRgb) {
        if (glassRgb < 0 || (theme != UiTheme.MODERN && theme != UiTheme.REIMAGINED)) {
            return this;
        }
        int rgb = liftAccent(glassRgb & 0xFFFFFF);
        String tintFolder = theme == UiTheme.MODERN ? "modern_tint" : "reimagined_tint";
        return new NullTheme(theme, tintFolder, titleColor, labelColor, bodyColor, mutedColor, faintColor, rgb);
    }

    /** True when the accents follow a glass colour rather than the theme's own. */
    public boolean hasGlassAccent() {
        return accentRgb >= 0;
    }

    /** Scales a colour up so its brightest channel is at least 75%, keeping its hue; black becomes a light grey. */
    static int liftAccent(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int floor = 191;
        if (max >= floor) {
            return rgb;
        }
        if (max == 0) {
            return 0xBFBFBF;
        }
        float scale = floor / (float) max;
        r = Math.min(255, Math.round(r * scale));
        g = Math.min(255, Math.round(g * scale));
        b = Math.min(255, Math.round(b * scale));
        return (r << 16) | (g << 8) | b;
    }

    public boolean isReimagined() {
        return theme == UiTheme.REIMAGINED;
    }

    /** The tier this theme's colours come from, for Legacy Reimagined; null for the other themes. */
    public DeepNullTier tier() {
        if (!isReimagined()) {
            return null;
        }
        for (var entry : REIMAGINED_BY_TIER.entrySet()) {
            if (entry.getValue() == this) {
                return entry.getKey();
            }
        }
        return DeepNullTier.GOLD;
    }

    public UiTheme theme() {
        return theme;
    }

    public boolean isLegacy() {
        return theme == UiTheme.LEGACY;
    }

    /** Whether panels and boxes use the bevels of vanilla's own screens. */
    public boolean isVanillaStyle() {
        return theme == UiTheme.VANILLA || theme == UiTheme.VANILLA_DARK || theme == UiTheme.VANILLA_EXTRA_DARK;
    }

    /** Every theme except the light Vanilla one draws light text on a dark panel. */
    public boolean isDark() {
        return theme != UiTheme.VANILLA;
    }

    public NullLayout layout() {
        return NullLayout.of(theme);
    }

    /** Screen titles and the Inventory label. */
    /**
     * The one text colour of this theme: white on the dark panels, black on the light Vanilla panel. Every label,
     * title and line of body text uses it, so text never fades into the panel.
     */
    public int textColor() {
        return isDark() ? 0xFFFFFFFF : 0xFF000000;
    }

    public int titleColor() {
        return textColor();
    }

    public int labelColor() {
        return textColor();
    }

    public int bodyColor() {
        return textColor();
    }

    public int mutedColor() {
        return textColor();
    }

    public int faintColor() {
        return textColor();
    }

    /** This theme's soft grey for thin lines and scroll thumbs (not text). */
    public int lineColor() {
        return mutedColor;
    }

    /** This theme's faint grey for divider lines (not text). */
    public int dividerColor() {
        return faintColor;
    }

    /**
     * The colour to draw text with that the legacy screens draw in {@code legacyColor}. Greys (the legacy panels' white
     * and light-grey text) become this theme's {@link #textColor()}. Strongly coloured text (status green, warning
     * orange, the owner's gold) keeps its colour, darkened on the light Vanilla panel so it stays readable.
     */
    public int text(int legacyColor) {
        int r = (legacyColor >> 16) & 0xFF;
        int g = (legacyColor >> 8) & 0xFF;
        int b = legacyColor & 0xFF;
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        if (max - min > 48) {
            return isDark() ? legacyColor : darken(legacyColor);
        }
        return textColor();
    }

    /** Coloured legacy text is pale, for a dark panel; on the light vanilla panel it is darkened to stay readable. */
    private static int darken(int color) {
        int r = ((color >> 16) & 0xFF) * 55 / 100;
        int g = ((color >> 8) & 0xFF) * 55 / 100;
        int b = (color & 0xFF) * 55 / 100;
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }

    public ResourceLocation sprite(String name) {
        return DeepNullReforged.id("theme/" + folder + "/" + name);
    }

    public ResourceLocation glyph(String name) {
        return sprite("glyph/" + name);
    }

    public void blit(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(name), x, y, width, height);
        blitAccent(graphics, name, x, y, width, height, 0xFFFFFFFF);
    }

    public void blit(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height, int color) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(name), x, y, width, height, color);
        blitAccent(graphics, name, x, y, width, height, color);
    }

    /** With a glass accent, the sprite's accent layer (white, alpha = how much accent) drawn over it in the glass colour. */
    private void blitAccent(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height, int color) {
        if (accentRgb < 0) {
            return;
        }
        int accent = 0xFF000000 | accentRgb;
        int tinted = multiply(accent, color);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, DeepNullReforged.id("theme/" + folder + "_accent/" + name),
                x, y, width, height, tinted);
    }

    private static int multiply(int a, int b) {
        int al = ((a >>> 24) * (b >>> 24)) / 255;
        int r = (((a >> 16) & 0xFF) * ((b >> 16) & 0xFF)) / 255;
        int g = (((a >> 8) & 0xFF) * ((b >> 8) & 0xFF)) / 255;
        int bl = ((a & 0xFF) * (b & 0xFF)) / 255;
        return (al << 24) | (r << 16) | (g << 8) | bl;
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
        if (isLegacy() && (width < 16 || height < 13)) {
            // Too small for the thick legacy frame: a dark rim, flat face and an inner shadow, in the same greys.
            int face = !active ? 0xFF2A2A2A : hovered ? 0xFF5A5A5A : 0xFF434343;
            graphics.fill(x, y, x + width, y + height, 0xFF151515);
            graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, face);
            graphics.fill(x + 1, y + height - 2, x + width - 1, y + height - 1, 0xFF2B2B2B);
            graphics.fill(x + width - 2, y + 2, x + width - 1, y + height - 1, 0xFF2B2B2B);
            return;
        }
        blit(graphics, !active ? "button_disabled" : hovered ? "button_highlighted" : "button", x, y, width, height);
    }

    /** Label colour on a button: white, since every theme's button face is dark; a disabled button's label is grey. */
    public int buttonTextColor(boolean active) {
        return active ? 0xFFFFFFFF : 0xFFA0A0A0;
    }

    /** Draws a glyph centred in the given box. */
    public void glyph(GuiGraphicsExtractor graphics, String name, int width, int height, int boxX, int boxY, int boxWidth, int boxHeight) {
        blit(graphics, "glyph/" + name, boxX + (boxWidth - width) / 2, boxY + (boxHeight - height) / 2, width, height);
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
        if (leftTab) {
            // Left column: the tab hangs out past the panel's left edge and tucks under it on its right side.
            blit(graphics, "rail_tab", railX, y, RAIL_DRAWN_WIDTH, RAIL_HEIGHT);
            glyph(graphics, glyph.sprite(), glyph.width(), glyph.height(), railX + 1, y, RAIL_WIDTH - 1, RAIL_HEIGHT);
            return;
        }
        blit(graphics, "rail_tab", railX - RAIL_TUCK, y, RAIL_DRAWN_WIDTH, RAIL_HEIGHT);
        glyph(graphics, glyph.sprite(), glyph.width(), glyph.height(), railX, y, RAIL_WIDTH - 1, RAIL_HEIGHT);
    }

    private static boolean leftTab;

    /** While set, rail tabs are drawn for the left overflow column (Legacy tab art mirrored). Render thread only. */
    public static void setLeftTab(boolean left) {
        leftTab = left;
    }

    /** Draws a Legacy rail tab texture, mirrored for the left overflow column. */
    public static void legacyTab(GuiGraphicsExtractor graphics, net.minecraft.resources.ResourceLocation texture, int x, int y, float u, float v,
                                 int width, int height, int textureWidth, int textureHeight) {
        if (leftTab) {
            graphics.blit(texture, x, y, x + width, y + height, (u + width) / textureWidth, u / textureWidth,
                    v / textureHeight, (v + height) / textureHeight);
        } else {
            graphics.blit(dev.deepdaddyttv.deepnullreforged.client.gui.RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
        }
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
        PRESETS("presets", 8, 7),
        DOCK_SIDES("dock_sides", 9, 9),
        DOCK_ACCESS("dock_access", 9, 9),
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

    /**
     * Legacy Reimagined's line colour for a tier: the slot outline colour (the tier colour mixed 55% over the panel's
     * dark grey), shared by the circuit header so it reads as one piece with the slots.
     */
    public int accentColor() {
        if (accentRgb >= 0) {
            return 0xFF000000 | (mix(30, (accentRgb >> 16) & 0xFF) << 16) | (mix(32, (accentRgb >> 8) & 0xFF) << 8)
                    | mix(36, accentRgb & 0xFF);
        }
        DeepNullTier tier = tier();
        int rgb = switch (tier == null ? DeepNullTier.GOLD : tier) {
            case REDSTONE -> 0xA60808;
            case LAPIS -> 0x0852A6;
            case IRON -> 0x8C8B8B;
            case GOLD -> 0xB4AA07;
            case DIAMOND -> 0x0EEDF0;
            case EMERALD -> 0x0EF088;
            case CREATIVE -> 0xB50EF0;
        };
        int r = mix(30, (rgb >> 16) & 0xFF);
        int g = mix(32, (rgb >> 8) & 0xFF);
        int b = mix(36, rgb & 0xFF);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** The flat fill colour inside this theme's panel sprite, for drawing over a panel edge. */
    public int panelFillColor() {
        return switch (theme) {
            case VANILLA -> 0xFFC6C6C6;
            case MODERN -> 0xFF1B2026;
            case VANILLA_EXTRA_DARK -> 0xFF1C1C1C;
            case REIMAGINED -> 0xFF26282D;
            default -> 0xFF4F4F4F;
        };
    }

    private static int mix(int base, int color) {
        return Math.round(base + (color - base) * 0.55F);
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

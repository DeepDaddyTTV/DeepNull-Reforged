package dev.deepdaddyttv.deepnullreforged.client.theme;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.UiTheme;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.menu.NullLayout;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullPayloads;
import dev.deepdaddyttv.deepnullreforged.client.gui.GuiGraphicsExtractor;
import dev.deepdaddyttv.deepnullreforged.client.gui.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import dev.deepdaddyttv.deepnullreforged.client.gui.ClientPacketDistributor;

/** The change-theme button at the bottom of every Null screen's side rail. */
public final class ThemeSwitch {
    private static final ResourceLocation LEGACY_BUTTON = DeepNullReforged.id("textures/gui/widgets/deepnull_theme_button.png");

    private ThemeSwitch() {
    }

    /**
     * The theme to draw a screen with. Normally the chosen theme; if the menu was laid out for another theme (the
     * choice changed while it was open), the legacy theme for a legacy layout so slots and art still line up.
     */
    public static NullTheme themeFor(NullLayout layout) {
        NullTheme theme = NullTheme.current();
        if (theme.layout() == layout) {
            return theme;
        }
        return layout.isLegacy() ? NullTheme.LEGACY : NullTheme.VANILLA;
    }

    /** {@link #themeFor(NullLayout)} in the tier's colours (Legacy Reimagined tints slots and lines per tier). */
    public static NullTheme themeFor(NullLayout layout, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier tier) {
        return themeFor(layout).forTier(tier);
    }

    /**
     * The theme for a Null's own screen: its tier's colours, and in Modern and Legacy Reimagined the accents follow the
     * Null's Style glass colour when it has one.
     */
    public static NullTheme themeFor(dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu menu) {
        NullTheme theme = themeFor(menu.getLayout(), menu.getTier());
        return theme.withAccent(menu.getGlassOverride());
    }

    public static void renderButton(GuiGraphicsExtractor graphics, NullTheme theme, int railX, int y) {
        if (theme.isLegacy()) {
            NullTheme.legacyTab(graphics, LEGACY_BUTTON, railX, y, 0.0F, 0.0F,
                    NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT, NullTheme.LEGACY_RAIL_WIDTH, NullTheme.LEGACY_RAIL_HEIGHT);
        } else {
            theme.railTab(graphics, railX, y, NullTheme.RailGlyph.THEME);
        }
    }

    public static Component tooltip(NullTheme theme) {
        UiTheme next = theme.theme().next();
        return Component.translatable("dn.ui_theme.button", Component.translatable(theme.theme().translationKey()),
                Component.translatable(next.translationKey()));
    }

    /** Saves the next theme and reopens the current view so its slots are laid out for it. */
    public static void cycle(DeepNullMenu menu) {
        DeepNullConfig.setUiTheme(DeepNullConfig.getRenderedUiTheme().next());
        ClientPacketDistributor.sendToServer(new DeepNullPayloads.OpenMenuViewPayload(menu.getViewMode().ordinal()));
    }
}

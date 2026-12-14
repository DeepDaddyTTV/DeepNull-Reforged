package dev.deepdaddyttv.deepnullreforged;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The look of DeepNull screens, chosen with the client config option {@code uiTheme}.
 *
 * <p>New installs start on {@link #REIMAGINED}. An install that already had a client config file before this option
 * existed is set to {@link #LEGACY}, so updating does not change how its screens look. The order here is the order the
 * change-theme button cycles through.
 */
public enum UiTheme {
    REIMAGINED,
    LEGACY,
    MODERN,
    VANILLA,
    VANILLA_DARK,
    VANILLA_EXTRA_DARK;

    public static final String CONFIG_KEY = "uiTheme";

    /** The theme after this one, in the order the change-theme button cycles through. */
    public UiTheme next() {
        UiTheme[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    /** Legacy and Legacy Reimagined keep the original 21 px slot spacing and screen sizes. */
    public boolean usesLegacyLayout() {
        return this == LEGACY || this == REIMAGINED;
    }

    public String translationKey() {
        return "dn.ui_theme." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * True when {@code clientConfigFile} exists but has no {@code uiTheme} entry, meaning it was written by a
     * version from before themes, so that install keeps the LEGACY look.
     */
    public static boolean isConfigFromBeforeThemes(Path clientConfigFile) {
        if (!Files.isRegularFile(clientConfigFile)) {
            return false;
        }
        try {
            return Files.readAllLines(clientConfigFile).stream()
                    .map(String::strip)
                    .noneMatch(line -> line.startsWith(CONFIG_KEY + " ") || line.startsWith(CONFIG_KEY + "="));
        } catch (IOException exception) {
            return false;
        }
    }
}

package dev.deepdaddyttv.deepnullreforged;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The look of DeepNull screens, chosen with the client config option {@code uiTheme}.
 *
 * <p>Only {@link #LEGACY} is drawn in this version; the option is stored now so the choice carries over when the other themes
 * arrive. New installs start on {@link #VANILLA}. An install that already had a client config file before this option
 * existed is set to {@link #LEGACY}, so updating does not change how its screens look.
 */
public enum UiTheme {
    LEGACY,
    VANILLA,
    VANILLA_DARK;

    public static final String CONFIG_KEY = "uiTheme";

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

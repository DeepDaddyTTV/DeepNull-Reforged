package dev.deepdaddyttv.deepnullreforged;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiThemeTest {
    @TempDir
    Path dir;

    @Test
    void newInstallHasNoConfigAndKeepsTheVanillaDefault() {
        assertFalse(UiTheme.isConfigFromBeforeThemes(dir.resolve("deepnullreforged-client.toml")));
    }

    @Test
    void configFromBeforeThemesMovesToLegacy() throws IOException {
        Path file = Files.writeString(dir.resolve("deepnullreforged-client.toml"),
                "[visuals]\n\tanimateDockedNulls = true\n\tshowFullDeepNullCounts = false\n");
        assertTrue(UiTheme.isConfigFromBeforeThemes(file));
    }

    @Test
    void configThatAlreadyHasAThemeIsLeftAlone() throws IOException {
        Path file = Files.writeString(dir.resolve("deepnullreforged-client.toml"),
                "[visuals]\n\tanimateDockedNulls = true\n\t#Look of the DeepNull screens\n\tuiTheme = \"VANILLA_DARK\"\n");
        assertFalse(UiTheme.isConfigFromBeforeThemes(file));
    }

    @Test
    void aCommentMentioningTheKeyDoesNotCount() throws IOException {
        Path file = Files.writeString(dir.resolve("deepnullreforged-client.toml"),
                "[visuals]\n\t#uiTheme is new in 4.3.0\n\tanimateDockedNulls = true\n");
        assertTrue(UiTheme.isConfigFromBeforeThemes(file));
    }
}

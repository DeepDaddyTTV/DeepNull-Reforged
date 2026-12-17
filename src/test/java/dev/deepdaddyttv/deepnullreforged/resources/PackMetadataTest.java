package dev.deepdaddyttv.deepnullreforged.resources;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every pack.mcmeta in the jar, the bundled legacy_blocks pack included, must load on Minecraft 1.21.1. */
class PackMetadataTest {
    /** Resource pack format of Minecraft 1.21.1. */
    private static final int CLIENT_PACK_FORMAT = 34;

    @Test
    void everyPackMetadataParsesAndSupportsThisVersion() throws IOException {
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of("src/main/resources"))) {
            files = walk.filter(path -> path.getFileName().toString().equals("pack.mcmeta")).toList();
        }
        assertTrue(files.stream().anyMatch(path -> path.toString().contains("legacy_blocks")), "The legacy_blocks pack is checked: " + files);
        for (Path file : files) {
            JsonObject pack;
            try (Reader reader = Files.newBufferedReader(file)) {
                pack = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("pack");
            }
            // 1.21.1 needs pack_format (a 26.x style file with only min_format/max_format fails to load and crashes
            // startup). supported_formats is optional: an object with min_inclusive/max_inclusive, a [min, max] pair or one number.
            assertTrue(pack.has("pack_format") && pack.get("pack_format").isJsonPrimitive(), file + " has no pack_format");
            int min = pack.get("pack_format").getAsInt();
            int max = min;
            if (pack.has("supported_formats")) {
                var formats = pack.get("supported_formats");
                if (formats.isJsonObject()) {
                    min = formats.getAsJsonObject().get("min_inclusive").getAsInt();
                    max = formats.getAsJsonObject().get("max_inclusive").getAsInt();
                } else if (formats.isJsonArray()) {
                    min = formats.getAsJsonArray().get(0).getAsInt();
                    max = formats.getAsJsonArray().get(1).getAsInt();
                } else {
                    min = max = formats.getAsInt();
                }
                assertTrue(min <= pack.get("pack_format").getAsInt() && pack.get("pack_format").getAsInt() <= max,
                        file + " pack_format lies outside its supported_formats");
            }
            assertTrue(min <= CLIENT_PACK_FORMAT && CLIENT_PACK_FORMAT <= max, file + " does not cover pack format " + CLIENT_PACK_FORMAT);
        }
    }
}

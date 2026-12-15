package dev.deepdaddyttv.deepnullreforged;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigSpecTest {
    /** Forge Config API Port fills in a new or old config file by correcting it; every spec must survive that from empty. */
    @Test
    void everySpecCorrectsAnEmptyConfig() {
        for (ForgeConfigSpec spec : List.of(DeepNullConfig.CLIENT_SPEC, DeepNullConfig.COMMON_SPEC, DeepNullConfig.SERVER_SPEC)) {
            CommentedConfig config = CommentedConfig.inMemory();
            spec.correct(config);
            assertTrue(spec.isCorrect(config));
        }
    }
}

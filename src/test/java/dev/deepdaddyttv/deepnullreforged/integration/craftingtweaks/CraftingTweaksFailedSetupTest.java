package dev.deepdaddyttv.deepnullreforged.integration.craftingtweaks;

import net.blay09.mods.craftingtweaks.CraftingTweaksProviderManager;
import net.blay09.mods.craftingtweaks.compat.VanillaCraftingGridProvider;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CraftingTweaksFailedSetupTest {
    @Test
    void failedSetupKeepsCraftingTweaksVanillaGridButtons() {
        // The stand-in API has no DefaultGridClearHandler, so setup fails part way through,
        // like it would against a Crafting Tweaks version whose API changed.
        VanillaCraftingGridProvider vanilla = new VanillaCraftingGridProvider();
        CraftingTweaksProviderManager.craftingGridProviders.clear();
        CraftingTweaksProviderManager.craftingGridProviders.add(vanilla);

        CraftingTweaksCompat.initialize();

        assertTrue(CraftingTweaksProviderManager.craftingGridProviders.contains(vanilla),
                "A failed setup must leave the vanilla crafting grid buttons registered");
    }
}

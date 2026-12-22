package net.blay09.mods.craftingtweaks;

import java.util.ArrayList;
import java.util.List;

// Minimal stand-in for Crafting Tweaks' provider registry, used only by unit tests.
public final class CraftingTweaksProviderManager {
    public static final List<Object> craftingGridProviders = new ArrayList<>();

    private CraftingTweaksProviderManager() {
    }
}

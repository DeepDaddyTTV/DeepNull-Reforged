package dev.deepdaddyttv.deepnullreforged.recipe;

import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Recipe condition {@code deepnullreforged:legacy_blocks}: true when the common config option
 * {@code replaceBlocksWithLegacy} brings back the original Dock and Null Workbench (and their recipes).
 */
public record LegacyBlocksCondition() implements ICondition {
    public static final LegacyBlocksCondition INSTANCE = new LegacyBlocksCondition();
    public static final MapCodec<LegacyBlocksCondition> CODEC = MapCodec.unit(INSTANCE);

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, DeepNullReforged.MODID);

    static {
        CONDITIONS.register("legacy_blocks", () -> CODEC);
    }

    public static void register(IEventBus modEventBus) {
        CONDITIONS.register(modEventBus);
    }

    @Override
    public boolean test(IContext context) {
        return DeepNullConfig.replaceBlocksWithLegacy();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}

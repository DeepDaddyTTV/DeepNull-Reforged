package dev.deepdaddyttv.deepnullreforged.recipe;

import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.RegistryOps;

/**
 * Resource condition {@code deepnullreforged:legacy_blocks}: true when the common config option
 * {@code replaceBlocksWithLegacy} brings back the original Dock and Null Workbench (and their recipes).
 */
public record LegacyBlocksCondition() implements ResourceCondition {
    public static final LegacyBlocksCondition INSTANCE = new LegacyBlocksCondition();
    public static final MapCodec<LegacyBlocksCondition> CODEC = MapCodec.unit(INSTANCE);
    public static final ResourceConditionType<LegacyBlocksCondition> TYPE =
            ResourceConditionType.create(DeepNullReforged.id("legacy_blocks"), CODEC);

    public static void register() {
        ResourceConditions.register(TYPE);
    }

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(@org.jetbrains.annotations.Nullable net.minecraft.core.HolderLookup.Provider registryLookup) {
        return DeepNullConfig.replaceBlocksWithLegacy();
    }
}

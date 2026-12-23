package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.entity.DampNullBalloon;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import dev.deepdaddyttv.deepnullreforged.compat.registries.DeferredHolder;
import dev.deepdaddyttv.deepnullreforged.compat.registries.DeferredRegister;

public final class ModEntityTypes {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DeepNullReforged.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<DampNullBalloon>> DAMP_NULL_BALLOON = ENTITY_TYPES.register(
            "damp_null_balloon",
            () -> EntityType.Builder.<DampNullBalloon>of(DampNullBalloon::new, MobCategory.MISC)
                    .noLootTable()
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DeepNullReforged.id("damp_null_balloon")))
    );

    public static void register() {
        ENTITY_TYPES.register();
    }

    private ModEntityTypes() {
    }
}

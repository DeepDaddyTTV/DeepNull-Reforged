package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchPartBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DeepNullReforged.MODID);

    public static final RegistryObject<BlockEntityType<DeepNullDockBlockEntity>> DEEP_NULL_DOCK = BLOCK_ENTITY_TYPES.register(
            "deepnull_dock",
            () -> BlockEntityType.Builder.of(DeepNullDockBlockEntity::new, ModBlocks.DEEP_NULL_DOCK.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<NullWorkbenchBlockEntity>> NULL_WORKBENCH = BLOCK_ENTITY_TYPES.register(
            "null_workbench",
            () -> BlockEntityType.Builder.of(NullWorkbenchBlockEntity::new, ModBlocks.NULL_WORKBENCH.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<NullWorkbenchPartBlockEntity>> NULL_WORKBENCH_PART = BLOCK_ENTITY_TYPES.register(
            "null_workbench_part",
            () -> BlockEntityType.Builder.of(NullWorkbenchPartBlockEntity::new, ModBlocks.NULL_WORKBENCH.get()).build(null)
    );

    private ModBlockEntities() {
    }
}

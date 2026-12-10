package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchExtensionBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DeepNullReforged.MODID);

    public static final RegistryObject<BlockEntityType<DeepNullDockBlockEntity>> DEEP_NULL_DOCK = BLOCK_ENTITY_TYPES.register(
            "deepnull_dock",
            () -> BlockEntityType.Builder.of(DeepNullDockBlockEntity::new, ModBlocks.DEEP_NULL_DOCK.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<NullWorkbenchBlockEntity>> NULL_WORKBENCH = BLOCK_ENTITY_TYPES.register(
            "null_workbench",
            () -> BlockEntityType.Builder.of(NullWorkbenchBlockEntity::new, ModBlocks.NULL_WORKBENCH.get()).build(null)
    );

    public static final RegistryObject<BlockEntityType<NullWorkbenchExtensionBlockEntity>> NULL_WORKBENCH_EXTENSION = BLOCK_ENTITY_TYPES.register(
            "null_workbench_extension",
            () -> BlockEntityType.Builder.of(NullWorkbenchExtensionBlockEntity::new, ModBlocks.NULL_WORKBENCH.get()).build(null)
    );

    private ModBlockEntities() {
    }
}

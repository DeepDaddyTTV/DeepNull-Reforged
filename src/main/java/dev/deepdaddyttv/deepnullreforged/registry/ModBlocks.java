package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.BLOCKS, DeepNullReforged.MODID);

    public static final RegistryObject<Block> DEEP_NULL_DOCK = BLOCKS.register("deepnull_dock", DeepNullDockBlock::new);
    public static final RegistryObject<Block> NULL_WORKBENCH = BLOCKS.register("null_workbench", NullWorkbenchBlock::new);

    private ModBlocks() {
    }
}

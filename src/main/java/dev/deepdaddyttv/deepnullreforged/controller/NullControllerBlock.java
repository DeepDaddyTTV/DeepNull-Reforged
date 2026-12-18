package dev.deepdaddyttv.deepnullreforged.controller;

import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

/** The Null Controller: links docks in range and exposes their Nulls as one storage. */
public class NullControllerBlock extends BaseEntityBlock {
    public static final MapCodec<NullControllerBlock> CODEC = simpleCodec(NullControllerBlock::new);

    public NullControllerBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static BlockBehaviour.Properties createProperties() {
        return BlockBehaviour.Properties.of()

                .mapColor(MapColor.COLOR_BLACK)
                .requiresCorrectToolForDrops()
                .strength(5.0F, 6.0F)
                .noOcclusion();
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    // Hugs null_controller.json element for element (outlines follow the model exactly).
    private static final net.minecraft.world.phys.shapes.VoxelShape SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            net.minecraft.world.phys.shapes.Shapes.empty(),
            Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 16.0D), // Base
            Block.box(1.0D, 2.0D, 1.0D, 15.0D, 3.0D, 15.0D), // Base-Trim
            Block.box(1.0D, 3.0D, 1.0D, 3.0D, 13.0D, 3.0D), // Pillar
            Block.box(0.75D, 12.5D, 0.75D, 3.25D, 13.5D, 3.25D), // Pillar-Cap
            Block.box(13.0D, 3.0D, 1.0D, 15.0D, 13.0D, 3.0D), // Pillar
            Block.box(12.75D, 12.5D, 0.75D, 15.25D, 13.5D, 3.25D), // Pillar-Cap
            Block.box(1.0D, 3.0D, 13.0D, 3.0D, 13.0D, 15.0D), // Pillar
            Block.box(0.75D, 12.5D, 12.75D, 3.25D, 13.5D, 15.25D), // Pillar-Cap
            Block.box(13.0D, 3.0D, 13.0D, 15.0D, 13.0D, 15.0D), // Pillar
            Block.box(12.75D, 12.5D, 12.75D, 15.25D, 13.5D, 15.25D), // Pillar-Cap
            Block.box(3.0D, 3.0D, 1.5D, 13.0D, 6.0D, 2.5D), // Panel-N
            Block.box(3.0D, 3.0D, 13.5D, 13.0D, 6.0D, 14.5D), // Panel-S
            Block.box(1.5D, 3.0D, 3.0D, 2.5D, 6.0D, 13.0D), // Panel-W
            Block.box(13.5D, 3.0D, 3.0D, 14.5D, 6.0D, 13.0D), // Panel-E
            Block.box(4.0D, 3.0D, 4.0D, 12.0D, 4.0D, 12.0D), // Core-Seat
            Block.box(5.0D, 4.0D, 5.0D, 11.0D, 10.0D, 11.0D), // Core
            Block.box(4.5D, 4.0D, 4.5D, 5.5D, 10.0D, 5.5D), // Core-Bar
            Block.box(10.5D, 4.0D, 4.5D, 11.5D, 10.0D, 5.5D), // Core-Bar
            Block.box(4.5D, 4.0D, 10.5D, 5.5D, 10.0D, 11.5D), // Core-Bar
            Block.box(10.5D, 4.0D, 10.5D, 11.5D, 10.0D, 11.5D), // Core-Bar
            Block.box(4.5D, 10.0D, 4.5D, 11.5D, 10.5D, 11.5D), // Core-Ring
            Block.box(2.0D, 13.0D, 2.0D, 14.0D, 14.0D, 3.0D), // Top-N
            Block.box(2.0D, 13.0D, 13.0D, 14.0D, 14.0D, 14.0D), // Top-S
            Block.box(2.0D, 13.0D, 3.0D, 3.0D, 14.0D, 13.0D), // Top-W
            Block.box(13.0D, 13.0D, 3.0D, 14.0D, 14.0D, 13.0D), // Top-E
            Block.box(6.0D, 10.5D, 6.0D, 10.0D, 11.5D, 10.0D), // Emitter-Base
            Block.box(7.0D, 11.5D, 7.0D, 9.0D, 14.0D, 9.0D), // Emitter
            Block.box(7.5D, 14.0D, 7.5D, 8.5D, 15.0D, 8.5D) // Emitter-Tip
    ).optimize();

    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.world.phys.shapes.CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NullControllerBlockEntity(pos, state);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hitResult) {
        if (level.isClientSide || !(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer)) {
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof NullControllerBlockEntity controller) {
            if (controller.getOwner() == null) {
                // A controller placed without a player (a command, a structure, another mod) has no owner, so every
                // dock set to Only me stayed hidden from it. The first player to open it becomes its owner.
                controller.setOwner(player.getUUID());
                controller.scan();
            }
            if (controller.canUse(player.getUUID())) {
                ControllerMenu.open(serverPlayer, controller);
            } else {
                serverPlayer.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.deepnullreforged.controller.no_access"), true);
            }
        }
        return net.minecraft.world.InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof NullControllerBlockEntity controller) {
            controller.onBroken();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof NullControllerBlockEntity controller) {
            if (placer != null) {
                controller.setOwner(placer.getUUID());
            }
            controller.scan();
        }
    }
}

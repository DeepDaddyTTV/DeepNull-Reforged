package dev.deepdaddyttv.deepnullreforged.block;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

public class DeepNullDockBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 4, 16);

    public DeepNullDockBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockGetter world) { return new DeepNullDockBlockEntity(); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) { return SHAPE; }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockEntity tile = world.getBlockEntity(pos);
        if (!(tile instanceof DeepNullDockBlockEntity)) return InteractionResult.PASS;
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) tile;
        ItemStack held = player.getItemInHand(hand);
        if ((held.getItem() instanceof DeepNullItem || held.getItem() instanceof DampNullItem) && dock.getNull().isEmpty()) {
            if (!world.isClientSide) dock.insertNull(held);
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        if (held.isEmpty() && !dock.getNull().isEmpty()) {
            if (!world.isClientSide) {
                ItemStack removed = dock.removeNull();
                if (!player.addItem(removed)) player.drop(removed, false);
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState oldState, Level world, BlockPos pos, BlockState newState, boolean moving) {
        if (oldState.getBlock() != newState.getBlock()) {
            BlockEntity tile = world.getBlockEntity(pos);
            if (tile instanceof DeepNullDockBlockEntity) {
                ItemStack stored = ((DeepNullDockBlockEntity) tile).removeNull();
                if (!stored.isEmpty()) popResource(world, pos, stored);
            }
        }
        super.onRemove(oldState, world, pos, newState, moving);
    }
}

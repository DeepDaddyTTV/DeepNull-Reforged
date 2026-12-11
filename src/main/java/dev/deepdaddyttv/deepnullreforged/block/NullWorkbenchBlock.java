package dev.deepdaddyttv.deepnullreforged.block;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.platform.Menus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/** A two-block machine: the main half holds the inventory and opens the Craft, Sync and Style tabs. */
public class NullWorkbenchBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<NullWorkbenchPart> PART = EnumProperty.create("part", NullWorkbenchPart.class);
    private static final VoxelShape MAIN_NORTH_SHAPE = Shapes.or(
            box(0.0D, 11.0D, 1.0D, 16.0D, 12.0D, 13.0D),
            box(1.0D, 0.0D, 2.0D, 3.0D, 12.0D, 4.0D),
            box(1.0D, 0.0D, 10.0D, 3.0D, 12.0D, 12.0D),
            box(1.0D, 12.0D, 3.0D, 9.0D, 13.0D, 11.0D)
    );
    private static final VoxelShape EXTENSION_NORTH_SHAPE = Shapes.or(
            box(0.0D, 11.0D, 1.0D, 16.0D, 12.0D, 13.0D),
            box(13.0D, 0.0D, 2.0D, 15.0D, 12.0D, 4.0D),
            box(13.0D, 0.0D, 10.0D, 15.0D, 12.0D, 12.0D)
    );
    private static final Map<Direction, VoxelShape> MAIN_SHAPES = createShapes(MAIN_NORTH_SHAPE);
    private static final Map<Direction, VoxelShape> EXTENSION_SHAPES = createShapes(EXTENSION_NORTH_SHAPE);

    public NullWorkbenchBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, NullWorkbenchPart.MAIN));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos extensionPos = context.getClickedPos().relative(extensionDirection(facing));
        return context.getLevel().getBlockState(extensionPos).canBeReplaced(context)
                && context.getLevel().getWorldBorder().isWithinBounds(extensionPos)
                ? defaultBlockState().setValue(FACING, facing).setValue(PART, NullWorkbenchPart.MAIN)
                : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        level.setBlock(pos.relative(extensionDirection(state.getValue(FACING))), state.setValue(PART, NullWorkbenchPart.EXTENSION), 3);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING).getOpposite();
        return state.getValue(PART) == NullWorkbenchPart.MAIN
                ? MAIN_SHAPES.getOrDefault(facing, MAIN_NORTH_SHAPE)
                : EXTENSION_SHAPES.getOrDefault(facing, EXTENSION_NORTH_SHAPE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer)) return InteractionResult.PASS;
        final BlockPos mainPos = resolveMainPos(state, pos);
        BlockEntity tile = level.getBlockEntity(mainPos);
        if (!(tile instanceof NullWorkbenchBlockEntity)) return InteractionResult.PASS;
        final NullWorkbenchBlockEntity workbench = (NullWorkbenchBlockEntity) tile;
        Menus.open((ServerPlayer) player, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return new TranslatableComponent("container.deepnullreforged.null_workbench");
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player opener) {
                return new NullWorkbenchMenu(containerId, inventory, workbench);
            }
        }, buffer -> buffer.writeBlockPos(mainPos));
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock()) {
            if (state.getValue(PART) == NullWorkbenchPart.MAIN) {
                BlockEntity tile = level.getBlockEntity(pos);
                if (tile instanceof NullWorkbenchBlockEntity) {
                    NullWorkbenchBlockEntity workbench = (NullWorkbenchBlockEntity) tile;
                    for (int slot = 0; slot < workbench.getItemHandler().getSlots(); slot++) {
                        ItemStack stack = workbench.getItemHandler().getStackInSlot(slot);
                        if (!stack.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                    }
                    for (ItemStack queued : workbench.takeQueuedOutput()) {
                        Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), queued.copy());
                    }
                }
            }
            BlockPos mainPos = resolveMainPos(state, pos);
            BlockPos other = pos.equals(mainPos) ? mainPos.relative(extensionDirection(state.getValue(FACING))) : mainPos;
            BlockState otherState = level.getBlockState(other);
            if (otherState.getBlock() == this && otherState.getValue(PART) != state.getValue(PART)) {
                level.removeBlock(other, false);
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Both halves get a block entity (1.16 creates it without the state); only the main half's is used. */
    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockGetter level) {
        return new NullWorkbenchBlockEntity();
    }

    public static Direction extensionDirection(Direction facing) {
        return facing.getCounterClockWise();
    }

    public static BlockPos resolveMainPos(BlockState state, BlockPos pos) {
        return state.getValue(PART) == NullWorkbenchPart.MAIN
                ? pos
                : pos.relative(extensionDirection(state.getValue(FACING)).getOpposite());
    }

    private static Map<Direction, VoxelShape> createShapes(VoxelShape northShape) {
        Map<Direction, VoxelShape> shapes = new EnumMap<Direction, VoxelShape>(Direction.class);
        shapes.put(Direction.NORTH, northShape);
        shapes.put(Direction.EAST, rotateShape(northShape, 1));
        shapes.put(Direction.SOUTH, rotateShape(northShape, 2));
        shapes.put(Direction.WEST, rotateShape(northShape, 3));
        return shapes;
    }

    private static VoxelShape rotateShape(VoxelShape shape, int turns) {
        VoxelShape rotated = shape;
        for (int i = 0; i < turns; i++) {
            final VoxelShape[] buffer = new VoxelShape[]{Shapes.empty()};
            rotated.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    buffer[0] = Shapes.or(buffer[0], box(
                            16.0D - (maxZ * 16.0D), minY * 16.0D, minX * 16.0D,
                            16.0D - (minZ * 16.0D), maxY * 16.0D, maxX * 16.0D)));
            rotated = buffer[0];
        }
        return rotated;
    }
}

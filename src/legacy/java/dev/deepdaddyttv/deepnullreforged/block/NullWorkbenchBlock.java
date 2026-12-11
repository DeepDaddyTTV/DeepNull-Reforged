package dev.deepdaddyttv.deepnullreforged.block;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResultType;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraft.block.ContainerBlock;
import net.minecraft.block.Block;
import net.minecraft.block.HorizontalBlock;
import net.minecraft.util.Mirror;
import net.minecraft.block.BlockRenderType;
import net.minecraft.util.Rotation;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockState;
import net.minecraft.state.StateContainer;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.EnumProperty;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShapes;
import net.minecraft.util.math.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.Map;

/** A two-block machine: the main half holds the inventory and opens the Craft, Sync and Style tabs. */
public class NullWorkbenchBlock extends ContainerBlock {
    public static final DirectionProperty FACING = HorizontalBlock.FACING;
    public static final EnumProperty<NullWorkbenchPart> PART = EnumProperty.create("part", NullWorkbenchPart.class);
    private static final VoxelShape MAIN_NORTH_SHAPE = VoxelShapes.or(
            box(0.0D, 11.0D, 1.0D, 16.0D, 12.0D, 13.0D),
            box(1.0D, 0.0D, 2.0D, 3.0D, 12.0D, 4.0D),
            box(1.0D, 0.0D, 10.0D, 3.0D, 12.0D, 12.0D),
            box(1.0D, 12.0D, 3.0D, 9.0D, 13.0D, 11.0D)
    );
    private static final VoxelShape EXTENSION_NORTH_SHAPE = VoxelShapes.or(
            box(0.0D, 11.0D, 1.0D, 16.0D, 12.0D, 13.0D),
            box(13.0D, 0.0D, 2.0D, 15.0D, 12.0D, 4.0D),
            box(13.0D, 0.0D, 10.0D, 15.0D, 12.0D, 12.0D)
    );
    private static final Map<Direction, VoxelShape> MAIN_SHAPES = createShapes(MAIN_NORTH_SHAPE);
    private static final Map<Direction, VoxelShape> EXTENSION_SHAPES = createShapes(EXTENSION_NORTH_SHAPE);

    public NullWorkbenchBlock(AbstractBlock.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, NullWorkbenchPart.MAIN));
    }

    @Override
    public BlockRenderType getRenderShape(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos extensionPos = context.getClickedPos().relative(extensionDirection(facing));
        return context.getLevel().getBlockState(extensionPos).canBeReplaced(context)
                && context.getLevel().getWorldBorder().isWithinBounds(extensionPos)
                ? defaultBlockState().setValue(FACING, facing).setValue(PART, NullWorkbenchPart.MAIN)
                : null;
    }

    @Override
    public void setPlacedBy(World level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide) return;
        level.setBlock(pos.relative(extensionDirection(state.getValue(FACING))), state.setValue(PART, NullWorkbenchPart.EXTENSION), 3);
    }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader level, BlockPos pos, ISelectionContext context) {
        Direction facing = state.getValue(FACING).getOpposite();
        return state.getValue(PART) == NullWorkbenchPart.MAIN
                ? MAIN_SHAPES.getOrDefault(facing, MAIN_NORTH_SHAPE)
                : EXTENSION_SHAPES.getOrDefault(facing, EXTENSION_NORTH_SHAPE);
    }

    @Override
    public ActionResultType use(BlockState state, World level, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        if (level.isClientSide) return ActionResultType.SUCCESS;
        if (!(player instanceof ServerPlayerEntity)) return ActionResultType.PASS;
        final BlockPos mainPos = resolveMainPos(state, pos);
        TileEntity tile = level.getBlockEntity(mainPos);
        if (!(tile instanceof NullWorkbenchBlockEntity)) return ActionResultType.PASS;
        final NullWorkbenchBlockEntity workbench = (NullWorkbenchBlockEntity) tile;
        net.minecraftforge.fml.network.NetworkHooks.openGui((ServerPlayerEntity) player, new INamedContainerProvider() {
            @Override
            public ITextComponent getDisplayName() {
                return new TranslationTextComponent("container.deepnullreforged.null_workbench");
            }

            @Override
            public Container createMenu(int containerId, PlayerInventory inventory, PlayerEntity opener) {
                return new NullWorkbenchMenu(containerId, inventory, workbench);
            }
        }, buffer -> buffer.writeBlockPos(mainPos));
        return ActionResultType.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, World level, BlockPos pos, BlockState newState, boolean moving) {
        if (state.getBlock() != newState.getBlock()) {
            if (state.getValue(PART) == NullWorkbenchPart.MAIN) {
                TileEntity tile = level.getBlockEntity(pos);
                if (tile instanceof NullWorkbenchBlockEntity) {
                    NullWorkbenchBlockEntity workbench = (NullWorkbenchBlockEntity) tile;
                    for (int slot = 0; slot < workbench.getItemHandler().getSlots(); slot++) {
                        ItemStack stack = workbench.getItemHandler().getStackInSlot(slot);
                        if (!stack.isEmpty()) InventoryHelper.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
                    }
                    for (ItemStack queued : workbench.takeQueuedOutput()) {
                        InventoryHelper.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), queued);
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
    public TileEntity newBlockEntity(IBlockReader level) {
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
            final VoxelShape[] buffer = new VoxelShape[]{VoxelShapes.empty()};
            rotated.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                    buffer[0] = VoxelShapes.or(buffer[0], box(
                            16.0D - (maxZ * 16.0D), minY * 16.0D, minX * 16.0D,
                            16.0D - (minZ * 16.0D), maxY * 16.0D, maxX * 16.0D)));
            rotated = buffer[0];
        }
        return rotated;
    }
}

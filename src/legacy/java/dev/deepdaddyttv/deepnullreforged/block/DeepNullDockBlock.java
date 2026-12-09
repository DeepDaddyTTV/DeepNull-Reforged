package dev.deepdaddyttv.deepnullreforged.block;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.ContainerBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.shapes.ISelectionContext;
import net.minecraft.util.math.shapes.VoxelShape;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;

import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuProvider;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import javax.annotation.Nullable;

public class DeepNullDockBlock extends ContainerBlock {
    /** Which way the dock's cradle points: UP on a floor, DOWN on a ceiling, or the wall's outward side. */
    public static final net.minecraft.state.DirectionProperty FACING = net.minecraft.state.properties.BlockStateProperties.FACING;

    // Shapes below are for a floor dock (FACING UP); the others are turned to match the blockstate model.
    // Follows deepnull_dock.json: a 1 px base plate and the 10x10 cradle on top of it, 3 px tall in all (main line).
    public static final VoxelShape EMPTY_SHAPE = net.minecraft.util.math.shapes.VoxelShapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            box(3.0D, 1.0D, 3.0D, 13.0D, 3.0D, 13.0D));
    // The docked Null is an upright 8 px cube centred 7.7 px up, turning around its vertical axis. Block shapes
    // can't turn with it, so this cross covers every angle of the spin and leaves the four corners open, so
    // clicks there reach whatever is behind the dock.
    public static final VoxelShape FILLED_SHAPE = net.minecraft.util.math.shapes.VoxelShapes.or(EMPTY_SHAPE,
            box(2.0D, 3.0D, 4.0D, 14.0D, 12.0D, 12.0D),
            box(4.0D, 3.0D, 2.0D, 12.0D, 12.0D, 14.0D));
    private static final java.util.Map<net.minecraft.util.Direction, VoxelShape> EMPTY_SHAPES = DockFacing.shapes(EMPTY_SHAPE);
    private static final java.util.Map<net.minecraft.util.Direction, VoxelShape> FILLED_SHAPES = DockFacing.shapes(FILLED_SHAPE);

    public DeepNullDockBlock(AbstractBlock.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.util.Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.state.StateContainer.Builder<net.minecraft.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.item.BlockItemUseContext context) {
        // Like a button or lever: on a floor it points up, on a ceiling down, on a wall out from the wall.
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.util.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, net.minecraft.util.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public TileEntity newBlockEntity(IBlockReader world) { return new DeepNullDockBlockEntity(); }

    @Override
    public BlockRenderType getRenderShape(BlockState state) { return BlockRenderType.MODEL; }

    @Override
    public VoxelShape getShape(BlockState state, IBlockReader world, BlockPos pos, ISelectionContext context) {
        TileEntity tile = world.getBlockEntity(pos);
        net.minecraft.util.Direction facing = state.getValue(FACING);
        return tile instanceof DeepNullDockBlockEntity && !((DeepNullDockBlockEntity) tile).getNull().isEmpty()
                ? FILLED_SHAPES.get(facing) : EMPTY_SHAPES.get(facing);
    }

    /**
     * Main-line controls: a Null in hand docks it; Shift + right-click with an item takes the Null back; Shift +
     * right-click with an empty hand toggles Auto-Export; any other right-click opens the docked DeepNull.
     */
    @Override
    public ActionResultType use(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockRayTraceResult hit) {
        TileEntity tile = world.getBlockEntity(pos);
        if (!(tile instanceof DeepNullDockBlockEntity)) return ActionResultType.PASS;
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) tile;
        ItemStack held = player.getItemInHand(hand);
        boolean docked = !dock.getNull().isEmpty();
        if (!docked && (held.getItem() instanceof DeepNullItem || held.getItem() instanceof DampNullItem)) {
            if (!world.isClientSide) dock.insertNull(held);
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        if (player.isShiftKeyDown()) {
            if (held.isEmpty()) {
                // Only the main hand toggles, so one click never toggles twice.
                if (hand != Hand.MAIN_HAND) return ActionResultType.PASS;
                if (!world.isClientSide) {
                    boolean enabled = dock.toggleAutoExport();
                    player.displayClientMessage(new TranslationTextComponent(enabled
                            ? "message.deepnullreforged.auto_export_on" : "message.deepnullreforged.auto_export_off"), true);
                }
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
            // An Ender Upgrade keeps its own crouch-click on a dock: it links the docked Null to a channel.
            if (held.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) return ActionResultType.PASS;
            dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType upgrade =
                    dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.typeOf(held);
            if (docked && upgrade != null) {
                // Crouch right-click with an upgrade installs it in the docked Null instead of taking the Null out (main line).
                if (!world.isClientSide) {
                    if (dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.installStack(dock.getNull(), held)) {
                        dock.markNullChanged();
                        player.displayClientMessage(new TranslationTextComponent("upgrade." + upgrade.itemId() + ".installed")
                                .withStyle(net.minecraft.util.text.TextFormatting.GREEN), true);
                        if (!player.abilities.instabuild) held.shrink(1);
                    }
                    // An upgrade the Null can't take does nothing (Ryan: like Mekanism).
                }
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
            if (docked) {
                if (!world.isClientSide) {
                    ItemStack removed = dock.removeNull();
                    if (!player.addItem(removed)) player.drop(removed, false);
                }
                return ActionResultType.sidedSuccess(world.isClientSide);
            }
            return ActionResultType.PASS;
        }
        if (docked && (dock.getNull().getItem() instanceof DeepNullItem || dock.getNull().getItem() instanceof DampNullItem) && hand == Hand.MAIN_HAND) {
            if (!world.isClientSide && player instanceof ServerPlayerEntity) DeepNullMenuProvider.openDock((ServerPlayerEntity) player, dock);
            return ActionResultType.sidedSuccess(world.isClientSide);
        }
        return ActionResultType.PASS;
    }

    @Override
    public void onRemove(BlockState oldState, World world, BlockPos pos, BlockState newState, boolean moving) {
        if (oldState.getBlock() != newState.getBlock()) {
            TileEntity tile = world.getBlockEntity(pos);
            if (tile instanceof DeepNullDockBlockEntity) {
                ItemStack stored = ((DeepNullDockBlockEntity) tile).removeNull();
                if (!stored.isEmpty()) popResource(world, pos, stored);
            }
        }
        super.onRemove(oldState, world, pos, newState, moving);
    }
}

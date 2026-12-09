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
import net.minecraft.ChatFormatting;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuProvider;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import javax.annotation.Nullable;

public class DeepNullDockBlock extends BaseEntityBlock {
    // Follows deepnull_dock.json: a 1 px base plate and the 10x10 cradle on top of it, 3 px tall in all (main line).
    public static final VoxelShape EMPTY_SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            box(3.0D, 1.0D, 3.0D, 13.0D, 3.0D, 13.0D));
    // The docked Null is an upright 8 px cube centred 7.7 px up, turning around its vertical axis. Block shapes
    // can't turn with it, so this cross covers every angle of the spin and leaves the four corners open, so
    // clicks there reach whatever is behind the dock.
    public static final VoxelShape FILLED_SHAPE = net.minecraft.world.phys.shapes.Shapes.or(
            EMPTY_SHAPE,
            box(2.0D, 3.0D, 4.0D, 14.0D, 12.0D, 12.0D),
            box(4.0D, 3.0D, 2.0D, 12.0D, 12.0D, 14.0D));
    /** Which way the dock's cradle points: UP on a floor, DOWN on a ceiling, or the wall's outward side. */
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING =
            net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
    // The shapes above are for a floor dock (FACING UP); the others are turned to match the blockstate model.
    private static final java.util.Map<net.minecraft.core.Direction, VoxelShape> EMPTY_SHAPES = DockFacing.shapes(EMPTY_SHAPE);
    private static final java.util.Map<net.minecraft.core.Direction, VoxelShape> FILLED_SHAPES = DockFacing.shapes(FILLED_SHAPE);

    public DeepNullDockBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        // Like a button or lever: on a floor it points up, on a ceiling down, on a wall out from the wall.
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockGetter world) { return new DeepNullDockBlockEntity(); }

    @Override
    public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        BlockEntity tile = world.getBlockEntity(pos);
        net.minecraft.core.Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : net.minecraft.core.Direction.UP;
        return tile instanceof DeepNullDockBlockEntity && !((DeepNullDockBlockEntity) tile).getNull().isEmpty()
                ? FILLED_SHAPES.get(facing) : EMPTY_SHAPES.get(facing);
    }

    /**
     * Main-line controls: a Null in hand docks it; Shift + right-click with an item takes the Null back; Shift +
     * right-click with an empty hand toggles Auto-Export; any other right-click opens the docked DeepNull.
     */
    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockEntity tile = world.getBlockEntity(pos);
        if (!(tile instanceof DeepNullDockBlockEntity)) return InteractionResult.PASS;
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) tile;
        ItemStack held = player.getItemInHand(hand);
        boolean docked = !dock.getNull().isEmpty();
        if (!docked && (held.getItem() instanceof DeepNullItem || held.getItem() instanceof DampNullItem)) {
            if (!world.isClientSide) dock.insertNull(held);
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        if (player.isShiftKeyDown()) {
            if (held.isEmpty()) {
                // Only the main hand toggles, so one click never toggles twice.
                if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
                if (!world.isClientSide) {
                    boolean enabled = dock.toggleAutoExport();
                    player.displayClientMessage(new TranslatableComponent(enabled
                            ? "message.deepnullreforged.auto_export_on" : "message.deepnullreforged.auto_export_off"), true);
                }
                return InteractionResult.sidedSuccess(world.isClientSide);
            }
            // An Ender Upgrade keeps its own crouch-click on a dock: it links the docked Null to a channel.
            if (held.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) return InteractionResult.PASS;
            return docked ? sneakUseWithItem(world, dock, player, held) : InteractionResult.PASS;
        }
        if (docked && (dock.getNull().getItem() instanceof DeepNullItem || dock.getNull().getItem() instanceof DampNullItem) && hand == InteractionHand.MAIN_HAND) {
            if (!world.isClientSide && player instanceof ServerPlayer) DeepNullMenuProvider.openDock((ServerPlayer) player, dock);
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        return InteractionResult.PASS;
    }

    /** Hands the docked Null to the player, or drops it when their inventory is full. */
    public static InteractionResult retrieveNull(Level world, DeepNullDockBlockEntity dock, Player player) {
        if (!world.isClientSide) {
            ItemStack removed = dock.removeNull();
            if (!player.addItem(removed)) player.drop(removed, false);
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
    }

    /**
     * Vanilla skips Block.use while sneaking with an item in hand, so Shift + right-click with an item would never
     * reach the dock. This callback runs before that check on both sides and takes the Null back itself.
     */
    public static void registerSneakRetrieval() {
        UseBlockCallback.EVENT.register(DeepNullDockBlock::sneakRetrieve);
    }

    public static InteractionResult sneakRetrieve(Player player, Level world, InteractionHand hand, BlockHitResult hit) {
        if (!player.isSecondaryUseActive() || player.isSpectator() || player.getItemInHand(hand).isEmpty()) return InteractionResult.PASS;
        // An Ender Upgrade keeps its own crouch-click on a dock: it links the docked Null to a channel.
        if (player.getItemInHand(hand).getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) return InteractionResult.PASS;
        BlockEntity tile = world.getBlockEntity(hit.getBlockPos());
        if (!(tile instanceof DeepNullDockBlockEntity) || ((DeepNullDockBlockEntity) tile).getNull().isEmpty()) return InteractionResult.PASS;
        return sneakUseWithItem(world, (DeepNullDockBlockEntity) tile, player, player.getItemInHand(hand));
    }

    /**
     * Crouch right-click on a docked Null with an item: an upgrade is installed in the docked Null (main line),
     * anything else takes the Null back.
     */
    private static InteractionResult sneakUseWithItem(Level world, DeepNullDockBlockEntity dock, Player player, ItemStack held) {
        DeepNullUpgradeType upgrade = DeepNullUpgrades.typeOf(held);
        if (upgrade == null) return retrieveNull(world, dock, player);
        if (!world.isClientSide) {
            if (DeepNullUpgrades.installStack(dock.getNull(), held)) {
                dock.markNullChanged();
                player.displayClientMessage(new TranslatableComponent("upgrade." + upgrade.itemId() + ".installed")
                        .withStyle(ChatFormatting.GREEN), true);
                if (!player.abilities.instabuild) held.shrink(1);
            }
            // An upgrade the Null can't take does nothing (like Mekanism).
        }
        return InteractionResult.sidedSuccess(world.isClientSide);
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

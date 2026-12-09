package dev.deepdaddyttv.deepnullreforged.block;

import net.minecraft.network.chat.TranslatableComponent;
import dev.deepdaddyttv.deepnullreforged.compat.Stacks;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import net.minecraft.ChatFormatting;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuOpener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import dev.deepdaddyttv.deepnullreforged.compat.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.level.material.MaterialColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidAttributes;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;

import java.util.NoSuchElementException;

public class DeepNullDockBlock extends BaseEntityBlock {
    /** Which way the dock's cradle points: UP on a floor, DOWN on a ceiling, or the wall's outward side. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    // Shapes below are for a floor dock (FACING UP); the others are turned to match the blockstate model.
    // Follows deepnull_dock.json: a 1 px base plate and the 10x10 cradle on top of it, 3 px tall in all.
    public static final VoxelShape EMPTY_SHAPE = Shapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            box(3.0D, 1.0D, 3.0D, 13.0D, 3.0D, 13.0D));
    // The docked Null is an upright 8 px cube centred 7.7 px up, turning around its vertical axis. Block shapes
    // can't turn with it, so this cross covers every angle of the spin and leaves the four corners open, so
    // clicks there reach whatever is behind the dock.
    public static final VoxelShape FILLED_SHAPE = Shapes.or(
            EMPTY_SHAPE,
            box(2.0D, 3.0D, 4.0D, 14.0D, 12.0D, 12.0D),
            box(4.0D, 3.0D, 2.0D, 12.0D, 12.0D, 14.0D));
    private static final VoxelShape FULL_SUPPORT_SHAPE = Shapes.block();
    private static final Map<Direction, VoxelShape> EMPTY_SHAPES = DockFacing.shapes(EMPTY_SHAPE);
    private static final Map<Direction, VoxelShape> FILLED_SHAPES = DockFacing.shapes(FILLED_SHAPE);

    public DeepNullDockBlock() {
        this(BlockBehaviour.Properties.of(Material.METAL, MaterialColor.METAL).requiresCorrectToolForDrops().strength(5.0F, 6.0F).noOcclusion());
    }

    private DeepNullDockBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Like a button or lever: on a floor it points up, on a ceiling down, on a wall out from the wall.
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        Direction facing = state.getValue(FACING);
        if (blockEntity instanceof DeepNullDockBlockEntity dock && dock.hasStoredDeepNull()) {
            return FILLED_SHAPES.get(facing);
        }
        return EMPTY_SHAPES.get(facing);
    }

    @Override
    public VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return FULL_SUPPORT_SHAPE;
    }

    @Override
    public float getDestroyProgress(BlockState state, net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos) {
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness == -1.0F) {
            return 0.0F;
        }
        boolean pickaxeLikeTool = player.getMainHandItem().canPerformAction(ToolActions.PICKAXE_DIG);
        float destroySpeed;
        try {
            destroySpeed = player.getDestroySpeed(state);
        } catch (NoSuchElementException ignored) {
            destroySpeed = player.getMainHandItem().getDestroySpeed(state);
        }
        if (pickaxeLikeTool && destroySpeed > 1.0F) {
            return destroySpeed / hardness / 7.5F;
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        ItemStack held = player.getItemInHand(hand);
        ItemInteractionResult itemResult = held.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : useItemOn(held, state, level, pos, player, hand, hitResult);
        if (!itemResult.fallsThrough(hand)) {
            return itemResult.result();
        }
        return useWithoutItem(state, level, pos, player, hitResult);
    }

    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        // Minecraft calls this even for an empty stack; let useWithoutItem handle empty-hand clicks.
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!dock.hasStoredDeepNull() && stack.getItem() instanceof DeepNullItem) {
            if (level.isClientSide) {
                dock.setStoredDeepNullClient(stack);
            } else {
                dock.setStoredDeepNull(stack.copy());
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (player.isShiftKeyDown() && stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the Ender Upgrade's own crouch-click links the docked Null
        }

        if (dock.hasStoredDeepNull() && player.isShiftKeyDown() && UpgradeInstall.isUpgrade(stack)) {
            // Crouch right-click with an upgrade installs it in the docked Null instead of taking the Null out.
            // An upgrade the Null can't take does nothing (Ryan: like Mekanism).
            if (!level.isClientSide) {
                if (UpgradeInstall.tryInstall(dock.getStoredDeepNull(), stack, level.registryAccess(), false)) {
                    dock.markStoredDeepNullChanged();
                    UpgradeInstall.tell(player, UpgradeInstall.installedMessage(stack).withStyle(ChatFormatting.GREEN));
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (dock.hasStoredDeepNull() && player.isShiftKeyDown()) {
            if (level.isClientSide) {
                dock.setStoredDeepNullClient(ItemStack.EMPTY);
            } else {
                ItemStack stored = dock.removeStoredDeepNull();
                if (!player.addItem(stored)) {
                    player.drop(stored, false);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (dock.hasStoredDeepNull()) {
            FluidContainerTransfer transfer = transferFluidContainerWithDockedDampNull(dock, stack, level.isClientSide);
            if (transfer != null) {
                if (!level.isClientSide) {
                    player.setItemInHand(hand, transfer.heldStack());
                    if (!transfer.returnedContainer().isEmpty() && !player.addItem(transfer.returnedContainer())) {
                        player.drop(transfer.returnedContainer(), false);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }

        if (dock.hasStoredDeepNull() && player instanceof ServerPlayer serverPlayer) {
            DeepNullMenuOpener.openDock(serverPlayer, dock);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock)) {
            return InteractionResult.PASS;
        }

        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                boolean enabled = dock.toggleAutoExport();
                Component message = new TranslatableComponent(
                        enabled ? "message.deepnullreforged.auto_export_on" : "message.deepnullreforged.auto_export_off"
                );
                if (player instanceof ServerPlayer serverPlayer) {
                    serverPlayer.displayClientMessage(message, true);
                } else {
                    player.sendMessage(message, net.minecraft.Util.NIL_UUID);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (dock.hasStoredDeepNull() && player instanceof ServerPlayer serverPlayer) {
            DeepNullMenuOpener.openDock(serverPlayer, dock);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            ItemStack generatorBuffer = dock.getGeneratorBuffer().copy();
            if (dock.hasStoredDeepNull()) {
                popResource(level, pos, dock.removeStoredDeepNull());
            }
            if (!generatorBuffer.isEmpty()) {
                popResource(level, pos, generatorBuffer);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeepNullDockBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        return createTickerHelper(blockEntityType, dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities.DEEP_NULL_DOCK.get(), DeepNullDockBlockEntity::serverTick);
    }

    public static @Nullable FluidContainerTransfer transferFluidContainerWithDockedDampNull(
            DeepNullDockBlockEntity dock,
            ItemStack heldStack,
            boolean simulate
    ) {
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !inventory.supportsFluidStorage() || heldStack.isEmpty()) {
            return null;
        }

        ItemStack working = Stacks.copyWithCount(heldStack, 1);
        IFluidHandlerItem itemHandler = FluidUtil.getFluidHandler(working).orElse(null);
        FluidStack contained = itemHandler == null
                ? FluidStack.EMPTY
                : FluidUtil.getFluidContained(working).orElseGet(() -> firstFluidIn(itemHandler));
        boolean rawBucket = false;
        if (contained.isEmpty() && working.getItem() instanceof BucketItem bucketItem && bucketItem.getFluid() != Fluids.EMPTY) {
            contained = new FluidStack(bucketItem.getFluid(), FluidAttributes.BUCKET_VOLUME);
            rawBucket = true;
        }

        if (!contained.isEmpty()) {
            int targetSlot = inventory.findFluidInsertSlot(contained);
            if (targetSlot < 0) {
                return null;
            }

            if (rawBucket) {
                if (inventory.fillFluid(targetSlot, contained, simulate) != contained.getAmount()) {
                    return null;
                }
            } else {
                DeepNullFluidHandler targetHandler = new DeepNullFluidHandler(inventory, ItemStack.EMPTY, targetSlot);
                FluidStack transferred = FluidUtil.tryFluidTransfer(targetHandler, itemHandler, contained.getAmount(), !simulate);
                if (transferred.isEmpty()) {
                    return null;
                }
            }

            if (!simulate && inventory.getSelectedSlot() != targetSlot) {
                inventory.setSelectedSlot(targetSlot);
            }
            if (rawBucket) {
                return finishFluidContainerTransfer(heldStack, new ItemStack(Items.BUCKET));
            }
            return finishFluidContainerTransfer(heldStack, itemHandler.getContainer());
        }

        if (itemHandler == null) {
            return null;
        }

        int sourceSlot = resolveDockedFluidSourceSlot(inventory);
        if (sourceSlot < 0) {
            return null;
        }

        DeepNullFluidHandler sourceHandler = new DeepNullFluidHandler(inventory, ItemStack.EMPTY, sourceSlot);
        FluidStack selectedFluid = inventory.getFluidInSlot(sourceSlot);
        FluidStack transferred = FluidUtil.tryFluidTransfer(itemHandler, sourceHandler, Math.min(selectedFluid.getAmount(), FluidAttributes.BUCKET_VOLUME), !simulate);
        if (transferred.isEmpty()) {
            return null;
        }

        if (!simulate && inventory.getSelectedSlot() != sourceSlot) {
            inventory.setSelectedSlot(sourceSlot);
        }
        return finishFluidContainerTransfer(heldStack, itemHandler.getContainer());
    }

    private static FluidContainerTransfer finishFluidContainerTransfer(ItemStack heldStack, ItemStack transformedContainer) {
        if (heldStack.getCount() == 1) {
            return new FluidContainerTransfer(transformedContainer.copy(), ItemStack.EMPTY);
        }
        return new FluidContainerTransfer(Stacks.copyWithCount(heldStack, heldStack.getCount() - 1), transformedContainer.copy());
    }

    private static int resolveDockedFluidSourceSlot(DeepNullInventory inventory) {
        int selectedSlot = inventory.getSelectedSlot();
        if (selectedSlot >= 0 && selectedSlot < inventory.getFluidSlotCount() && !inventory.getFluidInSlot(selectedSlot).isEmpty()) {
            return selectedSlot;
        }
        for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
            if (!inventory.getFluidInSlot(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private static FluidStack firstFluidIn(IFluidHandlerItem itemHandler) {
        for (int tank = 0; tank < itemHandler.getTanks(); tank++) {
            FluidStack fluidInTank = itemHandler.getFluidInTank(tank);
            if (!fluidInTank.isEmpty()) {
                return fluidInTank;
            }
        }
        return FluidStack.EMPTY;
    }

    public record FluidContainerTransfer(ItemStack heldStack, ItemStack returnedContainer) {
    }
}

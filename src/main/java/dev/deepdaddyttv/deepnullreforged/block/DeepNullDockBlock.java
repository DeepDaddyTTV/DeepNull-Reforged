package dev.deepdaddyttv.deepnullreforged.block;

import net.minecraft.ChatFormatting;
import dev.deepdaddyttv.deepnullreforged.api.DockableNull;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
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
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;
import org.jetbrains.annotations.Nullable;

import java.util.NoSuchElementException;

public class DeepNullDockBlock extends BaseEntityBlock {
    public static final MapCodec<DeepNullDockBlock> CODEC = simpleCodec(DeepNullDockBlock::new);
    /** Which way the dock's cradle points: UP on a floor, DOWN on a ceiling, or the wall's outward side. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    // Shapes below are for a floor dock (FACING UP); the others are turned to match the blockstate model.
    // Hugs deepnull_dock.json element for element (the side lights, which sit outside the block, left out).
    public static final VoxelShape EMPTY_SHAPE = Shapes.or(
            Shapes.empty(),
            box(0.0D, 0.0D, 0.0D, 16.0D, 1.5D, 16.0D), // Base
            box(0.0D, 1.5D, 0.0D, 16.0D, 2.0D, 1.0D), // Rim-N
            box(0.0D, 1.5D, 15.0D, 16.0D, 2.0D, 16.0D), // Rim-S
            box(0.0D, 1.5D, 1.0D, 1.0D, 2.0D, 15.0D), // Rim-W
            box(15.0D, 1.5D, 1.0D, 16.0D, 2.0D, 15.0D), // Rim-E
            box(1.0D, 1.5D, 1.0D, 15.0D, 1.75D, 15.0D), // Deck
            box(0.5D, 1.75D, 0.5D, 2.5D, 5.0D, 2.5D), // Post-NW
            box(0.25D, 5.0D, 0.25D, 2.75D, 5.5D, 2.75D), // Post-Cap-NW
            box(13.5D, 1.75D, 0.5D, 15.5D, 5.0D, 2.5D), // Post-NE
            box(13.25D, 5.0D, 0.25D, 15.75D, 5.5D, 2.75D), // Post-Cap-NE
            box(0.5D, 1.75D, 13.5D, 2.5D, 5.0D, 15.5D), // Post-SW
            box(0.25D, 5.0D, 13.25D, 2.75D, 5.5D, 15.75D), // Post-Cap-SW
            box(13.5D, 1.75D, 13.5D, 15.5D, 5.0D, 15.5D), // Post-SE
            box(13.25D, 5.0D, 13.25D, 15.75D, 5.5D, 15.75D), // Post-Cap-SE
            box(3.5D, 1.75D, 3.5D, 12.5D, 2.75D, 12.5D), // Cradle
            box(3.5D, 2.75D, 3.5D, 12.5D, 3.0D, 4.5D), // Cradle-Ring-N
            box(3.5D, 2.75D, 11.5D, 12.5D, 3.0D, 12.5D), // Cradle-Ring-S
            box(3.5D, 2.75D, 4.5D, 4.5D, 3.0D, 11.5D), // Cradle-Ring-W
            box(11.5D, 2.75D, 4.5D, 12.5D, 3.0D, 11.5D), // Cradle-Ring-E
            box(4.5D, 2.75D, 4.5D, 11.5D, 2.9D, 11.5D) // Core-Plate
    ).optimize();
    // The docked Null is an 8 px cube centred 7.68 px up, turning around its vertical axis. Its outline is the cube
    // itself, so the empty space round the spinning corners shows and clicks there reach past it.
    public static final VoxelShape FILLED_SHAPE = Shapes.or(
            EMPTY_SHAPE,
            box(4.0D, 3.68D, 4.0D, 12.0D, 11.68D, 12.0D)).optimize();
    // replaceBlocksWithLegacy: the original dock, a 1 px base plate and the 10x10 cradle, 3 px tall in all.
    private static final VoxelShape LEGACY_EMPTY_SHAPE = Shapes.or(
            box(0.0D, 0.0D, 0.0D, 16.0D, 1.0D, 16.0D),
            box(3.0D, 1.0D, 3.0D, 13.0D, 3.0D, 13.0D));
    // Like the 5.0.0 dock: the docked Null's outline is its 8 px cube, not the old spin cross.
    private static final VoxelShape LEGACY_FILLED_SHAPE = Shapes.or(
            LEGACY_EMPTY_SHAPE,
            box(4.0D, 3.68D, 4.0D, 12.0D, 11.68D, 12.0D));
    private static final Map<Direction, VoxelShape> LEGACY_EMPTY_SHAPES = DockFacing.shapes(LEGACY_EMPTY_SHAPE);
    private static final Map<Direction, VoxelShape> LEGACY_FILLED_SHAPES = DockFacing.shapes(LEGACY_FILLED_SHAPE);
    private static final VoxelShape FULL_SUPPORT_SHAPE = Shapes.block();
    private static final Map<Direction, VoxelShape> EMPTY_SHAPES = DockFacing.shapes(EMPTY_SHAPE);
    private static final Map<Direction, VoxelShape> FILLED_SHAPES = DockFacing.shapes(FILLED_SHAPE);

    public DeepNullDockBlock() {
        this(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).requiresCorrectToolForDrops().strength(5.0F, 6.0F).noOcclusion());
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
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        Direction facing = state.getValue(FACING);
        boolean legacy = dev.deepdaddyttv.deepnullreforged.DeepNullConfig.replaceBlocksWithLegacy();
        if (blockEntity instanceof DeepNullDockBlockEntity dock && dock.hasDockedNull()) {
            return (legacy ? LEGACY_FILLED_SHAPES : FILLED_SHAPES).get(facing);
        }
        return (legacy ? LEGACY_EMPTY_SHAPES : EMPTY_SHAPES).get(facing);
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return FULL_SUPPORT_SHAPE;
    }

    @Override
    protected float getDestroyProgress(BlockState state, net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock && !mayBreak(player, dock)) {
            return 0.0F;
        }
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness == -1.0F) {
            return 0.0F;
        }
        boolean pickaxeLikeTool = player.getMainHandItem().canPerformAction(ItemAbilities.PICKAXE_DIG);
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

    /**
     * Breaking a dock drops its Null, so it follows Dock Access too. An operator in Creative can always break one, to
     * clear a dock whose owner is gone.
     */
    public static boolean mayBreak(Player player, DeepNullDockBlockEntity dock) {
        return dock.allowsPlayer(player) || player.canUseGameMasterBlocks();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        // Minecraft calls this even for an empty stack; let useWithoutItem handle empty-hand clicks.
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (!dock.allowsPlayer(player) && (dock.hasDockedNull() || dock.canAcceptDeepNull(stack)
                || stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem)) {
            dock.refuse(player);
            return ItemInteractionResult.CONSUME;
        }

        if (dock.getStoredDeepNull().getItem() instanceof DockableNull addOn) {
            InteractionResult result = addOn.useItemOnDocked(player, hand, stack, dock);
            if (result != InteractionResult.PASS) {
                return itemResult(result);
            }
        }

        if (dock.canAcceptDeepNull(stack)) {
            if (level.isClientSide) {
                dock.setStoredDeepNullClient(stack);
            } else {
                dock.setStoredDeepNull(stack.copy());
                player.setItemInHand(hand, stack.copyWithCount(stack.getCount() - 1)); // an add-on's Null may stack
                if (dock.hasStoredDeepNull()) {
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.DOCKED, dock.getStoredDeepNull());
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem) {
            // Crouch right-click copies this dock's side settings onto the Synchronizer; right-click pastes them.
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.storeDockSides(stack, dock.packSideModes(), dock.getTransferLimit(), dock.fluidTransferLimit());
                    tellOverlay(player, Component.translatable("dn.dock_side.copied").withStyle(ChatFormatting.AQUA));
                }
                return level.isClientSide ? ItemInteractionResult.SUCCESS : ItemInteractionResult.CONSUME;
            }
            Integer sides = dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.getDockSides(stack);
            if (sides != null) {
                if (!level.isClientSide) {
                    dock.applySideModes(sides);
                    dock.setTransferLimit(dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.getDockLimit(stack));
                    dock.setFluidTransferLimit(dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem.getDockFluidLimit(stack));
                    tellOverlay(player, Component.translatable("dn.dock_side.pasted").withStyle(ChatFormatting.AQUA));
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.SYNC_PASTE);
                }
                return level.isClientSide ? ItemInteractionResult.SUCCESS : ItemInteractionResult.CONSUME;
            }
        }

        if (player.isShiftKeyDown() && stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the Ender Upgrade's own crouch-click links the docked Null
        }

        if (dock.hasStoredDeepNull() && player.isShiftKeyDown() && UpgradeInstall.isUpgrade(stack)) {
            // Crouch right-click with an upgrade installs it in the docked Null instead of taking the Null out.
            // An upgrade the Null can't take does nothing (like Mekanism).
            if (!level.isClientSide) {
                if (UpgradeInstall.tryInstall(dock.getStoredDeepNull(), stack, level.registryAccess(), false)) {
                    dock.markStoredDeepNullChanged();
                    UpgradeInstall.tell(player, UpgradeInstall.installedMessage(stack).withStyle(ChatFormatting.GREEN));
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.audit(player, dock.createInventory());
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        if (dock.hasDockedNull() && player.isShiftKeyDown()) {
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

        if (dock.hasDockedNull() && player instanceof ServerPlayer serverPlayer) {
            DeepNullMenuOpener.openDock(serverPlayer, dock);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static ItemInteractionResult itemResult(InteractionResult result) {
        return switch (result) {
            case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemInteractionResult.SUCCESS;
            case CONSUME -> ItemInteractionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemInteractionResult.CONSUME_PARTIAL;
            case PASS -> ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            case FAIL -> ItemInteractionResult.FAIL;
        };
    }

    private static void tellOverlay(Player player, Component message) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.displayClientMessage(message, true);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel && !oldState.is(this)) {
            dev.deepdaddyttv.deepnullreforged.controller.DockRegistry.add(serverLevel, pos);
        }
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        // A floor or ceiling dock's Top face points the way its placer was facing.
        if (placer != null && level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            dock.setTopDirection(placer.getDirection());
            if (placer instanceof net.minecraft.world.entity.player.Player player) {
                dock.setOwner(player.getUUID());
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock)) {
            return InteractionResult.PASS;
        }

        if (dock.hasDockedNull() && !dock.allowsPlayer(player)) {
            dock.refuse(player);
            return InteractionResult.CONSUME;
        }

        if (player.isShiftKeyDown()) {
            // Crouch with an empty hand takes the docked Null back, as it does with an item in hand. What each side
            // pushes or lets through is set in the Dock Sides panel.
            if (!dock.hasDockedNull()) {
                return InteractionResult.PASS;
            }
            if (level.isClientSide) {
                dock.setStoredDeepNullClient(ItemStack.EMPTY);
            } else {
                ItemStack stored = dock.removeStoredDeepNull();
                if (!player.addItem(stored)) {
                    player.drop(stored, false);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (dock.hasDockedNull() && player instanceof ServerPlayer serverPlayer) {
            DeepNullMenuOpener.openDock(serverPlayer, dock);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        return InteractionResult.SUCCESS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            // Only a broken dock leaves the Controller's dock index; an unloading chunk keeps its docks listed.
            dev.deepdaddyttv.deepnullreforged.controller.DockRegistry.remove(serverLevel, pos);
        }
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            ItemStack generatorBuffer = dock.getGeneratorBuffer().copy();
            if (dock.hasDockedNull()) {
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

        ItemStack working = heldStack.copyWithCount(1);
        IFluidHandlerItem itemHandler = FluidUtil.getFluidHandler(working).orElse(null);
        FluidStack contained = itemHandler == null
                ? FluidStack.EMPTY
                : FluidUtil.getFluidContained(working).orElseGet(() -> firstFluidIn(itemHandler));
        boolean rawBucket = false;
        if (contained.isEmpty() && working.getItem() instanceof BucketItem bucketItem && bucketItem.content != Fluids.EMPTY) {
            contained = new FluidStack(bucketItem.content, FluidType.BUCKET_VOLUME);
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
        FluidStack transferred = FluidUtil.tryFluidTransfer(itemHandler, sourceHandler, Math.min(selectedFluid.getAmount(), FluidType.BUCKET_VOLUME), !simulate);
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
        return new FluidContainerTransfer(heldStack.copyWithCount(heldStack.getCount() - 1), transformedContainer.copy());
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

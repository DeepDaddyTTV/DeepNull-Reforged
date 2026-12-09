package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.network.DampNullTanksPacket;
import dev.deepdaddyttv.deepnullreforged.network.DeepNullNetwork;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.BucketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.fluid.Fluids;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.fml.network.PacketDistributor;

import javax.annotation.Nullable;

/**
 * The DampNull's tank screen (main line): the player inventory plus the Null's tanks, held or docked. Tanks are not
 * slots; the server reads them from the live stack and sends them to the client whenever they change.
 */
public class DampNullMenu extends Container {
    public static final String SELECTED_TANK_TAG = DeepNullItem.SELECTED_SLOT_TAG;
    private final DeepNullTier tier;
    private final Hand hand;
    @Nullable
    private final BlockPos dockPos;
    private final PlayerEntity menuPlayer;
    private long lastStorageNonce = Long.MIN_VALUE;

    // What the client shows, and what the server last sent.
    private FluidStack[] tanks = new FluidStack[0];
    private String[] gasIds = new String[0];
    private long[] gasAmounts = new long[0];
    private int selectedTank = -1;
    private int outputMode;
    private int capacity;

    public DampNullMenu(int id, PlayerInventory inventory, DeepNullTier tier, Hand hand, @Nullable BlockPos dockPos) {
        super(ModContent.DAMP_NULL_MENU.get(), id);
        this.tier = tier;
        this.hand = hand;
        this.dockPos = dockPos;
        this.menuPlayer = inventory.player;
        this.capacity = tier.fluidCapacity();
        addPlayerSlots(inventory);
    }

    public static DampNullMenu fromNetwork(int id, PlayerInventory inventory, PacketBuffer buffer) {
        int source = buffer.readUnsignedByte();
        DeepNullTier tier = DeepNullTier.byId(buffer.readUnsignedByte());
        if (source == DeepNullMenu.DOCK_SOURCE) return new DampNullMenu(id, inventory, tier, Hand.MAIN_HAND, buffer.readBlockPos());
        return new DampNullMenu(id, inventory, tier, source == 0 ? Hand.MAIN_HAND : Hand.OFF_HAND, null);
    }

    /** Opens the tank screen for the DampNull held in {@code hand}. */
    public static void openHeld(ServerPlayerEntity player, final Hand hand) {
        final ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof DampNullItem)) return;
        final DeepNullTier tier = ((DampNullItem) held.getItem()).getTier();
        NetworkHooks.openGui(player, provider(held.getHoverName(), (id, inventory) -> new DampNullMenu(id, inventory, tier, hand, null)), buffer -> {
            buffer.writeByte(hand == Hand.MAIN_HAND ? 0 : 1);
            buffer.writeByte(tier.id());
        });
    }

    /** Opens the tank screen for the DampNull in a docking station. */
    public static void openDocked(ServerPlayerEntity player, final DeepNullDockBlockEntity dock) {
        ItemStack docked = dock.getNull();
        if (!(docked.getItem() instanceof DampNullItem)) return;
        final DeepNullTier tier = ((DampNullItem) docked.getItem()).getTier();
        final BlockPos pos = dock.getBlockPos();
        NetworkHooks.openGui(player, provider(new TranslationTextComponent("block.deepnullreforged.deepnull_dock"),
                (id, inventory) -> new DampNullMenu(id, inventory, tier, Hand.MAIN_HAND, pos)), buffer -> {
            buffer.writeByte(DeepNullMenu.DOCK_SOURCE);
            buffer.writeByte(tier.id());
            buffer.writeBlockPos(pos);
        });
    }

    private interface Factory {
        Container create(int id, PlayerInventory inventory);
    }

    private static INamedContainerProvider provider(final ITextComponent title, final Factory factory) {
        return new INamedContainerProvider() {
            @Override
            public ITextComponent getDisplayName() {
                return title;
            }

            @Override
            public Container createMenu(int id, PlayerInventory inventory, PlayerEntity player) {
                return factory.create(id, inventory);
            }
        };
    }

    private void addPlayerSlots(final PlayerInventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, DeepNullLayout.x(col), DeepNullLayout.playerY(tier.rows(), row)));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int playerSlot = col;
            addSlot(new Slot(inventory, col, DeepNullLayout.x(col), DeepNullLayout.hotbarY(tier.rows())) {
                @Override
                public boolean mayPickup(PlayerEntity player) {
                    return dockPos != null || !(hand == Hand.MAIN_HAND && inventory.selected == playerSlot);
                }
            });
        }
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public Hand getHand() {
        return hand;
    }

    @Nullable
    public BlockPos getDockPos() {
        return dockPos;
    }

    /** The live DampNull this menu works on (server), or the client's copy of it. */
    public ItemStack owner() {
        if (dockPos != null) {
            TileEntity tile = menuPlayer.level.getBlockEntity(dockPos);
            return tile instanceof DeepNullDockBlockEntity ? ((DeepNullDockBlockEntity) tile).getNull() : ItemStack.EMPTY;
        }
        return menuPlayer.getItemInHand(hand);
    }

    @Nullable
    public DampNullFluidHandler handler() {
        ItemStack owner = owner();
        return owner.getItem() instanceof DampNullItem ? ((DampNullItem) owner.getItem()).createHandler(owner) : null;
    }

    // ---- Client view ----

    public int tankCount() {
        return tanks.length;
    }

    public FluidStack tank(int tank) {
        return tank >= 0 && tank < tanks.length ? tanks[tank] : FluidStack.EMPTY;
    }

    /** The Mekanism gas id in a tank, or "" when it holds none. */
    public String gasId(int tank) {
        return tank >= 0 && tank < gasIds.length ? gasIds[tank] : "";
    }

    public long gasAmount(int tank) {
        return tank >= 0 && tank < gasAmounts.length ? gasAmounts[tank] : 0L;
    }

    public int selectedTank() {
        return selectedTank;
    }

    public void setSelectedTankLocally(int tank) {
        selectedTank = tank;
    }

    public TransferOutputMode outputMode() {
        return TransferOutputMode.byId(outputMode);
    }

    public void setOutputModeLocally(TransferOutputMode mode) {
        outputMode = mode.ordinal();
    }

    public int capacity() {
        return capacity;
    }

    public void acceptTanks(FluidStack[] tanks, String[] gasIds, long[] gasAmounts, int selectedTank, int outputMode, int capacity) {
        this.tanks = tanks;
        this.gasIds = gasIds;
        this.gasAmounts = gasAmounts;
        this.selectedTank = selectedTank;
        this.outputMode = outputMode;
        this.capacity = capacity;
    }

    // ---- Server ----

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(menuPlayer instanceof ServerPlayerEntity)) return;
        DampNullFluidHandler handler = handler();
        if (handler == null) return;
        FluidStack[] current = new FluidStack[handler.visibleTanks()];
        String[] gases = new String[current.length];
        long[] amounts = new long[current.length];
        for (int tank = 0; tank < current.length; tank++) {
            current[tank] = handler.getFluidInTank(tank);
            String gas = handler.gasIn(tank);
            gases[tank] = gas == null ? "" : gas;
            amounts[tank] = gas == null ? 0L : handler.gasAmount(tank);
        }
        int selected = owner().getOrCreateTag().getInt(SELECTED_TANK_TAG);
        int mode = NullTransfers.outputMode(owner()).ordinal();
        int cap = tier.fluidCapacity();
        if (sameTanks(current, tanks) && java.util.Arrays.equals(gases, gasIds) && java.util.Arrays.equals(amounts, gasAmounts) && selected == selectedTank && mode == outputMode && cap == capacity) return;
        acceptTanks(current, gases, amounts, selected, mode, cap);
        DeepNullNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> (ServerPlayerEntity) menuPlayer),
                new DampNullTanksPacket(containerId, current, gases, amounts, selected, mode, cap));
    }

    private static boolean sameTanks(FluidStack[] first, FluidStack[] second) {
        if (first.length != second.length) return false;
        for (int i = 0; i < first.length; i++) {
            if (!first[i].isFluidStackIdentical(second[i])) return false;
        }
        return true;
    }

    private void markChanged() {
        if (dockPos != null) {
            TileEntity tile = menuPlayer.level.getBlockEntity(dockPos);
            if (tile instanceof DeepNullDockBlockEntity) ((DeepNullDockBlockEntity) tile).markNullChanged();
        }
        broadcastChanges();
    }

    /** Swap, merge, clear and select from the screen's shortcut rail; true when something changed. */
    public boolean applyStorageAction(long nonce, int actionId, int source, int target) {
        NullStorageAction action = NullStorageAction.byId(actionId);
        DampNullFluidHandler handler = handler();
        if (action == null || handler == null || nonce <= lastStorageNonce) return false;
        lastStorageNonce = nonce;
        int count = handler.visibleTanks();
        if (source < 0 || source >= count || target < 0 || target >= count) return false;
        boolean success;
        switch (action) {
            case SWAP:
                success = handler.swapTanks(source, target);
                break;
            case MERGE:
                success = handler.mergeTanks(source, target);
                break;
            case CLEAR:
                success = source == target && handler.clearTank(target);
                break;
            case SELECT:
                owner().getOrCreateTag().putInt(SELECTED_TANK_TAG, target);
                success = true;
                break;
            default:
                success = false;
        }
        if (success) markChanged();
        return success;
    }

    /** A click on a tank while carrying a fluid container pours it into that tank (or a tank that already holds it). */
    public boolean depositCarried(int tank) {
        PlayerInventory inventory = menuPlayer.inventory;
        Deposit deposit = deposit(inventory.getCarried(), tank, false);
        if (deposit == null) return false;
        inventory.setCarried(deposit.remaining);
        deposit.returnOverflow(menuPlayer);
        if (menuPlayer instanceof ServerPlayerEntity) ((ServerPlayerEntity) menuPlayer).broadcastCarriedItem();
        markChanged();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        // Shift-clicking a fluid container in the inventory pours it into the first matching or empty tank.
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot == null || !slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        Deposit deposit = deposit(slot.getItem(), -1, true);
        if (deposit == null) return ItemStack.EMPTY;
        slot.set(deposit.remaining);
        deposit.returnOverflow(player);
        markChanged();
        // Nothing to repeat: one container pours per shift-click.
        return ItemStack.EMPTY;
    }

    private static final class Deposit {
        final ItemStack remaining;
        final ItemStack overflow;

        Deposit(ItemStack remaining, ItemStack overflow) {
            this.remaining = remaining;
            this.overflow = overflow;
        }

        void returnOverflow(PlayerEntity player) {
            if (!overflow.isEmpty() && !player.inventory.add(overflow) && !player.level.isClientSide) player.drop(overflow, false);
        }
    }

    @Nullable
    private Deposit deposit(ItemStack stack, int preferredTank, boolean anyTank) {
        DampNullFluidHandler handler = handler();
        if (handler == null || stack.isEmpty() || stack.getItem() instanceof DampNullItem) return null;
        ItemStack working = stack.copy();
        working.setCount(1);
        // A filled vanilla-style bucket pours a full bucket; other containers go through their fluid handler.
        boolean rawBucket = working.getItem() instanceof BucketItem && ((BucketItem) working.getItem()).getFluid() != Fluids.EMPTY;
        IFluidHandlerItem itemHandler = rawBucket ? null : FluidUtil.getFluidHandler(working).orElse(null);
        FluidStack contained = rawBucket ? new FluidStack(((BucketItem) working.getItem()).getFluid(), 1000)
                : itemHandler == null ? FluidStack.EMPTY : firstFluid(itemHandler);
        if (contained.isEmpty()) return null;
        int tank = -1;
        if (preferredTank >= 0 && preferredTank < handler.visibleTanks()) {
            FluidStack existing = handler.getFluidInTank(preferredTank);
            if (existing.isEmpty() || existing.isFluidEqual(contained)) tank = preferredTank;
        }
        if (tank < 0) {
            int found = handler.tankFor(contained);
            if (found >= 0 && (anyTank || !handler.getFluidInTank(found).isEmpty())) tank = found;
        }
        if (tank < 0) return null;
        final int targetTank = tank;
        ItemStack result;
        if (rawBucket) {
            if (handler.fillTank(targetTank, contained, IFluidHandler.FluidAction.SIMULATE) != contained.getAmount()) return null;
            handler.fillTank(targetTank, contained, IFluidHandler.FluidAction.EXECUTE);
            result = new ItemStack(Items.BUCKET);
        } else {
            IFluidHandler tankView = new SingleTank(handler, targetTank);
            FluidStack moved = FluidUtil.tryFluidTransfer(tankView, itemHandler, contained.getAmount(), true);
            if (moved.isEmpty()) return null;
            result = itemHandler.getContainer();
        }
        owner().getOrCreateTag().putInt(SELECTED_TANK_TAG, targetTank);
        if (stack.getCount() == 1) return new Deposit(result, ItemStack.EMPTY);
        ItemStack rest = stack.copy();
        rest.shrink(1);
        return new Deposit(rest, result);
    }

    private static FluidStack firstFluid(IFluidHandlerItem handler) {
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack fluid = handler.getFluidInTank(tank);
            if (!fluid.isEmpty()) return fluid;
        }
        return FluidStack.EMPTY;
    }

    /** One DampNull tank as a fill-only fluid handler, for pouring a container into it. */
    private static final class SingleTank implements IFluidHandler {
        private final DampNullFluidHandler handler;
        private final int tank;

        SingleTank(DampNullFluidHandler handler, int tank) {
            this.handler = handler;
            this.tank = tank;
        }

        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return handler.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int index) {
            return handler.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return true;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return handler.fillTank(tank, resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        if (dockPos != null) {
            TileEntity tile = player.level.getBlockEntity(dockPos);
            return tile instanceof DeepNullDockBlockEntity
                    && ((DeepNullDockBlockEntity) tile).getNull().getItem() instanceof DampNullItem
                    && player.distanceToSqr(dockPos.getX() + 0.5D, dockPos.getY() + 0.5D, dockPos.getZ() + 0.5D) <= 64.0D;
        }
        return player.getItemInHand(hand).getItem() instanceof DampNullItem;
    }
}

package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.TransferCapabilityAdapters;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.capability.legacy.IItemHandlerModifiable;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.Nullable;

public final class ModCapabilities {
    private ModCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        if (ModList.get().isLoaded("mekanism")) {
            MekanismCompat.registerCapabilities(event);
        }
        event.registerItem(
                Capabilities.Item.ITEM,
                (stack, context) -> new HeldNullItems(context != null ? context : ItemAccess.forStack(stack), stack.getItem()),
                ModItems.REDSTONE_DEEP_NULL.get(),
                ModItems.LAPIS_DEEP_NULL.get(),
                ModItems.IRON_DEEP_NULL.get(),
                ModItems.GOLD_DEEP_NULL.get(),
                ModItems.DIAMOND_DEEP_NULL.get(),
                ModItems.EMERALD_DEEP_NULL.get(),
                ModItems.CREATIVE_DEEP_NULL.get()
        );
        event.registerItem(
                Capabilities.Fluid.ITEM,
                (stack, context) -> stack.getItem() instanceof DampNullItem
                        ? new HeldDampNullFluids(context != null ? context : ItemAccess.forStack(stack), stack.getItem()) : null,
                ModItems.REDSTONE_DAMP_NULL.get(),
                ModItems.LAPIS_DAMP_NULL.get(),
                ModItems.IRON_DAMP_NULL.get(),
                ModItems.GOLD_DAMP_NULL.get(),
                ModItems.DIAMOND_DAMP_NULL.get(),
                ModItems.EMERALD_DAMP_NULL.get(),
                ModItems.CREATIVE_DAMP_NULL.get(),
                ModItems.REDSTONE_DEEP_NULL.get(),
                ModItems.LAPIS_DEEP_NULL.get(),
                ModItems.IRON_DEEP_NULL.get(),
                ModItems.GOLD_DEEP_NULL.get(),
                ModItems.DIAMOND_DEEP_NULL.get(),
                ModItems.EMERALD_DEEP_NULL.get(),
                ModItems.CREATIVE_DEEP_NULL.get()
        );
        event.registerItem(
                Capabilities.Energy.ITEM,
                (stack, context) -> DeepNullInventory.peekHasAnyUpgrade(stack, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)
                        ? new HeldNullEnergy(context == null ? ItemAccess.forStack(stack) : context, stack.getItem()) : null,
                ModItems.REDSTONE_DEEP_NULL.get(),
                ModItems.LAPIS_DEEP_NULL.get(),
                ModItems.IRON_DEEP_NULL.get(),
                ModItems.GOLD_DEEP_NULL.get(),
                ModItems.DIAMOND_DEEP_NULL.get(),
                ModItems.EMERALD_DEEP_NULL.get(),
                ModItems.CREATIVE_DEEP_NULL.get()
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.DEEP_NULL_DOCK.get(),
                ModCapabilities::createDockEntityHandler
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.NULL_WORKBENCH.get(),
                (workbench, side) -> {
                    IItemHandler automation = workbench.getAutomationHandler();
                    return automation instanceof IItemHandlerModifiable modifiable
                            ? TransferCapabilityAdapters.item(modifiable)
                            : null;
                }
        );
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                ModBlockEntities.NULL_CONTROLLER.get(),
                (controller, side) -> controller.getItemHandler()
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                ModBlockEntities.NULL_CONTROLLER.get(),
                (controller, side) -> controller.getFluidHandler()
        );
        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                ModBlockEntities.NULL_CONTROLLER.get(),
                (controller, side) -> controller.getEnergyHandler()
        );
        event.registerBlockEntity(
                Capabilities.Fluid.BLOCK,
                ModBlockEntities.DEEP_NULL_DOCK.get(),
                ModCapabilities::createDockEntityFluidHandler
        );
        event.registerBlockEntity(
                Capabilities.Energy.BLOCK,
                ModBlockEntities.DEEP_NULL_DOCK.get(),
                ModCapabilities::createDockEntityEnergyStorage
        );
        event.registerBlock(
                Capabilities.Item.BLOCK,
                ModCapabilities::createDockHandler,
                ModBlocks.DEEP_NULL_DOCK.get()
        );
        event.registerBlock(
                Capabilities.Item.BLOCK,
                ModCapabilities::createNullWorkbenchHandler,
                ModBlocks.NULL_WORKBENCH.get()
        );
        event.registerBlock(
                Capabilities.Fluid.BLOCK,
                ModCapabilities::createDockFluidHandler,
                ModBlocks.DEEP_NULL_DOCK.get()
        );
        event.registerBlock(
                Capabilities.Energy.BLOCK,
                ModCapabilities::createDockEnergyStorage,
                ModBlocks.DEEP_NULL_DOCK.get()
        );
    }


    // ItemAccess.getCapability supplies a detached stack. Exchange its updated components
    // back into the actual location in the caller's transaction, not just into that copy.
    private record HeldNullItems(ItemAccess access, net.minecraft.world.item.Item item) implements ResourceHandler<ItemResource> {
        private ItemStack current() {
            ItemResource resource = access.getResource();
            return resource.is(item) && access.getAmount() == 1 ? resource.toStack(1) : ItemStack.EMPTY;
        }

        public int size() {
            return current().isEmpty() ? 0 : ((DeepNullItem) item).tier().slotCount();
        }
        public ItemResource getResource(int slot) {
            var inv = createInventory(current());
            return valid(inv, slot) ? ItemResource.of(inv.getStackInSlot(slot)) : ItemResource.EMPTY;
        }
        public long getAmountAsLong(int slot) {
            var inv = createInventory(current());
            return valid(inv, slot) ? inv.getStackInSlot(slot).getCount() : 0;
        }
        public long getCapacityAsLong(int slot, ItemResource resource) {
            var inv = createInventory(current());
            return valid(inv, slot) && !resource.isEmpty() ? inv.getSlotLimit(slot) : 0;
        }
        public boolean isValid(int slot, ItemResource resource) {
            var inv = createInventory(current());
            return valid(inv, slot) && !resource.isEmpty() && inv.isItemValid(slot, resource.toStack(1));
        }
        public int insert(int slot, ItemResource resource, int amount, TransactionContext tx) {
            return move(slot, resource, amount, tx, true);
        }
        public int extract(int slot, ItemResource resource, int amount, TransactionContext tx) {
            return move(slot, resource, amount, tx, false);
        }
        private static boolean valid(@Nullable DeepNullInventory inv, int slot) {
            return inv != null && slot >= 0 && slot < inv.getSlots();
        }
        private int move(int slot, ItemResource resource, int amount, TransactionContext tx, boolean insert) {
            ItemStack working = current();
            var inv = createInventory(working);
            if (!valid(inv, slot) || resource.isEmpty() || amount <= 0) return 0;
            if (!insert && !resource.matches(inv.getStackInSlot(slot))) return 0;
            if (insert && inv.getStackInSlot(slot).isEmpty() && inv.hasVoidLimitFor(resource.toStack(1))) return 0;
            try (var child = Transaction.open(tx)) {
                inv.snapshotLinkedStorage(child);
                int moved = insert ? amount - inv.insertItem(slot, resource.toStack(amount), false).getCount()
                        : inv.extractItem(slot, amount, false).getCount();
                if (moved == 0 || access.exchange(ItemResource.of(working), 1, child) != 1) return 0;
                child.commit();
                return moved;
            }
        }
    }

    // A held DampNull shows its selected tank, like a bucket. Like the item and energy handlers above, every change is
    // made on a working copy and exchanged back into the caller's ItemAccess, so the caller's transaction decides.
    private record HeldDampNullFluids(ItemAccess access, net.minecraft.world.item.Item item) implements ResourceHandler<FluidResource> {
        private ItemStack current() {
            ItemResource resource = access.getResource();
            return resource.is(item) && access.getAmount() == 1 ? resource.toStack(1) : ItemStack.EMPTY;
        }

        private static int selectedTank(@Nullable DeepNullInventory inventory) {
            if (inventory == null || !inventory.supportsFluidStorage() || inventory.getFluidSlotCount() <= 0) {
                return -1;
            }
            int selected = inventory.getSelectedSlot();
            return selected >= 0 && selected < inventory.getFluidSlotCount() ? selected : 0;
        }

        public int size() {
            return selectedTank(createInventory(current())) >= 0 ? 1 : 0;
        }
        public FluidResource getResource(int index) {
            var inv = createInventory(current());
            int tank = index == 0 ? selectedTank(inv) : -1;
            if (tank < 0) return FluidResource.EMPTY;
            FluidStack stack = inv.getFluidInSlot(tank);
            return stack.isEmpty() ? FluidResource.EMPTY : FluidResource.of(stack);
        }
        public long getAmountAsLong(int index) {
            var inv = createInventory(current());
            int tank = index == 0 ? selectedTank(inv) : -1;
            return tank < 0 ? 0L : inv.getFluidInSlot(tank).getAmount();
        }
        public long getCapacityAsLong(int index, FluidResource resource) {
            var inv = createInventory(current());
            return index == 0 && selectedTank(inv) >= 0 ? inv.getFluidCapacity() : 0L;
        }
        public boolean isValid(int index, FluidResource resource) {
            var inv = createInventory(current());
            int tank = index == 0 ? selectedTank(inv) : -1;
            return tank >= 0 && !resource.isEmpty() && inv.fillFluid(tank, resource.toStack(1), true) > 0;
        }
        public int insert(int index, FluidResource resource, int amount, TransactionContext tx) {
            return move(index, resource, amount, tx, true);
        }
        public int extract(int index, FluidResource resource, int amount, TransactionContext tx) {
            return move(index, resource, amount, tx, false);
        }
        private int move(int index, FluidResource resource, int amount, TransactionContext tx, boolean insert) {
            if (index != 0 || amount <= 0 || (insert && resource.isEmpty())) return 0;
            ItemStack working = current();
            var inv = createInventory(working);
            int tank = selectedTank(inv);
            if (tank < 0) return 0;
            if (!insert) {
                FluidStack existing = inv.getFluidInSlot(tank);
                if (existing.isEmpty() || (!resource.isEmpty() && !resource.matches(existing))) return 0;
            }
            try (var child = Transaction.open(tx)) {
                inv.snapshotLinkedStorage(child);
                int moved = insert ? inv.fillFluid(tank, resource.toStack(amount), false)
                        : inv.drainFluid(tank, amount, false).getAmount();
                if (moved <= 0 || access.exchange(ItemResource.of(working), 1, child) != 1) return 0;
                child.commit();
                return moved;
            }
        }
    }

    private record HeldNullEnergy(ItemAccess access, net.minecraft.world.item.Item item) implements EnergyHandler {
        private ItemStack current() {
            ItemResource resource = access.getResource();
            return access.getAmount() == 1 && resource.is(item) ? resource.toStack(1) : ItemStack.EMPTY;
        }

        public long getAmountAsLong() {
            var inventory = createInventory(current());
            return inventory == null ? 0 : inventory.getEnergyStored();
        }

        public long getCapacityAsLong() {
            var inventory = createInventory(current());
            return inventory == null ? 0 : inventory.getEnergyCapacity();
        }

        public int insert(int amount, TransactionContext tx) { return move(amount, tx, true); }
        public int extract(int amount, TransactionContext tx) { return move(amount, tx, false); }

        private int move(int amount, TransactionContext tx, boolean insert) {
            ItemStack working = current();
            var inventory = createInventory(working);
            if (inventory == null || amount <= 0) return 0;
            try (var child = Transaction.open(tx)) {
                inventory.snapshotLinkedStorage(child);
                int moved = insert ? inventory.receiveEnergy(amount, false) : inventory.extractEnergy(amount, false);
                if (moved == 0 || access.exchange(ItemResource.of(working), 1, child) != 1) return 0;
                child.commit();
                return moved;
            }
        }
    }


    private static @Nullable DeepNullInventory createInventory(ItemStack stack) {
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem)) {
            return null;
        }
        return new DeepNullInventory(
                deepNullItem.tier(),
                stack,
                ModCapabilities::currentRegistries,
                null
        );
    }

    private static @Nullable ResourceHandler<ItemResource> createDockEntityHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        return dock.getTransferItemHandler(side);
    }

    private static @Nullable ResourceHandler<FluidResource> createDockEntityFluidHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        return dock.getTransferFluidHandler(side);
    }

    private static @Nullable EnergyHandler createDockEntityEnergyStorage(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        return dock.getTransferEnergyHandler(side);
    }

    private static @Nullable ResourceHandler<ItemResource> createDockHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityHandler(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityHandler(dock, side);
        }
        return null;
    }

    private static @Nullable ResourceHandler<FluidResource> createDockFluidHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityFluidHandler(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityFluidHandler(dock, side);
        }
        return null;
    }

    private static @Nullable EnergyHandler createDockEnergyStorage(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityEnergyStorage(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityEnergyStorage(dock, side);
        }
        return null;
    }

    private static @Nullable ResourceHandler<ItemResource> createNullWorkbenchHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        // Only the main half's block entity is the bench; a stray one on the other half (left by the 110f2ad
        // layout turn) must never take items.
        if (blockEntity instanceof NullWorkbenchBlockEntity workbench
                && state.getValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.PART) == dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.MAIN) {
            IItemHandler automation = workbench.getAutomationHandler();
            return automation instanceof IItemHandlerModifiable modifiable
                    ? TransferCapabilityAdapters.item(modifiable)
                    : null;
        }
        BlockPos mainPos = resolveNullWorkbenchMainPos(pos, state);
        if (mainPos == null) {
            return null;
        }
        return level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity workbench
                ? createNullWorkbenchHandler(level, mainPos, workbench.getBlockState(), workbench, side)
                : null;
    }

    private static @Nullable BlockPos resolveNullWorkbenchMainPos(BlockPos pos, BlockState state) {
        if (!state.is(ModBlocks.NULL_WORKBENCH.get())) {
            return null;
        }
        return state.getValue(NullWorkbenchBlock.PART) == NullWorkbenchPart.MAIN
                ? pos
                : pos.relative(state.getValue(NullWorkbenchBlock.FACING).getClockWise()); // the second half sits counter-clockwise of the main half
    }

    private static @Nullable HolderLookup.Provider currentRegistries() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            return server.registryAccess();
        }

        try {
            Class<?> minecraftClass = Class.forName("net.minecraft.client.Minecraft");
            Object minecraft = minecraftClass.getMethod("getInstance").invoke(null);
            Object level = minecraftClass.getField("level").get(minecraft);
            if (level == null) {
                return null;
            }
            return (HolderLookup.Provider) level.getClass().getMethod("registryAccess").invoke(level);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

}

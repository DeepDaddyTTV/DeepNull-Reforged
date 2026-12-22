package dev.deepdaddyttv.deepnullreforged.registry;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock;
import dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismCompat;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import dev.deepdaddyttv.deepnullreforged.compat.Capabilities;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.compat.CapabilityHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

public final class ModCapabilities {
    private ModCapabilities() {
    }

    private static final ResourceLocation ITEM_PROVIDER_ID = DeepNullReforged.id("deep_null_storage");

    /** Gives DeepNull and DampNull stacks their item, fluid and energy capabilities. */
    public static void attachItemCapabilities(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (!(stack.getItem() instanceof DeepNullItem)) {
            return;
        }
        event.addCapability(ITEM_PROVIDER_ID, new ICapabilityProvider() {
            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
                return itemCapability(stack, capability);
            }
        });
    }

    public static <T> LazyOptional<T> itemCapability(ItemStack stack, Capability<T> capability) {
        Object value = null;
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            value = createItemHandler(stack);
        } else if (capability == CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY || capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            value = createFluidHandler(stack);
        } else if (capability == CapabilityEnergy.ENERGY) {
            value = createEnergyStorage(stack);
        } else if (ModList.get().isLoaded("mekanism")) {
            value = MekanismCompat.itemCapability(stack, capability);
        }
        return wrap(value);
    }

    /** Capabilities exposed by a docking station. */
    public static <T> LazyOptional<T> dockCapability(DeepNullDockBlockEntity dock, CapabilityHolder holder, Capability<T> capability, @Nullable Direction side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return holder.get(capability, side, () -> cast(createDockEntityHandler(dock, side)));
        }
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return holder.get(capability, side, () -> cast(createDockEntityFluidHandler(dock, side)));
        }
        if (capability == CapabilityEnergy.ENERGY) {
            return holder.get(capability, side, () -> cast(createDockEntityEnergyStorage(dock, side)));
        }
        if (ModList.get().isLoaded("mekanism")) {
            return holder.get(capability, side, () -> cast(MekanismCompat.dockCapability(dock, capability, side)));
        }
        return LazyOptional.empty();
    }

    /** Capabilities exposed by the Null Workbench (main half). */
    public static <T> LazyOptional<T> workbenchCapability(NullWorkbenchBlockEntity workbench, CapabilityHolder holder, Capability<T> capability, @Nullable Direction side) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return holder.get(capability, side, () -> cast(workbench.getAutomationHandler()));
        }
        return LazyOptional.empty();
    }

    @SuppressWarnings("unchecked")
    private static <T> @Nullable T cast(@Nullable Object value) {
        return (T) value;
    }

    private static <T> LazyOptional<T> wrap(@Nullable Object value) {
        if (value == null) {
            return LazyOptional.empty();
        }
        T cast = cast(value);
        return LazyOptional.of(() -> cast);
    }

    /** Block-level lookups, also used for the Null Workbench extension half that has no block entity. */
    public static @Nullable IItemHandler blockItemHandler(Level level, BlockPos pos, BlockState state, @Nullable Direction side) {
        if (state.is(ModBlocks.NULL_WORKBENCH.get())) {
            return createNullWorkbenchHandler(level, pos, state, level.getBlockEntity(pos), side);
        }
        return createDockHandler(level, pos, state, level.getBlockEntity(pos), side);
    }

    private static @Nullable IItemHandler createItemHandler(ItemStack stack) {
        DeepNullInventory inventory = createInventory(stack);
        return inventory == null || inventory.isFluidOnly() ? null : new VisibleItemHandler(inventory);
    }

    private static @Nullable IFluidHandlerItem createFluidHandler(ItemStack stack) {
        if (!(stack.getItem() instanceof DampNullItem)) {
            return null;
        }
        DeepNullInventory inventory = createInventory(stack);
        if (inventory == null || !inventory.supportsFluidStorage()) {
            return null;
        }
        return new DeepNullFluidHandler(liveInventory(inventory), () -> stack, true);
    }

    private static @Nullable IEnergyStorage createEnergyStorage(ItemStack stack) {
        if (!DeepNullInventory.peekHasAnyUpgrade(stack, DeepNullUpgradeType.ENERGY, DeepNullUpgradeType.DEEP_ENERGY)) {
            return null;
        }
        DeepNullInventory inventory = createInventory(stack);
        if (inventory == null || !inventory.hasEnergyUpgrade()) {
            return null;
        }
        return new DeepNullEnergyStorage(liveInventory(inventory));
    }

    private static Supplier<DeepNullInventory> liveInventory(DeepNullInventory inventory) {
        return () -> {
            // Other capabilities, menus, and item ticks can update the same stack between calls.
            inventory.reloadFromBacking();
            return inventory;
        };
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

    private static @Nullable IItemHandler createDockEntityHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        return dock.getAutomationHandler(side);
    }

    private static @Nullable IFluidHandler createDockEntityFluidHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !inventory.supportsFluidStorage()) {
            return null;
        }
        // Pipes, tanks and storage buses may always drain a docked DampNull. Auto-Export only decides
        // whether the dock pushes out on its own.
        return new DeepNullFluidHandler(dock::createInventory, dock::getStoredDeepNull, () -> true);
    }

    private static @Nullable IEnergyStorage createDockEntityEnergyStorage(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !inventory.hasEnergyUpgrade()) {
            return null;
        }
        // Machines may always draw energy from a docked Null; Auto-Export only turns on the dock's own push.
        // While the dock pushes, it takes no energy in: a battery that sends to its neighbours (a Powah cell)
        // would hand every bit straight back, and neither would ever fill.
        return new DeepNullEnergyStorage(dock::createInventory, () -> true, () -> !dock.isAutoExportEnabled());
    }

    private static @Nullable IItemHandler createDockHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityHandler(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityHandler(dock, side);
        }
        return null;
    }

    private static @Nullable IFluidHandler createDockFluidHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityFluidHandler(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityFluidHandler(dock, side);
        }
        return null;
    }

    private static @Nullable IEnergyStorage createDockEnergyStorage(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityEnergyStorage(dock, side);
        }
        if (level.getBlockEntity(pos) instanceof DeepNullDockBlockEntity dock) {
            return createDockEntityEnergyStorage(dock, side);
        }
        return null;
    }

    private static @Nullable IItemHandler createNullWorkbenchHandler(Level level, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, @Nullable Direction side) {
        if (blockEntity instanceof NullWorkbenchBlockEntity workbench) {
            return workbench.getAutomationHandler();
        }
        BlockPos mainPos = resolveNullWorkbenchMainPos(pos, state);
        if (mainPos == null) {
            return null;
        }
        return level.getBlockEntity(mainPos) instanceof NullWorkbenchBlockEntity workbench
                ? workbench.getAutomationHandler()
                : null;
    }

    public static @Nullable BlockPos resolveNullWorkbenchMainPos(BlockPos pos, BlockState state) {
        if (!state.is(ModBlocks.NULL_WORKBENCH.get())) {
            return null;
        }
        return state.getValue(NullWorkbenchBlock.PART) == NullWorkbenchPart.MAIN
                ? pos
                : pos.relative(state.getValue(NullWorkbenchBlock.FACING).getClockWise()); // the second half sits counter-clockwise of the main half
    }

    private static @Nullable RegistryAccess currentRegistries() {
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
            return (RegistryAccess) level.getClass().getMethod("registryAccess").invoke(level);
        } catch (ReflectiveOperationException | LinkageError ignored) {
            return null;
        }
    }

    private static final class VisibleItemHandler implements IItemHandlerModifiable {
        private final Supplier<DeepNullInventory> inventory;

        private VisibleItemHandler(DeepNullInventory inventory) {
            this.inventory = liveInventory(inventory);
        }

        @Override
        public int getSlots() {
            return inventory.get().getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            ItemStack stack = inventory.get().getStackInSlot(slot);
            if (stack.isEmpty()) {
                return ItemStack.EMPTY;
            }
            return stack.copy();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inventory.get().insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return inventory.get().extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inventory.get().getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inventory.get().isItemValid(slot, stack);
        }

        @Override
        public void setStackInSlot(int slot, ItemStack stack) {
            inventory.get().setStackInSlot(slot, stack);
        }
    }
}

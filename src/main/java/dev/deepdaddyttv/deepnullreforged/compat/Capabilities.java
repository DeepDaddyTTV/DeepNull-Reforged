package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Forge capability lookups named like the later NeoForge block and item capabilities. */
public final class Capabilities {
    private Capabilities() {
    }

    public static final class ItemHandler {
        public static final Capability<IItemHandler> BLOCK = CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
        public static final Capability<IItemHandler> ITEM = CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;

        private ItemHandler() {
        }
    }

    public static final class FluidHandler {
        public static final Capability<IFluidHandler> BLOCK = CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
        public static final Capability<IFluidHandlerItem> ITEM = CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY;

        private FluidHandler() {
        }
    }

    public static final class EnergyStorage {
        public static final Capability<IEnergyStorage> BLOCK = CapabilityEnergy.ENERGY;
        public static final Capability<IEnergyStorage> ITEM = CapabilityEnergy.ENERGY;

        private EnergyStorage() {
        }
    }

    /** Looks up a capability on the block entity at {@code pos}, or null when there is none. */
    public static <T> @Nullable T block(@Nullable Level level, Capability<T> capability, BlockPos pos, @Nullable Direction side) {
        if (level == null || !level.isLoaded(pos)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY
                    && level.getBlockState(pos).is(dev.deepdaddyttv.deepnullreforged.registry.ModBlocks.NULL_WORKBENCH.get())) {
                @SuppressWarnings("unchecked")
                T handler = (T) dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities.blockItemHandler(level, pos, level.getBlockState(pos), side);
                return handler;
            }
            return null;
        }
        return blockEntity.getCapability(capability, side).resolve().orElse(null);
    }

    public static <T> @Nullable T item(ItemStack stack, Capability<T> capability) {
        if (stack.isEmpty()) {
            return null;
        }
        return stack.getCapability(capability).resolve().orElse(null);
    }
}

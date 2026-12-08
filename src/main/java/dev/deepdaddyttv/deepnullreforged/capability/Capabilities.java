package dev.deepdaddyttv.deepnullreforged.capability;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Forge capability handles named like the newer block/item capability split, plus direct lookups.
 */
public final class Capabilities {
    private Capabilities() {
    }

    public static final class ItemHandler {
        public static final Capability<IItemHandler> BLOCK = ForgeCapabilities.ITEM_HANDLER;
        public static final Capability<IItemHandler> ITEM = ForgeCapabilities.ITEM_HANDLER;

        private ItemHandler() {
        }
    }

    public static final class FluidHandler {
        public static final Capability<IFluidHandler> BLOCK = ForgeCapabilities.FLUID_HANDLER;
        public static final Capability<IFluidHandlerItem> ITEM = ForgeCapabilities.FLUID_HANDLER_ITEM;

        private FluidHandler() {
        }
    }

    public static final class EnergyStorage {
        public static final Capability<IEnergyStorage> BLOCK = ForgeCapabilities.ENERGY;
        public static final Capability<IEnergyStorage> ITEM = ForgeCapabilities.ENERGY;

        private EnergyStorage() {
        }
    }

    public static <T> @Nullable T block(Level level, Capability<T> capability, BlockPos pos, @Nullable Direction side) {
        if (level == null || !level.isLoaded(pos)) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return null;
        }
        return blockEntity.getCapability(capability, side).resolve().orElse(null);
    }

    public static <T> @Nullable T item(ItemStack stack, Capability<T> capability) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return stack.getCapability(capability).resolve().orElse(null);
    }
}

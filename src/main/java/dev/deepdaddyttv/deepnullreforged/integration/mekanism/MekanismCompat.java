package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import mekanism.api.MekanismAPI;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import mekanism.api.chemical.gas.IGasTank;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlockEntities;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

public final class MekanismCompat {
    private MekanismCompat() {
    }

    public static final Capability<IGasHandler> GAS_HANDLER = CapabilityManager.get(new CapabilityToken<>() {
    });

    public static @Nullable Object itemCapability(ItemStack stack, Capability<?> capability) {
        return capability == GAS_HANDLER && stack.getItem() instanceof DampNullItem ? createItemChemicalHandler(stack) : null;
    }

    public static @Nullable Object dockCapability(DeepNullDockBlockEntity dock, Capability<?> capability, @Nullable Direction side) {
        return capability == GAS_HANDLER ? createDockEntityChemicalHandler(dock, side) : null;
    }

    public static @Nullable IGasHandler getBlockChemicalHandler(UseOnContext context) {
        IGasHandler target = dev.deepdaddyttv.deepnullreforged.capability.Capabilities.block(context.getLevel(), GAS_HANDLER, context.getClickedPos(), context.getClickedFace());
        if (target == null) {
            target = dev.deepdaddyttv.deepnullreforged.capability.Capabilities.block(context.getLevel(), GAS_HANDLER, context.getClickedPos(), null);
        }
        return target;
    }

    /** The block's gas handlers: the clicked face first, then its other faces, then the side-less one. */
    public static java.util.List<IGasHandler> getBlockChemicalHandlers(UseOnContext context) {
        java.util.List<IGasHandler> handlers = new java.util.ArrayList<>(8);
        java.util.List<Direction> sides = new java.util.ArrayList<>(7);
        sides.add(context.getClickedFace());
        for (Direction side : Direction.values()) {
            if (side != context.getClickedFace()) {
                sides.add(side);
            }
        }
        sides.add(null);
        for (Direction side : sides) {
            IGasHandler handler = dev.deepdaddyttv.deepnullreforged.capability.Capabilities.block(context.getLevel(), GAS_HANDLER, context.getClickedPos(), side);
            if (handler != null) {
                handlers.add(handler);
            }
        }
        // Mekanism chemical tanks give nothing through unconfigured faces, and their side-less handler is
        // read-only. A player's crouch-click works on the tank itself, like a bucket on a Mekanism fluid tank.
        var blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(context.getLevel().getBlockState(context.getClickedPos()).getBlock());
        if (blockId.getNamespace().equals("mekanism") && blockId.getPath().endsWith("chemical_tank")) {
            IGasTank tank = chemicalTankGasTank(context.getLevel().getBlockEntity(context.getClickedPos()));
            if (tank != null) {
                java.util.List<IGasTank> tanks = java.util.List.of(tank);
                handlers.add(new IGasHandler.IMekanismGasHandler() {
                    @Override
                    public java.util.List<IGasTank> getChemicalTanks(@Nullable Direction side) {
                        return tanks;
                    }

                    @Override
                    public void onContentsChanged() {
                    }
                });
            }
        }
        return handlers;
    }

    /** A Mekanism chemical tank's gas tank. Its block entity is outside Mekanism's API, so reach it by name. */
    public static @Nullable IGasTank chemicalTankGasTank(@Nullable net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (blockEntity == null) {
            return null;
        }
        try {
            return blockEntity.getClass().getMethod("getGasTank").invoke(blockEntity) instanceof IGasTank tank ? tank : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static StoredChemical fromGasStack(GasStack stack) {
        if (stack.isEmpty()) {
            return StoredChemical.EMPTY;
        }
        Gas chemical = stack.getType();
        ResourceLocation icon = chemical.getIcon();
        return new StoredChemical(
                stack.getTypeRegistryName().toString(),
                stack.getAmount(),
                icon == null ? "" : icon.toString(),
                chemical.getTint(),
                chemical.getTranslationKey(),
                true
        );
    }

    public static GasStack toGasStack(DeepNullInventory inventory, StoredChemical stored) {
        if (stored.isEmpty()) {
            return GasStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(stored.chemicalId());
        Gas gas = id == null ? null : MekanismAPI.gasRegistry().getValue(id);
        if (gas == null || gas.isEmptyType()) {
            return GasStack.EMPTY;
        }
        return new GasStack(gas, stored.amount());
    }

    private static @Nullable IGasHandler createItemChemicalHandler(ItemStack stack) {
        DeepNullInventory inventory = createInventory(stack);
        return inventory == null || !inventory.supportsChemicalStorage() ? null : new DeepNullChemicalHandler(inventory, stack);
    }

    private static @Nullable IGasHandler createDockEntityChemicalHandler(DeepNullDockBlockEntity dock, @Nullable Direction side) {
        DeepNullInventory inventory = dock.createInventory();
        if (inventory == null || !inventory.supportsChemicalStorage()) {
            return null;
        }
        return new DeepNullChemicalHandler(inventory, dock.getStoredDeepNull());
    }

    private static @Nullable DeepNullInventory createInventory(ItemStack stack) {
        if (!(stack.getItem() instanceof DeepNullItem deepNullItem)) {
            return null;
        }
        return new DeepNullInventory(deepNullItem.tier(), stack, MekanismCompat::currentRegistries, null);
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

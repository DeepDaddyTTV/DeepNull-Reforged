package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import mekanism.api.chemical.gas.IGasTank;
import mekanism.common.capabilities.Capabilities;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraft.core.Direction;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

public final class MekanismCompat {
    private MekanismCompat() {
    }

    /** Gas handler for DampNull stacks, or null for any other capability. */
    public static @Nullable Object itemCapability(ItemStack stack, Capability<?> capability) {
        if (capability != Capabilities.GAS_HANDLER_CAPABILITY || !(stack.getItem() instanceof DampNullItem)) {
            return null;
        }
        return createItemChemicalHandler(stack);
    }

    /** Gas handler for a docking station holding a DampNull with the Gas Upgrade. */
    public static @Nullable Object dockCapability(DeepNullDockBlockEntity dock, Capability<?> capability, @Nullable Direction side) {
        if (capability != Capabilities.GAS_HANDLER_CAPABILITY) {
            return null;
        }
        return createDockEntityChemicalHandler(dock, side);
    }

    public static @Nullable IGasHandler getBlockChemicalHandler(UseOnContext context) {
        BlockEntity blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (blockEntity == null) {
            return null;
        }
        return blockEntity.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, context.getClickedFace()).resolve()
                .or(() -> blockEntity.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, null).resolve())
                .orElse(null);
    }

    /** The block's gas handlers: the clicked face first, then its other faces, then the side-less one. */
    public static java.util.List<IGasHandler> getBlockChemicalHandlers(UseOnContext context) {
        java.util.List<IGasHandler> handlers = new java.util.ArrayList<>(8);
        BlockEntity blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (blockEntity == null) {
            return handlers;
        }
        java.util.List<Direction> sides = new java.util.ArrayList<>(7);
        sides.add(context.getClickedFace());
        for (Direction side : Direction.values()) {
            if (side != context.getClickedFace()) {
                sides.add(side);
            }
        }
        sides.add(null);
        for (Direction side : sides) {
            blockEntity.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, side).resolve().ifPresent(handlers::add);
        }
        // Mekanism chemical tanks give nothing through unconfigured faces, and their side-less handler is
        // read-only. A player's crouch-click works on the tank itself, like a bucket on a Mekanism fluid tank.
        ResourceLocation blockId = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(context.getLevel().getBlockState(context.getClickedPos()).getBlock());
        if (blockId != null && blockId.getNamespace().equals("mekanism") && blockId.getPath().endsWith("chemical_tank")) {
            IGasTank tank = chemicalTankGasTank(blockEntity);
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
    public static @Nullable IGasTank chemicalTankGasTank(@Nullable BlockEntity blockEntity) {
        if (blockEntity == null) {
            return null;
        }
        try {
            return blockEntity.getClass().getMethod("getGasTank").invoke(blockEntity) instanceof IGasTank tank ? tank : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    public static GasStack copyWithAmount(GasStack stack, long amount) {
        if (stack.isEmpty() || amount <= 0L) {
            return GasStack.EMPTY;
        }
        GasStack copy = stack.copy();
        copy.setAmount(amount);
        return copy;
    }

    public static StoredChemical fromChemicalStack(GasStack stack) {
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

    public static GasStack toChemicalStack(DeepNullInventory inventory, StoredChemical stored) {
        if (stored.isEmpty()) {
            return GasStack.EMPTY;
        }
        ResourceLocation id = ResourceLocation.tryParse(stored.chemicalId());
        if (id == null) {
            return GasStack.EMPTY;
        }
        Gas gas = Gas.getFromRegistry(id);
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
}

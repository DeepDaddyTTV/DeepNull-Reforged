package dev.deepdaddyttv.deepnullreforged.integration.mekanism;

import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import mekanism.api.Action;
import mekanism.api.chemical.gas.Gas;
import mekanism.api.chemical.gas.GasStack;
import mekanism.api.chemical.gas.IGasHandler;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.capabilities.Capability;

import javax.annotation.Nullable;
import java.util.function.Supplier;

/** Mekanism-facing half of the gas support. Only {@link MekanismSupport} calls this, and only with Mekanism loaded. */
final class MekanismCompat {
    private MekanismCompat() {
    }

    static Capability<?> gasCapability() {
        return Capabilities.GAS_HANDLER_CAPABILITY;
    }

    static Object createGasHandler(Supplier<ItemStack> owner, Runnable onChange) {
        return new DampNullGasHandler(owner, onChange);
    }

    static GasStack stack(String id, long amount) {
        if (id == null || amount <= 0) return GasStack.EMPTY;
        ResourceLocation name = ResourceLocation.tryParse(id);
        Gas gas = name == null ? null : Gas.getFromRegistry(name);
        return gas == null || gas.isEmptyType() ? GasStack.EMPTY : new GasStack(gas, amount);
    }

    @Nullable
    static ResourceLocation gasIcon(String id) {
        GasStack stack = stack(id, 1);
        return stack.isEmpty() ? null : stack.getType().getIcon();
    }

    static int gasTint(String id) {
        GasStack stack = stack(id, 1);
        return stack.isEmpty() ? 0xFFFFFF : stack.getChemicalTint();
    }

    static ITextComponent gasName(String id) {
        GasStack stack = stack(id, 1);
        return stack.isEmpty() ? new StringTextComponent(id) : stack.getTextComponent();
    }

    static int shiftTransfer(TileEntity tile, @Nullable Direction side, ItemStack nullStack, DampNullFluidHandler storage,
                             TransferDirectionMode direction, TransferOutputMode mode) {
        IGasHandler target = tile.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, side).orElse(null);
        if (target == null) target = tile.getCapability(Capabilities.GAS_HANDLER_CAPABILITY, null).orElse(null);
        if (target == null || target.getTanks() <= 0) return -1;
        boolean moved = direction.allowsInsert() && gasesToTarget(storage, target, mode);
        if (!moved && direction.allowsExtract() && DeepNullUpgrades.has(nullStack, DeepNullUpgradeType.GAS)) {
            moved = gasesFromTargetMatching(storage, target, nullStack);
        }
        return moved ? 1 : 0;
    }

    /** Moves each stored gas into the target; Matching only fills gases the target already holds. */
    static boolean gasesToTarget(DampNullFluidHandler storage, IGasHandler target, TransferOutputMode mode) {
        if (mode.isLocked()) return false;
        boolean movedAny = false;
        for (int tank = 0; tank < storage.getTanks(); tank++) {
            String id = storage.gasIn(tank);
            if (id == null) continue;
            GasStack stored = stack(id, storage.gasAmount(tank));
            if (stored.isEmpty()) continue;
            if (mode.matchingOnly() && !targetHolds(target, stored)) continue;
            GasStack left = target.insertChemical(stored.copy(), Action.SIMULATE);
            long accepted = stored.getAmount() - left.getAmount();
            if (accepted <= 0) continue;
            long drained = storage.drainGas(tank, accepted, true);
            if (drained <= 0) continue;
            GasStack rest = target.insertChemical(new GasStack(stored, drained), Action.EXECUTE);
            if (!rest.isEmpty()) storage.fillGas(tank, id, rest.getAmount(), true);
            if (drained > rest.getAmount()) movedAny = true;
        }
        return movedAny;
    }

    /**
     * Pulls gases out of the target. A gas the DampNull already holds tops up its tank; a new gas goes into the
     * selected tank when it is empty, or else the first empty tank, so a second gas can come in once the first tank
     * is used. A gas never spreads into a second tank.
     */
    static boolean gasesFromTargetMatching(DampNullFluidHandler storage, IGasHandler target, ItemStack nullStack) {
        boolean movedAny = false;
        for (int tank = 0; tank < target.getTanks(); tank++) {
            GasStack available = target.getChemicalInTank(tank);
            if (available.isEmpty()) continue;
            String id = available.getTypeRegistryName().toString();
            int into = existingTank(storage, id);
            if (into < 0) into = newGasTank(storage, nullStack);
            if (into < 0) continue;
            long room = storage.fillGas(into, id, available.getAmount(), false);
            if (room <= 0) continue;
            GasStack drained = target.extractChemical(tank, room, Action.EXECUTE);
            if (drained.isEmpty()) continue;
            long inserted = storage.fillGas(into, id, drained.getAmount(), true);
            if (inserted < drained.getAmount()) target.insertChemical(tank, new GasStack(drained, drained.getAmount() - inserted), Action.EXECUTE);
            if (inserted > 0) movedAny = true;
        }
        return movedAny;
    }

    /** The selected tank when it is empty, else the first empty tank, else -1. */
    static int newGasTank(DampNullFluidHandler storage, ItemStack nullStack) {
        net.minecraft.nbt.CompoundNBT tag = nullStack.getTag();
        int selected = tag != null && tag.contains(dev.deepdaddyttv.deepnullreforged.item.DeepNullItem.SELECTED_SLOT_TAG)
                ? tag.getInt(dev.deepdaddyttv.deepnullreforged.item.DeepNullItem.SELECTED_SLOT_TAG) : -1;
        if (selected >= 0 && selected < storage.getTanks() && storage.getFluidInTank(selected).isEmpty() && storage.gasIn(selected) == null) {
            return selected;
        }
        for (int tank = 0; tank < storage.getTanks(); tank++) {
            if (storage.getFluidInTank(tank).isEmpty() && storage.gasIn(tank) == null) return tank;
        }
        return -1;
    }

    private static int existingTank(DampNullFluidHandler storage, String id) {
        for (int tank = 0; tank < storage.getTanks(); tank++) if (id.equals(storage.gasIn(tank))) return tank;
        return -1;
    }

    private static boolean targetHolds(IGasHandler target, GasStack stack) {
        for (int tank = 0; tank < target.getTanks(); tank++) if (target.getChemicalInTank(tank).isTypeEqual(stack)) return true;
        return false;
    }
}

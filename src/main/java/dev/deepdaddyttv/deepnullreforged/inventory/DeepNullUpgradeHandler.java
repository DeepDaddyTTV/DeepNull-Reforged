package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/**
 * The Upgrades screen's slots over a Null's installed-upgrade list. Each slot index is the main line's upgrade slot;
 * taking an upgrade out uninstalls it and putting one in installs it.
 */
public class DeepNullUpgradeHandler implements IItemHandlerModifiable {
    public static final int SLOTS = 14;

    private final Supplier<ItemStack> owner;
    private final DeepNullTier tier;
    private final boolean fluidOnly;
    private final Runnable onChanged;

    public DeepNullUpgradeHandler(Supplier<ItemStack> owner, DeepNullTier tier, boolean fluidOnly, Runnable onChanged) {
        this.owner = owner;
        this.tier = tier;
        this.fluidOnly = fluidOnly;
        this.onChanged = onChanged;
    }

    public ItemStack getOwner() {
        return owner.get();
    }

    @Override
    public int getSlots() {
        return SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        DeepNullUpgradeType type = DeepNullUpgrades.installedAt(owner.get(), slot);
        return type == null ? ItemStack.EMPTY : DeepNullUpgrades.itemFor(type);
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        DeepNullUpgradeType type = DeepNullUpgrades.typeOf(stack);
        return type != null && type.slot() == slot && DeepNullUpgrades.supports(tier, fluidOnly, type);
    }

    @Override
    public int getSlotLimit(int slot) {
        return 1;
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !isItemValid(slot, stack) || !getStackInSlot(slot).isEmpty()) return stack;
        if (!simulate) {
            DeepNullData.addUpgrade(owner.get(), DeepNullUpgrades.typeOf(stack).itemId());
            onChanged.run();
        }
        ItemStack remainder = stack.copy();
        remainder.shrink(1);
        return remainder;
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) return ItemStack.EMPTY;
        DeepNullUpgradeType type = DeepNullUpgrades.installedAt(owner.get(), slot);
        if (type == null) return ItemStack.EMPTY;
        if (!simulate) {
            DeepNullData.removeUpgrade(owner.get(), type.itemId());
            onChanged.run();
        }
        return DeepNullUpgrades.itemFor(type);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        ItemStack nullStack = owner.get();
        DeepNullUpgradeType current = DeepNullUpgrades.installedAt(nullStack, slot);
        if (current != null) DeepNullData.removeUpgrade(nullStack, current.itemId());
        DeepNullUpgradeType incoming = DeepNullUpgrades.typeOf(stack);
        if (!stack.isEmpty() && incoming != null && incoming.slot() == slot) DeepNullData.addUpgrade(nullStack, incoming.itemId());
        onChanged.run();
    }
}

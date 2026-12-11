package dev.deepdaddyttv.deepnullreforged.capability.legacy;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** A menu slot backed by one slot of an {@link IItemHandler}. */
public class SlotItemHandler extends Slot {
    private static final Container EMPTY_CONTAINER = new SimpleContainer(0);

    private final IItemHandler itemHandler;
    protected final int index;

    public SlotItemHandler(IItemHandler itemHandler, int index, int x, int y) {
        this(itemHandler, index, x, y, Slot.Section.CONTAINER);
    }

    public SlotItemHandler(IItemHandler itemHandler, int index, int x, int y, Slot.Section section) {
        super(EMPTY_CONTAINER, index, x, y, section);
        this.itemHandler = itemHandler;
        this.index = index;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && itemHandler.isItemValid(index, stack);
    }

    @Override
    public ItemStack getItem() {
        return itemHandler.getStackInSlot(index);
    }

    @Override
    public void set(ItemStack stack) {
        ((IItemHandlerModifiable) itemHandler).setStackInSlot(index, stack);
        setChanged();
    }

    @Override
    public void onQuickCraft(ItemStack picked, ItemStack original) {
    }

    @Override
    public int getMaxStackSize() {
        return itemHandler.getSlotLimit(index);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        ItemStack fullStack = stack.copyWithCount(stack.getMaxStackSize());
        ItemStack current = itemHandler.getStackInSlot(index);
        if (itemHandler instanceof IItemHandlerModifiable modifiable) {
            // Measure the room as if the slot were empty, then put the stack back.
            modifiable.setStackInSlot(index, ItemStack.EMPTY);
            ItemStack remainder = itemHandler.insertItem(index, fullStack, true);
            modifiable.setStackInSlot(index, current);
            return fullStack.getCount() - remainder.getCount();
        }
        ItemStack remainder = itemHandler.insertItem(index, fullStack, true);
        return current.getCount() + fullStack.getCount() - remainder.getCount();
    }

    @Override
    public boolean mayPickup(Player player) {
        return !itemHandler.extractItem(index, 1, true).isEmpty();
    }

    @Override
    public ItemStack remove(int amount) {
        return itemHandler.extractItem(index, amount, false);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    @Override
    public boolean isSameInventory(Slot other) {
        return other instanceof SlotItemHandler handlerSlot && handlerSlot.getItemHandler() == itemHandler;
    }
}

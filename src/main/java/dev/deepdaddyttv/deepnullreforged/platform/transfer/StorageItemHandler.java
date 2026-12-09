package dev.deepdaddyttv.deepnullreforged.platform.transfer;

import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Lets a carried Null move items to and from another block's Transfer API item storage. Each view is a slot.
 * The Transfer API picks where inserted items go, so only slot 0 accepts them, for the whole storage.
 */
public final class StorageItemHandler implements IItemHandler {
    private final Storage<ItemVariant> storage;

    public StorageItemHandler(Storage<ItemVariant> storage) {
        this.storage = storage;
    }

    private List<StorageView<ItemVariant>> views() {
        List<StorageView<ItemVariant>> views = new ArrayList<StorageView<ItemVariant>>();
        try (Transaction transaction = Transaction.openOuter()) {
            Iterator<StorageView<ItemVariant>> iterator = storage.iterator(transaction);
            while (iterator.hasNext()) views.add(iterator.next());
        }
        return views;
    }

    @Override
    public int getSlots() {
        return Math.max(1, views().size());
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        List<StorageView<ItemVariant>> views = views();
        if (slot < 0 || slot >= views.size() || views.get(slot).isResourceBlank()) return ItemStack.EMPTY;
        StorageView<ItemVariant> view = views.get(slot);
        return view.getResource().toStack((int) Math.min(Integer.MAX_VALUE, view.getAmount()));
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (slot != 0 || stack.isEmpty() || !storage.supportsInsertion()) return stack;
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            if (!simulate) transaction.commit();
            ItemStack remainder = stack.copy();
            remainder.shrink((int) inserted);
            return remainder;
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        List<StorageView<ItemVariant>> views = views();
        if (amount <= 0 || slot < 0 || slot >= views.size() || views.get(slot).isResourceBlank()) return ItemStack.EMPTY;
        StorageView<ItemVariant> view = views.get(slot);
        ItemVariant resource = view.getResource();
        try (Transaction transaction = Transaction.openOuter()) {
            long extracted = view.extract(resource, amount, transaction);
            if (!simulate) transaction.commit();
            return extracted <= 0 ? ItemStack.EMPTY : resource.toStack((int) extracted);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        List<StorageView<ItemVariant>> views = views();
        return slot < 0 || slot >= views.size() ? 64 : (int) Math.min(Integer.MAX_VALUE, views.get(slot).getCapacity());
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }
}

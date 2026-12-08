package dev.deepdaddyttv.deepnullreforged.compat.transfer;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

/** The 1.18.2 Transfer API only iterates storage inside a transaction; this snapshots the views. */
public final class StorageViews {
    private StorageViews() {
    }

    public static <T> List<StorageView<T>> of(Storage<T> storage) {
        List<StorageView<T>> views = new ArrayList<>();
        if (Transaction.isOpen()) {
            storage.iterable(Transaction.getCurrentUnsafe()).forEach(views::add);
            return views;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            storage.iterable(transaction).forEach(views::add);
        }
        return views;
    }
}

package dev.deepdaddyttv.deepnullreforged.compat.transfer;

import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.resources.ResourceLocation;

/**
 * Fabric API for 1.19.2 has no ItemStorage.ITEM. This lookup uses the id newer Fabric versions
 * give theirs, so mods that define the same lookup on 1.19.2 share it.
 */
public final class ItemStorageCompat {
    public static final ItemApiLookup<Storage<ItemVariant>, ContainerItemContext> ITEM =
            ItemApiLookup.get(new ResourceLocation("fabric", "item_storage"), Storage.asClass(), ContainerItemContext.class);

    private ItemStorageCompat() {
    }
}

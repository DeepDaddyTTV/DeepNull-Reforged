package dev.deepdaddyttv.deepnullreforged.compat.transfer;

import net.fabricmc.fabric.api.lookup.v1.item.ItemApiLookup;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.resources.ResourceLocation;

/**
 * The item storage lookup, under the id Fabric API gives ItemStorage.ITEM, so it is the same
 * lookup other mods use.
 */
public final class ItemStorageCompat {
    public static final ItemApiLookup<Storage<ItemVariant>, ContainerItemContext> ITEM =
            ItemApiLookup.get(new ResourceLocation("fabric", "item_storage"), Storage.asClass(), ContainerItemContext.class);

    private ItemStorageCompat() {
    }
}

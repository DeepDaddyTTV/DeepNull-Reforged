package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

/** Lets other mods' placement previews show what a held DeepNull would place. */
public final class NullPlacementPreview {
    // Previews ask every frame, so the answer is kept until the held Null's data changes.
    private static @Nullable CustomData cachedData;
    private static @Nullable ItemStack cachedHeld;
    private static ItemStack cachedPreview = ItemStack.EMPTY;

    private NullPlacementPreview() {
    }

    /**
     * The item a placement preview should use for {@code held}: one of the selected stack of a DeepNull when the
     * Null would place it (its Keep and placement settings leave one to use), or {@code held} itself otherwise.
     */
    public static ItemStack itemToPreview(ItemStack held) {
        if (!(held.getItem() instanceof DeepNullItem deepNullItem) || held.getItem() instanceof DampNullItem) {
            return held;
        }
        CustomData data = held.get(DataComponents.CUSTOM_DATA);
        if (held != cachedHeld || data != cachedData) {
            cachedHeld = held;
            cachedData = data;
            cachedPreview = placeable(deepNullItem, held);
        }
        return cachedPreview.isEmpty() ? held : cachedPreview;
    }

    private static ItemStack placeable(DeepNullItem item, ItemStack held) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return ItemStack.EMPTY;
        }
        ItemStack selected = DeepNullInventory.peekSelectedForRender(held, false, minecraft.level.registryAccess()).itemStack();
        if (selected.isEmpty()) {
            return ItemStack.EMPTY;
        }
        DeepNullInventory inventory = new DeepNullInventory(item.tier(), held.copy(), minecraft.level.registryAccess(), null);
        int slot = inventory.getSelectedSlot();
        boolean creative = minecraft.player != null && minecraft.player.getAbilities().instabuild;
        if (slot < 0 || (!creative && Math.min(inventory.getExtractableAmount(slot), inventory.getPlaceableAmount(slot)) <= 0)) {
            return ItemStack.EMPTY;
        }
        return inventory.getSelectedStack().copyWithCount(1);
    }
}

package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullContentMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * What another mod's placement preview should see in a hand holding a Null: the item the Null would place.
 * AE2 draws its cable and part previews only for a held part item, so a Null holding cables showed none.
 */
public final class NullPlacementPreview {
    private NullPlacementPreview() {
    }

    public static ItemStack itemForPreview(ItemStack held) {
        if (!(held.getItem() instanceof DeepNullItem) || held.getItem() instanceof DampNullItem) {
            return held;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return held;
        }
        DeepNullInventory.SelectedRenderPreview preview = DeepNullInventory.peekSelectedForRender(held, false, minecraft.level.registryAccess());
        if (preview.contentMode() != DeepNullContentMode.ITEMS || preview.itemStack().isEmpty()) {
            return held;
        }
        return preview.itemStack().copyWithCount(1);
    }
}

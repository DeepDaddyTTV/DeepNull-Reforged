package dev.deepdaddyttv.deepnullreforged.api;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.world.item.ItemStack;

/**
 * An item from an add-on mod that the Null Workbench can colour and trim like a DeepNull. Implement it on the item class.
 *
 * <p>The Style tab takes it, sets its frame, glass and trim colours, and puts smithing template trims on it. It has its own
 * glass, so the items that give a DeepNull another glass design do nothing for it. The colours are kept in the stack's
 * custom data, next to whatever the add-on stores there.
 *
 * <p>To show them, add a second item model named like the item's own with {@code _styled} at the end, for example
 * {@code models/item/my_null_styled.json}, whose frame has tint index 0 and whose greyscale glass has tint index 1. DeepNull
 * swaps it in once the item is coloured and draws trims on top. The item's own model must not be {@code builtin/entity}.
 */
public interface StyleableNull {
    /** The tier whose glass colour this has until the player picks another. */
    DeepNullTier styleTier(ItemStack stack);

    /**
     * The frame colour this has until the player picks another, as the tint of the greyscale frame. It should match the
     * frame of the normal model. A DeepNull's grey unless the add-on says otherwise.
     */
    default int styleFrameColor(ItemStack stack) {
        return DeepNullInventory.DEFAULT_DEEPNULL_FRAME_COLOR;
    }
}

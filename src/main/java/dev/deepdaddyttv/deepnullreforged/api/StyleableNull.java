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
 * <p>To show them, use the item model type {@code deepnullreforged:styleable_null}, with a {@code model} for the normal look
 * and a {@code styled} model whose frame has tint index 0 and whose greyscale glass has tint index 1.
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

package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.nbt.INBT;
import net.minecraft.item.ItemStack;

/**
 * A Null's settings without its contents or upgrades, as the Synchronizer backs them up and restores them:
 * slot modes, the selected slot, the auto toggles and the style.
 */
public final class DeepNullConfiguration {
    private static final String[] ROOT_KEYS = {
            DeepNullItem.SELECTED_SLOT_TAG,
            DeepNullData.AUTO_PICKUP,
            DeepNullData.AUTO_FEEDING,
            DeepNullData.AUTO_SMELTING,
            DeepNullStyle.FRAME_COLOR_TAG,
            DeepNullStyle.GLASS_COLOR_TAG,
            DeepNullStyle.STYLE_VARIANT_TAG
    };
    private static final String[] SLOT_MODE_KEYS = {"ExtractionModes", "CustomExtractionModes", "PlacementModes"};
    private static final String SLOT_MODES_TAG = "SlotModes";

    private DeepNullConfiguration() {
    }

    public static CompoundNBT export(ItemStack stack) {
        CompoundNBT configuration = new CompoundNBT();
        CompoundNBT tag = stack.getTag();
        if (tag == null) {
            return configuration;
        }
        for (String key : ROOT_KEYS) {
            INBT value = tag.get(key);
            if (value != null) configuration.put(key, value.copy());
        }
        CompoundNBT inventory = tag.getCompound(DeepNullItemHandler.INVENTORY_TAG);
        CompoundNBT modes = new CompoundNBT();
        for (String key : SLOT_MODE_KEYS) {
            INBT value = inventory.get(key);
            if (value != null) modes.put(key, value.copy());
        }
        if (!modes.isEmpty()) configuration.put(SLOT_MODES_TAG, modes);
        return configuration;
    }

    /** Replaces the Null's settings with the stored ones. Contents and upgrades stay as they are. */
    public static void apply(ItemStack stack, CompoundNBT configuration) {
        CompoundNBT tag = stack.getOrCreateTag();
        for (String key : ROOT_KEYS) {
            INBT value = configuration.get(key);
            if (value != null) tag.put(key, value.copy()); else tag.remove(key);
        }
        if (stack.getItem() instanceof DeepNullItem) {
            CompoundNBT inventory = tag.getCompound(DeepNullItemHandler.INVENTORY_TAG);
            CompoundNBT modes = configuration.getCompound(SLOT_MODES_TAG);
            for (String key : SLOT_MODE_KEYS) {
                INBT value = modes.get(key);
                if (value != null) inventory.put(key, value.copy()); else inventory.remove(key);
            }
            tag.put(DeepNullItemHandler.INVENTORY_TAG, inventory);
            // Reading and saving through the handler applies the same clean-up as a normal load.
            ((DeepNullItem) stack.getItem()).createHandler(stack).saveOwner();
        }
        if (!DeepNullStyle.variant(stack).supports(DeepNullStyle.isDampNull(stack))) {
            tag.remove(DeepNullStyle.STYLE_VARIANT_TAG);
        }
        if (tag.isEmpty()) stack.setTag(null);
    }
}

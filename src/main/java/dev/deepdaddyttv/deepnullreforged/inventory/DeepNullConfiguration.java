package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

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

    public static CompoundTag export(ItemStack stack) {
        CompoundTag configuration = new CompoundTag();
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            return configuration;
        }
        for (String key : ROOT_KEYS) {
            Tag value = tag.get(key);
            if (value != null) configuration.put(key, value.copy());
        }
        CompoundTag inventory = tag.getCompound(DeepNullItemHandler.INVENTORY_TAG);
        CompoundTag modes = new CompoundTag();
        for (String key : SLOT_MODE_KEYS) {
            Tag value = inventory.get(key);
            if (value != null) modes.put(key, value.copy());
        }
        if (!modes.isEmpty()) configuration.put(SLOT_MODES_TAG, modes);
        return configuration;
    }

    /** Replaces the Null's settings with the stored ones. Contents and upgrades stay as they are. */
    public static void apply(ItemStack stack, CompoundTag configuration) {
        CompoundTag tag = stack.getOrCreateTag();
        for (String key : ROOT_KEYS) {
            Tag value = configuration.get(key);
            if (value != null) tag.put(key, value.copy()); else tag.remove(key);
        }
        if (stack.getItem() instanceof DeepNullItem) {
            CompoundTag inventory = tag.getCompound(DeepNullItemHandler.INVENTORY_TAG);
            CompoundTag modes = configuration.getCompound(SLOT_MODES_TAG);
            for (String key : SLOT_MODE_KEYS) {
                Tag value = modes.get(key);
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

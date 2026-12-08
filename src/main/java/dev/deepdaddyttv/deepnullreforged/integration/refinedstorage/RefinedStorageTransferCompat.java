package dev.deepdaddyttv.deepnullreforged.integration.refinedstorage;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.Nullable;

/**
 * Refined Storage shift-click transfer. Refined Storage on 1.18.2 is the 1.10 line, whose API
 * differs from the RS 2 API used on newer lines; until that port lands, transfers fall through
 * to the generic item and fluid handler paths.
 */
public final class RefinedStorageTransferCompat {
    private RefinedStorageTransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        return null;
    }

    public static @Nullable InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        return null;
    }
}

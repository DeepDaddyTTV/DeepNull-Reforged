package dev.deepdaddyttv.deepnullreforged.client.render;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.client.ClientDeepNullAccess;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullContentMode;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import net.minecraft.Util;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

public final class DeepNullHudState {
    private static HudKey lastKey = HudKey.EMPTY;
    private static long visibleUntil;

    private DeepNullHudState() {
    }

    public static void tick(Player player) {
        HudKey nextKey = HudKey.from(ClientDeepNullAccess.peekHeldDeepNull(player));
        if (!nextKey.equals(lastKey)) {
            lastKey = nextKey;
            visibleUntil = nextKey.active() ? Util.getMillis() + DeepNullConfig.getHudDisplayMs() : 0L;
        }
    }

    /** Keeps the HUD from timing out while a loading screen hides it, so it shows once the world appears. */
    public static void holdWhileLoading() {
        if (lastKey.active()) {
            visibleUntil = Util.getMillis() + DeepNullConfig.getHudDisplayMs();
        }
    }

    public static boolean shouldRender() {
        return DeepNullConfig.isHudEnabled() && visibleUntil > Util.getMillis();
    }

    public static void clear() {
        lastKey = HudKey.EMPTY;
        visibleUntil = 0L;
    }

    private record HudKey(int inventorySlot, int stackIdentity, int outerHash, int selectedSlot, int selectedHash, int selectedFluidHash, int selectedChemicalHash, DeepNullContentMode mode) {
        private static final HudKey EMPTY = new HudKey(-1, 0, 0, -1, 0, 0, 0, DeepNullContentMode.ITEMS);

        private static HudKey from(ClientDeepNullAccess.HeldDeepNullPreview held) {
            if (held == null) {
                return EMPTY;
            }

            var preview = held.preview();
            FluidStack selectedFluid = preview.fluidStack();
            StoredChemical selectedChemical = preview.chemicalStack();

            return new HudKey(
                    held.inventorySlot(),
                    // A command or the server replacing the held Null with an identical copy is still a new Null in
                    // hand, so the HUD shows again, as it does after switching hotbar slots.
                    System.identityHashCode(held.stack()),
                    java.util.Objects.hash(held.stack().getItem(), held.stack().getTag()),
                    preview.selectedSlot(),
                    java.util.Objects.hash(preview.itemStack().getItem(), preview.itemStack().getTag()),
                    selectedFluid.isEmpty() ? 0 : selectedFluid.hashCode(),
                    selectedChemical.isEmpty() ? 0 : 31 * selectedChemical.chemicalId().hashCode() + Long.hashCode(selectedChemical.amount()),
                    preview.contentMode()
            );
        }

        private boolean active() {
            return inventorySlot >= 0
                    && selectedSlot >= 0
                    && ((mode == DeepNullContentMode.FLUIDS && (selectedFluidHash != 0 || selectedChemicalHash != 0))
                    || (mode != DeepNullContentMode.FLUIDS && selectedHash != 0));
        }
    }
}

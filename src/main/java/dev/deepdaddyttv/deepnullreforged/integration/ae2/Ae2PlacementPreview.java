package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.compat.Stacks;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.RenderHighlightEvent;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * AE2 draws its cable and part placement preview only for a part held in the hand. When the hand holds a DeepNull
 * whose selected slot is a part it would place, this draws AE2's own preview for that part, since right-clicking
 * places it the same way. Everything AE2 is reached by reflection, so nothing here loads without AE2.
 */
public final class Ae2PlacementPreview {
    private static boolean resolved;
    private static @Nullable Class<?> partItemClass;
    private static @Nullable Method showPartPlacementPreview;
    private static @Nullable Method previewEnabled;
    private static @Nullable Object aeConfig;

    // Previews run every frame, so the answer is kept until the held Null's data changes.
    private static @Nullable ItemStack cachedHeld;
    private static @Nullable CompoundTag cachedTag;
    private static ItemStack cachedPreview = ItemStack.EMPTY;

    private Ae2PlacementPreview() {
    }

    public static void onRenderHighlight(RenderHighlightEvent.Block event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        BlockHitResult target = event.getTarget();
        if (player == null || minecraft.level == null || target.getType() != HitResult.Type.BLOCK) {
            return;
        }
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(held.getItem() instanceof DeepNullItem) || held.getItem() instanceof DampNullItem || !resolve()) {
            return;
        }
        ItemStack part = itemToPreview(held, player);
        if (part.isEmpty() || !partItemClass.isInstance(part.getItem())) {
            return;
        }
        try {
            if (previewEnabled != null && aeConfig != null && !(boolean) previewEnabled.invoke(aeConfig)) {
                return;
            }
            showPartPlacementPreview.invoke(null, player, event.getPoseStack(), event.getMultiBufferSource(),
                    event.getCamera(), target, part);
        } catch (ReflectiveOperationException | RuntimeException e) {
            DeepNullReforged.LOGGER.debug("AE2 placement preview for a held DeepNull is off: {}", e.toString());
            showPartPlacementPreview = null;
            resolved = true;
        }
    }

    /** One of the selected stack when the Null would place it (Keep and placement settings allow), else empty. */
    private static ItemStack itemToPreview(ItemStack held, Player player) {
        CompoundTag tag = held.getTag();
        if (held != cachedHeld || tag != cachedTag) {
            cachedHeld = held;
            cachedTag = tag;
            cachedPreview = placeable((DeepNullItem) held.getItem(), held, player);
        }
        return cachedPreview;
    }

    private static ItemStack placeable(DeepNullItem item, ItemStack held, Player player) {
        DeepNullInventory inventory = new DeepNullInventory(item.tier(), held.copy(), player.level.registryAccess(), null);
        int slot = inventory.getSelectedSlot();
        if (slot < 0) {
            return ItemStack.EMPTY;
        }
        boolean creative = player.getAbilities().instabuild;
        if (!creative && Math.min(inventory.getExtractableAmount(slot), inventory.getPlaceableAmount(slot)) <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack selected = inventory.getSelectedStack();
        return selected.isEmpty() ? ItemStack.EMPTY : Stacks.copyWithCount(selected, 1);
    }

    private static boolean resolve() {
        if (!resolved) {
            resolved = true;
            try {
                partItemClass = Class.forName("appeng.api.parts.IPartItem");
                Class<?> hook = Class.forName("appeng.hooks.RenderBlockOutlineHook");
                Method show = hook.getDeclaredMethod("showPartPlacementPreview", Player.class, PoseStack.class,
                        MultiBufferSource.class, Camera.class, BlockHitResult.class, ItemStack.class);
                show.setAccessible(true);
                try {
                    Class<?> config = Class.forName("appeng.core.AEConfig");
                    aeConfig = config.getMethod("instance").invoke(null);
                    previewEnabled = config.getMethod("isPlacementPreviewEnabled");
                } catch (ReflectiveOperationException ignored) {
                    // Older AE2 without the option: always preview, like AE2 did then.
                }
                showPartPlacementPreview = show;
            } catch (ReflectiveOperationException | RuntimeException e) {
                DeepNullReforged.LOGGER.debug("AE2 placement preview for a held DeepNull is unavailable: {}", e.toString());
                showPartPlacementPreview = null;
            }
        }
        return showPartPlacementPreview != null && partItemClass != null;
    }
}

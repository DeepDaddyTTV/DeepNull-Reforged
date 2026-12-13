package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import java.lang.reflect.Method;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.DrawSelectionEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;

/**
 * AE2 draws its cable and part placement preview only for a part held in the hand. When the hand holds a DeepNull
 * whose selected slot is a part, this asks AE2 to draw the preview for that part, since right-clicking places it
 * the same way.
 */
public final class NullPlacementPreview {
    // Previews ask every frame, so the answer is kept until the held Null's data changes.
    private static @Nullable CompoundTag cachedTag;
    private static @Nullable ItemStack cachedHeld;
    private static ItemStack cachedPreview = ItemStack.EMPTY;
    private static @Nullable Method ae2ShowPreview;
    private static @Nullable Method ae2PreviewEnabled;
    private static @Nullable Object ae2Config;
    private static boolean ae2Failed;

    private NullPlacementPreview() {
    }

    /** Hooks the preview in when AE2 is loaded. */
    public static void install() {
        if (ModList.get().isLoaded("ae2")) {
            // AE2 cancels the highlight event over cables and other part hosts, so listen to canceled events too.
            MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.HIGH, true,
                    DrawSelectionEvent.HighlightBlock.class, NullPlacementPreview::onHighlightBlock);
        }
    }

    /**
     * The item a placement preview should use for {@code held}: one of the selected stack of a DeepNull when the
     * Null would place it (its Keep and placement settings leave one to use), or empty otherwise.
     */
    public static ItemStack itemToPreview(ItemStack held) {
        if (!(held.getItem() instanceof DeepNullItem deepNullItem) || held.getItem() instanceof DampNullItem) {
            return ItemStack.EMPTY;
        }
        CompoundTag tag = held.getTag();
        if (held != cachedHeld || tag != cachedTag) {
            cachedHeld = held;
            cachedTag = tag;
            cachedPreview = placeable(deepNullItem, held);
        }
        return cachedPreview;
    }

    private static ItemStack placeable(DeepNullItem item, ItemStack held) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return ItemStack.EMPTY;
        }
        if (DeepNullInventory.peekSelectedForRender(held, false, minecraft.level.registryAccess()).itemStack().isEmpty()) {
            return ItemStack.EMPTY;
        }
        DeepNullInventory inventory = new DeepNullInventory(item.tier(), held.copy(), minecraft.level.registryAccess(), null);
        int slot = inventory.getSelectedSlot();
        boolean creative = minecraft.player != null && minecraft.player.getAbilities().instabuild;
        if (slot < 0 || (!creative && Math.min(inventory.getExtractableAmount(slot), inventory.getPlaceableAmount(slot)) <= 0)) {
            return ItemStack.EMPTY;
        }
        ItemStack preview = inventory.getSelectedStack().copy();
        preview.setCount(1);
        return preview;
    }

    private static void onHighlightBlock(DrawSelectionEvent.HighlightBlock event) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        BlockHitResult target = event.getTarget();
        if (player == null || target.getType() != HitResult.Type.BLOCK || !resolveAe2()) {
            return;
        }
        ItemStack preview = itemToPreview(player.getItemInHand(InteractionHand.MAIN_HAND));
        if (preview.isEmpty()) {
            return;
        }
        try {
            if (!(boolean) ae2PreviewEnabled.invoke(ae2Config)) {
                return;
            }
            ae2ShowPreview.invoke(null, player, event.getPoseStack(), event.getMultiBufferSource(), event.getCamera(), target, preview);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            ae2Failed = true;
        }
    }

    private static boolean resolveAe2() {
        if (ae2ShowPreview != null) {
            return true;
        }
        if (ae2Failed) {
            return false;
        }
        try {
            Class<?> hook = Class.forName("appeng.hooks.RenderBlockOutlineHook");
            Method show = hook.getDeclaredMethod("showPartPlacementPreview", Player.class, PoseStack.class,
                    MultiBufferSource.class, Camera.class, BlockHitResult.class, ItemStack.class);
            show.setAccessible(true);
            Class<?> configClass = Class.forName("appeng.core.AEConfig");
            ae2Config = configClass.getMethod("instance").invoke(null);
            ae2PreviewEnabled = configClass.getMethod("isPlacementPreviewEnabled");
            ae2ShowPreview = show;
            return true;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            ae2Failed = true;
            return false;
        }
    }
}

package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * AE2 draws a ghost of a cable or part where it will go, but only for one held in the hand. A DeepNull places its
 * selected item, so while one is held this asks AE2 to draw the same preview for that item. Loaded only with AE2.
 */
public final class Ae2PlacementPreview {
    private static @Nullable Method partPreview;
    private static @Nullable Method facadePreview;
    private static final ResourceLocation PHASE = new ResourceLocation("deepnullreforged", "ae2_placement_preview");
    private static boolean failed;
    private static @Nullable ItemStack cachedNull;
    private static @Nullable CompoundTag cachedTag;
    private static ItemStack cachedSelected = ItemStack.EMPTY;

    private Ae2PlacementPreview() {
    }

    public static void register() {
        // AE2 draws its own outline on cables and part hosts and stops the outline events there, so this listener
        // runs in a phase before everyone else's to still be reached.
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.addPhaseOrdering(PHASE, Event.DEFAULT_PHASE);
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(PHASE, (context, hitResult) -> {
            if (hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                render(context.matrixStack(), context.consumers(), context.camera(), hit);
            }
            // Never replaces the normal outline; the preview is drawn on top of it.
            return true;
        });
    }

    private static void render(PoseStack poseStack, @Nullable MultiBufferSource buffers, Camera camera, BlockHitResult hit) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (failed || buffers == null || player == null || minecraft.level == null || !appeng.core.AEConfig.instance().isPlacementPreviewEnabled()) {
            return;
        }
        ItemStack selected = selectedItem(player.getMainHandItem(), minecraft);
        if (selected.isEmpty() || !(selected.getItem() instanceof appeng.api.parts.IPartItem<?>
                || selected.getItem() instanceof appeng.api.implementations.items.IFacadeItem)) {
            return;
        }
        try {
            if (partPreview == null) {
                Class<?> hook = Class.forName("appeng.hooks.RenderBlockOutlineHook");
                partPreview = hook.getDeclaredMethod("showPartPlacementPreview", Player.class, PoseStack.class,
                        MultiBufferSource.class, Camera.class, BlockHitResult.class, ItemStack.class);
                partPreview.setAccessible(true);
                facadePreview = hook.getDeclaredMethod("showFacadePlacementPreview", PoseStack.class, MultiBufferSource.class,
                        Camera.class, BlockHitResult.class, appeng.api.parts.IPartHost.class, ItemStack.class);
                facadePreview.setAccessible(true);
            }
            partPreview.invoke(null, player, poseStack, buffers, camera, hit, selected);
            if (minecraft.level.getBlockEntity(hit.getBlockPos()) instanceof appeng.api.parts.IPartHost host) {
                facadePreview.invoke(null, poseStack, buffers, camera, hit, host, selected);
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            // A different AE2 build without these hooks: placing still works, just without the preview.
            failed = true;
        }
    }

    /** The held DeepNull's selected item, decoded once per change of the Null's data. */
    private static ItemStack selectedItem(ItemStack held, Minecraft minecraft) {
        if (!(held.getItem() instanceof DeepNullItem deepNullItem) || held.getItem() instanceof DampNullItem) {
            return ItemStack.EMPTY;
        }
        if (held != cachedNull || held.getTag() != cachedTag) {
            cachedNull = held;
            cachedTag = held.getTag();
            cachedSelected = new DeepNullInventory(deepNullItem.tier(), held.copy(), minecraft.level.registryAccess(), null).getSelectedStack().copy();
        }
        return cachedSelected;
    }
}

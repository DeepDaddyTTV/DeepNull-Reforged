package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import appeng.api.parts.IPartItem;
import appeng.core.AEConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * AE2 draws its cable and part placement preview only for a cable or part held in the hand. With a Null in the main
 * hand whose selected slot holds an AE2 part (a cable, terminal and so on), this draws the same preview, through AE2's
 * own preview code, so placing from a Null looks like placing the part itself. Only loaded when AE2 is installed.
 */
public final class Ae2PlacementPreviewClient {
    private static @Nullable MethodHandle showPartPlacementPreview;
    private static boolean unavailable;
    private static boolean loggedDrawError;
    private static final ResourceLocation PHASE = new ResourceLocation("deepnullreforged", "ae2_placement_preview");

    private Ae2PlacementPreviewClient() {
    }

    public static void install() {
        // AE2 draws its own outline on cables and part hosts and returns false there, which stops later listeners.
        // This one runs in a phase before everyone else's so it is still reached.
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.addPhaseOrdering(PHASE, Event.DEFAULT_PHASE);
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register(PHASE, Ae2PlacementPreviewClient::beforeBlockOutline);
    }

    private static boolean beforeBlockOutline(WorldRenderContext context, @Nullable HitResult hitResult) {
        // Always let the vanilla outline draw too, like AE2's own preview does.
        if (unavailable || !(hitResult instanceof BlockHitResult blockHit) || blockHit.getType() != HitResult.Type.BLOCK
                || context.consumers() == null) {
            return true;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null) {
            return true;
        }
        ItemStack part = selectedPart(player);
        if (part.isEmpty()) {
            return true;
        }
        try {
            if (!AEConfig.instance().isPlacementPreviewEnabled()) {
                return true;
            }
            MethodHandle preview = previewHandle();
            if (preview != null) {
                preview.invoke(player, context.matrixStack(), context.consumers(), context.camera(), blockHit, part);
            }
        } catch (ReflectiveOperationException | LinkageError error) {
            // A different AE2 build without this preview code: stop trying, placement itself still works.
            unavailable = true;
        } catch (Throwable error) {
            // One odd frame (an unusual block or part) must not switch the preview off for the rest of the session.
            if (!loggedDrawError) {
                loggedDrawError = true;
                dev.deepdaddyttv.deepnullreforged.DeepNullReforged.LOGGER.debug("AE2 placement preview skipped a frame", error);
            }
        }
        return true;
    }

    /** The AE2 part in the selected slot of a Null held in the main hand, or empty. */
    static ItemStack selectedPart(Player player) {
        ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
        if (!(held.getItem() instanceof DeepNullItem) || held.getItem() instanceof DampNullItem) {
            return ItemStack.EMPTY;
        }
        ItemStack selected = DeepNullInventory.peekSelectedForRender(held, false, player.getLevel().registryAccess()).itemStack();
        return selected.getItem() instanceof IPartItem<?> ? selected.copyWithCount(1) : ItemStack.EMPTY;
    }

    private static @Nullable MethodHandle previewHandle() throws ReflectiveOperationException {
        if (showPartPlacementPreview == null) {
            Class<?> hook = Class.forName("appeng.hooks.RenderBlockOutlineHook");
            Method method = hook.getDeclaredMethod("showPartPlacementPreview", Player.class, PoseStack.class,
                    MultiBufferSource.class, Camera.class, BlockHitResult.class, ItemStack.class);
            method.setAccessible(true);
            showPartPlacementPreview = MethodHandles.lookup().unreflect(method);
        }
        return showPartPlacementPreview;
    }
}

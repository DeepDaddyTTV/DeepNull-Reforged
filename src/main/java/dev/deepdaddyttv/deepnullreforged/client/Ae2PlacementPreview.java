package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;

/**
 * AE2 draws a ghost preview of a cable or part only while the part item itself is held. When a held DeepNull would
 * place an AE2 part from its selected slot, this draws the same preview, through AE2's own renderer, so placing from
 * a Null looks like placing from the hand. It follows AE2's placement preview setting. Without AE2 it does nothing.
 */
@Mod.EventBusSubscriber(modid = DeepNullReforged.MODID, value = Dist.CLIENT)
public final class Ae2PlacementPreview {
    private static final String HOOK = "appeng.hooks.RenderBlockOutlineHook";
    private static boolean resolved;
    private static @Nullable Class<?> partItemClass;
    private static @Nullable Method showPartPreview;
    private static @Nullable Method previewEnabled;
    private static @Nullable Method configInstance;

    private Ae2PlacementPreview() {
    }

    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void onRenderHighlight(RenderHighlightEvent.Block event) {
        if (!ModList.get().isLoaded("ae2")) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        BlockHitResult target = event.getTarget();
        if (player == null || target.getType() != HitResult.Type.BLOCK || player.isShiftKeyDown()) {
            // Crouching with a Null transfers with storage instead of placing. AE2 cancels the event when it draws
            // its own outline over a cable bus, so this also runs for cancelled events.
            return;
        }
        ItemStack part = selectedPlacement(player.getItemInHand(InteractionHand.MAIN_HAND));
        if (part.isEmpty() || !resolve() || partItemClass == null || !partItemClass.isInstance(part.getItem())) {
            return;
        }
        try {
            if (configInstance != null && previewEnabled != null && !(Boolean) previewEnabled.invoke(configInstance.invoke(null))) {
                return;
            }
            // AE2 draws the preview in two passes, the same way it does for a held part.
            showPartPreview.invoke(null, player, event.getPoseStack(), event.getMultiBufferSource(), event.getCamera(), target, part, true);
            showPartPreview.invoke(null, player, event.getPoseStack(), event.getMultiBufferSource(), event.getCamera(), target, part, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // A different AE2 build: no preview, placement still works.
            showPartPreview = null;
        }
    }

    /** The item a held DeepNull would place on a right-click: its selected stack. */
    static ItemStack selectedPlacement(ItemStack held) {
        if (!(held.getItem() instanceof DeepNullItem) || held.getItem() instanceof DampNullItem) {
            return ItemStack.EMPTY;
        }
        var level = Minecraft.getInstance().level;
        return DeepNullInventory.peekSelectedForRender(held, false, level == null ? null : level.registryAccess()).itemStack();
    }

    private static boolean resolve() {
        if (resolved) {
            return showPartPreview != null;
        }
        resolved = true;
        try {
            partItemClass = Class.forName("appeng.api.parts.IPartItem");
            Class<?> hook = Class.forName(HOOK);
            Method method = hook.getDeclaredMethod("showPartPlacementPreview",
                    net.minecraft.world.entity.player.Player.class, com.mojang.blaze3d.vertex.PoseStack.class,
                    net.minecraft.client.renderer.MultiBufferSource.class, net.minecraft.client.Camera.class,
                    BlockHitResult.class, ItemStack.class, boolean.class);
            method.setAccessible(true);
            showPartPreview = method;
            try {
                Class<?> config = Class.forName("appeng.core.AEConfig");
                configInstance = config.getMethod("instance");
                previewEnabled = config.getMethod("isPlacementPreviewEnabled");
            } catch (ReflectiveOperationException ignored) {
                configInstance = null;
                previewEnabled = null;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            showPartPreview = null;
        }
        return showPartPreview != null;
    }
}

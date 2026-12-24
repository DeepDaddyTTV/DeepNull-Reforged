package dev.deepdaddyttv.deepnullreforged.integration.refinedstorage;

import com.refinedmods.refinedstorage.api.core.Action;
import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.api.network.storage.StorageNetworkComponent;
import com.refinedmods.refinedstorage.api.storage.Actor;
import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.storage.PlayerActor;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.api.support.network.InWorldNetworkNodeContainer;
import com.refinedmods.refinedstorage.common.grid.AbstractGridBlockEntity;
import com.refinedmods.refinedstorage.common.iface.InterfaceBlockEntity;
import com.refinedmods.refinedstorage.common.support.resource.FluidResource;
import com.refinedmods.refinedstorage.common.support.resource.ItemResource;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

/**
 * Refined Storage shift-click transfer. Shift-right-click a Grid, Crafting Grid, Pattern Grid or Interface on a
 * network with a Null: it pushes its contents into the network's storage, or, when nothing goes in, refills the
 * stacks and fluids it already holds from the network. It runs only on that click, never on a tick. Refined Storage
 * counts fluids in its platform unit (droplets on Fabric); the Null counts millibuckets, so fluid moves are rounded
 * down to whole millibuckets before anything is executed.
 */
public final class RefinedStorageTransferCompat {
    private RefinedStorageTransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide()) {
            // The client has no network, so it can't see its storage. Answer for every Grid and Interface so the
            // client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.SUCCESS : null;
        }
        StorageNetworkComponent storage = getStorage(context);
        if (storage == null) {
            // A Grid or Interface without a working network refuses; it never places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }
        Actor actor = actor(context);
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveItemsToStorage(inventory, storage, actor);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = refillStoredItemTypes(inventory, storage, actor);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    public static @Nullable InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide()) {
            // The client has no network, so it can't see its storage. Answer for every Grid and Interface so the
            // client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.SUCCESS : null;
        }
        StorageNetworkComponent storage = getStorage(context);
        if (storage == null) {
            // A Grid or Interface without a working network refuses; it never places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }
        Actor actor = actor(context);
        long unitsPerMillibucket = unitsPerMillibucket();
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveFluidsToStorage(inventory, storage, actor, unitsPerMillibucket);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = refillStoredFluidTypes(inventory, storage, actor, unitsPerMillibucket);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    /** Grids (Grid, Crafting Grid, Pattern Grid) and the Interface: the blocks the Null transfers with. */
    public static boolean isTransferTarget(UseOnContext context) {
        var blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        return blockEntity instanceof AbstractGridBlockEntity || blockEntity instanceof InterfaceBlockEntity;
    }

    /** The storage of the network the clicked block belongs to, or null when it is not a connected RS block. */
    public static @Nullable StorageNetworkComponent getStorage(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof AbstractNetworkNodeContainerBlockEntity<?> blockEntity)) {
            return null;
        }
        // Like AE2's terminals and Interface: only Grids (Grid, Crafting Grid, Pattern Grid) and the Interface talk
        // to the network for the player. Cables, the Controller, disk drives and the rest do nothing.
        if (!(blockEntity instanceof AbstractGridBlockEntity) && !(blockEntity instanceof InterfaceBlockEntity)) {
            return null;
        }
        for (InWorldNetworkNodeContainer container : blockEntity.getContainerProvider().getContainers()) {
            Network network = container.getNode().getNetwork();
            if (network != null) {
                return network.getComponent(StorageNetworkComponent.class);
            }
        }
        return null;
    }

    private static Actor actor(UseOnContext context) {
        return context.getPlayer() != null ? new PlayerActor(context.getPlayer()) : Actor.EMPTY;
    }

    /** Refined Storage fluid units in one millibucket: 81 droplets on Fabric. */
    private static long unitsPerMillibucket() {
        return Math.max(1L, Platform.INSTANCE.getBucketAmount() / FluidType.BUCKET_VOLUME);
    }

    public static boolean moveItemsToStorage(DeepNullInventory inventory, StorageNetworkComponent storage, Actor actor) {
        if (inventory.getTransferOutputMode().isLocked()) {
            return false;
        }
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                ItemStack extractable = inventory.getExtractableStackInSlot(slot);
                if (extractable.isEmpty()) {
                    continue;
                }
                long inserted = storage.insert(ItemResource.ofItemStack(extractable), extractable.getCount(), Action.EXECUTE, actor);
                if (inserted <= 0) {
                    continue;
                }
                inventory.extractItem(slot, (int) Math.min(inserted, Integer.MAX_VALUE), false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    public static boolean refillStoredItemTypes(DeepNullInventory inventory, StorageNetworkComponent storage, Actor actor) {
        boolean movedAny = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stored = inventory.getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            // The filter may refuse what this slot holds. Taking it out of the network first would destroy it.
            int space = inventory.getFillLimit(slot) - stored.getCount();
            if (space <= 0 || !inventory.isItemValid(slot, stored)) {
                continue;
            }
            long moved = storage.extract(ItemResource.ofItemStack(stored), space, Action.EXECUTE, actor);
            if (moved <= 0) {
                continue;
            }
            inventory.insertItem(slot, stored.copyWithCount((int) Math.min(moved, Integer.MAX_VALUE)), false);
            movedAny = true;
        }
        return movedAny;
    }

    public static boolean moveFluidsToStorage(DeepNullInventory inventory, StorageNetworkComponent storage, Actor actor, long unitsPerMillibucket) {
        if (inventory.getTransferOutputMode().isLocked()) {
            return false;
        }
        boolean movedAny = false;
        boolean progressed;
        do {
            progressed = false;
            for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
                FluidStack stored = inventory.getFluidInSlot(slot);
                if (stored.isEmpty()) {
                    continue;
                }
                FluidResource resource = fluidResource(stored);
                if (inventory.getTransferOutputMode().matchingOnly()
                        && storage.extract(resource, 1, Action.SIMULATE, actor) <= 0L) {
                    continue;
                }
                long accepted = storage.insert(resource, stored.getAmount() * unitsPerMillibucket, Action.SIMULATE, actor) / unitsPerMillibucket;
                if (accepted <= 0) {
                    continue;
                }
                long inserted = storage.insert(resource, accepted * unitsPerMillibucket, Action.EXECUTE, actor) / unitsPerMillibucket;
                if (inserted <= 0) {
                    continue;
                }
                inventory.drainFluid(slot, (int) Math.min(inserted, Integer.MAX_VALUE), false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    public static boolean refillStoredFluidTypes(DeepNullInventory inventory, StorageNetworkComponent storage, Actor actor, long unitsPerMillibucket) {
        boolean movedAny = false;
        for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
            FluidStack stored = inventory.getFluidInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            int space = inventory.getFluidCapacity() - stored.getAmount();
            if (space <= 0 || inventory.fillFluid(slot, stored.copyWithAmount(1), true) <= 0) {
                continue;
            }
            FluidResource resource = fluidResource(stored);
            long available = storage.extract(resource, space * unitsPerMillibucket, Action.SIMULATE, actor) / unitsPerMillibucket;
            if (available <= 0) {
                continue;
            }
            long moved = storage.extract(resource, available * unitsPerMillibucket, Action.EXECUTE, actor) / unitsPerMillibucket;
            if (moved <= 0) {
                continue;
            }
            inventory.fillFluid(slot, stored.copyWithAmount((int) Math.min(moved, Integer.MAX_VALUE)), false);
            movedAny = true;
        }
        return movedAny;
    }

    private static FluidResource fluidResource(FluidStack stack) {
        return new FluidResource(stack.getFluid(), DataComponentPatch.EMPTY);
    }
}

package dev.deepdaddyttv.deepnullreforged.integration.refinedstorage;

import com.refinedmods.refinedstorage.api.network.INetwork;
import com.refinedmods.refinedstorage.api.network.node.INetworkNode;
import com.refinedmods.refinedstorage.api.network.node.INetworkNodeProxy;
import com.refinedmods.refinedstorage.api.util.Action;
import com.refinedmods.refinedstorage.api.util.IComparer;
import com.refinedmods.refinedstorage.apiimpl.network.node.FluidInterfaceNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.GridNetworkNode;
import com.refinedmods.refinedstorage.apiimpl.network.node.InterfaceNetworkNode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.util.StackCompat;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * Refined Storage counterpart of the AE2 shift-click transfer. Shift-right-click a Grid, Crafting Grid, Pattern
 * Grid, Fluid Grid, Interface or Fluid Interface on a network with a Null: it pushes its contents into the
 * network's storage, or, when nothing goes in, refills the stacks and fluids it already holds from the network.
 * It runs only on that click, never on a tick.
 */
public final class RefinedStorageTransferCompat {
    private static final int EXACT = IComparer.COMPARE_NBT;

    private RefinedStorageTransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide()) {
            // The client has no network, so it can't see its storage. Answer for every Grid and Interface so the
            // client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.SUCCESS : null;
        }
        INetwork storage = getStorage(context);
        if (storage == null) {
            // A Grid or Interface without a working network refuses; it never places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveItemsToStorage(inventory, storage);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = refillStoredItemTypes(inventory, storage);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    public static @Nullable InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide()) {
            // The client has no network, so it can't see its storage. Answer for every Grid and Interface so the
            // client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.SUCCESS : null;
        }
        INetwork storage = getStorage(context);
        if (storage == null) {
            // A Grid or Interface without a working network refuses; it never places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveFluidsToStorage(inventory, storage);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = refillStoredFluidTypes(inventory, storage);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    /** The network the clicked block belongs to, or null when it is not a connected RS block. */
    public static @Nullable INetwork getStorage(UseOnContext context) {
        INetworkNode node = targetNode(context);
        if (node == null) {
            return null;
        }
        INetwork network = node.getNetwork();
        // A Grid or Interface that has no power doesn't talk to the network, like RS itself.
        return network != null && network.canRun() ? network : null;
    }

    /** Grids (Grid, Crafting Grid, Pattern Grid, Fluid Grid) and the Interfaces: the blocks the Null transfers with. */
    private static boolean isTransferTarget(UseOnContext context) {
        return targetNode(context) != null;
    }

    private static @Nullable INetworkNode targetNode(UseOnContext context) {
        BlockEntity blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (!(blockEntity instanceof INetworkNodeProxy<?> proxy)) {
            return null;
        }
        INetworkNode node;
        try {
            node = proxy.getNode();
        } catch (RuntimeException e) {
            return null;
        }
        // Like AE2's terminals and Interface: only Grids and the Interfaces talk to the network for the player.
        // Cables, the Controller, disk drives and the rest do nothing.
        if (!(node instanceof GridNetworkNode) && !(node instanceof InterfaceNetworkNode) && !(node instanceof FluidInterfaceNetworkNode)) {
            return null;
        }
        return node;
    }

    public static boolean moveItemsToStorage(DeepNullInventory inventory, INetwork storage) {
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
                int count = extractable.getCount();
                ItemStack remainder = storage.insertItem(extractable.copy(), count, Action.PERFORM);
                int inserted = count - (remainder.isEmpty() ? 0 : remainder.getCount());
                if (inserted <= 0) {
                    continue;
                }
                inventory.extractItem(slot, inserted, false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    public static boolean refillStoredItemTypes(DeepNullInventory inventory, INetwork storage) {
        boolean movedAny = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stored = inventory.getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            // The Null may refuse what this slot holds. Taking it out of the network first would destroy it.
            int space = inventory.getSlotLimit(slot) - stored.getCount();
            if (space <= 0 || !inventory.isItemValid(slot, stored)) {
                continue;
            }
            ItemStack moved = storage.extractItem(stored.copyWithCount(1), space, EXACT, Action.PERFORM);
            if (moved.isEmpty()) {
                continue;
            }
            inventory.insertItem(slot, stored.copyWithCount(moved.getCount()), false);
            movedAny = true;
        }
        return movedAny;
    }

    public static boolean moveFluidsToStorage(DeepNullInventory inventory, INetwork storage) {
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
                if (inventory.getTransferOutputMode().matchingOnly()
                        && storage.extractFluid(stored, 1, EXACT, Action.SIMULATE).isEmpty()) {
                    continue;
                }
                int amount = stored.getAmount();
                FluidStack remainder = storage.insertFluid(stored.copy(), amount, Action.PERFORM);
                int inserted = amount - (remainder.isEmpty() ? 0 : remainder.getAmount());
                if (inserted <= 0) {
                    continue;
                }
                inventory.drainFluid(slot, inserted, false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    public static boolean refillStoredFluidTypes(DeepNullInventory inventory, INetwork storage) {
        boolean movedAny = false;
        for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
            FluidStack stored = inventory.getFluidInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            int space = inventory.getFluidCapacity() - stored.getAmount();
            if (space <= 0 || inventory.fillFluid(slot, StackCompat.withAmount(stored, 1), true) <= 0) {
                continue;
            }
            FluidStack moved = storage.extractFluid(stored, space, EXACT, Action.PERFORM);
            if (moved.isEmpty()) {
                continue;
            }
            inventory.fillFluid(slot, StackCompat.withAmount(stored, moved.getAmount()), false);
            movedAny = true;
        }
        return movedAny;
    }
}

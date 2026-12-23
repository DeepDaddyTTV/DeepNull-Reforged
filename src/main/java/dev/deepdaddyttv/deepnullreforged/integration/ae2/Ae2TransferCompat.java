package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.IStorageMonitorableAccessor;
import appeng.api.networking.IGridNode;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.ITerminalHost;
import appeng.api.storage.MEStorage;
import appeng.api.implementations.blockentities.IMEChest;
import appeng.blockentity.misc.InterfaceBlockEntity;
import appeng.parts.misc.InterfacePart;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

/**
 * Shift-use transfer between a held Null and an ME network (ME Interface, ME Chest and other blocks that expose
 * AE2's storage accessor). Only loaded when AE2 is installed. AE2 on Fabric counts fluids in droplets, the Null in
 * millibuckets, so fluid moves are rounded down to whole millibuckets.
 */
public final class Ae2TransferCompat {
    static final long DROPLETS_PER_MB = FluidConstants.BUCKET / FluidType.BUCKET_VOLUME;

    private Ae2TransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide) {
            // The client has no grid, so it can't see the network's storage. Answer for every transfer target so
            // the client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.SUCCESS : null;
        }
        IActionSource actionSource = actionSource(context);
        MEStorage storage = getStorage(context, actionSource);
        if (storage == null) {
            // An unpowered or channel-less terminal or ME Chest refuses, like AE2 itself; it never places the
            // Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }

        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveItemsToStorage(inventory, storage, actionSource);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = moveItemsFromStorage(inventory, storage, actionSource);
        }
        return moved ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    public static @Nullable InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide) {
            // The client has no grid, so it can't see the network's storage. Answer for every transfer target so
            // the client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.SUCCESS : null;
        }
        IActionSource actionSource = actionSource(context);
        MEStorage storage = getStorage(context, actionSource);
        if (storage == null) {
            // An unpowered or channel-less terminal or ME Chest refuses, like AE2 itself; it never places the
            // Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }

        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveFluidsToStorage(inventory, storage, actionSource);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = moveFluidsFromStorage(inventory, storage, actionSource);
        }
        return moved ? InteractionResult.CONSUME : InteractionResult.FAIL;
    }

    private static IActionSource actionSource(UseOnContext context) {
        return context.getPlayer() != null ? IActionSource.ofPlayer(context.getPlayer()) : IActionSource.empty();
    }

    public static @Nullable MEStorage getStorage(UseOnContext context, IActionSource actionSource) {
        // An unpowered ME Chest refuses, like an unpowered terminal; its storage accessor would still take items.
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof IMEChest chest && !chest.isPowered()) {
            return null;
        }
        IStorageMonitorableAccessor accessor = IStorageMonitorableAccessor.SIDED.find(
                context.getLevel(), context.getClickedPos(), context.getClickedFace());
        MEStorage storage = accessor == null ? null : accessor.getInventory(actionSource);
        if (storage == null) {
            storage = getNetworkStorage(context);
        }
        return storage;
    }

    /**
     * Whether the clicked block is one the Null transfers with: the ME Chest, a terminal part, an ME Interface (block
     * or part) or anything with an ME storage accessor. Works on the client too, where parts exist but grids don't.
     */
    private static boolean isTransferTarget(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            return false;
        }
        if (blockEntity instanceof ITerminalHost && !(blockEntity instanceof IPartHost)) {
            return true;
        }
        if (blockEntity instanceof InterfaceBlockEntity) {
            return true;
        }
        if (blockEntity instanceof IPartHost host) {
            IPart part = host.selectPartWorld(context.getClickLocation()).part;
            if (part == null) {
                part = host.getPart(context.getClickedFace());
            }
            return part instanceof ITerminalHost || part instanceof InterfacePart;
        }
        if (level.isClientSide) {
            return false;
        }
        return IStorageMonitorableAccessor.SIDED.find(level, pos, context.getClickedFace()) != null;
    }

    /**
     * Terminals (ME Terminal, Crafting Terminal and the like) are parts on a cable bus and don't expose a storage
     * accessor, but they talk to the network directly, so a click on one uses the network's storage. Cables, drives
     * and energy cells stay inert: only terminals, the ME Chest and the ME Interface take part. An unpowered or
     * channel-less terminal refuses, like AE2 itself.
     */
    private static @Nullable MEStorage getNetworkStorage(UseOnContext context) {
        var blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        // The ME Chest is a terminal block, not a part, and its storage accessor can be empty for the clicked side.
        if (blockEntity instanceof ITerminalHost terminalBlock && !(blockEntity instanceof IPartHost)) {
            return terminalBlock.getInventory();
        }
        if (!(blockEntity instanceof IPartHost host)) {
            return null;
        }
        IPart part = host.selectPartWorld(context.getClickLocation()).part;
        if (part == null) {
            part = host.getPart(context.getClickedFace());
        }
        if (!(part instanceof ITerminalHost terminal)) {
            return null;
        }
        IGridNode node = part.getGridNode();
        if (node == null || !node.isActive()) {
            return null;
        }
        return terminal.getInventory();
    }

    public static boolean moveItemsToStorage(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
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
                AEItemKey key = AEItemKey.of(extractable);
                if (key == null) {
                    continue;
                }
                long inserted = storage.insert(key, extractable.getCount(), Actionable.MODULATE, actionSource);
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

    public static boolean moveItemsFromStorage(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
        boolean movedAny = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stored = inventory.getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            // The Null may refuse what this slot holds (a filter, a lock). Taking it out of the network first would lose it.
            int space = inventory.getSlotLimit(slot) - stored.getCount();
            if (space <= 0 || !inventory.isItemValid(slot, stored)) {
                continue;
            }
            AEItemKey key = AEItemKey.of(stored);
            if (key == null) {
                continue;
            }
            long moved = storage.extract(key, space, Actionable.MODULATE, actionSource);
            if (moved <= 0) {
                continue;
            }
            inventory.insertItem(slot, key.toStack((int) Math.min(moved, Integer.MAX_VALUE)), false);
            movedAny = true;
        }
        return movedAny;
    }

    public static boolean moveFluidsToStorage(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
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
                AEFluidKey key = AEFluidKey.of(stored.getFluid());
                if (inventory.getTransferOutputMode().matchingOnly()
                        && storage.extract(key, 1, Actionable.SIMULATE, actionSource) <= 0L) {
                    continue;
                }
                long accepted = storage.insert(key, stored.getAmount() * DROPLETS_PER_MB, Actionable.SIMULATE, actionSource);
                long millibuckets = accepted / DROPLETS_PER_MB;
                if (millibuckets <= 0) {
                    continue;
                }
                long inserted = storage.insert(key, millibuckets * DROPLETS_PER_MB, Actionable.MODULATE, actionSource);
                int drained = (int) Math.min(inserted / DROPLETS_PER_MB, Integer.MAX_VALUE);
                if (drained <= 0) {
                    continue;
                }
                inventory.drainFluid(slot, drained, false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    public static boolean moveFluidsFromStorage(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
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
            AEFluidKey key = AEFluidKey.of(stored.getFluid());
            long available = storage.extract(key, space * DROPLETS_PER_MB, Actionable.SIMULATE, actionSource);
            long millibuckets = available / DROPLETS_PER_MB;
            if (millibuckets <= 0) {
                continue;
            }
            long moved = storage.extract(key, millibuckets * DROPLETS_PER_MB, Actionable.MODULATE, actionSource);
            int filled = (int) Math.min(moved / DROPLETS_PER_MB, Integer.MAX_VALUE);
            if (filled <= 0) {
                continue;
            }
            inventory.fillFluid(slot, stored.copyWithAmount(filled), false);
            movedAny = true;
        }
        return movedAny;
    }
}

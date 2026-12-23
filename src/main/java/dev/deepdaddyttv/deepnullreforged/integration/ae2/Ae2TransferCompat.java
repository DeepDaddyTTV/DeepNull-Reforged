package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.ITerminalHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.IStorageMonitorableAccessor;
import appeng.api.storage.MEStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * Shift-click transfer between a DeepNull and an ME network on AE2 for Fabric.
 * Only loaded when the "ae2" mod is present.
 */
public final class Ae2TransferCompat {
    /** AE2 Fabric counts fluids in droplets: 81 per millibucket. */
    static final long DROPLETS_PER_MB = AEFluidKey.AMOUNT_BUCKET / 1000L;

    private Ae2TransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide) {
            // The client has no grid to open, so it only checks that an ME block answers here.
            return isTransferTarget(context) ? InteractionResult.sidedSuccess(true) : null;
        }
        MEStorage storage = getStorage(context);
        if (storage == null) {
            // An unpowered ME Chest or an unpowered or channel-less terminal refuses, like AE2 itself; it never
            // places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }

        IActionSource actionSource = actionSource(context);
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveItemsToStorage(inventory, storage, actionSource);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = refillStoredItemTypes(inventory, storage, actionSource);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    public static @Nullable InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide) {
            // The client has no grid to open, so it only checks that an ME block answers here.
            return isTransferTarget(context) ? InteractionResult.sidedSuccess(true) : null;
        }
        MEStorage storage = getStorage(context);
        if (storage == null) {
            // An unpowered ME Chest or an unpowered or channel-less terminal refuses, like AE2 itself; it never
            // places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }

        IActionSource actionSource = actionSource(context);
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveFluidsToStorage(inventory, storage, actionSource);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = refillStoredFluidTypes(inventory, storage, actionSource);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    private static IActionSource actionSource(UseOnContext context) {
        return context.getPlayer() != null ? IActionSource.ofPlayer(context.getPlayer()) : IActionSource.empty();
    }

    /**
     * AE2 12 for Minecraft 1.19.2 exposes network storage through {@link IStorageMonitorableAccessor}, the same
     * lookup its storage buses use to reach a subnetwork (ME Interfaces answer it).
     */
    public static @Nullable MEStorage getStorage(UseOnContext context) {
        // An unpowered ME Chest refuses, like an unpowered terminal; its storage lookup would still take items.
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof appeng.api.implementations.blockentities.IMEChest chest
                && !chest.isPowered()) {
            return null;
        }
        IStorageMonitorableAccessor accessor = findAccessor(context);
        if (accessor != null) {
            return accessor.getInventory(actionSource(context));
        }
        return getNetworkStorage(context);
    }

    /**
     * Terminals (ME Terminal, Crafting Terminal and the like) are parts on a cable bus and don't answer the
     * accessor lookup, but they talk to the network directly, so a click on one uses the network's storage.
     * Cables, drives and energy cells stay inert: only terminals, the ME Chest and the ME Interface take part.
     * An unpowered or channel-less terminal refuses, like AE2 itself.
     */
    private static @Nullable MEStorage getNetworkStorage(UseOnContext context) {
        // The ME Chest is a terminal block, not a part, and its storage lookup can be empty for the clicked side.
        ITerminalHost terminalBlock = terminalBlock(context);
        if (terminalBlock != null) {
            return terminalBlock.getInventory();
        }
        IPart part = terminalPart(context);
        if (part == null) {
            return null;
        }
        IGridNode node = part.getGridNode();
        if (node == null || !node.isActive()) {
            return null;
        }
        return ((ITerminalHost) part).getInventory();
    }

    /**
     * Whether the clicked block is one the Null transfers with: an ME Interface or anything else answering the
     * storage lookup, the ME Chest, or a terminal part. Works on the client too, where parts exist but grids don't.
     */
    private static boolean isTransferTarget(UseOnContext context) {
        return findAccessor(context) != null || terminalBlock(context) != null || terminalPart(context) != null;
    }

    private static @Nullable ITerminalHost terminalBlock(UseOnContext context) {
        var blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        return blockEntity instanceof ITerminalHost terminalBlock && !(blockEntity instanceof IPartHost) ? terminalBlock : null;
    }

    private static @Nullable IPart terminalPart(UseOnContext context) {
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof IPartHost host)) {
            return null;
        }
        IPart part = host.selectPartWorld(context.getClickLocation()).part;
        if (part == null) {
            part = host.getPart(context.getClickedFace());
        }
        return part instanceof ITerminalHost ? part : null;
    }

    private static @Nullable IStorageMonitorableAccessor findAccessor(UseOnContext context) {
        IStorageMonitorableAccessor accessor = IStorageMonitorableAccessor.SIDED.find(context.getLevel(), context.getClickedPos(), context.getClickedFace());
        if (accessor == null) {
            accessor = IStorageMonitorableAccessor.SIDED.find(context.getLevel(), context.getClickedPos(), null);
        }
        return accessor;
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
                if (inventory.getTransferOutputMode().matchingOnly()
                        && storage.extract(key, 1, Actionable.SIMULATE, actionSource) <= 0L) {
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

    public static boolean refillStoredItemTypes(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
        boolean movedAny = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stored = inventory.getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }

            // The Null may refuse what this slot holds (a filter, a lock). Taking it out of the network first could lose it.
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

            ItemStack leftover = inventory.insertItem(slot, key.toStack((int) Math.min(moved, Integer.MAX_VALUE)), false);
            if (!leftover.isEmpty()) {
                storage.insert(key, leftover.getCount(), Actionable.MODULATE, actionSource);
            }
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

                // Only whole millibuckets, so nothing is lost converting back from droplets.
                long acceptedDroplets = storage.insert(key, stored.getAmount() * DROPLETS_PER_MB, Actionable.SIMULATE, actionSource);
                long millibuckets = acceptedDroplets / DROPLETS_PER_MB;
                if (millibuckets <= 0) {
                    continue;
                }
                long inserted = storage.insert(key, millibuckets * DROPLETS_PER_MB, Actionable.MODULATE, actionSource);
                int insertedMb = (int) Math.min(inserted / DROPLETS_PER_MB, Integer.MAX_VALUE);
                if (insertedMb <= 0) {
                    continue;
                }

                inventory.drainFluid(slot, insertedMb, false);
                movedAny = true;
                progressed = true;
            }
        } while (progressed);
        return movedAny;
    }

    public static boolean refillStoredFluidTypes(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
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

            long extracted = storage.extract(key, millibuckets * DROPLETS_PER_MB, Actionable.MODULATE, actionSource);
            int extractedMb = (int) Math.min(extracted / DROPLETS_PER_MB, Integer.MAX_VALUE);
            if (extractedMb <= 0) {
                continue;
            }

            int filled = inventory.fillFluid(slot, new FluidStack(stored.getFluid(), extractedMb), false);
            if (filled < extractedMb) {
                storage.insert(key, (long) (extractedMb - filled) * DROPLETS_PER_MB, Actionable.MODULATE, actionSource);
            }
            movedAny = true;
        }
        return movedAny;
    }
}

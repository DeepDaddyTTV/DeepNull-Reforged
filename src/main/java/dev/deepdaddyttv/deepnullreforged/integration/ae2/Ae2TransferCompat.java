package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import appeng.api.AECapabilities;
import appeng.api.config.Actionable;
import appeng.api.networking.IGridNode;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.ITerminalHost;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

public final class Ae2TransferCompat {
    private Ae2TransferCompat() {
    }

    public static @Nullable InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide) {
            // The client has no grid, so it can't see the network's storage. Answer for every transfer target so
            // the client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.sidedSuccess(true) : null;
        }
        MEStorage storage = getStorage(context);
        if (storage == null) {
            // An unpowered or channel-less terminal refuses, like AE2 itself; it never places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }

        IActionSource actionSource = context.getPlayer() != null
                ? IActionSource.ofPlayer(context.getPlayer())
                : IActionSource.empty();
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveItemsToStorage(inventory, storage, actionSource);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = moveItemsFromStorage(inventory, storage, actionSource);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    public static @Nullable InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (context.getLevel().isClientSide) {
            // The client has no grid, so it can't see the network's storage. Answer for every transfer target so
            // the client never predicts a block placement that the server won't make.
            return isTransferTarget(context) ? InteractionResult.sidedSuccess(true) : null;
        }
        MEStorage storage = getStorage(context);
        if (storage == null) {
            // An unpowered or channel-less terminal refuses, like AE2 itself; it never places the Null's block.
            return isTransferTarget(context) ? InteractionResult.FAIL : null;
        }

        IActionSource actionSource = context.getPlayer() != null
                ? IActionSource.ofPlayer(context.getPlayer())
                : IActionSource.empty();
        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = moveFluidsToStorage(inventory, storage, actionSource);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = moveFluidsFromStorage(inventory, storage, actionSource);
        }
        return moved ? InteractionResult.sidedSuccess(false) : InteractionResult.FAIL;
    }

    public static @Nullable MEStorage getStorage(UseOnContext context) {
        // An unpowered ME Chest refuses, like an unpowered terminal; its storage capability would still take items.
        if (context.getLevel().getBlockEntity(context.getClickedPos()) instanceof appeng.api.implementations.blockentities.IMEChest chest
                && !chest.isPowered()) {
            return null;
        }
        MEStorage storage = context.getLevel().getCapability(AECapabilities.ME_STORAGE, context.getClickedPos(), context.getClickedFace());
        if (storage == null) {
            storage = context.getLevel().getCapability(AECapabilities.ME_STORAGE, context.getClickedPos(), null);
        }
        if (storage == null) {
            storage = getNetworkStorage(context);
        }
        return storage;
    }

    /**
     * Whether the clicked block is one the Null transfers with: anything with ME storage, the ME Chest, a terminal
     * part or an ME Interface (block or part). Works on the client too, where parts exist but grids don't.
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
        if (blockEntity instanceof IPartHost host) {
            IPart part = host.selectPartWorld(context.getClickLocation()).part;
            if (part == null) {
                part = host.getPart(context.getClickedFace());
            }
            if (part instanceof ITerminalHost) {
                return true;
            }
            return part != null && net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(part.getPartItem().asItem()).getPath().endsWith("interface");
        }
        // Only AE2's own Interface: Refined Storage also has a block named "interface", and it must reach RS's compat.
        var blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock());
        if ("ae2".equals(blockId.getNamespace()) && blockId.getPath().endsWith("interface")) {
            return true;
        }
        return level.getCapability(AECapabilities.ME_STORAGE, pos, context.getClickedFace()) != null
                || level.getCapability(AECapabilities.ME_STORAGE, pos, null) != null;
    }

    /**
     * Terminals (ME Terminal, Crafting Terminal and the like) are parts on a cable bus and don't expose ME_STORAGE,
     * but they talk to the network directly, so a click on one uses the network's storage. Cables, drives and
     * energy cells stay inert: only terminals, the ME Chest and the ME Interface take part. An unpowered or
     * channel-less terminal refuses, like AE2 itself.
     */
    private static @Nullable MEStorage getNetworkStorage(UseOnContext context) {
        var blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        // The ME Chest is a terminal block, not a part, and its storage capability can be empty for the clicked side.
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
        return refillStoredItemTypes(inventory, storage, actionSource);
    }

    public static boolean refillStoredItemTypes(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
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

                AEFluidKey key = AEFluidKey.of(stored);
                if (key == null) {
                    continue;
                }
                if (inventory.getTransferOutputMode().matchingOnly()
                        && storage.extract(key, 1, Actionable.SIMULATE, actionSource) <= 0L) {
                    continue;
                }

                long inserted = storage.insert(key, stored.getAmount(), Actionable.MODULATE, actionSource);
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

    public static boolean moveFluidsFromStorage(DeepNullInventory inventory, MEStorage storage, IActionSource actionSource) {
        return refillStoredFluidTypes(inventory, storage, actionSource);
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

            AEFluidKey key = AEFluidKey.of(stored);
            if (key == null) {
                continue;
            }

            long moved = storage.extract(key, space, Actionable.MODULATE, actionSource);
            if (moved <= 0) {
                continue;
            }

            inventory.fillFluid(slot, key.toStack((int) Math.min(moved, Integer.MAX_VALUE)), false);
            movedAny = true;
        }
        return movedAny;
    }

}

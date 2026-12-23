package dev.deepdaddyttv.deepnullreforged.integration.ae2;

import appeng.api.networking.GridHelper;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.IInWorldGridNodeHost;
import appeng.api.config.Actionable;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.parts.SelectedPart;
import appeng.api.storage.ITerminalHost;
import net.minecraft.world.level.block.entity.BlockEntity;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.MEStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.util.StackCompat;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.fluids.FluidStack;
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

    /**
     * Only blocks that are a way into the network take part: terminals (ME Terminal, Crafting Terminal and the like,
     * which are parts on a cable bus), the ME Chest and the ME Interface. Cables, drives and energy cells stay inert.
     * An unpowered or channel-less terminal or interface refuses, like AE2 itself.
     */
    public static @Nullable MEStorage getStorage(UseOnContext context) {
        BlockEntity blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (blockEntity instanceof IPartHost host) {
            SelectedPart selected = host.selectPartWorld(context.getClickLocation());
            IPart part = selected == null ? null : selected.part;
            if (part == null) {
                part = host.getPart(context.getClickedFace());
            }
            if (part instanceof ITerminalHost terminal) {
                IGridNode node = part.getGridNode();
                return node == null || !node.isActive() ? null : terminal.getInventory();
            }
            if (isInterface(part)) {
                return gridStorage(part.getGridNode());
            }
            return null;
        }
        if (blockEntity instanceof ITerminalHost chest) {
            // The ME Chest. Unpowered, it refuses like an unpowered terminal; its storage would still take items.
            if (blockEntity instanceof appeng.api.implementations.blockentities.IMEChest meChest && !meChest.isPowered()) {
                return null;
            }
            return chest.getInventory();
        }
        if (isInterface(blockEntity)) {
            // AE2 15 exposes no storage capability in its API, so reach the interface's grid storage instead.
            IInWorldGridNodeHost host = GridHelper.getNodeHost(context.getLevel(), context.getClickedPos());
            if (host == null) {
                return null;
            }
            IGridNode node = host.getGridNode(context.getClickedFace());
            return gridStorage(node != null ? node : host.getGridNode(null));
        }
        return null;
    }

    /**
     * Whether the clicked block is one the Null transfers with: the ME Chest, a terminal part or an ME Interface
     * (block or part). Works on the client too, where parts exist but grids don't.
     */
    private static boolean isTransferTarget(UseOnContext context) {
        BlockEntity blockEntity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (blockEntity instanceof IPartHost host) {
            SelectedPart selected = host.selectPartWorld(context.getClickLocation());
            IPart part = selected == null ? null : selected.part;
            if (part == null) {
                part = host.getPart(context.getClickedFace());
            }
            return part instanceof ITerminalHost || isInterface(part);
        }
        return blockEntity instanceof ITerminalHost || isInterface(blockEntity);
    }

    /** The ME Interface (block or part). Its host type isn't in AE2 15's API jar, so match it by name. */
    private static boolean isInterface(@Nullable Object host) {
        if (host == null) {
            return false;
        }
        for (Class<?> type = host.getClass(); type != null; type = type.getSuperclass()) {
            for (Class<?> implemented : type.getInterfaces()) {
                if (implemented.getName().equals("appeng.helpers.InterfaceLogicHost")) {
                    return true;
                }
            }
        }
        return false;
    }

    private static @Nullable MEStorage gridStorage(@Nullable IGridNode node) {
        if (node == null || !node.isActive()) {
            return null;
        }
        IGrid grid = node.getGrid();
        return grid == null ? null : grid.getStorageService().getInventory();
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

            // The Null may refuse what this slot holds. Taking it out of the network first would destroy it.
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
            if (space <= 0 || inventory.fillFluid(slot, StackCompat.withAmount(stored, 1), true) <= 0) {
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

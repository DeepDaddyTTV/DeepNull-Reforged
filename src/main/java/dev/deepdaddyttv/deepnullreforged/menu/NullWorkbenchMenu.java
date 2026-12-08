package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.platform.items.SlotItemHandler;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;

public class NullWorkbenchMenu extends AbstractContainerMenu {
    public static final int BUTTON_BACKUP = 0;
    public static final int BUTTON_RESTORE = 1;
    /** Tab buttons tell the server which tab is open, so shift-click fills that tab's slots. */
    public static final int TAB_CRAFT = 0;
    public static final int TAB_SYNC = 1;
    public static final int TAB_STYLE = 2;
    public static final int BUTTON_TAB_BASE = 10;

    private int activeTab = TAB_CRAFT;

    private final BlockPos blockPos;
    @Nullable
    private final NullWorkbenchBlockEntity workbench;
    private final boolean clientSide;
    private final int[] syncedData = new int[5];
    private final ContainerData data;
    private ToggleableSlot inputSlot0;
    private ToggleableSlot inputSlot1;
    private ToggleableSlot inputSlot2;
    private ToggleableSlot inputSlot3;
    private ToggleableSlot outputSlot;

    public static NullWorkbenchMenu fromNetwork(int containerId, Inventory playerInventory, FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        return new NullWorkbenchMenu(containerId, playerInventory, resolveWorkbench(playerInventory, pos), pos);
    }

    public NullWorkbenchMenu(int containerId, Inventory playerInventory, NullWorkbenchBlockEntity workbench) {
        this(containerId, playerInventory, workbench, workbench.getBlockPos());
    }

    private NullWorkbenchMenu(int containerId, Inventory playerInventory, @Nullable NullWorkbenchBlockEntity workbench, BlockPos blockPos) {
        super(ModContent.NULL_WORKBENCH_MENU.get(), containerId);
        this.workbench = workbench;
        this.blockPos = blockPos;
        this.clientSide = playerInventory.player.level.isClientSide;
        this.data = new ContainerData() {
            @Override
            public int get(int index) {
                if (clientSide) return index >= 0 && index < syncedData.length ? syncedData[index] : 0;
                NullWorkbenchBlockEntity bench = NullWorkbenchMenu.this.workbench;
                if (bench == null) return 0;
                switch (index) {
                    case 0: return bench.getCraftProgress();
                    case 1: return bench.getCraftDuration();
                    case 2: return bench.getSyncProgress();
                    case 3: return bench.getSyncDuration();
                    case 4: return bench.isSyncing() ? 1 : 0;
                    default: return 0;
                }
            }

            @Override
            public void set(int index, int value) {
                if (index >= 0 && index < syncedData.length) syncedData[index] = value;
            }

            @Override
            public int getCount() {
                return 5;
            }
        };

        if (workbench != null) {
            inputSlot0 = new ToggleableSlot(workbench, NullWorkbenchBlockEntity.INPUT_SLOT_START, 55, 73);
            inputSlot1 = new ToggleableSlot(workbench, NullWorkbenchBlockEntity.INPUT_SLOT_START + 1, 76, 73);
            inputSlot2 = new ToggleableSlot(workbench, NullWorkbenchBlockEntity.INPUT_SLOT_START + 2, 97, 73);
            inputSlot3 = new ToggleableSlot(workbench, NullWorkbenchBlockEntity.INPUT_SLOT_START + 3, 118, 73);
            outputSlot = new OutputSlot(workbench, 181, 73);
            addSlot(inputSlot0);
            addSlot(inputSlot1);
            addSlot(inputSlot2);
            addSlot(inputSlot3);
            addSlot(outputSlot);
            // The large Sync and Style slots are drawn and clicked by the screen; these menu slots sit off-screen.
            addSlot(new SlotItemHandler(workbench.getItemHandler(), NullWorkbenchBlockEntity.NULL_SLOT, -1000, -1000));
            addSlot(new SlotItemHandler(workbench.getItemHandler(), NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT, -1000, -1000));
            addSlot(new SlotItemHandler(workbench.getItemHandler(), NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT, -1000, -1000));
            addSlot(new SlotItemHandler(workbench.getItemHandler(), NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT, -1000, -1000));
            addSlot(new SlotItemHandler(workbench.getItemHandler(), NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT, -1000, -1000));
        }

        addPlayerInventorySlots(playerInventory);
        addDataSlots(data);
    }

    public BlockPos getBlockPos() {
        return blockPos;
    }

    public boolean hasWorkbench() {
        return workbench != null;
    }

    private ItemStack machineStack(int slot) {
        return workbench == null ? ItemStack.EMPTY : workbench.getStackInSlot(slot);
    }

    public ItemStack getNullStack() {
        return machineStack(NullWorkbenchBlockEntity.NULL_SLOT);
    }

    public ItemStack getSynchronizerStack() {
        return machineStack(NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT);
    }

    public ItemStack getOutputStack() {
        return machineStack(NullWorkbenchBlockEntity.OUTPUT_SLOT);
    }

    public ItemStack getSyncNullOutputStack() {
        return machineStack(NullWorkbenchBlockEntity.SYNC_NULL_OUTPUT_SLOT);
    }

    public ItemStack getSyncSynchronizerOutputStack() {
        return machineStack(NullWorkbenchBlockEntity.SYNC_SYNCHRONIZER_OUTPUT_SLOT);
    }

    public ItemStack getStyleModifierStack() {
        return machineStack(NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT);
    }

    public boolean canBackup() {
        return workbench != null && workbench.canBackup();
    }

    public boolean canRestore() {
        return workbench != null && workbench.canRestore();
    }

    public int getCraftProgress() {
        return data.get(0);
    }

    public int getCraftDuration() {
        return Math.max(1, data.get(1));
    }

    public int getSyncProgress() {
        return data.get(2);
    }

    public int getSyncDuration() {
        return Math.max(1, data.get(3));
    }

    public boolean isSyncing() {
        return data.get(4) != 0;
    }

    public boolean applyStyleColors(int frameColor, int glassColor, Player player) {
        return workbench != null && workbench.applyStyleColors(frameColor, glassColor, player);
    }

    public boolean resetStyleColors(Player player) {
        return workbench != null && workbench.resetStyleColors(player);
    }

    public void setActiveTab(int tab) {
        activeTab = Math.max(TAB_CRAFT, Math.min(TAB_STYLE, tab));
    }

    public int getActiveTab() {
        return activeTab;
    }

    @Nullable
    public NullWorkbenchBlockEntity getWorkbench() {
        return workbench;
    }

    public void setCraftSlotsActive(boolean active) {
        if (inputSlot0 != null) {
            inputSlot0.setActive(active);
            inputSlot1.setActive(active);
            inputSlot2.setActive(active);
            inputSlot3.setActive(active);
        }
    }

    public void setOutputSlotActive(boolean active) {
        if (outputSlot != null) outputSlot.setActive(active);
    }

    @Override
    public boolean stillValid(Player player) {
        return workbench != null
                && player.level.getBlockEntity(blockPos) == workbench
                && player.distanceToSqr(blockPos.getX() + 0.5D, blockPos.getY() + 0.5D, blockPos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (workbench == null) return false;
        if (id >= BUTTON_TAB_BASE + TAB_CRAFT && id <= BUTTON_TAB_BASE + TAB_STYLE) {
            setActiveTab(id - BUTTON_TAB_BASE);
            return true;
        }
        switch (id) {
            case BUTTON_BACKUP: return workbench.startBackup();
            case BUTTON_RESTORE: return workbench.startRestore();
            default: return false;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int machineSlots = hasWorkbench() ? NullWorkbenchBlockEntity.SLOT_COUNT : 0;

        if (index < machineSlots) {
            if (!moveItemStackTo(stack, machineSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (hasWorkbench()) {
            // The first slot on the open tab that takes the item: on Craft that is the Craft grid, even for a
            // Null or a Synchronizer, so nothing lands in a slot the player can't see.
            int start;
            if (activeTab == TAB_CRAFT) {
                if (!moveItemStackTo(stack, NullWorkbenchBlockEntity.INPUT_SLOT_START,
                        NullWorkbenchBlockEntity.INPUT_SLOT_START + NullWorkbenchBlockEntity.INPUT_SLOT_COUNT, false)) return ItemStack.EMPTY;
            } else {
                if (DeepNullStyle.isNull(stack)) {
                    start = NullWorkbenchBlockEntity.NULL_SLOT;
                } else if (activeTab == TAB_SYNC && stack.getItem() == ModContent.SYNCHRONIZER.get()) {
                    start = NullWorkbenchBlockEntity.SYNCHRONIZER_SLOT;
                } else if (activeTab == TAB_STYLE && StyleGlassVariant.isSupportedModifier(stack)) {
                    start = NullWorkbenchBlockEntity.STYLE_MODIFIER_SLOT;
                } else {
                    return ItemStack.EMPTY;
                }
                if (!moveItemStackTo(stack, start, start + 1, false)) return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) {
            slot.set(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    private void addPlayerInventorySlots(Inventory playerInventory) {
        int inventoryX = 34;
        int inventoryY = 154;
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, inventoryX + column * 21, inventoryY + row * 21));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, inventoryX + column * 21, 221));
        }
    }

    @Nullable
    private static NullWorkbenchBlockEntity resolveWorkbench(Inventory inventory, BlockPos blockPos) {
        BlockEntity tile = inventory.player.level.getBlockEntity(blockPos);
        return tile instanceof NullWorkbenchBlockEntity ? (NullWorkbenchBlockEntity) tile : null;
    }

    private static class ToggleableSlot extends SlotItemHandler {
        private boolean active = true;

        private ToggleableSlot(NullWorkbenchBlockEntity workbench, int slot, int x, int y) {
            super(workbench.getItemHandler(), slot, x, y);
        }

        public void setActive(boolean active) {
            this.active = active;
        }

        @Override
        public boolean isActive() {
            return active;
        }
    }

    private static final class OutputSlot extends ToggleableSlot {
        private OutputSlot(NullWorkbenchBlockEntity workbench, int x, int y) {
            super(workbench, NullWorkbenchBlockEntity.OUTPUT_SLOT, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}

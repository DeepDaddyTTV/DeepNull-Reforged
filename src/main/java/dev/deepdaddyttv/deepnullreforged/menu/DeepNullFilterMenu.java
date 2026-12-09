package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.NonNullList;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import dev.deepdaddyttv.deepnullreforged.platform.Menus;

import javax.annotation.Nullable;

/** The Filter (or Auto-Smelt filter) screen for a held or docked DeepNull: 27 ghost slots and a mode (main line). */
public class DeepNullFilterMenu extends AbstractContainerMenu {
    public static final int ROWS = 3;
    private final DeepNullTier tier;
    private final InteractionHand hand;
    @Nullable
    private final BlockPos dockPos;
    private final boolean autoSmelt;
    private final Player menuPlayer;
    // The client's copy, set when the screen opens and changed as the player edits it.
    private final NonNullList<ItemStack> ghosts;
    private DeepNullFilterMode mode;

    public DeepNullFilterMenu(int id, Inventory inventory, DeepNullTier tier, InteractionHand hand, @Nullable BlockPos dockPos, boolean autoSmelt,
                              NonNullList<ItemStack> ghosts, DeepNullFilterMode mode) {
        super(ModContent.DEEP_NULL_FILTER_MENU.get(), id);
        this.tier = tier;
        this.hand = hand;
        this.dockPos = dockPos;
        this.autoSmelt = autoSmelt;
        this.menuPlayer = inventory.player;
        this.ghosts = ghosts;
        this.mode = mode;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, DeepNullLayout.x(col), DeepNullLayout.playerY(ROWS, row)));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int playerSlot = col;
            addSlot(new Slot(inventory, col, DeepNullLayout.x(col), DeepNullLayout.hotbarY(ROWS)) {
                @Override
                public boolean mayPickup(Player player) {
                    return dockPos != null || !(hand == InteractionHand.MAIN_HAND && inventory.selected == playerSlot);
                }
            });
        }
    }

    public static DeepNullFilterMenu fromNetwork(int id, Inventory inventory, FriendlyByteBuf buffer) {
        int source = buffer.readUnsignedByte();
        DeepNullTier tier = DeepNullTier.byId(buffer.readUnsignedByte());
        BlockPos pos = source == DeepNullMenu.DOCK_SOURCE ? buffer.readBlockPos() : null;
        boolean autoSmelt = buffer.readBoolean();
        DeepNullFilterMode mode = DeepNullFilterMode.byId(buffer.readVarInt());
        NonNullList<ItemStack> ghosts = NonNullList.withSize(DeepNullFilters.SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < ghosts.size(); i++) ghosts.set(i, buffer.readItem());
        return new DeepNullFilterMenu(id, inventory, tier, source == 1 ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, pos, autoSmelt, ghosts, mode);
    }

    /** Opens the filter for the held Null in {@code hand}, or the docked Null when {@code dock} is set. */
    public static void open(ServerPlayer player, final InteractionHand hand, @Nullable final DeepNullDockBlockEntity dock, final boolean autoSmelt) {
        final ItemStack owner = dock != null ? dock.getNull() : player.getItemInHand(hand);
        if (!(owner.getItem() instanceof DeepNullItem)) return;
        DeepNullUpgradeType needed = autoSmelt ? DeepNullUpgradeType.AUTO_SMELTING : DeepNullUpgradeType.FILTER;
        if (!DeepNullData.hasUpgrade(owner, needed.itemId())) return;
        final DeepNullTier tier = ((DeepNullItem) owner.getItem()).getTier();
        final BlockPos pos = dock == null ? null : dock.getBlockPos();
        final NonNullList<ItemStack> ghosts = DeepNullFilters.stacks(owner, autoSmelt);
        final DeepNullFilterMode mode = DeepNullFilters.mode(owner, autoSmelt);
        Menus.open(player, new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return new TranslatableComponent(autoSmelt ? "dn.auto_smelt_filter_screen.desc" : "dn.filter_screen.desc");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player opener) {
                return new DeepNullFilterMenu(id, inventory, tier, hand, pos, autoSmelt, ghosts, mode);
            }
        }, buffer -> {
            buffer.writeByte(pos != null ? DeepNullMenu.DOCK_SOURCE : hand == InteractionHand.MAIN_HAND ? 0 : 1);
            buffer.writeByte(tier.id());
            if (pos != null) buffer.writeBlockPos(pos);
            buffer.writeBoolean(autoSmelt);
            buffer.writeVarInt(mode.ordinal());
            for (ItemStack ghost : ghosts) buffer.writeItem(ghost);
        });
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public InteractionHand getHand() {
        return hand;
    }

    @Nullable
    public BlockPos getDockPos() {
        return dockPos;
    }

    public boolean isAutoSmelt() {
        return autoSmelt;
    }

    public ItemStack ghost(int slot) {
        return slot >= 0 && slot < ghosts.size() ? ghosts.get(slot) : ItemStack.EMPTY;
    }

    public DeepNullFilterMode mode() {
        return mode;
    }

    /** The live Null this filter belongs to (server), or the client's copy. */
    public ItemStack owner() {
        if (dockPos != null) {
            BlockEntity tile = menuPlayer.level.getBlockEntity(dockPos);
            return tile instanceof DeepNullDockBlockEntity ? ((DeepNullDockBlockEntity) tile).getNull() : ItemStack.EMPTY;
        }
        return menuPlayer.getItemInHand(hand);
    }

    /** Sets a ghost slot; on the server it is saved to the Null. */
    public void setGhost(int slot, ItemStack stack) {
        if (slot < 0 || slot >= ghosts.size()) return;
        ItemStack ghost = stack.copy();
        if (!ghost.isEmpty()) ghost.setCount(1);
        ghosts.set(slot, ghost);
        if (menuPlayer.level.isClientSide) return;
        DeepNullFilters.setStack(owner(), autoSmelt, slot, ghost);
        markChanged();
    }

    /** The slot a new ghost from the inventory would take, or -1 when it is already listed or the filter is full. */
    public int freeGhostSlot(ItemStack stack) {
        for (ItemStack listed : ghosts) if (!listed.isEmpty() && ItemStack.isSame(listed, stack)) return -1;
        for (int i = 0; i < ghosts.size(); i++) if (ghosts.get(i).isEmpty()) return i;
        return -1;
    }

    public void setMode(DeepNullFilterMode next) {
        mode = autoSmelt && !next.usesGhostSlots() ? DeepNullFilterMode.BLACKLIST : next;
        if (menuPlayer.level.isClientSide) return;
        DeepNullFilters.setMode(owner(), autoSmelt, mode);
        markChanged();
    }

    private void markChanged() {
        if (dockPos != null) {
            BlockEntity tile = menuPlayer.level.getBlockEntity(dockPos);
            if (tile instanceof DeepNullDockBlockEntity) ((DeepNullDockBlockEntity) tile).markNullChanged();
        }
        broadcastChanges();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        ItemStack owner = owner();
        DeepNullUpgradeType needed = autoSmelt ? DeepNullUpgradeType.AUTO_SMELTING : DeepNullUpgradeType.FILTER;
        if (!(owner.getItem() instanceof DeepNullItem) || !DeepNullData.hasUpgrade(owner, needed.itemId())) return false;
        return dockPos == null || player.distanceToSqr(dockPos.getX() + 0.5D, dockPos.getY() + 0.5D, dockPos.getZ() + 0.5D) <= 64.0D;
    }
}

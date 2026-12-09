package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import net.minecraftforge.items.SlotItemHandler;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.Hand;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.Container;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * The main line's Upgrades screen for a held or docked DeepNull or DampNull: one slot per upgrade the Null's tier
 * accepts, above the player's inventory. A separate menu from the storage screen.
 */
public class DeepNullUpgradeMenu extends Container {
    private static final int SLOT_SPACING = 21;
    private static final int TOP_PADDING = 19;
    private static final int LEFT_PADDING = 9;
    private static final int ENERGY_LEFT_PADDING = 59;

    private final PlayerEntity menuPlayer;
    private final DeepNullTier tier;
    private final boolean fluidOnly;
    private final Hand hand;
    @Nullable
    private final BlockPos dockPos;
    private final ItemStack openedNull;
    private final Supplier<ItemStack> nullStack;
    private final DeepNullUpgradeHandler upgrades;
    private final List<DeepNullUpgradeType> visibleTypes;
    private final boolean energyLayout;
    // 1 while the Null is on an Ender channel, synced so the client can offer Unlink for a docked Null too.
    private final net.minecraft.util.IntReferenceHolder onEnderChannel = net.minecraft.util.IntReferenceHolder.standalone();

    public static DeepNullUpgradeMenu fromNetwork(int id, PlayerInventory inventory, PacketBuffer buffer) {
        int source = buffer.readUnsignedByte();
        DeepNullTier tier = DeepNullTier.byId(buffer.readUnsignedByte());
        boolean fluidOnly = buffer.readBoolean();
        if (source == DeepNullMenu.DOCK_SOURCE) {
            return forDock(id, inventory, tier, fluidOnly, buffer.readBlockPos());
        }
        return forHand(id, inventory, tier, fluidOnly, source == 0 ? Hand.MAIN_HAND : Hand.OFF_HAND);
    }

    /** Opens the Upgrades screen for the Null in {@code hand}. */
    public static void openHeld(ServerPlayerEntity player, final Hand hand) {
        ItemStack held = player.getItemInHand(hand);
        final DeepNullTier tier = DeepNullUpgrades.tierOf(held);
        if (tier == null) return;
        final boolean fluidOnly = DeepNullUpgrades.isFluidOnly(held);
        net.minecraftforge.fml.network.NetworkHooks.openGui(player, provider(fluidOnly, (id, inventory) -> forHand(id, inventory, tier, fluidOnly, hand)), buffer -> {
            buffer.writeByte(hand == Hand.MAIN_HAND ? 0 : 1);
            buffer.writeByte(tier.id());
            buffer.writeBoolean(fluidOnly);
        });
    }

    /** Opens the Upgrades screen for the Null in a docking station. */
    public static void openDocked(ServerPlayerEntity player, final DeepNullDockBlockEntity dock) {
        ItemStack docked = dock.getNull();
        final DeepNullTier tier = DeepNullUpgrades.tierOf(docked);
        if (tier == null) return;
        final boolean fluidOnly = DeepNullUpgrades.isFluidOnly(docked);
        final BlockPos pos = dock.getBlockPos();
        net.minecraftforge.fml.network.NetworkHooks.openGui(player, provider(fluidOnly, (id, inventory) -> forDock(id, inventory, tier, fluidOnly, pos)), buffer -> {
            buffer.writeByte(DeepNullMenu.DOCK_SOURCE);
            buffer.writeByte(tier.id());
            buffer.writeBoolean(fluidOnly);
            buffer.writeBlockPos(pos);
        });
    }

    private static INamedContainerProvider provider(final boolean fluidOnly, final BiFunction<Integer, PlayerInventory, Container> factory) {
        return new INamedContainerProvider() {
            @Override
            public ITextComponent getDisplayName() {
                return new TranslationTextComponent(fluidOnly ? "dn.dampnull_upgrades_screen.desc" : "dn.upgrades_screen.desc");
            }

            @Override
            public Container createMenu(int id, PlayerInventory inventory, PlayerEntity player) {
                return factory.apply(id, inventory);
            }
        };
    }

    public static DeepNullUpgradeMenu forHand(int id, PlayerInventory inventory, DeepNullTier tier, boolean fluidOnly, final Hand hand) {
        final PlayerEntity player = inventory.player;
        return new DeepNullUpgradeMenu(id, inventory, tier, fluidOnly, hand, null, () -> player.getItemInHand(hand));
    }

    public static DeepNullUpgradeMenu forDock(int id, PlayerInventory inventory, DeepNullTier tier, boolean fluidOnly, final BlockPos dockPos) {
        final PlayerEntity player = inventory.player;
        return new DeepNullUpgradeMenu(id, inventory, tier, fluidOnly, Hand.MAIN_HAND, dockPos, () -> {
            TileEntity tile = player.level.getBlockEntity(dockPos);
            return tile instanceof DeepNullDockBlockEntity ? ((DeepNullDockBlockEntity) tile).getNull() : ItemStack.EMPTY;
        });
    }

    private DeepNullUpgradeMenu(int id, PlayerInventory inventory, DeepNullTier tier, boolean fluidOnly, Hand hand,
                                @Nullable final BlockPos dockPos, Supplier<ItemStack> nullStack) {
        super(ModContent.DEEP_NULL_UPGRADE_MENU.get(), id);
        this.menuPlayer = inventory.player;
        this.tier = tier;
        this.fluidOnly = fluidOnly;
        this.hand = hand;
        this.dockPos = dockPos;
        this.nullStack = nullStack;
        this.openedNull = nullStack.get();
        this.upgrades = new DeepNullUpgradeHandler(nullStack, tier, fluidOnly, this::markNullChanged);
        this.visibleTypes = DeepNullUpgrades.visibleTypes(tier, fluidOnly);
        this.energyLayout = !fluidOnly && tier.supportsEnergyUpgrade() && DeepNullUpgrades.hasEnergy(openedNull);

        int left = energyLayout ? ENERGY_LEFT_PADDING : LEFT_PADDING;
        for (int index = 0; index < visibleTypes.size(); index++) {
            addSlot(new UpgradeSlot(upgrades, visibleTypes.get(index), left + index * SLOT_SPACING, TOP_PADDING));
        }
        addPlayerSlots(inventory, left);
        addDataSlot(new net.minecraft.util.IntReferenceHolder() {
            @Override
            public int get() {
                return menuPlayer.level.isClientSide ? onEnderChannel.get()
                        : dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.isOnChannel(nullStack.get()) ? 1 : 0;
            }

            @Override
            public void set(int value) {
                onEnderChannel.set(value);
            }
        });
    }

    /** True when the open Null is on an Ender channel, so its Ender slot offers Unlink. */
    public boolean isOnEnderChannel() {
        return menuPlayer.level.isClientSide ? onEnderChannel.get() == 1
                : dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.isOnChannel(nullStack.get());
    }

    /** Unlinks the open Null's Ender channel and tells the player where the contents went. */
    public boolean unlinkEnderChannel(PlayerEntity player) {
        dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.UnlinkResult result =
                dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.unlink(nullStack.get(), player);
        player.displayClientMessage(new TranslationTextComponent(result.messageKey()), false);
        if (result.unlinked()) markNullChanged();
        return result.unlinked();
    }

    private void addPlayerSlots(final PlayerInventory inventory, int left) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, left + col * SLOT_SPACING, DeepNullLayout.playerY(1, row)));
            }
        }
        for (int col = 0; col < 9; col++) {
            final int playerSlot = col;
            addSlot(new Slot(inventory, col, left + col * SLOT_SPACING, DeepNullLayout.hotbarY(1)) {
                @Override
                public boolean mayPickup(PlayerEntity player) {
                    return !isHeldNullSlot(playerSlot);
                }
            });
        }
    }

    private boolean isHeldNullSlot(int playerSlot) {
        return dockPos == null && hand == Hand.MAIN_HAND && menuPlayer.inventory.selected == playerSlot;
    }

    private void markNullChanged() {
        if (dockPos == null || menuPlayer.level.isClientSide) return;
        TileEntity dock = menuPlayer.level.getBlockEntity(dockPos);
        if (dock instanceof DeepNullDockBlockEntity) ((DeepNullDockBlockEntity) dock).markNullChanged();
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public boolean isFluidOnly() {
        return fluidOnly;
    }

    public Hand getHand() {
        return hand;
    }

    @Nullable
    public BlockPos getDockPos() {
        return dockPos;
    }

    public ItemStack getNull() {
        return nullStack.get();
    }

    public int getUpgradeSlotCount() {
        return visibleTypes.size();
    }

    public DeepNullUpgradeType getUpgradeTypeAt(int index) {
        return visibleTypes.get(index);
    }

    public boolean supportsUpgrade(DeepNullUpgradeType type) {
        return DeepNullUpgrades.supports(tier, fluidOnly, type);
    }

    public boolean hasUpgrade(DeepNullUpgradeType type) {
        return DeepNullUpgrades.has(getNull(), type);
    }

    /** The wide layout with the energy bar, fixed when the screen opens like the main line's. */
    public boolean usesEnergyLayout() {
        return energyLayout;
    }

    public int getEnergyStored() {
        ItemStack stack = getNull();
        return DeepNullUpgrades.hasEnergy(stack) ? new DeepNullEnergyStorage(stack, tier).getEnergyStored() : 0;
    }

    public int getEnergyCapacity() {
        ItemStack stack = getNull();
        return DeepNullUpgrades.hasEnergy(stack) ? new DeepNullEnergyStorage(stack, tier).getMaxEnergyStored() : 0;
    }

    @Override
    public ItemStack clicked(int slotId, int button, ClickType clickType, PlayerEntity player) {
        // Number keys must not move the held Null out of its hotbar slot.
        if (clickType == ClickType.SWAP && isHeldNullSlot(button)) return ItemStack.EMPTY;
        return super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        ItemStack current = nullStack.get();
        if (dockPos != null) {
            return current == openedNull && !current.isEmpty()
                    && player.distanceToSqr(dockPos.getX() + 0.5D, dockPos.getY() + 0.5D, dockPos.getZ() + 0.5D) <= 64.0D;
        }
        return !current.isEmpty() && current.getItem() == openedNull.getItem();
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        int upgradeEnd = visibleTypes.size();
        ItemStack source = slot.getItem();
        ItemStack original = source.copy();
        if (index < upgradeEnd) {
            if (!moveItemStackTo(source, upgradeEnd, slots.size(), true)) return ItemStack.EMPTY;
            slot.remove(1);
            return original;
        }
        for (int target = 0; target < upgradeEnd; target++) {
            Slot upgradeSlot = slots.get(target);
            if (upgradeSlot.hasItem()) continue;
            ItemStack one = source.copy();
            one.setCount(1);
            if (!upgradeSlot.mayPlace(one)) continue;
            upgradeSlot.set(one);
            source.shrink(1);
            if (source.isEmpty()) slot.set(ItemStack.EMPTY); else slot.setChanged();
            return ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    public static final class UpgradeSlot extends SlotItemHandler {
        private final DeepNullUpgradeType upgradeType;

        UpgradeSlot(DeepNullUpgradeHandler handler, DeepNullUpgradeType upgradeType, int x, int y) {
            super(handler, upgradeType.slot(), x, y);
            this.upgradeType = upgradeType;
        }

        public DeepNullUpgradeType getUpgradeType() {
            return upgradeType;
        }
    }
}

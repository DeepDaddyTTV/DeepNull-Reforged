package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.compat.items.ItemStackHandler;
import dev.deepdaddyttv.deepnullreforged.compat.items.SlotItemHandler;
import dev.deepdaddyttv.deepnullreforged.compat.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The controller screen's menu: the two upgrade slots, the player's inventory and the member list. */
public class ControllerMenu extends AbstractContainerMenu {
    public static final int WIDTH = 252;
    public static final int HEIGHT = 240;
    public static final int UPGRADE_X = 226;
    public static final int RANGE_Y = 30;
    public static final int ENDER_Y = 66;
    public static final int INVENTORY_X = 45;
    public static final int INVENTORY_Y = 158;
    /** The Legacy look: legacy 21 px slot spacing, so the panel is taller and the slots move. */
    public static final int LEGACY_HEIGHT = 252;
    public static final int LEGACY_UPGRADE_X = 223;
    public static final int LEGACY_INVENTORY_X = 31;
    public static final int LEGACY_INVENTORY_Y = 157;
    public static final int LEGACY_PITCH = 21;
    private static final int SYNC_INTERVAL = 10;

    private final BlockPos controllerPos;
    private final @Nullable NullControllerBlockEntity controller;
    private final @Nullable ServerPlayer serverPlayer;
    private List<ControllerMemberView> members = List.of();
    private int range;
    private NullControllerBlockEntity.AccessMode accessMode = NullControllerBlockEntity.AccessMode.PRIVATE;
    private boolean owner;
    private boolean outline;
    private List<ControllerCards.Entry> card = List.of();
    private int syncCountdown;
    private int lastSyncHash;
    private int lastCardHash;
    private final boolean legacyLook;

    public ControllerMenu(int containerId, Inventory playerInventory, BlockPos controllerPos) {
        this(containerId, playerInventory, controllerPos, null,
                dev.deepdaddyttv.deepnullreforged.menu.NullLayout.clientTheme() == dev.deepdaddyttv.deepnullreforged.UiTheme.LEGACY);
    }

    public ControllerMenu(int containerId, Inventory playerInventory, BlockPos controllerPos, @Nullable NullControllerBlockEntity controller) {
        this(containerId, playerInventory, controllerPos, controller, false);
    }

    /** Slot positions only matter on the client, so the server side always uses the default layout. */
    private ControllerMenu(int containerId, Inventory playerInventory, BlockPos controllerPos, @Nullable NullControllerBlockEntity controller,
                           boolean legacyLook) {
        super(ModMenus.NULL_CONTROLLER_MENU.get(), containerId);
        this.legacyLook = legacyLook;
        int upgradeX = legacyLook ? LEGACY_UPGRADE_X : UPGRADE_X;
        int inventoryX = legacyLook ? LEGACY_INVENTORY_X : INVENTORY_X;
        int inventoryY = legacyLook ? LEGACY_INVENTORY_Y : INVENTORY_Y;
        int pitch = legacyLook ? LEGACY_PITCH : 18;
        int hotbarY = legacyLook ? inventoryY + 3 * pitch + 5 : inventoryY + 58;
        this.controllerPos = controllerPos.immutable();
        this.controller = controller;
        this.serverPlayer = playerInventory.player instanceof ServerPlayer player ? player : null;
        IItemHandler upgrades = controller != null ? controller.getUpgrades() : new ItemStackHandler(2);
        addSlot(new UpgradeSlot(upgrades, NullControllerBlockEntity.RANGE_SLOT, upgradeX, RANGE_Y));
        addSlot(new UpgradeSlot(upgrades, NullControllerBlockEntity.CARD_SLOT, upgradeX, ENDER_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, inventoryX + column * pitch, inventoryY + row * pitch, Slot.Section.INVENTORY));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, inventoryX + column * pitch, hotbarY, Slot.Section.HOTBAR));
        }
    }

    public boolean isLegacyLook() {
        return legacyLook;
    }

    public int upgradeX() {
        return legacyLook ? LEGACY_UPGRADE_X : UPGRADE_X;
    }

    public int inventoryX() {
        return legacyLook ? LEGACY_INVENTORY_X : INVENTORY_X;
    }

    public int inventoryY() {
        return legacyLook ? LEGACY_INVENTORY_Y : INVENTORY_Y;
    }

    public int height() {
        return legacyLook ? LEGACY_HEIGHT : HEIGHT;
    }

    public static void open(ServerPlayer player, NullControllerBlockEntity controller) {
        controller.scanIfStale();
        BlockPos pos = controller.getBlockPos();
        player.openMenu(new net.fabricmc.fabric.api.menu.v1.ExtendedMenuProvider<BlockPos>() {
            @Override
            public BlockPos getScreenOpeningData(ServerPlayer serverPlayer) {
                return pos;
            }

            @Override
            public Component getDisplayName() {
                return Component.translatable("block.deepnullreforged.null_controller");
            }

            @Override
            public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int containerId, net.minecraft.world.entity.player.Inventory inventory, net.minecraft.world.entity.player.Player ignored) {
                return new ControllerMenu(containerId, inventory, pos, controller);
            }
        });
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    public @Nullable NullControllerBlockEntity getController() {
        return controller;
    }

    public List<ControllerMemberView> getMembers() {
        return members;
    }

    public int getRange() {
        return range;
    }

    public NullControllerBlockEntity.AccessMode getAccessMode() {
        return accessMode;
    }

    public boolean isOwner() {
        return owner;
    }

    public boolean showsOutline() {
        return outline;
    }

    /** Client side: the Card slot channel's stored stacks. */
    public List<ControllerCards.Entry> getCard() {
        return card;
    }

    public void acceptCard(List<ControllerCards.Entry> entries) {
        this.card = List.copyOf(entries);
    }

    /** Client side: the server's latest list. */
    public void accept(List<ControllerMemberView> members, int range, int accessModeId, boolean owner, boolean outline) {
        this.outline = outline;
        this.members = List.copyOf(members);
        this.range = range;
        this.accessMode = NullControllerBlockEntity.AccessMode.values()[Math.floorMod(accessModeId, NullControllerBlockEntity.AccessMode.values().length)];
        this.owner = owner;
    }

    /** Builds the rows: linked docks in priority order, then the docks the last scan found that are free to link. */
    public static List<ControllerMemberView> views(NullControllerBlockEntity controller) {
        List<ControllerMemberView> rows = new ArrayList<>();
        List<NullControllerBlockEntity.Member> linked = new ArrayList<>(controller.getMembers());
        linked.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
        for (NullControllerBlockEntity.Member member : linked) {
            ItemStack icon = ItemStack.EMPTY;
            DeepNullDockBlockEntity dock = controller.dockAt(member.dock());
            if (dock != null) {
                icon = dock.getStoredDeepNull().copyWithCount(1);
            }
            rows.add(new ControllerMemberView(member.dock(), member.name(), controller.stateOf(member).ordinal(),
                    member.priority(), member.mayExtract(), icon));
        }
        for (net.minecraft.core.GlobalPos pos : controller.getLastScan()) {
            if (controller.member(pos).isPresent()) {
                continue;
            }
            DeepNullDockBlockEntity dock = controller.dockAt(pos);
            if (dock != null && controller.dockAllows(dock)
                    && (dock.getControllerLink() == null || dock.isLinkedTo(controller.globalPos()))) {
                rows.add(new ControllerMemberView(pos, "", ControllerMemberView.UNLINKED, 0, true, dock.getStoredDeepNull().copyWithCount(1)));
            }
        }
        return rows;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (controller == null || serverPlayer == null || --syncCountdown > 0) {
            return;
        }
        syncCountdown = SYNC_INTERVAL;
        sendList(false);
    }

    /** Sends the list when it changed, or always when {@code force}. */
    public void sendList(boolean force) {
        if (controller == null || serverPlayer == null) {
            return;
        }
        List<ControllerMemberView> rows = views(controller);
        boolean isOwner = serverPlayer.getUUID().equals(controller.getOwner());
        int hash = Objects.hash(rows.stream().map(row -> List.of(row.dock(), row.name(), row.state(), row.priority(), row.mayExtract(),
                        row.icon().getHoverName().getString(), row.icon().getItem())).toList(), syncedRange(controller), controller.getAccessMode(),
                isOwner, controller.showsOutline());
        List<ControllerCards.Entry> entries = ControllerCards.contents(controller);
        int cardHash = Objects.hash(entries.stream().map(entry -> List.of(entry.slot(), entry.count(), entry.item().getItem())).toList());
        if (force || cardHash != lastCardHash) {
            lastCardHash = cardHash;
            PacketDistributor.sendToPlayer(serverPlayer, new ControllerPayloads.ControllerCardPayload(containerId, entries));
        }
        if (!force && hash == lastSyncHash) {
            return;
        }
        lastSyncHash = hash;
        PacketDistributor.sendToPlayer(serverPlayer, new ControllerPayloads.ControllerListPayload(containerId, rows,
                syncedRange(controller), controller.getAccessMode().ordinal(), isOwner, controller.showsOutline()));
    }

    /** The range the screen shows: blocks, or -1 for the Controller Ender upgrade's unlimited range. */
    private static int syncedRange(NullControllerBlockEntity controller) {
        return controller.isUnlimited() ? -1 : controller.getRange();
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (controller != null && !player.level().isClientSide()) {
            for (int slot = 0; slot < controller.getUpgrades().getSlots(); slot++) {
                ItemStack upgrade = controller.getUpgrades().getStackInSlot(slot);
                if (!upgrade.isEmpty()) {
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.CONTROLLER_UPGRADE, upgrade, 1);
                }
            }
        }
    }

    @Override
    public boolean stillValid(Player player) {
        if (controller == null) {
            return true;
        }
        return !controller.isRemoved()
                && player.level().getBlockEntity(controllerPos) == controller
                && player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(controllerPos)) <= 64.0D
                && controller.canUse(player.getUUID());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = index >= 0 && index < slots.size() ? slots.get(index) : null;
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, 2, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    private static final class UpgradeSlot extends SlotItemHandler {
        private final int index;

        private UpgradeSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
            this.index = index;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return NullControllerBlockEntity.acceptsUpgrade(index, stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return 1;
        }
    }
}

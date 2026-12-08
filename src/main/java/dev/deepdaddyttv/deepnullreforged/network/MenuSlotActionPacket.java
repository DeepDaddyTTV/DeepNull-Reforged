package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.FriendlyByteBuf;
import dev.deepdaddyttv.deepnullreforged.platform.network.NetworkEvent;

import java.util.function.Supplier;

/** Per-slot storage screen actions (Alt/Ctrl/P + click); ids follow the main line. */
public class MenuSlotActionPacket {
    public static final int SELECT = 1;
    public static final int CYCLE_EXTRACTION_FORWARD = 3;
    public static final int CYCLE_EXTRACTION_BACKWARD = 4;
    public static final int CYCLE_PLACEMENT_FORWARD = 5;
    public static final int CYCLE_PLACEMENT_BACKWARD = 6;

    private final int slot;
    private final int action;

    public MenuSlotActionPacket(int slot, int action) {
        this.slot = slot;
        this.action = action;
    }

    public static void encode(MenuSlotActionPacket message, FriendlyByteBuf buffer) {
        buffer.writeVarInt(message.slot);
        buffer.writeVarInt(message.action);
    }

    public static MenuSlotActionPacket decode(FriendlyByteBuf buffer) {
        return new MenuSlotActionPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public static void handle(final MenuSlotActionPacket message, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) apply(player, message.slot, message.action);
        });
        context.setPacketHandled(true);
    }

    /** Applies an action to the open storage menu; also used client-side for the immediate result. */
    public static boolean apply(Player player, int slot, int action) {
        if (!(player.containerMenu instanceof DeepNullMenu)) return false;
        DeepNullMenu menu = (DeepNullMenu) player.containerMenu;
        DeepNullItemHandler handler = menu.getHandler();
        if (slot < 0 || slot >= handler.getSlots()) return false;
        switch (action) {
            case SELECT:
                if (handler.getStackInSlot(slot).isEmpty()) return false;
                if (!(handler.getOwner().getItem() instanceof DeepNullItem)) return false;
                handler.getOwner().getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, slot);
                return true;
            case CYCLE_EXTRACTION_FORWARD:
            case CYCLE_EXTRACTION_BACKWARD:
                handler.cycleExtractionMode(slot, action == CYCLE_EXTRACTION_FORWARD);
                return true;
            case CYCLE_PLACEMENT_FORWARD:
            case CYCLE_PLACEMENT_BACKWARD:
                handler.cyclePlacementMode(slot, action == CYCLE_PLACEMENT_FORWARD);
                return true;
            default:
                return false;
        }
    }
}

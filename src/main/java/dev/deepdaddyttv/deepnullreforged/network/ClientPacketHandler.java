package dev.deepdaddyttv.deepnullreforged.network;

import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.client.DeepNullScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class ClientPacketHandler {
    private ClientPacketHandler() {
    }

    static void apply(ExtendedSlotPacket message) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !(player.containerMenu instanceof DeepNullMenu)) return;
        if (player.containerMenu.containerId != message.containerId) return;
        if (message.slot < 0 || message.slot >= player.containerMenu.slots.size()) return;
        player.containerMenu.getSlot(message.slot).set(message.stack);
    }

    static void apply(StorageActionResultPacket message) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof DeepNullScreen) ((DeepNullScreen) screen).handleStorageActionResult(message);
        if (screen instanceof dev.deepdaddyttv.deepnullreforged.client.DampNullScreen) {
            ((dev.deepdaddyttv.deepnullreforged.client.DampNullScreen) screen).handleStorageActionResult(message);
        }
    }

    static void apply(DampNullTanksPacket message) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !(player.containerMenu instanceof dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu)
                || player.containerMenu.containerId != message.containerId) return;
        ((dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu) player.containerMenu)
                .acceptTanks(message.tanks, message.selectedTank, message.outputMode, message.capacity);
    }

    static void apply(ExtractionEditResultPacket message) {
        net.minecraft.world.entity.player.Player player = Minecraft.getInstance().player;
        if (message.slots.length > 0 && player != null && player.containerMenu instanceof dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu
                && player.containerMenu.containerId == message.containerId) {
            ((dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu) player.containerMenu)
                    .acceptExtractionSettings(message.slots, message.slotModeIds, message.slotAmounts);
        }
        Screen screen = Minecraft.getInstance().screen;
        if (screen instanceof DeepNullScreen) ((DeepNullScreen) screen).handleExtractionEditResult(message);
    }
}

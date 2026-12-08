package dev.deepdaddyttv.deepnullreforged.fabric.mixin;

import dev.deepdaddyttv.deepnullreforged.event.CommonEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// A linked Ender card plus a blank Ender Upgrade in an anvil makes a second card on the same channel.
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    @Shadow
    private int repairItemCountCost;

    private AnvilMenuMixin(@Nullable MenuType<?> type, int containerId, Inventory inventory, ContainerLevelAccess access,
                           ItemCombinerMenuSlotDefinition slotDefinition) {
        super(type, containerId, inventory, access, slotDefinition);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void deepnullreforged$copyEnderCard(CallbackInfo ci) {
        ItemStack copy = CommonEvents.enderCardAnvilCopy(inputSlots.getItem(0), inputSlots.getItem(1));
        if (copy.isEmpty()) {
            return;
        }
        resultSlots.setItem(0, copy);
        cost.set(1);
        repairItemCountCost = 1;
        broadcastChanges();
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void deepnullreforged$returnCopiedEnderCard(Player player, ItemStack stack, CallbackInfo ci) {
        CommonEvents.returnCopiedEnderCard(player, inputSlots.getItem(0), inputSlots.getItem(1), stack);
    }
}

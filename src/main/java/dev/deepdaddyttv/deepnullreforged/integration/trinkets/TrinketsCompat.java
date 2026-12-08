package dev.deepdaddyttv.deepnullreforged.integration.trinkets;

import dev.deepdaddyttv.deepnullreforged.inventory.CarriedDeepNulls;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.emi.trinkets.api.SlotReference;
import dev.emi.trinkets.api.Trinket;
import dev.emi.trinkets.api.TrinketsApi;
import net.minecraft.util.Tuple;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Trinkets support. Nulls fit the belt and back slots (data/trinkets/tags/item). A worn Null keeps auto-pickup,
 * the HUD, the hotkeys and its generators and charging, which run from the trinket tick.
 * Only loaded when Trinkets is installed.
 */
public final class TrinketsCompat {
    private TrinketsCompat() {
    }

    public static List<ItemStack> equippedDeepNulls(LivingEntity entity) {
        return TrinketsApi.getTrinketComponent(entity)
                .map(component -> component.getEquipped(stack -> stack.getItem() instanceof DeepNullItem).stream()
                        .map(Tuple::getB)
                        .toList())
                .orElse(List.of());
    }

    /** Ticks worn Nulls like inventory ones, so generators, charging and the dock-free features keep running. */
    public static void registerDeepNull(Item item) {
        TrinketsApi.registerTrinket(item, new Trinket() {
            @Override
            public void tick(ItemStack stack, SlotReference slot, LivingEntity entity) {
                if (entity instanceof Player player) {
                    int index = equippedDeepNulls(player).indexOf(stack);
                    stack.inventoryTick(player.getLevel(), player, CarriedDeepNulls.EQUIPPED_SLOT_BASE + Math.max(index, 0), false);
                }
            }
        });
    }
}

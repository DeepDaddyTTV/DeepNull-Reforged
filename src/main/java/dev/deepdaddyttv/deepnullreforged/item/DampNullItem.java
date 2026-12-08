package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import net.minecraft.world.level.Level;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.StoredChemical;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DampNullItem extends DeepNullItem {
    public DampNullItem(DeepNullTier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        DeepNullInventory inventory = new DeepNullInventory(tier(), stack, (level == null ? null : level.registryAccess()), null);
        tooltipComponents.add(Components.translatable("dn.number_of_tanks.desc")
                .append(Components.literal(": " + tier().dampNullTankCount()).withStyle(ChatFormatting.GRAY)));
        String capacity = tier().creative() ? Components.translatable("dn.infinite.desc").getString() : Integer.toString(tier().fluidCapacity() / 1000);
        tooltipComponents.add(Components.literal(capacity + " ")
                .append(Components.translatable("dn.buckets_per_tank.desc"))
                .withStyle(ChatFormatting.GRAY));
        if (inventory.hasAnyFluid()) {
            tooltipComponents.add(Components.translatable("dn.fluid.desc")
                    .append(": ")
                    .append(inventory.getSelectedFluid().getHoverName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (inventory.hasAnyChemical()) {
            StoredChemical selectedChemical = inventory.getSelectedChemical();
            if (!selectedChemical.isEmpty()) {
                tooltipComponents.add(Components.translatable("dn.chemical.desc")
                        .append(": ")
                        .append(selectedChemical.getHoverName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (inventory.hasStoneGeneratorUpgrade()) {
            tooltipComponents.add(Components.translatable("item.deepnullreforged.stone_generator_upgrade")
                    .append(": ")
                    .append(inventory.getStoneGeneratorVariant().displayName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (inventory.hasObsidianGeneratorUpgrade()) {
            tooltipComponents.add(Components.translatable("item.deepnullreforged.obsidian_generator_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasSpongeUpgrade()) {
            tooltipComponents.add(Components.translatable("item.deepnullreforged.sponge_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasGasUpgrade() && DeepNullConfig.isChemicalStorageAvailable()) {
            tooltipComponents.add(Components.translatable("item.deepnullreforged.gas_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

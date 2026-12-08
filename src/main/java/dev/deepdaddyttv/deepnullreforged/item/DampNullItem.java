package dev.deepdaddyttv.deepnullreforged.item;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import org.jetbrains.annotations.Nullable;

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
    public void appendHoverText(ItemStack stack, @Nullable net.minecraft.world.level.Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        DeepNullInventory inventory = new DeepNullInventory(tier(), stack, (level == null ? null : level.registryAccess()), null);
        tooltipComponents.add(new TranslatableComponent("dn.number_of_tanks.desc")
                .append(new TextComponent(": " + tier().dampNullTankCount()).withStyle(ChatFormatting.GRAY)));
        String capacity = tier().creative() ? new TranslatableComponent("dn.infinite.desc").getString() : Integer.toString(tier().fluidCapacity() / 1000);
        tooltipComponents.add(new TextComponent(capacity + " ")
                .append(new TranslatableComponent("dn.buckets_per_tank.desc"))
                .withStyle(ChatFormatting.GRAY));
        if (inventory.hasAnyFluid()) {
            tooltipComponents.add(new TranslatableComponent("dn.fluid.desc")
                    .append(": ")
                    .append(inventory.getSelectedFluid().getDisplayName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (inventory.hasAnyChemical()) {
            StoredChemical selectedChemical = inventory.getSelectedChemical();
            if (!selectedChemical.isEmpty()) {
                tooltipComponents.add(new TranslatableComponent("dn.chemical.desc")
                        .append(": ")
                        .append(selectedChemical.getHoverName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (inventory.hasStoneGeneratorUpgrade()) {
            tooltipComponents.add(new TranslatableComponent("item.deepnullreforged.stone_generator_upgrade")
                    .append(": ")
                    .append(inventory.getStoneGeneratorVariant().displayName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (inventory.hasObsidianGeneratorUpgrade()) {
            tooltipComponents.add(new TranslatableComponent("item.deepnullreforged.obsidian_generator_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasSpongeUpgrade()) {
            tooltipComponents.add(new TranslatableComponent("item.deepnullreforged.sponge_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasGasUpgrade()) {
            tooltipComponents.add(new TranslatableComponent("item.deepnullreforged.gas_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

package dev.deepdaddyttv.deepnullreforged.item;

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
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        DeepNullInventory inventory = new DeepNullInventory(tier(), stack, context.registries(), null);
        tooltipComponents.add(Component.translatable("dn.number_of_tanks.desc")
                .append(Component.literal(": " + tier().dampNullTankCount()).withStyle(ChatFormatting.GRAY)));
        String capacity = tier().creative() ? Component.translatable("dn.infinite.desc").getString() : Integer.toString(tier().fluidCapacity() / 1000);
        tooltipComponents.add(Component.literal(capacity + " ")
                .append(Component.translatable("dn.buckets_per_tank.desc"))
                .withStyle(ChatFormatting.GRAY));
        if (inventory.hasAnyFluid()) {
            tooltipComponents.add(Component.translatable("dn.fluid.desc")
                    .append(": ")
                    .append(inventory.getSelectedFluid().getHoverName())
                    .withStyle(ChatFormatting.GRAY));
            ItemStack bucket = dev.deepdaddyttv.deepnullreforged.DeepNullConfig.allowDampNullInRecipes()
                    ? dev.deepdaddyttv.deepnullreforged.recipe.DampNullBucketStandIn.bucketFor(stack) : ItemStack.EMPTY;
            if (!bucket.isEmpty()) {
                tooltipComponents.add(Component.translatable("dn.crafts_as.desc", bucket.getHoverName()).withStyle(ChatFormatting.DARK_AQUA));
            }
        } else if (inventory.hasAnyChemical()) {
            StoredChemical selectedChemical = inventory.getSelectedChemical();
            if (!selectedChemical.isEmpty()) {
                tooltipComponents.add(Component.translatable("dn.chemical.desc")
                        .append(": ")
                        .append(selectedChemical.getHoverName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
        if (inventory.hasStoneGeneratorUpgrade()) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.stone_generator_upgrade")
                    .append(": ")
                    .append(inventory.getStoneGeneratorVariant().displayName())
                    .withStyle(ChatFormatting.GRAY));
        } else if (inventory.hasObsidianGeneratorUpgrade()) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.obsidian_generator_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasSpongeUpgrade()) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.sponge_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.supportsFiltering()) {
            tooltipComponents.add(inventory.getFilter().summary().copy().withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasBalloonUpgrade()) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.balloon_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasGasUpgrade() && DeepNullConfig.isChemicalStorageAvailable()) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.gas_upgrade")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}

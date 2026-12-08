package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import net.minecraft.world.level.Level;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class DeepNullUpgradeItem extends Item {
    private final DeepNullUpgradeType type;

    public DeepNullUpgradeItem(DeepNullUpgradeType type, Properties properties) {
        super(properties.stacksTo(1));
        this.type = type;
    }

    public DeepNullUpgradeType type() {
        return type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        tooltipComponents.add(Components.translatable("upgrade." + type.itemId() + ".desc").withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(upgradeKindLabel(stack).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(Components.translatable("upgrade." + type.itemId() + ".tiers", supportedTierLabel()).withStyle(ChatFormatting.DARK_GRAY));
    }

    protected MutableComponent upgradeKindLabel(ItemStack stack) {
        return switch (type) {
            case STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS -> Components.translatable("upgrade.kind.dampnull");
            case ENDER -> Components.translatable("upgrade.kind.anynull");
            default -> Components.translatable("upgrade.kind.deepnull");
        };
    }

    protected Component supportedTierLabel() {
        return switch (type) {
            case FILTER -> Components.translatable("upgrade.tiers.iron_plus");
            case FLUID -> Components.translatable("upgrade.tiers.every_tier");
            case ENERGY -> Components.translatable("upgrade.tiers.diamond_plus");
            case DEEP_ENERGY -> Components.translatable("upgrade.tiers.emerald_only");
            case AUTO_FEEDING, AUTO_SMELTING, BASIC_COMPRESSION, ADVANCED_COMPRESSION, STONEWORKS, STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS, ENDER -> Components.translatable("upgrade.tiers.every_tier");
        };
    }
}

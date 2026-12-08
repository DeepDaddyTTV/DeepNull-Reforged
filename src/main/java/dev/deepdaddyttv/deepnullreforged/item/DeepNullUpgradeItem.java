package dev.deepdaddyttv.deepnullreforged.item;

import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import org.jetbrains.annotations.Nullable;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.Consumer;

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
    public void appendHoverText(ItemStack stack, @Nullable net.minecraft.world.level.Level level, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        acceptWrapped(tooltipComponents::add, new TranslatableComponent("upgrade." + type.itemId() + ".desc"), ChatFormatting.GRAY);
        tooltipComponents.add(upgradeKindLabel(stack).withStyle(ChatFormatting.GRAY));
        tooltipComponents.add(new TranslatableComponent("upgrade." + type.itemId() + ".tiers", supportedTierLabel()).withStyle(ChatFormatting.DARK_GRAY));
    }

    protected MutableComponent upgradeKindLabel(ItemStack stack) {
        return switch (type) {
            case STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS -> new TranslatableComponent("upgrade.kind.dampnull");
            case ENDER -> new TranslatableComponent("upgrade.kind.anynull");
            default -> new TranslatableComponent("upgrade.kind.deepnull");
        };
    }

    protected Component supportedTierLabel() {
        return switch (type) {
            case FILTER -> new TranslatableComponent("upgrade.tiers.iron_plus");
            case FLUID -> new TranslatableComponent("upgrade.tiers.every_tier");
            case ENERGY -> new TranslatableComponent("upgrade.tiers.diamond_plus");
            case DEEP_ENERGY -> new TranslatableComponent("upgrade.tiers.emerald_only");
            case AUTO_FEEDING, AUTO_SMELTING, BASIC_COMPRESSION, ADVANCED_COMPRESSION, STONEWORKS, STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS, ENDER -> new TranslatableComponent("upgrade.tiers.every_tier");
        };
    }

    /** Adds a long description as several tooltip lines, broken between words. */
    protected static void acceptWrapped(Consumer<Component> builder, Component text, ChatFormatting style) {
        for (String line : TooltipWrap.wrapWords(text.getString(), TooltipWrap.WIDTH)) {
            builder.accept(new TextComponent(line).withStyle(style));
        }
    }
}

package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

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
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        acceptWrapped(builder, Component.translatable("upgrade." + type.itemId() + ".desc"), ChatFormatting.GRAY);
        builder.accept(upgradeKindLabel(stack).withStyle(ChatFormatting.GRAY));
        builder.accept(Component.translatable("upgrade." + type.itemId() + ".tiers", supportedTierLabel()).withStyle(ChatFormatting.DARK_GRAY));
    }

    protected MutableComponent upgradeKindLabel(ItemStack stack) {
        return switch (type) {
            case STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS, UNLIMITED_WATER, UNLIMITED_LAVA, BALLOON -> Component.translatable("upgrade.kind.dampnull");
            case FILTER, ENDER -> Component.translatable("upgrade.kind.anynull");
            case FUZZY -> Component.translatable("upgrade.kind.deepnull");
            default -> Component.translatable("upgrade.kind.deepnull");
        };
    }

    protected Component supportedTierLabel() {
        return switch (type) {
            case FILTER -> Component.translatable("upgrade.tiers.iron_plus");
            case FLUID -> Component.translatable("upgrade.tiers.every_tier");
            case ENERGY -> Component.translatable("upgrade.tiers.diamond_plus");
            case DEEP_ENERGY, UNLIMITED_LAVA -> Component.translatable("upgrade.tiers.emerald_only");
            case UNLIMITED_WATER, BALLOON -> Component.translatable("upgrade.tiers.every_tier");
            case AUTO_FEEDING, AUTO_SMELTING, BASIC_COMPRESSION, ADVANCED_COMPRESSION, STONEWORKS, STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS, ENDER, FUZZY -> Component.translatable("upgrade.tiers.every_tier");
        };
    }

    /** Longest tooltip line, in characters. Minecraft 26.4 wraps slot tooltips at 170 pixels itself; longer lines broke twice. */
    public static final int TOOLTIP_WRAP = 28;

    /** Adds a long description as several tooltip lines, broken between words. */
    protected static void acceptWrapped(Consumer<Component> builder, Component text, ChatFormatting style) {
        for (String line : wrapWords(text.getString(), TOOLTIP_WRAP)) {
            builder.accept(Component.literal(line).withStyle(style));
        }
    }

    public static java.util.List<String> wrapWords(String text, int width) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (line.length() > 0 && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(word);
        }
        if (line.length() > 0 || lines.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }
}

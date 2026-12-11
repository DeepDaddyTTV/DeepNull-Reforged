package dev.deepdaddyttv.deepnullreforged.controller;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** An upgrade that only fits a Null Controller: a Range tier, or the Controller Ender upgrade ({@code rangeTier} -1). */
public class ControllerUpgradeItem extends Item {
    public static final String[] RANGE_TIERS = {"redstone", "lapis", "iron", "gold", "diamond", "emerald"};

    private final int rangeTier;

    public ControllerUpgradeItem(int rangeTier, Properties properties) {
        super(properties);
        this.rangeTier = rangeTier;
    }

    /** 0 (Redstone) to 5 (Emerald) for a Range upgrade, -1 for the Controller Ender upgrade. */
    public int rangeTier() {
        return rangeTier;
    }

    public boolean isRange() {
        return rangeTier >= 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag flag) {
        if (isRange()) {
            builder.accept(Component.translatable("dn.controller.range_upgrade.desc", DeepNullConfig.controllerRange(rangeTier))
                    .withStyle(ChatFormatting.GRAY));
        } else {
            builder.accept(Component.translatable("dn.controller.ender_upgrade.desc").withStyle(ChatFormatting.GRAY));
        }
    }
}

package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.Util;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/** Holds a copy of a Null's settings, made and restored on the Null Workbench's Sync tab. */
public class SynchronizerItem extends Item {
    private static final String ROOT_TAG = "Synchronizer";
    private static final String CONFIGURATION_TAG = "Configuration";
    private static final String FLUID_ONLY_TAG = "FluidOnly";
    private static final String SOURCE_TIER_TAG = "SourceTier";

    public SynchronizerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || !hasConfiguration(stack)) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            clearConfiguration(stack);
            player.sendMessage(new TranslatableComponent("item.deepnullreforged.synchronizer.cleared").withStyle(ChatFormatting.GRAY), Util.NIL_UUID);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag root = stack.getTagElement(ROOT_TAG);
        if (root == null || !root.contains(CONFIGURATION_TAG)) {
            tooltip.add(new TranslatableComponent("item.deepnullreforged.synchronizer.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        Component kind = root.getBoolean(FLUID_ONLY_TAG)
                ? new TranslatableComponent("item.deepnullreforged.dampnull")
                : new TranslatableComponent("item.deepnullreforged.deepnull");
        DeepNullTier tier = parseTier(root.getString(SOURCE_TIER_TAG));
        if (tier == null) {
            tooltip.add(new TranslatableComponent("item.deepnullreforged.synchronizer.stored_generic", kind).withStyle(ChatFormatting.AQUA));
        } else {
            String lower = tier.name().toLowerCase(Locale.ROOT);
            Component tierName = new TextComponent(Character.toUpperCase(lower.charAt(0)) + lower.substring(1));
            tooltip.add(new TranslatableComponent("item.deepnullreforged.synchronizer.stored_tiered", kind, tierName).withStyle(ChatFormatting.AQUA));
        }
    }

    public static boolean hasConfiguration(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT_TAG);
        return root != null && root.contains(CONFIGURATION_TAG);
    }

    @Nullable
    public static CompoundTag getConfiguration(ItemStack stack) {
        CompoundTag root = stack.getTagElement(ROOT_TAG);
        return root == null || !root.contains(CONFIGURATION_TAG) ? null : root.getCompound(CONFIGURATION_TAG).copy();
    }

    public static boolean matchesNullType(ItemStack stack, boolean fluidOnly) {
        CompoundTag root = stack.getTagElement(ROOT_TAG);
        return root != null && root.contains(CONFIGURATION_TAG) && root.getBoolean(FLUID_ONLY_TAG) == fluidOnly;
    }

    public static void storeConfiguration(ItemStack stack, CompoundTag configuration, DeepNullTier tier, boolean fluidOnly) {
        CompoundTag root = stack.getOrCreateTagElement(ROOT_TAG);
        root.put(CONFIGURATION_TAG, configuration.copy());
        root.putBoolean(FLUID_ONLY_TAG, fluidOnly);
        root.putString(SOURCE_TIER_TAG, tier.name());
    }

    public static void clearConfiguration(ItemStack stack) {
        stack.removeTagKey(ROOT_TAG);
        if (stack.getTag() != null && stack.getTag().isEmpty()) stack.setTag(null);
    }

    @Nullable
    private static DeepNullTier parseTier(String value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return DeepNullTier.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}

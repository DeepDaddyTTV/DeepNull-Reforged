package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.world.World;
import net.minecraft.util.Util;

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
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown() || !hasConfiguration(stack)) {
            return ActionResult.pass(stack);
        }
        if (!level.isClientSide) {
            clearConfiguration(stack);
            player.sendMessage(new TranslationTextComponent("item.deepnullreforged.synchronizer.cleared").withStyle(TextFormatting.GRAY), Util.NIL_UUID);
        }
        return ActionResult.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World level, List<ITextComponent> tooltip, ITooltipFlag flag) {
        CompoundNBT root = stack.getTagElement(ROOT_TAG);
        if (root == null || !root.contains(CONFIGURATION_TAG)) {
            tooltip.add(new TranslationTextComponent("item.deepnullreforged.synchronizer.empty").withStyle(TextFormatting.GRAY));
            return;
        }
        ITextComponent kind = root.getBoolean(FLUID_ONLY_TAG)
                ? new TranslationTextComponent("item.deepnullreforged.dampnull")
                : new TranslationTextComponent("item.deepnullreforged.deepnull");
        DeepNullTier tier = parseTier(root.getString(SOURCE_TIER_TAG));
        if (tier == null) {
            tooltip.add(new TranslationTextComponent("item.deepnullreforged.synchronizer.stored_generic", kind).withStyle(TextFormatting.AQUA));
        } else {
            String lower = tier.name().toLowerCase(Locale.ROOT);
            ITextComponent tierName = new StringTextComponent(Character.toUpperCase(lower.charAt(0)) + lower.substring(1));
            tooltip.add(new TranslationTextComponent("item.deepnullreforged.synchronizer.stored_tiered", kind, tierName).withStyle(TextFormatting.AQUA));
        }
    }

    public static boolean hasConfiguration(ItemStack stack) {
        CompoundNBT root = stack.getTagElement(ROOT_TAG);
        return root != null && root.contains(CONFIGURATION_TAG);
    }

    @Nullable
    public static CompoundNBT getConfiguration(ItemStack stack) {
        CompoundNBT root = stack.getTagElement(ROOT_TAG);
        return root == null || !root.contains(CONFIGURATION_TAG) ? null : root.getCompound(CONFIGURATION_TAG).copy();
    }

    public static boolean matchesNullType(ItemStack stack, boolean fluidOnly) {
        CompoundNBT root = stack.getTagElement(ROOT_TAG);
        return root != null && root.contains(CONFIGURATION_TAG) && root.getBoolean(FLUID_ONLY_TAG) == fluidOnly;
    }

    public static void storeConfiguration(ItemStack stack, CompoundNBT configuration, DeepNullTier tier, boolean fluidOnly) {
        CompoundNBT root = stack.getOrCreateTagElement(ROOT_TAG);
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

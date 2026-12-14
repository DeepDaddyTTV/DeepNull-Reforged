package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Locale;
import java.util.function.Consumer;

public class SynchronizerItem extends Item {
    private static final String ROOT_TAG = "Synchronizer";
    private static final String CONFIGURATION_TAG = "Configuration";
    private static final String FLUID_ONLY_TAG = "FluidOnly";
    private static final String SOURCE_TIER_TAG = "SourceTier";

    public SynchronizerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!player.isShiftKeyDown() || (!hasConfiguration(stack) && !hasDockSides(stack))) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            clearConfiguration(stack);
            player.sendSystemMessage(Component.translatable("item.deepnullreforged.synchronizer.cleared").withStyle(ChatFormatting.GRAY));
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        CompoundTag root = getRootTag(stack);
        if (root.getInt(DOCK_SIDES_TAG).isPresent()) {
            builder.accept(Component.translatable("item.deepnullreforged.synchronizer.dock_sides").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (!root.getCompound(CONFIGURATION_TAG).isPresent()) {
            if (root.getInt(DOCK_SIDES_TAG).isPresent()) {
                return;
            }
            builder.accept(Component.translatable("item.deepnullreforged.synchronizer.empty").withStyle(ChatFormatting.GRAY));
            return;
        }

        boolean fluidOnly = root.getBooleanOr(FLUID_ONLY_TAG, false);
        DeepNullTier tier = parseTier(root.getStringOr(SOURCE_TIER_TAG, ""));
        Component kind = fluidOnly
                ? Component.translatable("item.deepnullreforged.dampnull")
                : Component.translatable("item.deepnullreforged.deepnull");
        if (tier == null) {
            builder.accept(Component.translatable("item.deepnullreforged.synchronizer.stored_generic", kind).withStyle(ChatFormatting.AQUA));
        } else {
            builder.accept(Component.translatable("item.deepnullreforged.synchronizer.stored_tiered", kind, formatTierName(tier)).withStyle(ChatFormatting.AQUA));
        }
    }

    private static final String DOCK_SIDES_TAG = "DockSides";
    private static final String DOCK_LIMIT_TAG = "DockLimit";
    private static final String DOCK_FLUID_LIMIT_TAG = "DockFluidLimit";

    /** Stores a dock's side settings (packed as {@code DeepNullDockBlockEntity.packSideModes}); the item then glows. */
    public static void storeDockSides(ItemStack stack, int packed) {
        storeDockSides(stack, packed, 64, 1000);
    }

    /** Stores a dock's side settings and both Transfer Rates; the item then glows. */
    public static void storeDockSides(ItemStack stack, int packed, int itemLimit, int fluidLimit) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = tag.getCompound(ROOT_TAG).map(CompoundTag::copy).orElseGet(CompoundTag::new);
            root.putInt(DOCK_SIDES_TAG, packed);
            root.putInt(DOCK_LIMIT_TAG, itemLimit);
            root.putInt(DOCK_FLUID_LIMIT_TAG, fluidLimit);
            tag.put(ROOT_TAG, root);
        });
    }

    public static int getDockLimit(ItemStack stack) {
        return getRootTag(stack).getIntOr(DOCK_LIMIT_TAG, 64);
    }

    public static int getDockFluidLimit(ItemStack stack) {
        return getRootTag(stack).getIntOr(DOCK_FLUID_LIMIT_TAG, 1000);
    }

    public static @org.jetbrains.annotations.Nullable Integer getDockSides(ItemStack stack) {
        return getRootTag(stack).getInt(DOCK_SIDES_TAG).orElse(null);
    }

    public static boolean hasDockSides(ItemStack stack) {
        return getDockSides(stack) != null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return hasDockSides(stack) || super.isFoil(stack);
    }

    public static boolean hasConfiguration(ItemStack stack) {
        return getRootTag(stack).getCompound(CONFIGURATION_TAG).isPresent();
    }

    public static @org.jetbrains.annotations.Nullable CompoundTag getConfiguration(ItemStack stack) {
        CompoundTag root = getRootTag(stack);
        return root.getCompound(CONFIGURATION_TAG).map(CompoundTag::copy).orElse(null);
    }

    public static boolean matchesNullType(ItemStack stack, boolean fluidOnly) {
        CompoundTag root = getRootTag(stack);
        return root.getCompound(CONFIGURATION_TAG).isPresent() && root.getBooleanOr(FLUID_ONLY_TAG, false) == fluidOnly;
    }

    public static void storeConfiguration(ItemStack stack, CompoundTag configuration, DeepNullTier tier, boolean fluidOnly) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = tag.getCompound(ROOT_TAG).map(CompoundTag::copy).orElseGet(CompoundTag::new);
            root.put(CONFIGURATION_TAG, configuration.copy());
            root.putBoolean(FLUID_ONLY_TAG, fluidOnly);
            root.putString(SOURCE_TIER_TAG, tier.name());
            tag.put(ROOT_TAG, root);
        });
    }

    public static void clearConfiguration(ItemStack stack) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(ROOT_TAG));
    }

    private static CompoundTag getRootTag(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        return tag.getCompound(ROOT_TAG).orElseGet(CompoundTag::new);
    }

    private static DeepNullTier parseTier(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return DeepNullTier.valueOf(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    private static Component formatTierName(DeepNullTier tier) {
        String lower = tier.name().toLowerCase(Locale.ROOT);
        return Component.literal(Character.toUpperCase(lower.charAt(0)) + lower.substring(1));
    }
}

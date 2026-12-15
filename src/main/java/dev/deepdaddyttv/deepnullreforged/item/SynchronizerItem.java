package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Locale;

public class SynchronizerItem extends Item {
    private static final String ROOT_TAG = "Synchronizer";
    private static final String CONFIGURATION_TAG = "Configuration";
    private static final String FLUID_ONLY_TAG = "FluidOnly";
    private static final String SOURCE_TIER_TAG = "SourceTier";

    public SynchronizerItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        ItemStack stack = player.getItemInHand(usedHand);
        if (!player.isShiftKeyDown() || (!hasConfiguration(stack) && !hasDockSides(stack))) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            clearConfiguration(stack);
            player.displayClientMessage(Component.translatable("item.deepnullreforged.synchronizer.cleared").withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        CompoundTag root = getRootTag(stack);
        if (root.contains(DOCK_SIDES_TAG, Tag.TAG_INT)) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.synchronizer.dock_sides").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        if (!root.contains(CONFIGURATION_TAG, Tag.TAG_COMPOUND)) {
            if (root.contains(DOCK_SIDES_TAG, Tag.TAG_INT)) {
                return;
            }
            tooltipComponents.add(Component.translatable("item.deepnullreforged.synchronizer.empty").withStyle(ChatFormatting.GRAY));
            return;
        }

        boolean fluidOnly = root.getBoolean(FLUID_ONLY_TAG);
        DeepNullTier tier = parseTier(root.getString(SOURCE_TIER_TAG));
        Component kind = fluidOnly
                ? Component.translatable("item.deepnullreforged.dampnull")
                : Component.translatable("item.deepnullreforged.deepnull");
        if (tier == null) {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.synchronizer.stored_generic", kind).withStyle(ChatFormatting.AQUA));
        } else {
            tooltipComponents.add(Component.translatable("item.deepnullreforged.synchronizer.stored_tiered", kind, formatTierName(tier)).withStyle(ChatFormatting.AQUA));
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
            CompoundTag root = tag.contains(ROOT_TAG, Tag.TAG_COMPOUND) ? tag.getCompound(ROOT_TAG).copy() : new CompoundTag();
            root.putInt(DOCK_SIDES_TAG, packed);
            root.putInt(DOCK_LIMIT_TAG, itemLimit);
            root.putInt(DOCK_FLUID_LIMIT_TAG, fluidLimit);
            tag.put(ROOT_TAG, root);
        });
    }

    public static int getDockLimit(ItemStack stack) {
        CompoundTag root = getRootTag(stack);
        return root.contains(DOCK_LIMIT_TAG, Tag.TAG_INT) ? root.getInt(DOCK_LIMIT_TAG) : 64;
    }

    public static int getDockFluidLimit(ItemStack stack) {
        CompoundTag root = getRootTag(stack);
        return root.contains(DOCK_FLUID_LIMIT_TAG, Tag.TAG_INT) ? root.getInt(DOCK_FLUID_LIMIT_TAG) : 1000;
    }

    public static @org.jetbrains.annotations.Nullable Integer getDockSides(ItemStack stack) {
        CompoundTag root = getRootTag(stack);
        return root.contains(DOCK_SIDES_TAG, Tag.TAG_INT) ? root.getInt(DOCK_SIDES_TAG) : null;
    }

    public static boolean hasDockSides(ItemStack stack) {
        return getDockSides(stack) != null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return hasDockSides(stack) || super.isFoil(stack);
    }

    public static boolean hasConfiguration(ItemStack stack) {
        return getRootTag(stack).contains(CONFIGURATION_TAG, Tag.TAG_COMPOUND);
    }

    public static @org.jetbrains.annotations.Nullable CompoundTag getConfiguration(ItemStack stack) {
        CompoundTag root = getRootTag(stack);
        return root.contains(CONFIGURATION_TAG, Tag.TAG_COMPOUND) ? root.getCompound(CONFIGURATION_TAG).copy() : null;
    }

    public static boolean matchesNullType(ItemStack stack, boolean fluidOnly) {
        CompoundTag root = getRootTag(stack);
        return root.contains(CONFIGURATION_TAG, Tag.TAG_COMPOUND) && root.getBoolean(FLUID_ONLY_TAG) == fluidOnly;
    }

    public static void storeConfiguration(ItemStack stack, CompoundTag configuration, DeepNullTier tier, boolean fluidOnly) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
            CompoundTag root = tag.contains(ROOT_TAG, Tag.TAG_COMPOUND) ? tag.getCompound(ROOT_TAG).copy() : new CompoundTag();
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
        return tag.contains(ROOT_TAG, Tag.TAG_COMPOUND) ? tag.getCompound(ROOT_TAG) : new CompoundTag();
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

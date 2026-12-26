package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

public class EnderUpgradeItem extends DeepNullUpgradeItem {
    private static final String LINK_DIMENSION_TAG = "LinkDimension";
    private static final String LINK_X_TAG = "LinkX";
    private static final String LINK_Y_TAG = "LinkY";
    private static final String LINK_Z_TAG = "LinkZ";
    private static final String LINK_FLUID_ONLY_TAG = "LinkFluidOnly";
    private static final String LINK_TIER_TAG = "LinkTier";
    private static final String CHANNEL_TAG = "Channel";
    private static final String LINKED_BY_TAG = "LinkedBy";

    public EnderUpgradeItem(Properties properties) {
        super(DeepNullUpgradeType.ENDER, properties);
    }

    /** A card that holds a channel glows like an enchanted item. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return isLinked(stack) || super.isFoil(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null || !context.getPlayer().isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof DeepNullDockBlockEntity dock) || !dock.hasStoredDeepNull()) {
            return InteractionResult.PASS;
        }
        if (!dock.allowsPlayer(context.getPlayer())) {
            dock.refuse(context.getPlayer());
            return InteractionResult.FAIL;
        }
        if (!(dock.getStoredDeepNull().getItem() instanceof DeepNullItem storedNullItem)) {
            return InteractionResult.PASS;
        }

        // A disabled Ender Upgrade can't start a new link; a card that is on a channel already can still move.
        if (!isLinked(context.getItemInHand()) && DisabledItems.isDisabled(context.getItemInHand())) {
            return InteractionResult.FAIL;
        }

        if (!context.getLevel().isClientSide()) {
            UUID previous = getChannel(context.getItemInHand());
            UUID channel = DeepNullInventory.linkDockedNull(dock, context.getItemInHand(), context.getPlayer().getUUID());
            if (channel == null) {
                return InteractionResult.FAIL;
            }
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(context.getPlayer(), dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.ENDER_LINK, dock.getStoredDeepNull(), 1);
            EnderChannels channels = EnderChannels.get();
            if (previous != null && !previous.equals(channel) && channels != null && channels.channel(previous) != null) {
                context.getPlayer().sendSystemMessage(
                        Component.translatable("upgrade.ender_upgrade.relink_warning").withStyle(ChatFormatting.GOLD));
            }
            context.getPlayer().sendSystemMessage(
                    Component.translatable(
                            "upgrade.ender_upgrade.linked_message",
                            linkedTargetName(storedNullItem instanceof DampNullItem, storedNullItem.tier()),
                            dock.getBlockPos().getX(),
                            dock.getBlockPos().getY(),
                            dock.getBlockPos().getZ()
                    ).withStyle(ChatFormatting.AQUA)
            );
        }
        return context.getLevel().isClientSide() ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, display, builder, tooltipFlag);
        UUID channel = getChannel(stack);
        LinkData legacy = getLink(stack);
        if (channel == null && legacy == null) {
            acceptWrapped(builder, Component.translatable("upgrade.ender_upgrade.unlinked"), ChatFormatting.DARK_GRAY);
            return;
        }
        if (channel == null) {
            builder.accept(Component.translatable(
                    "upgrade.ender_upgrade.linked",
                    linkedTargetName(legacy.fluidOnly(), legacy.tier()),
                    legacy.pos().getX(),
                    legacy.pos().getY(),
                    legacy.pos().getZ()
            ).withStyle(ChatFormatting.DARK_AQUA));
            return;
        }
        builder.accept(Component.translatable(
                "upgrade.ender_upgrade.channel",
                linkedTargetName(linkedFluidOnly(stack), linkedTier(stack))
        ).withStyle(ChatFormatting.DARK_AQUA));
        if (tooltipFlag.isAdvanced()) {
            builder.accept(Component.translatable("upgrade.ender_upgrade.channel_id", shortChannelCode(channel))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    protected MutableComponent upgradeKindLabel(ItemStack stack) {
        if (isLinked(stack)) {
            return linkedFluidOnly(stack)
                    ? Component.translatable("upgrade.kind.dampnull")
                    : Component.translatable("upgrade.kind.deepnull");
        }
        return super.upgradeKindLabel(stack);
    }

    /** True when the card is on a channel, or still holds an old dock link waiting to convert. */
    public static boolean isLinked(ItemStack stack) {
        return getChannel(stack) != null || getLink(stack) != null;
    }

    /** Whether the stack is a linked card, which no recipe may use up: it can be the only way to its channel's items. */
    public static boolean isLinkedCard(ItemStack stack) {
        return stack.getItem() instanceof EnderUpgradeItem && isLinked(stack);
    }

    public static boolean matchesNull(ItemStack stack, DeepNullTier tier, boolean fluidOnly) {
        return isLinked(stack) && linkedTier(stack) == tier && linkedFluidOnly(stack) == fluidOnly;
    }

    public static @Nullable UUID getChannel(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof EnderUpgradeItem)) {
            return null;
        }
        String value = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(CHANNEL_TAG, "");
        if (value.isEmpty()) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    /** Who linked the card, or null when that isn't known (cards linked before 5.0.0). A copy keeps it. */
    public static @Nullable UUID linkedBy(ItemStack stack) {
        return EnderChannels.parseUuidPublic(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getStringOr(LINKED_BY_TAG, ""));
    }

    /**
     * Points the card at a channel. Any old channel or dock link on the card is dropped. The card only works while
     * {@code linkedBy} may use the channel; with null it always works.
     */
    public static void setChannel(ItemStack stack, UUID channel, boolean fluidOnly, DeepNullTier tier, @Nullable UUID linkedBy) {
        clearLink(stack);
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.putString(CHANNEL_TAG, channel.toString());
        if (linkedBy != null) {
            tag.putString(LINKED_BY_TAG, linkedBy.toString());
        }
        tag.putBoolean(LINK_FLUID_ONLY_TAG, fluidOnly);
        tag.putInt(LINK_TIER_TAG, tier.ordinalId());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static boolean linkedFluidOnly(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr(LINK_FLUID_ONLY_TAG, false);
    }

    public static DeepNullTier linkedTier(ItemStack stack) {
        return DeepNullTier.byId(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getIntOr(LINK_TIER_TAG, 0));
    }

    /** First eight hex digits of the channel ID, shown under Advanced Tooltips. */
    public static String shortChannelCode(UUID channel) {
        String hex = channel.toString().replace("-", "").toUpperCase(Locale.ROOT);
        return hex.substring(0, 4) + "-" + hex.substring(4, 8);
    }

    /**
     * The Null Workbench copy of a card: a card on a channel plus a blank Ender Upgrade give a second card on the
     * same channel. The blank card is used up and the original is kept. Returns empty when the inputs are not a copy.
     */
    public static ItemStack channelCopy(ItemStack linked, ItemStack blank) {
        if (linked.isEmpty() || getChannel(linked) == null
                || blank.isEmpty() || !(blank.getItem() instanceof EnderUpgradeItem) || isLinked(blank)
                || DisabledItems.isDisabled(blank)) {
            return ItemStack.EMPTY;
        }
        return linked.copyWithCount(1);
    }

    /** True when the two cards point at the same channel. */
    public static boolean sameChannel(ItemStack first, ItemStack second) {
        UUID a = getChannel(first);
        return a != null && a.equals(getChannel(second));
    }

    public static @Nullable LinkData getLink(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        Identifier dimensionId = Identifier.tryParse(tag.getStringOr(LINK_DIMENSION_TAG, ""));
        if (dimensionId == null || !tag.contains(LINK_X_TAG) || !tag.contains(LINK_Y_TAG) || !tag.contains(LINK_Z_TAG)) {
            return null;
        }
        ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, dimensionId);
        return new LinkData(
                dimension,
                new BlockPos(tag.getIntOr(LINK_X_TAG, 0), tag.getIntOr(LINK_Y_TAG, 0), tag.getIntOr(LINK_Z_TAG, 0)),
                tag.getBooleanOr(LINK_FLUID_ONLY_TAG, false),
                DeepNullTier.byId(tag.getIntOr(LINK_TIER_TAG, 0))
        );
    }

    public static void setLink(ItemStack stack, ResourceKey<Level> dimension, BlockPos pos, boolean fluidOnly, DeepNullTier tier) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.remove(CHANNEL_TAG);
        tag.remove(LINKED_BY_TAG);
        tag.putString(LINK_DIMENSION_TAG, dimension.identifier().toString());
        tag.putInt(LINK_X_TAG, pos.getX());
        tag.putInt(LINK_Y_TAG, pos.getY());
        tag.putInt(LINK_Z_TAG, pos.getZ());
        tag.putBoolean(LINK_FLUID_ONLY_TAG, fluidOnly);
        tag.putInt(LINK_TIER_TAG, tier.ordinalId());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }

    public static void clearLink(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        tag.remove(LINK_DIMENSION_TAG);
        tag.remove(LINK_X_TAG);
        tag.remove(LINK_Y_TAG);
        tag.remove(LINK_Z_TAG);
        tag.remove(LINK_FLUID_ONLY_TAG);
        tag.remove(LINK_TIER_TAG);
        tag.remove(CHANNEL_TAG);
        tag.remove(LINKED_BY_TAG);
        if (tag.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        }
    }

    private static Component linkedTargetName(boolean fluidOnly, DeepNullTier tier) {
        return fluidOnly
                ? Component.translatable(tier.dampNullTranslationKey())
                : Component.translatable(tier.displayTranslationKey());
    }

    /** An old dock-position link from before channels. It converts to a channel on first server-side use. */
    public record LinkData(ResourceKey<Level> dimension, BlockPos pos, boolean fluidOnly, DeepNullTier tier) {
    }
}

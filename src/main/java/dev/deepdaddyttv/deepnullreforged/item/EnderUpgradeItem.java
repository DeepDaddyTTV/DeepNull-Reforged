package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderLink;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The Ender Upgrade card (main line). Crouch right-clicking a docked Null links the card to that Null's Ender
 * channel, starting one if needed. Every Null holding a card on the same channel sees the same storage.
 */
public class EnderUpgradeItem extends DeepNullUpgradeItem {
    public static final String CHANNEL_TAG = "Channel";
    public static final String LINK_FLUID_ONLY_TAG = "LinkFluidOnly";
    public static final String LINK_TIER_TAG = "LinkTier";

    public EnderUpgradeItem(Properties properties) {
        super("ender_upgrade", properties);
    }

    /** A card that holds a channel glows like an enchanted item. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return isLinked(stack) || super.isFoil(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockEntity tile = context.getLevel().getBlockEntity(context.getClickedPos());
        if (!(tile instanceof DeepNullDockBlockEntity)) return InteractionResult.PASS;
        DeepNullDockBlockEntity dock = (DeepNullDockBlockEntity) tile;
        ItemStack docked = dock.getNull();
        DeepNullTier tier = DeepNullUpgrades.tierOf(docked);
        if (tier == null) return InteractionResult.PASS;
        if (!context.getLevel().isClientSide) {
            ItemStack card = context.getItemInHand();
            UUID previous = getChannel(card);
            EnderChannels channels = EnderChannels.get();
            boolean previousExists = previous != null && channels != null && channels.channel(previous) != null;
            UUID channel = EnderLink.linkDockedNull(dock, card);
            if (channel == null) return InteractionResult.FAIL;
            if (previousExists && !previous.equals(channel) && channels.channel(previous) != null) {
                player.sendMessage(new TranslatableComponent("upgrade.ender_upgrade.relink_warning").withStyle(ChatFormatting.GOLD), Util.NIL_UUID);
            }
            player.sendMessage(new TranslatableComponent("upgrade.ender_upgrade.linked_message",
                    targetName(DeepNullUpgrades.isFluidOnly(docked), tier),
                    dock.getBlockPos().getX(), dock.getBlockPos().getY(), dock.getBlockPos().getZ()), Util.NIL_UUID);
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, world, tooltip, flag);
        UUID channel = getChannel(stack);
        if (channel == null) {
            tooltip.add(new TranslatableComponent("upgrade.ender_upgrade.unlinked").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        tooltip.add(new TranslatableComponent("upgrade.ender_upgrade.channel", targetName(linkedFluidOnly(stack), linkedTier(stack)))
                .withStyle(ChatFormatting.DARK_AQUA));
        if (flag.isAdvanced()) {
            tooltip.add(new TranslatableComponent("upgrade.ender_upgrade.channel_id", shortChannelCode(channel)).withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    public static boolean isLinked(ItemStack stack) {
        return getChannel(stack) != null;
    }

    @Nullable
    public static UUID getChannel(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof EnderUpgradeItem) || stack.getTag() == null) return null;
        return EnderChannels.parseUuid(stack.getTag().getString(CHANNEL_TAG));
    }

    /** Points the card at a channel. */
    public static void setChannel(ItemStack stack, UUID channel, boolean fluidOnly, DeepNullTier tier) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(CHANNEL_TAG, channel.toString());
        tag.putBoolean(LINK_FLUID_ONLY_TAG, fluidOnly);
        tag.putInt(LINK_TIER_TAG, tier.id());
    }

    public static boolean linkedFluidOnly(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().getBoolean(LINK_FLUID_ONLY_TAG);
    }

    public static DeepNullTier linkedTier(ItemStack stack) {
        return DeepNullTier.byId(stack.getTag() == null ? 0 : stack.getTag().getInt(LINK_TIER_TAG));
    }

    /** The card's link as a tag a Null keeps while the card is installed, or null for a blank card. */
    @Nullable
    public static CompoundTag linkData(ItemStack card) {
        UUID channel = getChannel(card);
        if (channel == null) return null;
        CompoundTag data = new CompoundTag();
        data.putString(CHANNEL_TAG, channel.toString());
        data.putBoolean(LINK_FLUID_ONLY_TAG, linkedFluidOnly(card));
        data.putInt(LINK_TIER_TAG, linkedTier(card).id());
        return data;
    }

    /** Puts a link a Null kept back onto a card. */
    public static void applyData(ItemStack card, CompoundTag data) {
        CompoundTag tag = card.getOrCreateTag();
        tag.putString(CHANNEL_TAG, data.getString(CHANNEL_TAG));
        tag.putBoolean(LINK_FLUID_ONLY_TAG, data.getBoolean(LINK_FLUID_ONLY_TAG));
        tag.putInt(LINK_TIER_TAG, data.getInt(LINK_TIER_TAG));
    }

    /** True when a card's link works in a Null of this tier and kind. */
    public static boolean matchesData(CompoundTag data, DeepNullTier tier, boolean fluidOnly) {
        return EnderChannels.parseUuid(data.getString(CHANNEL_TAG)) != null
                && data.getInt(LINK_TIER_TAG) == tier.id() && data.getBoolean(LINK_FLUID_ONLY_TAG) == fluidOnly;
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
                || blank.isEmpty() || !(blank.getItem() instanceof EnderUpgradeItem) || isLinked(blank)) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = linked.copy();
        copy.setCount(1);
        return copy;
    }

    private static Component targetName(boolean fluidOnly, DeepNullTier tier) {
        return new TranslatableComponent((fluidOnly ? ModContent.DAMP_NULLS : ModContent.DEEP_NULLS)[tier.id()].get().getDescriptionId());
    }
}

package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuProvider;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.Level;

import dev.deepdaddyttv.deepnullreforged.platform.Menus;
import javax.annotation.Nullable;
import java.util.List;

public class DeepNullItem extends Item {
    public static final String SELECTED_SLOT_TAG = "SelectedSlot";
    private final DeepNullTier tier;

    public DeepNullItem(DeepNullTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public DeepNullTier getTier() {
        return tier;
    }

    public DeepNullItemHandler createHandler(ItemStack stack) {
        return new DeepNullItemHandler(stack, tier);
    }

    public DeepNullEnergyStorage createEnergyStorage(ItemStack stack) {
        return new DeepNullEnergyStorage(stack, tier);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            InteractionResultHolder<ItemStack> bucket = tryUseStoredBucket(world, player, hand, stack);
            if (bucket != null) return bucket;
        }
        if (player.isSecondaryUseActive()) {
            DeepNullItemHandler handler = createHandler(stack);
            int selected = Math.max(0, Math.min(handler.getSlots() - 1,
                    stack.getOrCreateTag().getInt(SELECTED_SLOT_TAG)));
            ItemStack stored = handler.getStackInSlot(selected);
            // Stored buckets are only used through the Bucket Upgrade (main line).
            if (!stored.isEmpty() && !isStoredBucket(stored)) {
                ItemStack usable = stored.copy();
                usable.setCount(Math.min(stored.getCount(), stored.getMaxStackSize()));
                int before = usable.getCount();
                player.setItemInHand(hand, usable);
                InteractionResultHolder<ItemStack> delegated = usable.getItem().use(world, player, hand);
                ItemStack resultStack = delegated.getObject();
                player.setItemInHand(hand, stack);
                if (delegated.getResult().consumesAction()) {
                    if (ItemStack.isSame(usable, resultStack) && ItemStack.tagMatches(usable, resultStack)) {
                        int consumed = Math.max(0, before - resultStack.getCount());
                        if (consumed > 0) handler.extractItemIgnoreExtractionMode(selected, consumed, false);
                    } else {
                        handler.extractItemIgnoreExtractionMode(selected, 1, false);
                        ItemStack remainder = handler.insertMatching(resultStack, true);
                        if (!remainder.isEmpty() && !player.addItem(remainder)) player.drop(remainder, false);
                    }
                    return new InteractionResultHolder<ItemStack>(delegated.getResult(), stack);
                }
            }
        }
        if (!world.isClientSide && player instanceof ServerPlayer) openMenu((ServerPlayer) player, hand);
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
    }

    /**
     * Bucket Upgrade (main line): right-clicking with a bucket selected uses that bucket as if it were in the hand,
     * filling it from or emptying it into the world. The filled or emptied bucket goes back into the Null.
     * Null when the Null has no Bucket Upgrade or no bucket is selected.
     */
    @Nullable
    private InteractionResultHolder<ItemStack> tryUseStoredBucket(Level world, Player player, InteractionHand hand, ItemStack stack) {
        if (!DeepNullData.hasUpgrade(stack, DeepNullUpgradeType.FLUID.itemId())) return null;
        DeepNullItemHandler handler = createHandler(stack);
        int selected = Math.max(0, Math.min(handler.getSlots() - 1, stack.getOrCreateTag().getInt(SELECTED_SLOT_TAG)));
        ItemStack stored = handler.getStackInSlot(selected);
        if (stored.isEmpty() || !isStoredBucket(stored)) return null;

        ItemStack proxy = stored.copy();
        proxy.setCount(1);
        InteractionResultHolder<ItemStack> delegated;
        player.setItemInHand(hand, proxy);
        try {
            delegated = proxy.getItem().use(world, player, hand);
        } finally {
            player.setItemInHand(hand, stack);
        }
        if (!delegated.getResult().consumesAction()) return new InteractionResultHolder<ItemStack>(delegated.getResult(), stack);
        if (!world.isClientSide) {
            ItemStack result = delegated.getObject();
            boolean unchanged = ItemStack.isSame(proxy, result) && ItemStack.tagMatches(proxy, result) && result.getCount() == 1;
            if (!unchanged) {
                if (stored.getCount() <= 1) {
                    handler.setStackInSlot(selected, result.copy());
                } else {
                    handler.extractItemIgnoreExtractionMode(selected, 1, false);
                    ItemStack remainder = result.isEmpty() ? ItemStack.EMPTY : handler.insertMatching(result.copy(), true);
                    if (!remainder.isEmpty() && !player.addItem(remainder)) player.drop(remainder, false);
                }
            }
        }
        return new InteractionResultHolder<ItemStack>(delegated.getResult(), stack);
    }

    /** A vanilla or modded bucket, or another fluid container that is used by right-clicking (not drunk). */
    public static boolean isStoredBucket(ItemStack stored) {
        if (stored.getItem() instanceof net.minecraft.world.item.BucketItem) return true;
        if (stored.getUseAnimation() != net.minecraft.world.item.UseAnim.NONE) return false;
        ItemStack single = stored.copy();
        single.setCount(1);
        return net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.withInitial(single)
                .find(net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.ITEM) != null;
    }

    /** Opens the storage menu for the Null held in {@code hand}. */
    public void openMenu(ServerPlayer player, final InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() != this) return;
        Menus.open(player, new DeepNullMenuProvider(stack, hand, tier), buffer -> {
            buffer.writeByte(hand == InteractionHand.MAIN_HAND ? 0 : 1);
            buffer.writeByte(tier.id());
        });
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        // Shift+right-click moves items between the Null and the block's inventory (main line).
        if (player.isShiftKeyDown()) {
            InteractionResult transfer = dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.tryShiftTransfer(context);
            if (transfer != InteractionResult.PASS) return transfer;
        }
        if (player.isSecondaryUseActive()) return InteractionResult.PASS;

        ItemStack bag = context.getItemInHand();
        DeepNullItemHandler handler = createHandler(bag);
        int selected = Math.max(0, Math.min(handler.getSlots() - 1, bag.getOrCreateTag().getInt(SELECTED_SLOT_TAG)));
        ItemStack stored = handler.getStackInSlot(selected);
        if (stored.isEmpty()) return InteractionResult.PASS;
        // Placement keeps back both the slot's placement and extraction amounts (main line).
        int available = player.abilities.instabuild ? stored.getMaxStackSize()
                : Math.min(handler.getExtractableAmount(selected), handler.getPlaceableAmount(selected));
        if (available <= 0) return InteractionResult.PASS;

        ItemStack usable = stored.copy();
        usable.setCount(Math.min(available, Math.min(stored.getCount(), stored.getMaxStackSize())));
        int before = usable.getCount();
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        UseOnContext delegated = new UseOnContext(context.getLevel(), player, context.getHand(), usable, hit) { };
        InteractionResult result = usable.getItem().useOn(delegated);
        int consumed = Math.max(0, before - usable.getCount());
        if (result.consumesAction() && consumed > 0 && !context.getLevel().isClientSide) {
            handler.extractItem(selected, consumed, false);
        }
        return result;
    }

    @Override
    public net.minecraft.world.item.Rarity getRarity(ItemStack stack) {
        return tier.rarity();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier.creative() || stack.getOrCreateTag().getBoolean("EnderLinked");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level world, List<Component> tooltip, TooltipFlag flag) {
        // Main-line tooltip: slot count, per-slot capacity, installed upgrades and stored energy.
        tooltip.add(new TranslatableComponent("dn.number_of_slots.desc")
                .append(new TextComponent(": " + tier.slots()).withStyle(ChatFormatting.GRAY)));
        String capacity = tier.creative() ? new TranslatableComponent("dn.infinite.desc").getString() : Integer.toString(tier.itemCapacity());
        tooltip.add(new TextComponent(capacity + " ").append(new TranslatableComponent("dn.items_per_slot.desc")).withStyle(ChatFormatting.GRAY));
        appendInstalledUpgrades(stack, tooltip);
        if (dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(stack)) {
            dev.deepdaddyttv.deepnullreforged.platform.energy.IEnergyStorage energy = new DeepNullEnergyStorage(stack, tier);
            tooltip.add(new TranslatableComponent("dn.energy.desc").append(": ")
                    .append(new TextComponent(energy.getEnergyStored() + " / " + energy.getMaxEnergyStored() + " FE"))
                    .withStyle(ChatFormatting.GRAY));
        }
    }

    /** One "installed" line per upgrade, in main-line upgrade order. */
    public static void appendInstalledUpgrades(ItemStack stack, List<Component> tooltip) {
        for (String id : UPGRADE_ORDER) {
            if (DeepNullData.hasUpgrade(stack, id)) {
                tooltip.add(new TranslatableComponent("upgrade." + id + ".installed").withStyle(ChatFormatting.AQUA));
            }
        }
    }

    private static final String[] UPGRADE_ORDER = {
            "filter_upgrade", "fluid_upgrade", "energy_upgrade", "deep_energy_upgrade", "auto_feeding_upgrade",
            "auto_smelting_upgrade", "basic_compression_upgrade", "advanced_compression_upgrade",
            "stone_generator_upgrade", "obsidian_generator_upgrade", "sponge_upgrade", "gas_upgrade",
            "stoneworks_upgrade", "ender_upgrade"
    };
}

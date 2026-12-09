package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuProvider;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.items.CapabilityItemHandler;

import javax.annotation.Nonnull;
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

    public DeepNullEnergyStorage createEnergyStorage(ItemStack stack) {
        return new DeepNullEnergyStorage(stack, tier);
    }

    public DeepNullItemHandler createHandler(ItemStack stack) {
        return (DeepNullItemHandler) stack.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
                .orElseThrow(() -> new IllegalStateException("DeepNull item capability missing"));
    }

    @Override
    public ICapabilityProvider initCapabilities(final ItemStack stack, @Nullable CompoundNBT nbt) {
        final LazyOptional<DeepNullItemHandler> handler = LazyOptional.of(() -> new DeepNullItemHandler(stack, tier));
        final LazyOptional<DeepNullEnergyStorage> energy = LazyOptional.of(() -> new DeepNullEnergyStorage(stack, tier));
        return new ICapabilityProvider() {
            @Nonnull
            @Override
            public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
                if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) return handler.cast();
                if (capability == CapabilityEnergy.ENERGY) return energy.cast();
                return LazyOptional.empty();
            }
        };
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive()) {
            ActionResult<ItemStack> bucket = tryUseStoredBucket(world, player, hand, stack);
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
                ActionResult<ItemStack> delegated = usable.getItem().use(world, player, hand);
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
                    return new ActionResult<ItemStack>(delegated.getResult(), stack);
                }
            }
        }
        if (!world.isClientSide && player instanceof ServerPlayerEntity) openMenu((ServerPlayerEntity) player, hand);
        return ActionResult.sidedSuccess(stack, world.isClientSide);
    }

    /**
     * Bucket Upgrade (main line): right-clicking with a bucket selected uses that bucket as if it were in the hand,
     * filling it from or emptying it into the world. The filled or emptied bucket goes back into the Null.
     * Null when the Null has no Bucket Upgrade or no bucket is selected.
     */
    @Nullable
    private ActionResult<ItemStack> tryUseStoredBucket(World world, PlayerEntity player, Hand hand, ItemStack stack) {
        if (!DeepNullData.hasUpgrade(stack, DeepNullUpgradeType.FLUID.itemId())) return null;
        DeepNullItemHandler handler = createHandler(stack);
        int selected = Math.max(0, Math.min(handler.getSlots() - 1, stack.getOrCreateTag().getInt(SELECTED_SLOT_TAG)));
        ItemStack stored = handler.getStackInSlot(selected);
        if (stored.isEmpty() || !isStoredBucket(stored)) return null;

        ItemStack proxy = stored.copy();
        proxy.setCount(1);
        ActionResult<ItemStack> delegated;
        player.setItemInHand(hand, proxy);
        try {
            delegated = proxy.getItem().use(world, player, hand);
        } finally {
            player.setItemInHand(hand, stack);
        }
        if (!delegated.getResult().consumesAction()) return new ActionResult<ItemStack>(delegated.getResult(), stack);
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
        return new ActionResult<ItemStack>(delegated.getResult(), stack);
    }

    /** A vanilla or modded bucket, or another fluid container that is used by right-clicking (not drunk). */
    public static boolean isStoredBucket(ItemStack stored) {
        if (stored.getItem() instanceof net.minecraft.item.BucketItem) return true;
        if (stored.getUseAnimation() != net.minecraft.item.UseAction.NONE) return false;
        ItemStack single = stored.copy();
        single.setCount(1);
        return single.getCapability(net.minecraftforge.fluids.capability.CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).isPresent();
    }

    /** Opens the storage menu for the Null held in {@code hand}. */
    public void openMenu(ServerPlayerEntity player, final Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() != this) return;
        NetworkHooks.openGui(player, new DeepNullMenuProvider(stack, hand, tier), buffer -> {
            buffer.writeByte(hand == Hand.MAIN_HAND ? 0 : 1);
            buffer.writeByte(tier.id());
        });
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResultType.PASS;
        // Shift+right-click moves items between the Null and the block's inventory (main line).
        if (player.isShiftKeyDown()) {
            ActionResultType transfer = dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers.tryShiftTransfer(context);
            if (transfer != ActionResultType.PASS) return transfer;
        }
        if (player.isSecondaryUseActive()) return ActionResultType.PASS;

        ItemStack bag = context.getItemInHand();
        DeepNullItemHandler handler = createHandler(bag);
        int selected = Math.max(0, Math.min(handler.getSlots() - 1, bag.getOrCreateTag().getInt(SELECTED_SLOT_TAG)));
        ItemStack stored = handler.getStackInSlot(selected);
        if (stored.isEmpty()) return ActionResultType.PASS;
        // Placement keeps back both the slot's placement and extraction amounts (main line).
        int available = player.abilities.instabuild ? stored.getMaxStackSize()
                : Math.min(handler.getExtractableAmount(selected), handler.getPlaceableAmount(selected));
        if (available <= 0) return ActionResultType.PASS;

        ItemStack usable = stored.copy();
        usable.setCount(Math.min(available, Math.min(stored.getCount(), stored.getMaxStackSize())));
        int before = usable.getCount();
        net.minecraft.util.math.BlockRayTraceResult hit = new net.minecraft.util.math.BlockRayTraceResult(
                context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        ItemUseContext delegated = new ItemUseContext(context.getLevel(), player, context.getHand(), usable, hit);
        ActionResultType result = usable.getItem().useOn(delegated);
        int consumed = Math.max(0, before - usable.getCount());
        if (result.consumesAction() && consumed > 0 && !context.getLevel().isClientSide) {
            handler.extractItem(selected, consumed, false);
        }
        return result;
    }

    @Override
    public net.minecraft.item.Rarity getRarity(ItemStack stack) {
        return tier.rarity();
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return tier.creative() || stack.getOrCreateTag().getBoolean("EnderLinked");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable World world, List<ITextComponent> tooltip, ITooltipFlag flag) {
        // Main-line tooltip: slot count, per-slot capacity, installed upgrades and stored energy.
        tooltip.add(new TranslationTextComponent("dn.number_of_slots.desc")
                .append(new StringTextComponent(": " + tier.slots()).withStyle(TextFormatting.GRAY)));
        String capacity = tier.creative() ? new TranslationTextComponent("dn.infinite.desc").getString() : Integer.toString(tier.itemCapacity());
        tooltip.add(new StringTextComponent(capacity + " ").append(new TranslationTextComponent("dn.items_per_slot.desc")).withStyle(TextFormatting.GRAY));
        appendInstalledUpgrades(stack, tooltip);
        if (dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.hasEnergy(stack)) {
            net.minecraftforge.energy.IEnergyStorage energy = new DeepNullEnergyStorage(stack, tier);
            tooltip.add(new TranslationTextComponent("dn.energy.desc").append(": ")
                    .append(new StringTextComponent(energy.getEnergyStored() + " / " + energy.getMaxEnergyStored() + " FE"))
                    .withStyle(TextFormatting.GRAY));
        }
    }

    /** One "installed" line per upgrade, in main-line upgrade order. */
    public static void appendInstalledUpgrades(ItemStack stack, List<ITextComponent> tooltip) {
        for (String id : UPGRADE_ORDER) {
            if (DeepNullData.hasUpgrade(stack, id)) {
                tooltip.add(new TranslationTextComponent("upgrade." + id + ".installed").withStyle(TextFormatting.AQUA));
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

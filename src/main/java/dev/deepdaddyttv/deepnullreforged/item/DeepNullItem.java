package dev.deepdaddyttv.deepnullreforged.item;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.integration.ae2.Ae2TransferCompat;
import dev.deepdaddyttv.deepnullreforged.integration.refinedstorage.RefinedStorageTransferCompat;
import dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismTransferCompat;
import dev.deepdaddyttv.deepnullreforged.entity.DampNullBalloon;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenuOpener;
import dev.deepdaddyttv.deepnullreforged.registry.ModCapabilities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import dev.deepdaddyttv.deepnullreforged.compat.energy.IEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidActionResult;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidType;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.FluidUtil;
import dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.compat.items.IItemHandler;
import dev.deepdaddyttv.deepnullreforged.compat.fml.ModList;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.Consumer;
import java.util.function.Function;

public class DeepNullItem extends Item {
    private static final String DEEPNULL_TAG = "DeepNull";
    private static final String PROXY_USE_SLOT_TAG = "ProxyUseSlot";
    private static final String PROXY_USE_ANIM_TAG = "ProxyUseAnim";
    private static final String PROXY_USE_DURATION_TAG = "ProxyUseDuration";
    private final DeepNullTier tier;

    private record ProxyUseResult(InteractionResult result, ItemStack stackAfterUse) {
    }

    public DeepNullItem(DeepNullTier tier, Properties properties) {
        super(properties.stacksTo(1).rarity(tier.rarity()));
        this.tier = tier;
    }

    public DeepNullTier tier() {
        return tier;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                return InteractionResult.PASS;
            }
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                DeepNullMenuOpener.openHeldItem(serverPlayer, player.getInventory(), getInventorySlot(player, hand));
            }
            return successForSide(level.isClientSide());
        }

        DeepNullInventory inventory = new DeepNullInventory(tier, stack, level.registryAccess(), null);
        if (inventory.isFluidOnly()) {
            BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                InteractionResult spongeResult = tryUseSpongeAbsorption(level, player, stack, inventory, hitResult.getBlockPos());
                if (spongeResult != null) {
                    return spongeResult;
                }
                InteractionResult pickupResult = tryPickUpSourceFluid(level, player, stack, inventory, hitResult.getBlockPos(), hitResult.getDirection());
                if (pickupResult != null) {
                    return pickupResult;
                }
                return InteractionResult.PASS;
            }
            InteractionResult balloonResult = tryThrowBalloon(level, player, hand, inventory);
            return balloonResult == null ? InteractionResult.PASS : balloonResult;
        }
        InteractionResult bucketResult = tryUseStoredBucket(level, player, hand, stack, inventory);
        if (bucketResult != null) {
            return bucketResult;
        }
        InteractionResult consumableResult = tryUseStoredConsumable(level, player, hand, stack, inventory);
        if (consumableResult != null) {
            return consumableResult;
        }

        return InteractionResult.PASS;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        int proxySlot = getProxyUseSlot(stack);
        if (proxySlot < 0) {
            return super.finishUsingItem(stack, level, livingEntity);
        }

        clearProxyUseState(stack);
        DeepNullInventory inventory = new DeepNullInventory(tier, stack, level.registryAccess(), null);
        if (proxySlot >= inventory.getSlots()) {
            return stack;
        }

        ItemStack selectedStack = inventory.getStackInSlot(proxySlot);
        if (!supportsStoredConsumeUse(selectedStack, livingEntity)) {
            return stack;
        }

        ItemStack resultStack = selectedStack.copyWithCount(1).finishUsingItem(level, livingEntity);
        if (!level.isClientSide() && livingEntity instanceof Player player) {
            applyStoredUseResult(player, inventory, proxySlot, selectedStack, resultStack);
        }
        return stack;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        clearProxyUseState(stack);
        return super.releaseUsing(stack, level, livingEntity, timeCharged);
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        ItemUseAnimation proxyAnim = getProxyUseAnimation(stack);
        return proxyAnim == null ? super.getUseAnimation(stack) : proxyAnim;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        int proxyDuration = getProxyUseDuration(stack);
        return proxyDuration > 0 ? proxyDuration : super.getUseDuration(stack, entity);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        HolderLookup.Provider registries = context.getLevel().registryAccess();
        DeepNullInventory inventory = new DeepNullInventory(tier, context.getItemInHand(), registries, null);

        if (player.isShiftKeyDown() && !inventory.isTransferLocked()) {
            InteractionResult transferResult = tryShiftTransfer(context, inventory);
            if (transferResult != InteractionResult.PASS) {
                return transferResult;
            }
        }

        if (inventory.isFluidOnly()) {
            InteractionResult fluidResult = tryUseStoredFluid(context, inventory);
            return fluidResult == null ? InteractionResult.PASS : fluidResult;
        }
        InteractionResult bucketResult = tryUseStoredBucket(context, inventory);
        if (bucketResult != null) {
            return bucketResult;
        }
        InteractionResult consumableResult = tryUseStoredConsumable(
                context.getLevel(),
                player,
                context.getHand(),
                context.getItemInHand(),
                inventory
        );
        if (consumableResult != null) {
            return consumableResult;
        }
        InteractionResult proxiedUseOnResult = tryUseStoredStatefulItem(context, inventory);
        if (proxiedUseOnResult != null) {
            return proxiedUseOnResult;
        }

        int selectedSlot = inventory.getSelectedSlot();
        ItemStack selectedStack = inventory.getSelectedStack();

        if (selectedSlot < 0 || selectedStack.isEmpty()) {
            return InteractionResult.PASS;
        }

        int availableForUse = player.getAbilities().instabuild
                ? selectedStack.getMaxStackSize()
                : Math.min(inventory.getExtractableAmount(selectedSlot), inventory.getPlaceableAmount(selectedSlot));
        if (availableForUse <= 0) {
            return InteractionResult.PASS;
        }

        ItemStack workingCopy = selectedStack.copyWithCount(1);
        BlockHitResult hitResult = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        UseOnContext selectedContext = new UseOnContext(context.getLevel(), player, context.getHand(), workingCopy, hitResult);
        int before = workingCopy.getCount();
        InteractionResult result = workingCopy.useOn(selectedContext);
        if (!context.getLevel().isClientSide() && result.consumesAction() && selectedStack.getItem() instanceof net.minecraft.world.item.BlockItem) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.PLACE, selectedStack.copyWithCount(1));
        }
        if (context.getLevel().isClientSide() || player.getAbilities().instabuild || !result.consumesAction()) {
            return result;
        }
        int used = before - workingCopy.getCount();
        if (used > 0) {
            inventory.extractItem(selectedSlot, used, false);
        } else if (!ItemStack.isSameItemSameComponents(selectedStack, workingCopy)) {
            inventory.extractItem(selectedSlot, 1, false);
            if (!workingCopy.isEmpty()) {
                player.getInventory().placeItemBackInInventory(workingCopy, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
        return result;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        DeepNullInventory inventory = new DeepNullInventory(tier, stack, player.level().registryAccess(), null);
        if (inventory.isFluidOnly()) {
            return InteractionResult.PASS;
        }

        ItemStack selectedStack = inventory.getSelectedStack();
        if (!shouldProxyStoredInteraction(selectedStack)) {
            return InteractionResult.PASS;
        }

        InteractionResult result = proxyStoredItemUse(
                player.level(),
                player,
                usedHand,
                stack,
                inventory,
                proxyStack -> proxyStack.interactLivingEntity(player, interactionTarget, usedHand)
        );
        return result == null ? InteractionResult.PASS : result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> builder, TooltipFlag tooltipFlag) {
        DeepNullInventory inventory = new DeepNullInventory(tier, stack, context.registries(), null);
        builder.accept(Component.translatable("dn.number_of_slots.desc")
                .append(Component.literal(": " + tier.slotCount()).withStyle(ChatFormatting.GRAY)));
        String capacity = tier.creative() ? Component.translatable("dn.infinite.desc").getString() : Integer.toString(tier.perSlotCapacity());
        builder.accept(Component.literal(capacity + " ").append(Component.translatable("dn.items_per_slot.desc")).withStyle(ChatFormatting.GRAY));
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (inventory.hasUpgrade(type)) {
                builder.accept(Component.translatable("upgrade." + type.itemId() + ".installed").withStyle(ChatFormatting.AQUA));
            }
        }
        if (inventory.isEnderCutOff()) {
            builder.accept(Component.translatable("upgrade.ender_upgrade.not_shared").withStyle(ChatFormatting.GOLD));
        }
        if (inventory.supportsFiltering()) {
            builder.accept(inventory.getFilter().summary().copy().withStyle(ChatFormatting.GRAY));
        }
        if (inventory.hasEnergyUpgrade()) {
            builder.accept(Component.translatable("dn.energy.desc")
                    .append(": ")
                    .append(Component.literal(inventory.getEnergyStored() + " / " + inventory.getEnergyCapacity() + " FE"))
                    .withStyle(ChatFormatting.GRAY));
            builder.accept(Component.translatable("dn.charging.desc")
                    .append(": ")
                    .append(Component.translatable(inventory.isChargingEnabled() ? "dn.enabled.desc" : "dn.disabled.desc"))
                    .withStyle(ChatFormatting.GRAY));
        }
        if (DeepNullConfig.isGuideMeHintEnabled() && ModList.get().isLoaded("guideme")) {
            builder.accept(Component.translatable("dn.guideme_hint.desc").withStyle(ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.repairRemovedDefaults(stack);
        if (!(entity instanceof Player player)) {
            return;
        }
        int slotId = resolveTickSlot(player, stack);
        if (slotId >= 0 && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                && level.getGameTime() % 100L == Math.floorMod(slotId, 100)) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.auditCarried(serverPlayer, stack);
        }
        if (slotId < 0 || level.getGameTime() % 5L != Math.floorMod(slotId, 5)) {
            return;
        }

        if (!DeepNullInventory.peekHasAnyUpgrade(
                stack,
                DeepNullUpgradeType.AUTO_FEEDING,
                DeepNullUpgradeType.STONEWORKS,
                DeepNullUpgradeType.STONE_GENERATOR,
                DeepNullUpgradeType.OBSIDIAN_GENERATOR,
                DeepNullUpgradeType.ENERGY,
                DeepNullUpgradeType.DEEP_ENERGY,
                DeepNullUpgradeType.ENDER,
                DeepNullUpgradeType.UNLIMITED_WATER
        )) {
            return;
        }

        ItemStack beforeRefresh = stack.copy();
        DeepNullInventory inventory = new DeepNullInventory(tier, stack, level.registryAccess(), null);
        if (!ItemStack.isSameItemSameComponents(beforeRefresh, stack)) {
            player.getInventory().setChanged();
            if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
                serverPlayer.inventoryMenu.broadcastChanges();
                if (serverPlayer.containerMenu != serverPlayer.inventoryMenu) {
                    serverPlayer.containerMenu.broadcastChanges();
                }
            }
        }
        if (inventory.isAutoFeedingEnabled()) {
            autoFeedPlayer(player, inventory);
        }
        if (!inventory.isFluidOnly() && inventory.hasStoneworksUpgrade() && level.getGameTime() % 20L == Math.floorMod(slotId, 20)) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.runAs(player, () -> inventory.runStoneworksCycle(carriedStoneworksWater(player)));
        }
        if (inventory.isFluidOnly()) {
            if (level.getGameTime() % 20L == Math.floorMod(slotId, 20)) {
                inventory.tickUnlimitedFill();
            }
            if (inventory.hasStoneGeneratorUpgrade() && level.getGameTime() % 20L == Math.floorMod(slotId, 20)) {
                runDampNullGenerator(player, inventory, inventory.getStoneGeneratorOutput(inventory.getStoneGenerationRate()), false);
            }
            if (inventory.hasObsidianGeneratorUpgrade() && level.getGameTime() % 100L == Math.floorMod(slotId, 100)) {
                runDampNullGenerator(player, inventory, inventory.getObsidianGeneratorOutput(), true);
            }
        }
        if (inventory.isChargingEnabled() && inventory.getEnergyStored() > 0) {
            chargeInventorySection(player.getInventory(), stack, inventory, inventory.getEnergyTransferRate());
        }
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        CompoundTag deepNullTag = getDeepNullTag(stack);
        return deepNullTag != null && deepNullTag.getBooleanOr("Charging", false);
    }

    public static int getInventorySlot(Player player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? player.getInventory().getSelectedSlot() : 40;
    }

    private static int resolveTickSlot(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i) == stack) {
                return i;
            }
        }
        return -1;
    }

    private InteractionResult tryUseStoredBucket(UseOnContext context, DeepNullInventory inventory) {
        Player player = context.getPlayer();
        if (player == null) {
            return null;
        }

        ItemStack selectedStack = inventory.getSelectedStack();
        if (!canUseStoredBucket(inventory, selectedStack)) {
            return null;
        }

        return proxyStoredItemUse(
                context.getLevel(),
                player,
                context.getHand(),
                context.getItemInHand(),
                inventory,
                proxyStack -> {
                    BlockHitResult hitResult = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
                    InteractionResult useOnResult = proxyStack.useOn(new UseOnContext(context.getLevel(), player, context.getHand(), proxyStack, hitResult));
                    return useOnResult != InteractionResult.PASS ? useOnResult : proxyStack.use(context.getLevel(), player, context.getHand());
                }
        );
    }

    private InteractionResult tryUseStoredBucket(
            Level level,
            Player player,
            InteractionHand hand,
            ItemStack deepNullStack,
            DeepNullInventory inventory
    ) {
        if (!canUseStoredBucket(inventory, inventory.getSelectedStack())) {
            return null;
        }
        return proxyStoredItemUse(level, player, hand, deepNullStack, inventory, proxyStack -> proxyStack.use(level, player, hand));
    }

    private static boolean canUseStoredBucket(DeepNullInventory inventory, ItemStack selectedStack) {
        if (!inventory.hasFluidUpgrade() || selectedStack.isEmpty()) {
            return false;
        }
        if (selectedStack.getItem() instanceof BucketItem || selectedStack.is(Items.BUCKET)) {
            return true;
        }
        return FluidUtil.getFluidHandler(selectedStack.copyWithCount(1)).isPresent();
    }

    /** Water for Stoneworks clay, drawn from a carried water DampNull. */
    private static DeepNullInventory.StoneworksWater carriedStoneworksWater(Player player) {
        return new DeepNullInventory.StoneworksWater() {
            @Override
            public boolean has(int amount) {
                return carriedWaterDampNull(player, amount) != null;
            }

            @Override
            public void use(int amount) {
                DeepNullInventory damp = carriedWaterDampNull(player, amount);
                if (damp != null) {
                    damp.drainFluid(new FluidStack(Fluids.WATER, amount), false);
                    player.getInventory().setChanged();
                }
            }
        };
    }

    private static @Nullable DeepNullInventory carriedWaterDampNull(Player player, int amount) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack candidate = inventory.getItem(slot);
            if (candidate.isEmpty() || !(candidate.getItem() instanceof DampNullItem dampNullItem)) {
                continue;
            }
            DeepNullInventory dampInventory = new DeepNullInventory(dampNullItem.tier(), candidate, player.level().registryAccess(), null);
            if (dampInventory.containsFluidAmountAtLeast(Fluids.WATER, amount)) {
                return dampInventory;
            }
        }
        return null;
    }

    private static InteractionResult tryUseStoredConsumable(
            Level level,
            Player player,
            InteractionHand hand,
            ItemStack deepNullStack,
            DeepNullInventory inventory
    ) {
        int selectedSlot = inventory.getSelectedSlot();
        ItemStack selectedStack = inventory.getSelectedStack();
        if (selectedSlot < 0 || !supportsStoredConsumeUse(selectedStack, player)) {
            clearProxyUseState(deepNullStack);
            return null;
        }

        FoodProperties foodProperties = selectedStack.get(DataComponents.FOOD);
        if (foodProperties != null && !player.canEat(foodProperties.canAlwaysEat())) {
            clearProxyUseState(deepNullStack);
            return InteractionResult.FAIL;
        }

        setProxyUseState(deepNullStack, selectedSlot, selectedStack.getUseAnimation(), selectedStack.getUseDuration(player));
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult tryUseStoredStatefulItem(UseOnContext context, DeepNullInventory inventory) {
        Player player = context.getPlayer();
        if (player == null || !shouldProxyStoredInteraction(inventory.getSelectedStack())) {
            return null;
        }

        return proxyStoredItemUse(
                context.getLevel(),
                player,
                context.getHand(),
                context.getItemInHand(),
                inventory,
                proxyStack -> {
                    BlockHitResult hitResult = new BlockHitResult(
                            context.getClickLocation(),
                            context.getClickedFace(),
                            context.getClickedPos(),
                            context.isInside()
                    );
                    return proxyStack.useOn(new UseOnContext(context.getLevel(), player, context.getHand(), proxyStack, hitResult));
                }
        );
    }

    private static boolean shouldProxyStoredInteraction(ItemStack selectedStack) {
        return !selectedStack.isEmpty()
                && !(selectedStack.getItem() instanceof BlockItem)
                && !(selectedStack.getItem() instanceof BucketItem)
                && !supportsStoredConsumeUse(selectedStack, null);
    }

    private static boolean supportsStoredConsumeUse(ItemStack selectedStack, LivingEntity entity) {
        if (selectedStack.isEmpty()) {
            return false;
        }
        ItemUseAnimation useAnim = selectedStack.getUseAnimation();
        if (useAnim != ItemUseAnimation.EAT && useAnim != ItemUseAnimation.DRINK) {
            return false;
        }
        return entity == null || selectedStack.getUseDuration(entity) > 0;
    }

    private static InteractionResult proxyStoredItemUse(
            Level level,
            Player player,
            InteractionHand hand,
            ItemStack deepNullStack,
            DeepNullInventory inventory,
            Function<ItemStack, InteractionResult> action
    ) {
        int selectedSlot = inventory.getSelectedSlot();
        ItemStack selectedStack = inventory.getSelectedStack();
        if (selectedSlot < 0 || selectedStack.isEmpty()) {
            return null;
        }

        ItemStack originalHandStack = player.getItemInHand(hand);
        ItemStack proxyStack = selectedStack.copyWithCount(1);
        player.setItemInHand(hand, proxyStack);

        ProxyUseResult result;
        try {
            InteractionResult actionResult = action.apply(proxyStack);
            result = new ProxyUseResult(actionResult, resolveProxyResultStack(player.getItemInHand(hand), actionResult));
        } finally {
            player.setItemInHand(hand, originalHandStack);
        }

        if (result == null) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide() && result.result() != InteractionResult.PASS) {
            applyStoredUseResult(player, inventory, selectedSlot, selectedStack, result.stackAfterUse());
        }

        return result.result();
    }

    private static ItemStack resolveProxyResultStack(ItemStack currentHandStack, InteractionResult result) {
        if (result instanceof InteractionResult.Success success && success.heldItemTransformedTo() != null) {
            return success.heldItemTransformedTo().copy();
        }
        return currentHandStack.copy();
    }

    private static void applyStoredUseResult(
            Player player,
            DeepNullInventory inventory,
            int selectedSlot,
            ItemStack originalSelected,
            ItemStack resultStack
    ) {
        ItemStack originalSingle = originalSelected.copyWithCount(1);
        if (ItemStack.isSameItemSameComponents(originalSingle, resultStack)
                && resultStack.getCount() == originalSingle.getCount()) {
            return;
        }

        if (originalSelected.getCount() <= 1) {
            inventory.setStackInSlot(selectedSlot, resultStack);
            return;
        }

        inventory.consumeStoredItem(selectedSlot, 1);
        if (!resultStack.isEmpty()) {
            ItemStack remainder = inventory.insertIntoFirstAvailableSlot(resultStack, false);
            if (!remainder.isEmpty()) {
                player.getInventory().placeItemBackInInventory(remainder, net.minecraft.util.Prediction.SERVER_ONLY);
            }
        }
    }

    private static void setProxyUseState(ItemStack deepNullStack, int selectedSlot, ItemUseAnimation useAnim, int useDuration) {
        CompoundTag root = deepNullStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag deepNullTag = copyDeepNullTag(root);
        deepNullTag.putInt(PROXY_USE_SLOT_TAG, selectedSlot);
        deepNullTag.putInt(PROXY_USE_ANIM_TAG, useAnim.ordinal());
        deepNullTag.putInt(PROXY_USE_DURATION_TAG, useDuration);
        root.put(DEEPNULL_TAG, deepNullTag);
        deepNullStack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static void clearProxyUseState(ItemStack deepNullStack) {
        CompoundTag root = deepNullStack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        CompoundTag existingTag = getDeepNullTag(root);
        if (existingTag == null) {
            return;
        }
        CompoundTag deepNullTag = existingTag.copy();
        if (!deepNullTag.contains(PROXY_USE_SLOT_TAG) && !deepNullTag.contains(PROXY_USE_ANIM_TAG) && !deepNullTag.contains(PROXY_USE_DURATION_TAG)) {
            return;
        }
        deepNullTag.remove(PROXY_USE_SLOT_TAG);
        deepNullTag.remove(PROXY_USE_ANIM_TAG);
        deepNullTag.remove(PROXY_USE_DURATION_TAG);
        root.put(DEEPNULL_TAG, deepNullTag);
        deepNullStack.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
    }

    private static int getProxyUseSlot(ItemStack deepNullStack) {
        CompoundTag deepNullTag = getDeepNullTag(deepNullStack);
        return deepNullTag == null ? -1 : deepNullTag.getIntOr(PROXY_USE_SLOT_TAG, -1);
    }

    private static int getProxyUseDuration(ItemStack deepNullStack) {
        CompoundTag deepNullTag = getDeepNullTag(deepNullStack);
        return deepNullTag == null ? -1 : deepNullTag.getIntOr(PROXY_USE_DURATION_TAG, -1);
    }

    private static ItemUseAnimation getProxyUseAnimation(ItemStack deepNullStack) {
        CompoundTag deepNullTag = getDeepNullTag(deepNullStack);
        if (deepNullTag == null || !deepNullTag.contains(PROXY_USE_ANIM_TAG)) {
            return null;
        }
        int ordinal = deepNullTag.getIntOr(PROXY_USE_ANIM_TAG, -1);
        ItemUseAnimation[] values = ItemUseAnimation.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }

    private static InteractionResult successForSide(boolean clientSide) {
        return clientSide ? InteractionResult.SUCCESS : InteractionResult.SUCCESS_SERVER;
    }

    private static int chargeInventorySection(Inventory playerInventory, ItemStack deepNullStack, DeepNullInventory inventory, int remainingTransfer) {
        for (int slot = 0; slot < playerInventory.getContainerSize(); slot++) {
            if (remainingTransfer <= 0 || inventory.getEnergyStored() <= 0) {
                break;
            }
            ItemStack candidate = playerInventory.getItem(slot);
            if (candidate.isEmpty() || candidate == deepNullStack) {
                continue;
            }

            var itemSlot = net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage.of(playerInventory, null).getSlot(slot);
            var itemContext = net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext.ofPlayerSlot(playerInventory.player, itemSlot);
            IEnergyStorage energyStorage = ModCapabilities.getEnergyStorage(candidate, itemContext);
            if (energyStorage == null || !energyStorage.canReceive()) {
                continue;
            }

            int available = Math.min(remainingTransfer, inventory.getEnergyStored());
            int accepted = energyStorage.receiveEnergy(available, true);
            if (accepted <= 0) {
                continue;
            }

            int extracted = inventory.extractEnergy(Math.min(accepted, available), false);
            if (extracted <= 0) {
                break;
            }

            int received = energyStorage.receiveEnergy(extracted, false);
            if (received < extracted) {
                inventory.receiveEnergy(extracted - received, false);
            }
            remainingTransfer -= received;
        }
        return remainingTransfer;
    }

    private static void autoFeedPlayer(Player player, DeepNullInventory inventory) {
        if (!player.getFoodData().needsFood()) {
            return;
        }

        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack candidate = inventory.getStackInSlot(slot);
            FoodProperties foodProperties = candidate.get(DataComponents.FOOD);
            if (foodProperties == null || !player.canEat(foodProperties.canAlwaysEat())) {
                continue;
            }

            ItemStack resultStack = candidate.copyWithCount(1).finishUsingItem(player.level(), player);
            applyStoredUseResult(player, inventory, slot, candidate, resultStack);
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.AUTO_FEED, candidate.copyWithCount(1));
            return;
        }
    }

    private static void runDampNullGenerator(Player player, DeepNullInventory inventory, ItemStack generated, boolean consumesFluids) {
        if (generated.isEmpty()) {
            return;
        }
        if (consumesFluids ? !inventory.hasObsidianGenerationRequirements() : !inventory.hasStoneGenerationRequirements()) {
            return;
        }

        DeepNullInventory matchingTarget = findGeneratorTarget(player, generated, true);
        if (matchingTarget == null) {
            matchingTarget = findGeneratorTarget(player, generated, false);
        }
        if (matchingTarget == null) {
            return;
        }

        if (consumesFluids && !inventory.consumeObsidianGeneratorInputs()) {
            return;
        }
        matchingTarget.insertAutomationOutput(generated, false);
    }

    private static DeepNullInventory findGeneratorTarget(Player player, ItemStack generated, boolean preferExistingMatch) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack candidateStack = player.getInventory().getItem(slot);
            if (!(candidateStack.getItem() instanceof DeepNullItem deepNullItem) || candidateStack.getItem() instanceof DampNullItem) {
                continue;
            }

            DeepNullInventory targetInventory = new DeepNullInventory(deepNullItem.tier(), candidateStack, player.level().registryAccess(), null);
            boolean matchesPreference = preferExistingMatch
                    ? targetInventory.containsGeneratorSeedStack(generated)
                    : !targetInventory.containsGeneratorSeedStack(generated) && targetInventory.allowsGeneratedOutput(generated);
            if (!matchesPreference) {
                continue;
            }

            if (targetInventory.insertAutomationOutput(generated.copy(), true).getCount() < generated.getCount()) {
                return targetInventory;
            }
        }
        return null;
    }

    private static void fireNetworkTransfer(UseOnContext context, InteractionResult result) {
        if (!context.getLevel().isClientSide() && result.consumesAction()) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(context.getPlayer(), dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.NETWORK_TRANSFER);
        }
    }

    private static InteractionResult tryShiftTransfer(UseOnContext context, DeepNullInventory inventory) {
        return inventory.isFluidOnly()
                ? tryShiftFluidTransfer(context, inventory)
                : tryShiftItemTransfer(context, inventory);
    }

    private static InteractionResult tryShiftItemTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (ModList.get().isLoaded("ae2")) {
            InteractionResult ae2Result = Ae2TransferCompat.tryShiftItemTransfer(context, inventory);
            if (ae2Result != null) {
                fireNetworkTransfer(context, ae2Result);
                return ae2Result;
            }
        }
        if (ModList.get().isLoaded("refinedstorage")) {
            InteractionResult refinedStorageResult = RefinedStorageTransferCompat.tryShiftItemTransfer(context, inventory);
            if (refinedStorageResult != null) {
                fireNetworkTransfer(context, refinedStorageResult);
                return refinedStorageResult;
            }
        }

        // AE2 and Refined Storage blocks only take part through their terminals, grids, ME Chest and interfaces
        // (handled above). Any other block of theirs is treated like a plain block, so the Null places as usual.
        if (isStorageNetworkBlock(context)) {
            return InteractionResult.PASS;
        }

        IItemHandler target = getBlockItemHandler(context);
        if (target == null) {
            return InteractionResult.PASS;
        }

        if (context.getLevel().isClientSide()) {
            return successForSide(true);
        }

        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = inventory.transferItemsToTarget(target);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = inventory.transferItemsFromTargetMatching(target);
        }
        return moved ? successForSide(false) : InteractionResult.FAIL;
    }

    private static InteractionResult tryShiftFluidTransfer(UseOnContext context, DeepNullInventory inventory) {
        if (ModList.get().isLoaded("mekanism")) {
            InteractionResult chemicalResult = MekanismTransferCompat.tryShiftChemicalTransfer(context, inventory);
            if (chemicalResult == successForSide(context.getLevel().isClientSide())) {
                return chemicalResult;
            }
            if (chemicalResult == InteractionResult.FAIL && (inventory.hasAnyChemical() || !inventory.hasAnyFluid())) {
                return chemicalResult;
            }
        }

        if (ModList.get().isLoaded("ae2")) {
            InteractionResult ae2Result = Ae2TransferCompat.tryShiftFluidTransfer(context, inventory);
            if (ae2Result != null) {
                fireNetworkTransfer(context, ae2Result);
                return ae2Result;
            }
        }
        if (ModList.get().isLoaded("refinedstorage")) {
            InteractionResult refinedStorageResult = RefinedStorageTransferCompat.tryShiftFluidTransfer(context, inventory);
            if (refinedStorageResult != null) {
                fireNetworkTransfer(context, refinedStorageResult);
                return refinedStorageResult;
            }
        }

        // AE2 and Refined Storage blocks only take part through their terminals, grids, ME Chest and interfaces
        // (handled above). Any other block of theirs is treated like a plain block, so the Null places as usual.
        if (isStorageNetworkBlock(context)) {
            return InteractionResult.PASS;
        }

        IFluidHandler target = getBlockFluidHandler(context);
        if (target == null) {
            return InteractionResult.PASS;
        }

        if (context.getLevel().isClientSide()) {
            return successForSide(true);
        }

        boolean moved = false;
        if (inventory.getTransferDirectionMode().allowsInsert()) {
            moved = inventory.transferFluidsToTarget(target);
        }
        if (!moved && inventory.getTransferDirectionMode().allowsExtract()) {
            moved = inventory.transferFluidsFromTargetMatching(target);
        }
        return moved ? successForSide(false) : InteractionResult.FAIL;
    }

    private static boolean isStorageNetworkBlock(UseOnContext context) {
        String namespace = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getKey(context.getLevel().getBlockState(context.getClickedPos()).getBlock())
                .getNamespace();
        return namespace.equals("ae2") || namespace.equals("refinedstorage");
    }

    private static IItemHandler getBlockItemHandler(UseOnContext context) {
        IItemHandler target = ModCapabilities.getBlockItemHandler(context.getLevel(), context.getClickedPos(), context.getClickedFace());
        if (target == null) {
            target = ModCapabilities.getBlockItemHandler(context.getLevel(), context.getClickedPos(), null);
        }
        return target;
    }

    private static IFluidHandler getBlockFluidHandler(UseOnContext context) {
        IFluidHandler target = ModCapabilities.getBlockFluidHandler(context.getLevel(), context.getClickedPos(), context.getClickedFace());
        if (target == null) {
            target = ModCapabilities.getBlockFluidHandler(context.getLevel(), context.getClickedPos(), null);
        }
        if (target == null) {
            target = FluidUtil.getFluidHandler(context.getLevel(), context.getClickedPos(), context.getClickedFace()).orElse(null);
        }
        if (target == null) {
            target = FluidUtil.getFluidHandler(context.getLevel(), context.getClickedPos(), null).orElse(null);
        }
        return target;
    }

    private static @org.jetbrains.annotations.Nullable CompoundTag getDeepNullTag(ItemStack stack) {
        return getDeepNullTag(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag());
    }

    private static @org.jetbrains.annotations.Nullable CompoundTag getDeepNullTag(CompoundTag root) {
        return root.contains(DEEPNULL_TAG) ? root.getCompoundOrEmpty(DEEPNULL_TAG) : null;
    }

    private static CompoundTag copyDeepNullTag(CompoundTag root) {
        CompoundTag deepNullTag = getDeepNullTag(root);
        return deepNullTag == null ? new CompoundTag() : deepNullTag.copy();
    }
    private static InteractionResult tryUseStoredFluid(UseOnContext context, DeepNullInventory inventory) {
        if (!inventory.supportsFluidStorage()) {
            return null;
        }

        Level level = context.getLevel();
        Player player = context.getPlayer();
        InteractionResult spongeResult = tryUseSpongeAbsorption(level, player, context.getItemInHand(), inventory, context.getClickedPos());
        if (spongeResult != null) {
            return spongeResult;
        }
        BlockHitResult sourceHit = player == null ? null : getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (sourceHit != null && sourceHit.getType() == HitResult.Type.BLOCK) {
            BlockPos sourcePos = sourceHit.getBlockPos();
            FluidState sourceFluid = level.getFluidState(sourcePos);
            if (!sourceFluid.isEmpty() && sourceFluid.isSource()) {
                InteractionResult pickupResult = tryPickUpSourceFluid(level, player, context.getItemInHand(), inventory, sourcePos, sourceHit.getDirection());
                return pickupResult == null ? InteractionResult.FAIL : pickupResult;
            }
        }

        BlockPos clickedPos = context.getClickedPos();
        Direction side = context.getClickedFace();
        FluidState clickedFluid = level.getFluidState(clickedPos);
        if (!clickedFluid.isEmpty() && clickedFluid.isSource()) {
            InteractionResult pickupResult = tryPickUpSourceFluid(level, player, context.getItemInHand(), inventory, clickedPos, side);
            return pickupResult == null ? InteractionResult.FAIL : pickupResult;
        }

        int selectedSlot = inventory.getSelectedSlot();
        if (selectedSlot < 0 || selectedSlot >= inventory.getFluidSlotCount()) {
            return null;
        }
        FluidStack selectedFluid = inventory.getFluidInSlot(selectedSlot);
        if (selectedFluid.isEmpty()) {
            return null;
        }

        DeepNullFluidHandler sourceHandler = new DeepNullFluidHandler(inventory, context.getItemInHand(), selectedSlot);
        FluidStack placeAmount = selectedFluid.copyWithAmount(Math.min(selectedFluid.getAmount(), FluidType.BUCKET_VOLUME));
        BlockPos targetPos = bucketTarget(level, player, clickedPos, side, placeAmount.getFluid());
        if (FluidUtil.tryPlaceFluid(player, level, context.getHand(), targetPos, sourceHandler, placeAmount)) {
            return successForSide(level.isClientSide());
        }

        return null;
    }

    /**
     * Where a vanilla bucket would put this fluid: into the clicked block only when it can hold the fluid (a
     * waterloggable block), otherwise on the clicked face. Trying the clicked block first replaced any block that
     * counts as replaceable, such as tall grass, snow layers or modded fluid blocks, instead of placing next to it.
     */
    public static BlockPos bucketTarget(Level level, @org.jetbrains.annotations.Nullable Player player, BlockPos clickedPos, Direction side, net.minecraft.world.level.material.Fluid fluid) {
        BlockState clickedState = level.getBlockState(clickedPos);
        boolean fillsClickedBlock = clickedState.getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer container
                && container.canPlaceLiquid(player, level, clickedPos, clickedState, fluid);
        return fillsClickedBlock ? clickedPos : clickedPos.relative(side);
    }

    /** Aiming past reach throws a bucket of the selected tank. Anything within reach still places and picks up as usual. */
    private static @org.jetbrains.annotations.Nullable InteractionResult tryThrowBalloon(Level level, Player player, InteractionHand hand, DeepNullInventory inventory) {
        int tank = inventory.getSelectedSlot();
        if (!inventory.canThrowBalloons() || tank < 0 || tank >= inventory.getFluidSlotCount()) {
            return null;
        }
        FluidStack fluid = inventory.getFluidInSlot(tank);
        if (fluid.getAmount() < FluidType.BUCKET_VOLUME) {
            return null;
        }
        if (!level.isClientSide()) {
            DampNullBalloon balloon = new DampNullBalloon(level, player, getInventorySlot(player, hand), tank, fluid);
            balloon.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
            level.addFreshEntity(balloon);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), net.minecraft.sounds.SoundEvents.SNOWBALL_THROW,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
        }
        return successForSide(level.isClientSide());
    }

    private static InteractionResult tryPickUpSourceFluid(
            Level level,
            Player player,
            ItemStack deepNullStack,
            DeepNullInventory inventory,
            BlockPos clickedPos,
            Direction side
    ) {
        SourceAbsorbPlan plan = previewSourceAbsorption(level, player, inventory, clickedPos, side);
        if (plan == null) {
            return null;
        }

        if (level.isClientSide()) {
            // Leave the client's copy alone: the server's result syncs back. Writing a predicted state here gave
            // the client a stack with no fluid, and a creative client can send its copy back over the server's
            // (the creative inventory is client-trusted), which dropped the picked-up water.
            return successForSide(true);
        }

        return executeSourceAbsorption(level, player, deepNullStack, inventory, clickedPos, side, plan)
                ? successForSide(false)
                : InteractionResult.FAIL;
    }

    private static InteractionResult tryUseSpongeAbsorption(
            Level level,
            Player player,
            ItemStack deepNullStack,
            DeepNullInventory inventory,
            BlockPos anchorPos
    ) {
        if (player == null || anchorPos == null || !inventory.isSpongeEnabled()) {
            return null;
        }

        List<BlockPos> sourceBlocks = findVisibleSourceBlocks(level, player, inventory.tier(), anchorPos);
        if (sourceBlocks.isEmpty()) {
            return null;
        }

        int absorbed = 0;
        DeepNullInventory simulatedInventory = level.isClientSide()
                ? new DeepNullInventory(inventory.tier(), deepNullStack.copy(), level.registryAccess(), null)
                : inventory;

        for (BlockPos sourcePos : sourceBlocks) {
            SourceAbsorbPlan plan = previewSourceAbsorption(level, player, simulatedInventory, sourcePos, Direction.UP);
            if (plan == null) {
                continue;
            }

            boolean success = level.isClientSide()
                    ? reserveSourceAbsorption(simulatedInventory, plan)
                    : executeSourceAbsorption(level, player, deepNullStack, inventory, sourcePos, Direction.UP, plan);
            if (!success) {
                continue;
            }

            absorbed++;
        }

        if (absorbed <= 0) {
            return null;
        }

        // The client's copy is left alone; the server's result syncs back (see tryPickUpSourceFluid).
        return successForSide(level.isClientSide());
    }

    private static List<BlockPos> findVisibleSourceBlocks(Level level, Player player, DeepNullTier tier, BlockPos anchorPos) {
        int horizontalSize = Math.max(1, tier.spongeRangeWidth());
        int verticalSize = Math.max(1, tier.spongeRangeHeight());
        int minX = anchorPos.getX() - (horizontalSize / 2);
        int minY = anchorPos.getY() - (verticalSize / 2);
        int minZ = anchorPos.getZ() - (horizontalSize / 2);
        int maxX = minX + horizontalSize - 1;
        int maxY = minY + verticalSize - 1;
        int maxZ = minZ + horizontalSize - 1;
        Vec3 eyePosition = player.getEyePosition();
        List<BlockPos> visibleSources = new ArrayList<>();

        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos candidate = new BlockPos(x, y, z);
                    FluidState fluidState = level.getFluidState(candidate);
                    if (fluidState.isEmpty() || !fluidState.isSource()) {
                        continue;
                    }
                    if (!hasLineOfSightToSource(level, player, eyePosition, candidate)) {
                        continue;
                    }
                    visibleSources.add(candidate);
                }
            }
        }

        visibleSources.sort(Comparator.comparingDouble(pos -> squaredDistanceToCenter(eyePosition, pos)));
        return visibleSources;
    }

    private static boolean hasLineOfSightToSource(Level level, Player player, Vec3 eyePosition, BlockPos sourcePos) {
        BlockHitResult result = level.clip(new ClipContext(eyePosition, Vec3.atCenterOf(sourcePos), Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return result.getType() == HitResult.Type.MISS
                || result.getType() == HitResult.Type.BLOCK && result.getBlockPos().equals(sourcePos);
    }

    private static double squaredDistanceToCenter(Vec3 origin, BlockPos pos) {
        double dx = origin.x - (pos.getX() + 0.5D);
        double dy = origin.y - (pos.getY() + 0.5D);
        double dz = origin.z - (pos.getZ() + 0.5D);
        return dx * dx + dy * dy + dz * dz;
    }

    private static @org.jetbrains.annotations.Nullable SourceAbsorbPlan previewSourceAbsorption(
            Level level,
            Player player,
            DeepNullInventory inventory,
            BlockPos clickedPos,
            Direction side
    ) {
        IFluidHandler targetHandler = getSourceFluidHandler(level, player, clickedPos, side);
        if (targetHandler == null) {
            return null;
        }

        FluidStack available = targetHandler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) {
            available = firstFluid(targetHandler);
        }
        if (available.isEmpty()) {
            return null;
        }

        int transferAmount = Math.min(FluidType.BUCKET_VOLUME, available.getAmount());
        FluidStack transferStack = available.copyWithAmount(transferAmount);
        if (inventory.discardsFluid(available)) {
            return new SourceAbsorbPlan(inventory.getSelectedSlot(), transferStack, true);
        }
        // What the filter blocks stays in the world, even when a full tank would otherwise void it.
        if (!inventory.passesFilter(available)) {
            return null;
        }
        int targetSlot = inventory.findFluidInsertSlot(available);
        if (targetSlot >= 0) {
            DeepNullFluidHandler internalHandler = new DeepNullFluidHandler(inventory, ItemStack.EMPTY, targetSlot);
            int accepted = internalHandler.fill(transferStack, IFluidHandler.FluidAction.SIMULATE);
            if (accepted >= transferAmount) {
                return new SourceAbsorbPlan(targetSlot, transferStack, false);
            }
        }

        // A tank already holding this fluid that can't take a whole bucket (it is full, or nearly full)
        // tops up and voids the rest when voiding is on. findFluidInsertSlot skips full tanks, so a
        // DampNull with every tank full used to refuse fluids it already holds.
        if (DeepNullConfig.voidFullFluidsOnSponge()) {
            int voidSlot = findMatchingFluidSlot(inventory, transferStack, targetSlot);
            if (voidSlot >= 0) {
                return new SourceAbsorbPlan(voidSlot, transferStack, true);
            }
        }

        return null;
    }

    private static int findMatchingFluidSlot(DeepNullInventory inventory, FluidStack fluid, int preferredSlot) {
        if (preferredSlot >= 0 && FluidStack.isSameFluidSameComponents(inventory.getFluidInSlot(preferredSlot), fluid)) {
            return preferredSlot;
        }
        int selected = inventory.getSelectedSlot();
        if (selected >= 0 && selected < inventory.getFluidSlotCount()
                && FluidStack.isSameFluidSameComponents(inventory.getFluidInSlot(selected), fluid)) {
            return selected;
        }
        for (int slot = 0; slot < inventory.getFluidSlotCount(); slot++) {
            if (FluidStack.isSameFluidSameComponents(inventory.getFluidInSlot(slot), fluid)) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean reserveSourceAbsorption(DeepNullInventory inventory, SourceAbsorbPlan plan) {
        if (plan.voidExcess()) {
            inventory.setSelectedSlot(plan.targetSlot());
            return true;
        }
        int inserted = inventory.fillFluid(plan.targetSlot(), plan.fluid(), false);
        if (inserted < plan.fluid().getAmount()) {
            return false;
        }
        inventory.setSelectedSlot(plan.targetSlot());
        return true;
    }

    private static boolean executeSourceAbsorption(
            Level level,
            Player player,
            ItemStack deepNullStack,
            DeepNullInventory inventory,
            BlockPos clickedPos,
            Direction side,
            SourceAbsorbPlan plan
    ) {
        BlockState original = level.getBlockState(clickedPos);
        // Pick up world sources ourselves. NeoForge's bucket pickup wrapper removes the block first and then
        // returns nothing when the bucket it got back isn't a BucketItem or holds another fluid, which deleted
        // the source. Here a failed pickup or a refused insert puts the block back.
        if (original.getBlock() instanceof net.minecraft.world.level.block.BucketPickup bucketPickup
                && level.getFluidState(clickedPos).isSource()) {
            ItemStack picked = bucketPickup.pickupBlock(player, level, clickedPos, original);
            FluidStack pickedUp = fluidInPickedUpItem(picked);
            return storeOrRestorePickedUpSource(level, clickedPos, original, pickedUp, inventory, deepNullStack, plan);
        }

        IFluidHandler targetHandler = getSourceFluidHandler(level, player, clickedPos, side);
        if (targetHandler == null) {
            return false;
        }
        FluidStack drained = targetHandler.drain(plan.fluid().getAmount(), IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            return false;
        }
        if (storePickedUpFluid(drained, inventory, deepNullStack, plan)) {
            return true;
        }
        targetHandler.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        return false;
    }

    /** The fluid in an item a block handed back from pickup, as a source fluid; empty if it holds none. */
    public static FluidStack fluidInPickedUpItem(ItemStack picked) {
        if (picked.isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidStack contained = FluidUtil.getFluidContained(picked).orElse(FluidStack.EMPTY);
        // Fabric's FluidStorage.ITEM already covers every BucketItem, so no bucket fallback is needed here.
        if (!contained.isEmpty() && contained.getFluid() instanceof net.minecraft.world.level.material.FlowingFluid flowing
                && contained.getFluid() != flowing.getSource()) {
            contained = new FluidStack(flowing.getSource(), contained.getAmount());
        }
        return contained;
    }

    /** Stores a source that was already taken from the world, or puts the block back if the Null can't take all of it. */
    public static boolean storeOrRestorePickedUpSource(
            Level level,
            BlockPos pos,
            BlockState original,
            FluidStack pickedUp,
            DeepNullInventory inventory,
            ItemStack deepNullStack,
            SourceAbsorbPlan plan
    ) {
        if (!pickedUp.isEmpty() && storePickedUpFluid(pickedUp, inventory, deepNullStack, plan)) {
            return true;
        }
        if (!level.getBlockState(pos).equals(original)) {
            level.setBlock(pos, original, 3);
        }
        return false;
    }

    private static boolean storePickedUpFluid(FluidStack pickedUp, DeepNullInventory inventory, ItemStack deepNullStack, SourceAbsorbPlan plan) {
        boolean planned = FluidStack.isSameFluidSameComponents(pickedUp, plan.fluid());
        if (plan.voidExcess()) {
            if (!planned) {
                return false;
            }
            new DeepNullFluidHandler(inventory, deepNullStack, plan.targetSlot()).fill(pickedUp, IFluidHandler.FluidAction.EXECUTE);
            inventory.setSelectedSlot(plan.targetSlot());
            return true;
        }
        int slot = planned ? plan.targetSlot() : inventory.findFluidInsertSlot(pickedUp);
        if (slot < 0) {
            return false;
        }
        DeepNullFluidHandler internalHandler = new DeepNullFluidHandler(inventory, deepNullStack, slot);
        if (internalHandler.fill(pickedUp, IFluidHandler.FluidAction.SIMULATE) < pickedUp.getAmount()) {
            return false;
        }
        internalHandler.fill(pickedUp, IFluidHandler.FluidAction.EXECUTE);
        inventory.setSelectedSlot(slot);
        return true;
    }

    private static IFluidHandler getSourceFluidHandler(Level level, Player player, BlockPos clickedPos, Direction side) {
        IFluidHandler targetHandler = FluidUtil.getFluidHandler(level, clickedPos, side).orElse(null);
        if (targetHandler == null && level.getBlockState(clickedPos).getBlock() instanceof net.minecraft.world.level.block.BucketPickup bucketPickup) {
            targetHandler = new dev.deepdaddyttv.deepnullreforged.compat.fluids.capability.wrappers.BucketPickupHandlerWrapper(player, bucketPickup, level, clickedPos);
        }
        return targetHandler;
    }

    private static FluidStack firstFluid(IFluidHandler handler) {
        for (int tank = 0; tank < handler.getTanks(); tank++) {
            FluidStack fluidInTank = handler.getFluidInTank(tank);
            if (!fluidInTank.isEmpty()) {
                return fluidInTank;
            }
        }
        return FluidStack.EMPTY;
    }

    public record SourceAbsorbPlan(int targetSlot, FluidStack fluid, boolean voidExcess) {
    }

}

package dev.deepdaddyttv.deepnullreforged;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.item.Items;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.ChatFormatting;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResultHolder;

public final class DeepNullEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    private DeepNullEvents() {
    }

    public static void register() {
        ServerPlayerEvents.COPY_FROM.register((original, clone, alive) -> DeepNullPlayerState.copyForClone(original, clone));
        dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.registerSneakRetrieval();
        dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels.register();
        UseItemCallback.EVENT.register((player, world, hand) -> {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(ItemStack.EMPTY);
            return installOffhandUpgrade(player)
                    ? InteractionResultHolder.success(player.getItemInHand(hand))
                    : InteractionResultHolder.pass(ItemStack.EMPTY);
        });
        // The same off-hand install when the click lands on a block (main line).
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) ->
                hand == InteractionHand.MAIN_HAND && !player.isSpectator() && installOffhandUpgrade(player)
                        ? InteractionResult.sidedSuccess(world.isClientSide) : InteractionResult.PASS);
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) onPlayerTick(player);
        });
    }

    /** Returns true when the item entity was fully absorbed and vanilla pickup must not run. */
    public static boolean onPickup(Player player, ItemEntity entity) {
        if (player.level.isClientSide || !DeepNullConfig.isAutoPickupEnabled()
                || !DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) return false;
        ItemStack incoming = entity.getItem();
        if (incoming.isEmpty()) return false;

        ItemStack remainder = incoming;
        for (int slot = 0; slot < player.inventory.getContainerSize() && !remainder.isEmpty(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem)) continue;
            if (!DeepNullData.isAutoPickupEnabled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            remainder = applyAutoSmelting(player, carried, handler, remainder, false);
            remainder = applyCompression(player, carried, handler, remainder, 3, "advanced_compression_upgrade", false);
            remainder = applyCompression(player, carried, handler, remainder, 2, "basic_compression_upgrade", false);
            if (handler.containsMatching(remainder)) {
                remainder = handler.insertMatching(remainder, false);
                // A full matching Null swallows the overflow instead of leaving it on the ground.
                if (!remainder.isEmpty() && DeepNullConfig.voidFullItemsOnPickup()) remainder = ItemStack.EMPTY;
            }
        }

        if (remainder.isEmpty()) {
            entity.remove();
            return true;
        }
        if (remainder == incoming) return false;
        // Shrink the entity's own stack when only the count changed, so any code holding that stack sees the
        // real amount left (main 350c4ad: replacing it let vanilla add the whole original stack, a dupe).
        if (ItemStack.isSame(remainder, incoming) && ItemStack.tagMatches(remainder, incoming)) {
            incoming.setCount(remainder.getCount());
        } else {
            entity.setItem(remainder);
        }
        return false;
    }

    /**
     * An item the player threw, with Q or out of a screen: if one of their Nulls would take it straight back, it
     * can't be picked up for 5 seconds, so there is time to move away (main line).
     */
    public static void markThrownItem(Player player, ItemEntity entity) {
        if (wouldPickUp(player, entity.getItem())) entity.setPickUpDelay(THROWN_ITEM_PICKUP_DELAY_TICKS);
    }

    /** True when {@link #onPickup} would take, convert or void any of this stack. Changes nothing. */
    private static boolean wouldPickUp(Player player, ItemStack incoming) {
        if (player.level.isClientSide || incoming.isEmpty() || !DeepNullConfig.isAutoPickupEnabled()
                || !DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) return false;
        int count = incoming.getCount();
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem) || !DeepNullData.isAutoPickupEnabled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            if (handler.containsMatching(incoming)
                    && (DeepNullConfig.voidFullItemsOnPickup() || handler.simulateMatching(incoming).getCount() < count)) return true;
            if (applyAutoSmelting(player, carried, handler, incoming, true).getCount() < count
                    || applyCompression(player, carried, handler, incoming, 3, "advanced_compression_upgrade", true).getCount() < count
                    || applyCompression(player, carried, handler, incoming, 2, "basic_compression_upgrade", true).getCount() < count) return true;
        }
        return false;
    }

    private static ItemStack applyAutoSmelting(Player player, ItemStack carried, DeepNullItemHandler handler, ItemStack incoming,
                                               boolean simulate) {
        if (incoming.isEmpty() || !DeepNullConfig.isAutoSmeltingEnabled()
                || !DeepNullData.hasUpgrade(carried, "auto_smelting_upgrade")
                || !DeepNullData.isAutoSmeltingEnabled(carried)
                || !dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.passesAutoSmelt(carried, incoming)) return incoming;
        SimpleContainer input = new SimpleContainer(incoming.copy());
        java.util.Optional<SmeltingRecipe> recipe = player.level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, player.level);
        if (!recipe.isPresent()) return incoming;
        ItemStack output = recipe.get().getResultItem().copy();
        if (output.isEmpty() || !handler.containsMatching(output)) return incoming;
        long total = (long) output.getCount() * incoming.getCount();
        output.setCount((int) Math.min(Integer.MAX_VALUE, total));
        int consumed = insertWholeCrafts(handler, output, recipe.get().getResultItem().getCount(), simulate);
        ItemStack inputRemainder = incoming.copy();
        inputRemainder.shrink(Math.min(consumed, incoming.getCount()));
        return inputRemainder;
    }

    private static ItemStack applyCompression(Player player, ItemStack carried, DeepNullItemHandler handler,
                                       ItemStack incoming, int size, String upgrade, boolean simulate) {
        int ingredients = size * size;
        if (incoming.isEmpty() || incoming.getCount() < ingredients || !DeepNullConfig.isCompressionEnabled()
                || !DeepNullData.hasUpgrade(carried, upgrade)) return incoming;
        CraftingContainer crafting = new CraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public boolean stillValid(Player player) { return false; }
        }, size, size);
        for (int slot = 0; slot < ingredients; slot++) {
            ItemStack one = incoming.copy();
            one.setCount(1);
            crafting.setItem(slot, one);
        }
        java.util.Optional<CraftingRecipe> recipe = player.level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, crafting, player.level);
        if (!recipe.isPresent()) return incoming;
        ItemStack singleResult = recipe.get().assemble(crafting);
        if (singleResult.isEmpty() || !handler.containsMatching(singleResult)) return incoming;
        int groups = incoming.getCount() / ingredients;
        long wanted = (long) groups * singleResult.getCount();
        ItemStack output = singleResult.copy();
        output.setCount((int) Math.min(Integer.MAX_VALUE, wanted));
        int completedGroups = insertWholeCrafts(handler, output, singleResult.getCount(), simulate);
        ItemStack result = incoming.copy();
        result.shrink(completedGroups * ingredients);
        return result;
    }

    /**
     * Stores as much of {@code output} as fits in whole crafts of {@code perCraft} items and returns how many crafts
     * that was. A part of a craft is never stored: its ingredients would stay behind, creating items from nothing.
     */
    private static int insertWholeCrafts(DeepNullItemHandler handler, ItemStack output, int perCraft, boolean simulate) {
        int size = Math.max(1, perCraft);
        int crafts = (output.getCount() - handler.simulateMatching(output).getCount()) / size;
        if (crafts <= 0) return 0;
        if (simulate) return crafts;
        ItemStack stored = output.copy();
        stored.setCount(crafts * size);
        handler.insertMatching(stored, false);
        return crafts;
    }

    /** Off-hand upgrade install: the tier must accept the upgrade and its slot must be free (main line). */
    public static boolean installOffhandUpgrade(Player player) {
        ItemStack nullStack = player.getMainHandItem();
        ItemStack upgradeStack = player.getOffhandItem();
        if (!(nullStack.getItem() instanceof DeepNullItem || nullStack.getItem() instanceof DampNullItem)) return false;
        DeepNullUpgradeType type = DeepNullUpgrades.typeOf(upgradeStack);
        if (type == null) return false;
        // An upgrade it can't take does nothing at all (like Mekanism): the click is used up and the upgrade stays.
        if (!DeepNullUpgrades.canInstall(nullStack, type)) return true;
        // The client only predicts the result; the server installs.
        if (!player.level.isClientSide && DeepNullUpgrades.installStack(nullStack, upgradeStack)) {
            // Named from the upgrade id: the offhand stack may be empty once it is consumed.
            if (!player.abilities.instabuild) upgradeStack.shrink(1);
            player.displayClientMessage(new net.minecraft.network.chat.TranslatableComponent("upgrade." + type.itemId() + ".installed")
                    .withStyle(ChatFormatting.GREEN), false);
        }
        return true;
    }

    static void onPlayerTick(Player player) {
        if (player.level.isClientSide || player.tickCount % 20 != 0) return;
        runDampNullGenerators(player);
        runStoneworks(player);
        if (!DeepNullConfig.isAutoFeedingEnabled() || !player.canEat(false)) return;

        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem) || !DeepNullData.hasUpgrade(carried, "auto_feeding_upgrade")
                    || !DeepNullData.isAutoFeedingEnabled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            for (int storedSlot = 0; storedSlot < handler.getSlots(); storedSlot++) {
                ItemStack food = handler.getStackInSlot(storedSlot);
                if (!food.isEmpty() && food.isEdible()) {
                    ItemStack serving = food.copy();
                    serving.setCount(1);
                    player.eat(player.level, serving);
                    handler.extractItemIgnoreExtractionMode(storedSlot, 1, false);
                    return;
                }
            }
        }
    }

    private static void runStoneworks(Player player) {
        if (!DeepNullConfig.isStoneworksEnabled()) return;
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem) || !dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.isInstalled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(handler, player.level,
                    dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.carriedWater(player));
        }
    }

    private static void runDampNullGenerators(Player player) {
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack dampStack = player.inventory.getItem(slot);
            if (!(dampStack.getItem() instanceof DampNullItem)) continue;
            DampNullItem dampItem = (DampNullItem) dampStack.getItem();
            DampNullFluidHandler fluids = dampItem.createHandler(dampStack);
            if (!hasFluid(fluids, Fluids.WATER) || !hasFluid(fluids, Fluids.LAVA)) continue;

            if (DeepNullConfig.isStoneGeneratorEnabled() && DeepNullData.hasUpgrade(dampStack, "stone_generator_upgrade")) {
                routeGenerated(player, new ItemStack(Items.COBBLESTONE, dampItem.getTier().stoneRate()));
            }
            if (player.tickCount % 100 == 0 && DeepNullConfig.isObsidianGeneratorEnabled()
                    && DeepNullData.hasUpgrade(dampStack, "obsidian_generator_upgrade")) {
                ItemStack obsidian = new ItemStack(Items.OBSIDIAN);
                if (canRouteGenerated(player, obsidian)) {
                    fluids.drain(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
                    fluids.drain(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE);
                    routeGenerated(player, obsidian);
                }
            }
        }
    }

    private static boolean hasFluid(DampNullFluidHandler handler, net.minecraft.world.level.material.Fluid fluid) {
        return handler.drain(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.SIMULATE).getAmount() >= 1000;
    }

    private static boolean canRouteGenerated(Player player, ItemStack output) {
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (carried.getItem() instanceof DeepNullItem) {
                DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
                if (handler.containsMatching(output) && handler.canAcceptMatching(output)) return true;
            }
        }
        return false;
    }

    private static void routeGenerated(Player player, ItemStack output) {
        for (int slot = 0; slot < player.inventory.getContainerSize() && !output.isEmpty(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (carried.getItem() instanceof DeepNullItem) {
                DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
                if (handler.containsMatching(output)) output = handler.insertMatching(output, false);
            }
        }
    }
}

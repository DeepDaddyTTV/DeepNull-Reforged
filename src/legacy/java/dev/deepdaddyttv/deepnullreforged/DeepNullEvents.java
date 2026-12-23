package dev.deepdaddyttv.deepnullreforged;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullUpgradeItem;
import dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.crafting.FurnaceRecipe;
import net.minecraft.item.crafting.ICraftingRecipe;
import net.minecraft.item.crafting.IRecipeType;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Items;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.util.Hand;
import net.minecraft.util.text.TextFormatting;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class DeepNullEvents {
    private static final int THROWN_ITEM_PICKUP_DELAY_TICKS = 20 * 5;

    @SubscribeEvent
    public void onPickup(EntityItemPickupEvent event) {
        PlayerEntity player = event.getPlayer();
        if (player.level.isClientSide || !DeepNullConfig.isAutoPickupEnabled()
                || !DeepNullPlayerState.isGlobalAutoPickupEnabled(player)) return;
        ItemEntity entity = event.getItem();
        ItemStack incoming = entity.getItem();
        if (incoming.isEmpty()) return;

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
            event.setCanceled(true);
        } else if (remainder.getCount() != incoming.getCount()) {
            // Vanilla's playerTouch already holds this stack and adds it to the inventory after the event, so
            // shrink it in place. Replacing it with setItem left vanilla adding the full stack (dupe).
            // Every remainder here is the incoming item, so only the count changes.
            incoming.setCount(remainder.getCount());
        }
    }

    /**
     * An item the player threw, with Q or out of a screen: if one of their Nulls would take it straight back, it
     * can't be picked up for 5 seconds, so there is time to move away (main line).
     */
    @SubscribeEvent
    public void onItemToss(ItemTossEvent event) {
        ItemEntity entity = event.getEntityItem();
        if (wouldPickUp(event.getPlayer(), entity.getItem())) entity.setPickUpDelay(THROWN_ITEM_PICKUP_DELAY_TICKS);
    }

    /** True when {@link #onPickup} would take, convert or void any of this stack. Changes nothing. */
    private boolean wouldPickUp(PlayerEntity player, ItemStack incoming) {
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

    private ItemStack applyAutoSmelting(PlayerEntity player, ItemStack carried, DeepNullItemHandler handler, ItemStack incoming,
                                        boolean simulate) {
        if (incoming.isEmpty() || !DeepNullConfig.isAutoSmeltingEnabled()
                || !DeepNullData.hasUpgrade(carried, "auto_smelting_upgrade")
                || !DeepNullData.isAutoSmeltingEnabled(carried)
                || !dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.passesAutoSmelt(carried, incoming)) return incoming;
        Inventory input = new Inventory(incoming.copy());
        java.util.Optional<FurnaceRecipe> recipe = player.level.getRecipeManager().getRecipeFor(IRecipeType.SMELTING, input, player.level);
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

    private ItemStack applyCompression(PlayerEntity player, ItemStack carried, DeepNullItemHandler handler,
                                       ItemStack incoming, int size, String upgrade, boolean simulate) {
        int ingredients = size * size;
        if (incoming.isEmpty() || incoming.getCount() < ingredients || !DeepNullConfig.isCompressionEnabled()
                || !DeepNullData.hasUpgrade(carried, upgrade)) return incoming;
        CraftingInventory crafting = new CraftingInventory(new Container(null, -1) {
            @Override
            public boolean stillValid(PlayerEntity player) { return false; }
        }, size, size);
        for (int slot = 0; slot < ingredients; slot++) {
            ItemStack one = incoming.copy();
            one.setCount(1);
            crafting.setItem(slot, one);
        }
        java.util.Optional<ICraftingRecipe> recipe = player.level.getRecipeManager().getRecipeFor(IRecipeType.CRAFTING, crafting, player.level);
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

    /**
     * Sneaking with an item in hand normally skips a block's use(). Let it reach a dock that holds a Null, so
     * Shift-right-click with any held item takes the Null back out (as the dock's JEI page says).
     */
    @SubscribeEvent
    public void onSneakUseDock(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getPlayer().isShiftKeyDown() || event.getItemStack().isEmpty()) return;
        // An Ender Upgrade keeps its own crouch-click on a dock: it links the docked Null to a channel (main line).
        if (event.getItemStack().getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem) return;
        net.minecraft.tileentity.TileEntity tile = event.getWorld().getBlockEntity(event.getPos());
        if (!(tile instanceof dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity)
                || ((dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity) tile).getNull().isEmpty()) return;
        // A sneaking player holding an item skips Block.use on 1.16, so run the dock's crouch-click here:
        // an upgrade installs into the docked Null, any other item takes the Null out (main line).
        net.minecraft.block.BlockState state = event.getWorld().getBlockState(event.getPos());
        net.minecraft.util.ActionResultType result = state.getBlock() instanceof dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock
                ? state.use(event.getWorld(), event.getPlayer(), event.getHand(), event.getHitVec())
                : net.minecraft.util.ActionResultType.PASS;
        if (result.consumesAction()) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        } else {
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(net.minecraftforge.event.entity.player.PlayerEvent.Clone event) {
        DeepNullPlayerState.copyForClone(event.getOriginal(), event.getPlayer());
    }

    @SubscribeEvent
    public void onInstallUpgrade(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() == Hand.MAIN_HAND && installOffhandUpgrade(event.getPlayer())) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.util.ActionResultType.SUCCESS);
        }
    }

    @SubscribeEvent
    public void onInstallUpgradeOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() == Hand.MAIN_HAND && installOffhandUpgrade(event.getPlayer())) {
            event.setCanceled(true);
            event.setCancellationResult(net.minecraft.util.ActionResultType.SUCCESS);
        }
    }

    /**
     * Right-clicking with a Null in the main hand and an upgrade in the off-hand installs the upgrade, if the
     * Upgrades screen would take it (tier rules, free slot). An upgrade it can't take does nothing at all
     * (Ryan: like Mekanism): the click is used up, no screen opens and the upgrade stays in the off-hand.
     */
    public static boolean installOffhandUpgrade(PlayerEntity player) {
        ItemStack nullStack = player.getMainHandItem();
        ItemStack upgradeStack = player.getOffhandItem();
        if (!(nullStack.getItem() instanceof DeepNullItem || nullStack.getItem() instanceof DampNullItem)) return false;
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType type = dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.typeOf(upgradeStack);
        if (type == null) return false;
        if (!dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.canInstall(nullStack, type)) return true;
        if (!player.level.isClientSide && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.installStack(nullStack, upgradeStack)) {
            // Named from the upgrade id: the offhand stack may be empty once it is consumed.
            if (!player.abilities.instabuild) upgradeStack.shrink(1);
            player.displayClientMessage(new net.minecraft.util.text.TranslationTextComponent("upgrade." + type.itemId() + ".installed")
                    .withStyle(TextFormatting.GREEN), false);
        }
        return true;
    }

    /** Items JEI took from carried Nulls for a crafting grid go back into them when the screen closes (main line). */
    @SubscribeEvent
    public void onContainerClose(net.minecraftforge.event.entity.player.PlayerContainerEvent.Close event) {
        if (!event.getPlayer().level.isClientSide) {
            dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.returnOnClose(event.getPlayer(), event.getContainer());
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.level.isClientSide) {
            dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.captureGrid(event.player);
        }
        if (event.phase != TickEvent.Phase.END || event.player.level.isClientSide || event.player.tickCount % 20 != 0) return;
        PlayerEntity player = event.player;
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

    private void runStoneworks(PlayerEntity player) {
        if (!DeepNullConfig.isStoneworksEnabled()) return;
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (!(carried.getItem() instanceof DeepNullItem) || !dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.isInstalled(carried)) continue;
            DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
            dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(handler, player.level,
                    dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.carriedWater(player));
        }
    }

    private void runDampNullGenerators(PlayerEntity player) {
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

    private boolean hasFluid(DampNullFluidHandler handler, net.minecraft.fluid.Fluid fluid) {
        return handler.drain(new FluidStack(fluid, 1000), IFluidHandler.FluidAction.SIMULATE).getAmount() >= 1000;
    }

    private boolean canRouteGenerated(PlayerEntity player, ItemStack output) {
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (carried.getItem() instanceof DeepNullItem) {
                DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
                if (handler.containsMatching(output) && handler.canAcceptMatching(output)) return true;
            }
        }
        return false;
    }

    private void routeGenerated(PlayerEntity player, ItemStack output) {
        for (int slot = 0; slot < player.inventory.getContainerSize() && !output.isEmpty(); slot++) {
            ItemStack carried = player.inventory.getItem(slot);
            if (carried.getItem() instanceof DeepNullItem) {
                DeepNullItemHandler handler = ((DeepNullItem) carried.getItem()).createHandler(carried);
                if (handler.containsMatching(output)) output = handler.insertMatching(output, false);
            }
        }
    }
}

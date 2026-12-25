package dev.deepdaddyttv.deepnullreforged.regression;

import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderLink;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import java.util.UUID;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import net.minecraft.world.level.block.state.BlockState;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable;
import dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullUpgradeMenu;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidStack;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler;
import dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidTank;
import dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandler;
import org.mockito.ArgumentCaptor;
import dev.deepdaddyttv.deepnullreforged.platform.PersistentData;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.FluidHandlerStorage;
import dev.deepdaddyttv.deepnullreforged.platform.transfer.StorageState;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import static dev.deepdaddyttv.deepnullreforged.platform.fluids.IFluidHandler.FluidAction.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

/**
 * Registry-backed issue reproductions. The development-only regression run loads the mod in a headless
 * server launch, runs every case during mod initialization, writes the report and exits before any world starts.
 */
public final class OpenIssueRegressions implements ModInitializer {
    /** Test tanks reachable through the Transfer API, keyed by their mocked block entity. */
    private static final Map<BlockEntity, FluidTank> TEST_TANKS = new IdentityHashMap<BlockEntity, FluidTank>();

    /** Rolls a test tank back when a simulated Transfer API call aborts its transaction. */
    private static StorageState tankState(final FluidTank tank) {
        return new StorageState() {
            @Override public CompoundTag capture() { return tank.getFluid().writeToNBT(new CompoundTag()); }
            @Override public void restore(CompoundTag snapshot) { tank.setFluid(FluidStack.loadFluidStackFromNBT(snapshot)); }
            @Override public void commit() { }
        };
    }

    @Override
    public void onInitialize() {
        // Loading ModContent registers the mod's content even if this entrypoint runs first.
        ModContent.register();
        dev.deepdaddyttv.deepnullreforged.platform.energy.RebornEnergyBridge.register();
        FluidStorage.SIDED.registerFallback((world, pos, state, entity, side) -> {
            final FluidTank tank = entity == null ? null : TEST_TANKS.get(entity);
            return tank == null ? null : new FluidHandlerStorage(() -> tank, tankState(tank));
        });
        int status = 0;
        try {
            new RecipeValidation(java.nio.file.Paths.get(System.getProperty("deepnull.sourceResources"))).run();
            RegistryValidation.run();
            new OpenIssueRegressions().runAll();
        } catch (Throwable error) {
            error.printStackTrace();
            status = 1;
        }
        System.out.flush();
        Runtime.getRuntime().halt(status);
    }

    void runAll() throws java.io.IOException {
        List<String> failures = new ArrayList<>();
        check(failures, "22/large and low-stack drops", this::drops);
        check(failures, "22/cursor and creative drops", this::dropBoundaries);
        check(failures, "workbench/DampNull craft refuses held items and keeps upgrades", this::workbenchDampNullKeepsContents);
        check(failures, "workbench/shift-clicking an input out cancels the craft", this::workbenchShiftClickCancels);
        check(failures, "dock/hoppers fill the matching slot before an empty one", this::dockInsertPrefersMatchingSlot);
        check(failures, "dock screen/shift-click, Ctrl+Q, pickup and hotbar swap leave the keep amount", this::dockScreenKeepAmounts);
        check(failures, "upgrades/off-hand install uses the Upgrades screen rules", this::offhandUpgradeInstall);
        check(failures, "dock/crouch right-click with an upgrade installs it", this::dockCrouchInstallsUpgrade);
        check(failures, "dock/outline follows the model and the docked Null", this::dockOutlineFitsModel);
        check(failures, "dock/goes on walls and ceilings and its outline and Null turn with it", this::dockFacing);
        check(failures, "transfer/Shift+right-click modes: All, Matching and Locked, keep amounts and matching pulls", this::shiftTransferModes);
        check(failures, "transfer/DampNull Shift+right-click moves fluids out and pulls only matching fluids back", this::shiftTransferFluids);
        check(failures, "dampnull screen/tank swap, merge, clear and select, and buckets pour into the clicked tank", this::dampNullScreenTanks);
        check(failures, "filter/whitelist, blacklist and presets decide what enters; the auto-smelt filter decides what smelts", this::filterUpgrade);
        check(failures, "stoneworks/cobble becomes each monitored output up to the target; clay takes water, glass Auto-Smelting", this::stoneworksCycle);
        check(failures, "stoneworks/a docked Null makes clay from a DampNull docked in a touching dock", this::stoneworksDockedClay);
        check(failures, "bucket upgrade/stored buckets and fluid containers count as usable buckets, milk does not", this::bucketUpgradeTargets);
        check(failures, "dampnull pickup/a source is only removed when its fluid is stored, flowing pickups store the source, refusals put the block back", this::dampNullSourcePickup);
        check(failures, "dampnull pickup/aiming at a source the tanks refuse places nothing", this::dampNullRefusedSourcePlacesNothing);
        check(failures, "dampnull place/clicking a block fills the aimed flowing water, not along a source-only ray", this::dampNullPlacesIntoAimedFlowingWater);
        check(failures, "dampnull place/like a bucket: replaceable blocks stay, waterloggable blocks fill", this::dampNullPlacesLikeBucket);
        check(failures, "workbench/both halves lead automation to the main half", this::workbenchHalvesResolveMain);
        check(failures, "dampnull pickup/a full tank voids its fluid, never starts a second tank", this::dampNullPickupVoidsFullTank);
        check(failures, "dock/hopper pulls with rolled-back moves lose nothing (19 cobble, Keep 1 -> 18 out, 1 kept)", this::dockHopperRollbackKeepsItems);
        check(failures, "pickup/with a Filter, a full slot's overflow is voided or carried, never a second slot", this::pickupFilteredOverflowNeverStartsSlot);
        check(failures, "dock/Auto-Export pushes stored items (keeping Keep) and DampNull fluids into neighbours", this::dockAutoExportPushesContents);
        check(failures, "selection/a Null with contents but no SelectedSlot tag reads slot 0 in the HUD and full load", this::missingSelectedTagReadsSlotZero);
        check(failures, "compression/no room for the compressed item stores the raw items, a partly fitting batch converts only what fits", this::compressionWithoutRoom);
        check(failures, "compression/a recipe that makes several items never adds output it was not paid for", this::compressionPartialCraft);
        check(failures, "held Null/two item, fluid and energy accessors keep each other's changes", this::heldNullSharedAccessors);
        check(failures, "ender/simulated inserts, compression, Auto-Smelting and Stoneworks add nothing extra to the channel", this::enderSimulationCreatesNothing);
        check(failures, "auto-smelting/raw items are stored when the smelted item has no room, or room for part of the batch", this::blockedSmeltingStoresRaw);
        check(failures, "screen/right-click takes half of what the slot holds, up to one stack, within its keep amount", this::rightClickTakesHalf);
        check(failures, "filter/items the Filter blocks stay where they are: chest pull, hotbar swap and shift-click", this::filteredPullKeepsItems);
        check(failures, "pickup/items thrown with Q or from a screen wait 5 seconds when a Null would take them back", this::thrownItemsWait);
        check(failures, "dock/an open screen keeps items and fluids right after pipes try moves that are rolled back", this::dockScreenAfterRollback);
        check(failures, "client lookup/DampNull and Shift-transfer storage lookups on a client world count as no storage", this::clientSidedLookup);
        check(failures, "pickup dupe/nearly full Null without voiding gives only the rest, via the real playerTouch", this::pickupNearlyFullNoVoid);
        check(failures, "rei/Workbench page transfer fills the Craft inputs from the inventory", this::workbenchJeiTransfer);
        check(failures, "ender/channels share storage, cards copy in the Workbench, Unlink returns the contents", this::enderChannels);
        check(failures, "ender/DampNull channels share tanks and Unlink needs free tanks", this::enderDampChannels);
        check(failures, "ender/crouch-click a dock with an Ender Upgrade links it instead of installing", this::enderDockCrouchLinks);
        check(failures, "15/upgraded MK IV reinsertion and pickup", this::upgradedPickup);
        check(failures, "19/item capability and GUI coherence", this::itemCoherence);
        check(failures, "19/replaced item and fluid tags", this::replacedTags);
        check(failures, "14/fluid capability and direct-use coherence", this::fluidCoherence);
        check(failures, "14/creative tank transfer conservation", () -> tankTransfer(true, false));
        check(failures, "14/survival tank transfer conservation", () -> tankTransfer(false, false));
        check(failures, "14/client tank interaction", () -> tankTransfer(false, true));
        check(failures, "14/partial, empty and full tank transfers", this::transferBoundaries);
        check(failures, "24/matching tank capacity and overflow", this::fluidOverflow);
        check(failures, "14/fluid simulation, tags and capacity", this::fluidBoundaries);
        check(failures, "25/dock break preserves stored Null", this::dockBreak);
        check(failures, "config/defaults match main-line tier values", this::configDefaults);
        check(failures, "config/feature toggles gate pickup and void overflow", this::configPickup);
        check(failures, "config/lowered item capacity keeps stored counts", this::configItemCapacity);
        check(failures, "config/lowered tank count keeps saved tanks", this::configTankCount);
        check(failures, "hotkeys/selection cycles occupied slots and picks matching blocks", this::hotkeySelection);
        check(failures, "hotkeys/held Null actions validate slot, upgrade and value", this::hotkeyActions);
        check(failures, "hotkeys/global and per-Null toggles gate pickup", this::hotkeyPickupToggles);
        check(failures, "storage/saved Count byte never overflows", this::savedCountByte);
        check(failures, "upgrades/install message names the consumed upgrade", this::installMessage);
        check(failures, "modes/extraction keeps back the slot amount and persists", this::extractionModes);
        check(failures, "modes/shift-click and dock automation keep the extraction amount", this::extractionPaths);
        check(failures, "modes/slot clicks cycle extraction and placement, placement gates use", this::modeClicks);
        check(failures, "dock/automation pulls items, fluids and energy with Auto-Export off; storage sees stored minus Keep", this::dockAutoExport);
        check(failures, "dock/Auto-Export pushes energy to neighbours at the Null's rate", this::dockEnergyPush);
        check(failures, "upgrades/tier rules and shared slots", this::upgradeRules);
        check(failures, "upgrades/screen installs, swaps and removes upgrades", this::upgradeMenu);
        check(failures, "storage/swap, merge, sort, clear, select and cycle shortcuts", this::storageShortcuts);
        check(failures, "storage/custom extraction editor sets, applies to all and undoes", this::extractionEditor);
        check(failures, "dock/menu stays bound to the docked Null through aborted transfers", this::dockMenu);
        check(failures, "workbench/craft tab makes Nulls, panels and DampNulls", this::workbenchCraft);
        check(failures, "workbench/sync backs up and restores settings, keeps contents", this::workbenchSync);
        check(failures, "workbench/style applies colours and glass, reset clears them", this::workbenchStyle);
        check(failures, "workbench/style Reset and re-Apply hand back the glass item", this::workbenchStyleRefund);
        check(failures, "workbench/shift-click fills the open tab only", this::workbenchTabShiftClick);
        check(failures, "workbench/automation fills inputs, empties output, rolls back simulations", this::workbenchAutomation);
        if (!failures.isEmpty()) throw new IllegalStateException(String.join("; ", failures));
        java.nio.file.Path report = java.nio.file.Paths.get(System.getProperty("deepnull.regressionReport"));
        java.nio.file.Files.createDirectories(report.getParent());
        java.nio.file.Files.write(report, "All Fabric issue regressions passed. See run-regression/logs/latest.log for cases.\n"
                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }
    private static void check(List<String> failures, String name, Runnable action) {
        try { action.run(); System.out.println("PASS issue " + name); }
        catch (Throwable error) { failures.add(name + ": " + error); System.out.println("FAIL issue " + name + ": " + error); error.printStackTrace(); }
    }
    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static void field(Object target, Class<?> owner, String name, Object value) {
        try { Field f = owner.getDeclaredField(name); f.setAccessible(true); f.set(target, value); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static Player player() {
        Player player = mock(Player.class);
        field(player, Player.class, "inventory", new Inventory(player));
        field(player, Player.class, "abilities", new Abilities());
        field(player, Entity.class, "position", net.minecraft.world.phys.Vec3.ZERO);
        when(((PersistentData.Holder) player).deepnull$getPersistentData()).thenReturn(new CompoundTag());
        return player;
    }
    private void drops() {
        for (Item item : new Item[]{Items.ENDER_PEARL, Items.CLAY, Items.DIAMOND_PICKAXE}) {
            for (int button : new int[]{1, 0, 2}) {
                Player player = player();
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
                DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                handler.insertItem(0, new ItemStack(item, 500000), false);
                DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.EMERALD);
                menu.clicked(0, button, ClickType.THROW, player);
                int amount = button == 0 ? 1 : button == 1 ? new ItemStack(item).getMaxStackSize() : 0;
                require(handler.getStackInSlot(0).getCount() == 500000 - amount, "drop changed wrong amount for " + item + " button " + button);
                if (amount == 0) verify(player, never()).drop(any(ItemStack.class), anyBoolean());
                else {
                    ArgumentCaptor<ItemStack> drop = ArgumentCaptor.forClass(ItemStack.class);
                    verify(player, times(1)).drop(drop.capture(), eq(true));
                    require(drop.getValue().getCount() == amount, "oversized drop");
                }
            }
        }
    }
    private void itemCoherence() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        IItemHandler cached = ((DeepNullItem) bag.getItem()).createHandler(bag);
        DeepNullItemHandler gui = ((DeepNullItem) bag.getItem()).createHandler(bag);
        gui.insertItem(8, new ItemStack(Items.CLAY, 500000), false);
        cached.insertItem(0, new ItemStack(Items.DIRT, 3), false);
        require(cached.getStackInSlot(8).getCount() == 500000, "cached capability lost GUI contents");
        gui.extractItem(8, 64, false);
        ItemStack saved = ItemStack.of(bag.save(new CompoundTag()));
        IItemHandler restored = ((DeepNullItem) saved.getItem()).createHandler(saved);
        require(restored.getStackInSlot(0).getCount() == 3, "GUI overwrote capability mutation");
        require(restored.getStackInSlot(8).getCount() == 499936, "reloaded count incorrect");
    }
    private void dropBoundaries() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[6].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.ENDER_PEARL, 16), false);
        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.CREATIVE);
        player.inventory.setCarried(new ItemStack(Items.DIRT));
        menu.clicked(0, 1, ClickType.THROW, player);
        verify(player, never()).drop(any(ItemStack.class), anyBoolean());
        player.inventory.setCarried(ItemStack.EMPTY);
        menu.clicked(0, 1, ClickType.THROW, player);
        ArgumentCaptor<ItemStack> drop = ArgumentCaptor.forClass(ItemStack.class);
        verify(player, times(1)).drop(drop.capture(), eq(true));
        require(drop.getValue().getCount() == 16 && handler.getStackInSlot(0).getCount() == 16,
                "creative drop consumed seed or exceeded stack size");
    }
    private void upgradedPickup() {
        Player player = player();
        Level world = mock(Level.class);
        player.level = world;
        net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
        when(world.getRecipeManager()).thenReturn(recipes);
        when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
        DeepNullData.addUpgrade(bag, "basic_compression_upgrade");
        DeepNullData.addUpgrade(bag, "advanced_compression_upgrade");
        player.inventory.setItem(0, bag);
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.CLAY, 128), false);
        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.GOLD);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(player.inventory.getCarried().getCount() == 64, "withdraw failed");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(player.inventory.getCarried().isEmpty() && handler.getStackInSlot(0).getCount() == 128, "reinsertion failed");
        ItemEntity entity = mock(ItemEntity.class);
        when(entity.getItem()).thenReturn(new ItemStack(Items.CLAY, 64));
        boolean canceled = dev.deepdaddyttv.deepnullreforged.DeepNullEvents.onPickup(player, entity);
        require(canceled && handler.getStackInSlot(0).getCount() == 192, "matching pickup failed");
        verify(entity).remove();
    }
    private static Object staticField(String name) {
        try { Field f = DeepNullConfig.class.getDeclaredField(name); f.setAccessible(true); return f.get(null); }
        catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void setConfig(String name, Object value) { field(null, DeepNullConfig.class, name, value); }
    private void configDefaults() {
        int[] items = {128, 512, 1152, 2048, 3200, Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] fluids = {16000, 32000, 64000, 128000, 256000, 512000, Integer.MAX_VALUE};
        int[] tanks = {9, 9, 9, 18, 18, 18, 18};
        for (DeepNullTier tier : DeepNullTier.values()) {
            require(tier.itemCapacity() == items[tier.id()], "item capacity " + tier);
            require(tier.fluidCapacity() == fluids[tier.id()], "fluid capacity " + tier);
            require(tier.tanks() == tanks[tier.id()], "tank count " + tier);
        }
        require(DeepNullConfig.getDeepEnergyCapacity(DeepNullTier.EMERALD) == 25000000, "deep energy capacity");
        require(DeepNullConfig.getEnergyTransfer(DeepNullTier.DIAMOND) == 2000, "energy transfer");
        int[] migrated = DeepNullConfig.normalizeFluidCapacityByTier(
                java.util.Arrays.asList(8000, 16000, 32000, 64000, 128000, 256000, Integer.MAX_VALUE));
        require(java.util.Arrays.equals(migrated, fluids), "pre-4.2 fluid defaults not migrated");
        int[] custom = DeepNullConfig.normalizeFluidCapacityByTier(java.util.Arrays.asList(1000, -5));
        require(custom[0] == 1000 && custom[1] == 0 && custom[2] == 64000, "custom fluid list normalization");
    }
    private void configPickup() {
        Object pickup = staticField("serverEnableAutoPickup");
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            for (int mode = 0; mode < 3; mode++) {
                setConfig("serverEnableAutoPickup", mode != 0);
                setConfig("serverVoidFullItemsOnPickup", mode == 2);
                Player player = player();
                Level world = mock(Level.class);
                player.level = world;
                net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
                when(world.getRecipeManager()).thenReturn(recipes);
                when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
                player.inventory.setItem(0, bag);
                DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                handler.insertItem(0, new ItemStack(Items.CLAY, 100), false);
                ItemEntity entity = mock(ItemEntity.class);
                ItemStack ground = new ItemStack(Items.CLAY, 64);
                when(entity.getItem()).thenReturn(ground);
                boolean canceled = dev.deepdaddyttv.deepnullreforged.DeepNullEvents.onPickup(player, entity);
                int stored = handler.getStackInSlot(0).getCount();
                if (mode == 0) {
                    require(!canceled && stored == 100, "disabled pickup still collected");
                } else if (mode == 1) {
                    require(!canceled && stored == 128, "full Null without voiding did not leave overflow");
                    require(ground.getCount() == 36, "wrong overflow left on ground");
                } else {
                    require(canceled && stored == 128, "voiding pickup did not absorb overflow");
                    verify(entity).remove();
                }
            }
        } finally {
            setConfig("serverEnableAutoPickup", pickup);
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }
    private void configItemCapacity() {
        Object saved = staticField("itemCapacityByTier");
        try {
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            handler.insertItem(0, new ItemStack(Items.CLAY, 500000), false);
            int[] lowered = ((int[]) saved).clone();
            lowered[DeepNullTier.EMERALD.id()] = 1000;
            setConfig("itemCapacityByTier", lowered);
            ItemStack reloaded = ItemStack.of(bag.save(new CompoundTag()));
            DeepNullItemHandler after = ((DeepNullItem) reloaded.getItem()).createHandler(reloaded);
            require(after.getStackInSlot(0).getCount() == 500000, "lowered capacity truncated stored items");
            require(after.insertItem(0, new ItemStack(Items.CLAY, 1), false).getCount() == 1, "over-capacity slot accepted more");
            require(after.extractItem(0, 64, false).getCount() == 64 && after.getStackInSlot(0).getCount() == 499936, "over-capacity slot did not drain");
        } finally {
            setConfig("itemCapacityByTier", saved);
        }
    }
    private void configTankCount() {
        Object saved = staticField("dampNullTankCountByTier");
        try {
            ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[4].get());
            DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
            for (int tank = 0; tank < 18; tank++) handler.fill(new FluidStack(Fluids.WATER, 256000), EXECUTE);
            require(handler.getFluidInTank(17).getAmount() == 256000, "fixture did not fill tank 17");
            int[] lowered = ((int[]) saved).clone();
            lowered[DeepNullTier.DIAMOND.id()] = 9;
            setConfig("dampNullTankCountByTier", lowered);
            DampNullFluidHandler after = ((DampNullItem) bag.getItem()).createHandler(bag);
            require(after.getTanks() == 18 && after.getFluidInTank(17).getAmount() == 256000, "lowered tank count dropped saved tanks");
            FluidStack drained = after.drain(new FluidStack(Fluids.WATER, 256000 * 18), EXECUTE);
            require(drained.getAmount() == 256000 * 18, "saved overflow tanks did not drain");
            require(after.fill(new FluidStack(Fluids.LAVA, 256000 * 18), EXECUTE) == 256000 * 9, "new fluid used tanks beyond configured count");
        } finally {
            setConfig("dampNullTankCountByTier", saved);
        }
    }
    private static net.minecraft.server.level.ServerPlayer serverPlayer() {
        net.minecraft.server.level.ServerPlayer player = mock(net.minecraft.server.level.ServerPlayer.class);
        field(player, Player.class, "inventory", new Inventory(player));
        when(((PersistentData.Holder) player).deepnull$getPersistentData()).thenReturn(new CompoundTag());
        return player;
    }
    private void hotkeySelection() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[1].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(2, new ItemStack(Items.DIRT, 5), false);
        handler.insertItem(7, new ItemStack(Items.STONE, 5), false);
        handler.insertItem(12, new ItemStack(Items.CLAY, 5), false);
        require(handler.findNextOccupiedSlot(2, true) == 7, "forward skip");
        require(handler.findNextOccupiedSlot(12, true) == 2, "forward wrap");
        require(handler.findNextOccupiedSlot(2, false) == 12, "backward wrap");
        require(handler.findNextOccupiedSlot(-1, true) == 2, "unset selection");
        ItemStack named = new ItemStack(Items.STONE);
        named.setHoverName(new net.minecraft.network.chat.TextComponent("named"));
        handler.insertItem(15, named, false);
        require(handler.findMatchingSlot(named) == 15, "exact tag match preferred");
        require(handler.findMatchingSlot(new ItemStack(Items.STONE)) == 7, "plain match");
        require(handler.findMatchingSlot(new ItemStack(Items.SAND)) == -1, "no match");
        ItemStack empty = new ItemStack(ModContent.DEEP_NULLS[0].get());
        require(((DeepNullItem) empty.getItem()).createHandler(empty).findNextOccupiedSlot(3, true) == 3, "empty Null keeps selection");
    }
    private void hotkeyActions() {
        net.minecraft.server.level.ServerPlayer player = serverPlayer();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[1].get());
        player.inventory.setItem(4, bag);
        dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action select =
                dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action.SELECT_SLOT;
        dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.apply(player, 4, select, 500);
        require(bag.getTag().getInt(DeepNullItem.SELECTED_SLOT_TAG) == 17, "selection not clamped to Lapis slots");
        dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.apply(player, 5, select, 3);
        require(bag.getTag().getInt(DeepNullItem.SELECTED_SLOT_TAG) == 17, "action applied to empty slot");
        dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.apply(player, 4,
                dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action.AUTO_SMELTING, 0);
        require(DeepNullData.isAutoSmeltingEnabled(bag), "smelting toggled without upgrade");
        DeepNullData.addUpgrade(bag, "auto_smelting_upgrade");
        dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.apply(player, 4,
                dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action.AUTO_SMELTING, 0);
        require(!DeepNullData.isAutoSmeltingEnabled(bag), "smelting toggle ignored");
        player.inventory.offhand.set(0, new ItemStack(ModContent.DEEP_NULLS[0].get()));
        dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.apply(player, 40,
                dev.deepdaddyttv.deepnullreforged.network.HeldNullActionPacket.Action.AUTO_PICKUP, 0);
        require(!DeepNullData.isAutoPickupEnabled(player.inventory.offhand.get(0)), "offhand toggle ignored");
        require(DeepNullData.isAutoPickupEnabled(bag), "offhand toggle hit main inventory");
    }
    private void hotkeyPickupToggles() {
        for (int mode = 0; mode < 3; mode++) {
            Player player = player();
            Level world = mock(Level.class);
            player.level = world;
            net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
            when(world.getRecipeManager()).thenReturn(recipes);
            when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
            player.inventory.setItem(0, bag);
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            handler.insertItem(0, new ItemStack(Items.CLAY, 10), false);
            if (mode == 1) dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState.setGlobalAutoPickupEnabled(player, false);
            if (mode == 2) DeepNullData.setFlag(bag, DeepNullData.AUTO_PICKUP, false);
            ItemEntity entity = mock(ItemEntity.class);
            when(entity.getItem()).thenReturn(new ItemStack(Items.CLAY, 6));
            boolean canceled = dev.deepdaddyttv.deepnullreforged.DeepNullEvents.onPickup(player, entity);
            int stored = handler.getStackInSlot(0).getCount();
            if (mode == 0) require(canceled && stored == 16, "default pickup failed");
            else require(!canceled && stored == 10, "disabled pickup still collected, mode " + mode);
        }
        Player original = player();
        dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState.setGlobalAutoPickupEnabled(original, false);
        Player clone = player();
        dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState.copyForClone(original, clone);
        require(!dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState.isGlobalAutoPickupEnabled(clone), "global toggle lost on respawn");
    }
    private void extractionModes() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.DIRT, 10), false);
        require(handler.getExtractionMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_1, "default is not Keep 1");
        require(handler.extractItem(0, 64, true).getCount() == 9, "Keep 1 extracted the last item");
        handler.setExtractionMode(0, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_ALL);
        require(handler.extractItem(0, 64, true).isEmpty(), "Keep All extracted");
        require(handler.extractItemIgnoreExtractionMode(0, 64, true).getCount() == 10, "internal use blocked by mode");
        require(handler.setCustomExtractionMinimum(0, 4) && handler.getExtractionMode(0)
                == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.CUSTOM, "custom amount not stored");
        handler.setPlacementMode(0, dev.deepdaddyttv.deepnullreforged.inventory.ItemPlacementMode.KEEP_NONE);
        DeepNullItemHandler restored = ((DeepNullItem) bag.getItem()).createHandler(ItemStack.of(bag.save(new CompoundTag())));
        require(restored.getExtractionMinimum(0) == 4 && restored.extractItem(0, 64, true).getCount() == 6, "custom amount not persisted");
        require(restored.getPlacementMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemPlacementMode.KEEP_NONE, "placement not persisted");
        require(handler.setCustomExtractionMinimum(0, 16) && handler.getExtractionMode(0)
                == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16, "16 did not snap to Keep 16");
        handler.extractItemIgnoreExtractionMode(0, 10, false);
        require(handler.getExtractionMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16, "emptied slot forgot its mode");
        // A custom amount set on an empty slot survives a reload and applies once the slot fills (Ryan 17:01Z).
        require(handler.setCustomExtractionMinimum(2, 5), "custom amount refused on an empty slot");
        DeepNullItemHandler reloaded = ((DeepNullItem) bag.getItem()).createHandler(ItemStack.of(bag.save(new CompoundTag())));
        require(reloaded.getExtractionMode(2) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.CUSTOM && reloaded.getExtractionMinimum(2) == 5, "empty slot's custom amount lost on reload");
        reloaded.insertItem(2, new ItemStack(Items.DIRT, 8), false);
        require(reloaded.extractItem(2, 64, true).getCount() == 3, "refilled slot ignored its custom amount");
    }
    private void extractionPaths() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.DIRT, 10), false);
        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.byId(2));
        menu.quickMoveStack(player, 0);
        require(handler.getStackInSlot(0).getCount() == 1 && player.inventory.countItem(Items.DIRT) == 9, "shift-click ignored Keep 1");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(handler.getStackInSlot(0).getCount() == 1 && player.inventory.getCarried().isEmpty(), "pickup took the kept item");
        handler.insertItem(0, new ItemStack(Items.DIRT, 63), false);
        player.inventory.items.set(0, new ItemStack(Items.DIRT, 64));
        menu.quickMoveStack(player, menu.slots.size() - 9);
        require(handler.getStackInSlot(0).getCount() == 128 && handler.getStackInSlot(1).isEmpty()
                && player.inventory.items.get(0).isEmpty(), "shift-click opened a new slot instead of merging");

        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        ItemStack docked = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) docked.getItem()).createHandler(docked).insertItem(0, new ItemStack(Items.CLAY, 5), false);
        require(dock.insertNull(docked), "dock refused Null");
        long automated;
        try (Transaction transaction = Transaction.openOuter()) {
            automated = dock.getItemStorage(Direction.UP).extract(ItemVariant.of(Items.CLAY), 64, transaction);
            transaction.commit();
        }
        require(automated == 4, "dock automation with Auto-Export off did not take all but the Keep 1 item");
        try (Transaction transaction = Transaction.openOuter()) {
            automated = dock.getItemStorage(Direction.UP).extract(ItemVariant.of(Items.CLAY), 64, transaction);
            transaction.commit();
        }
        require(automated == 0, "dock automation took the kept item");
        ItemStack held = new ItemStack(ModContent.DEEP_NULLS[2].get());
        IItemHandler capability = ((DeepNullItem) held.getItem()).createHandler(held);
        capability.insertItem(0, new ItemStack(Items.CLAY, 5), false);
        require(capability.extractItem(0, 64, false).getCount() == 4, "held capability ignored Keep 1");
    }
    private void modeClicks() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.STONE, 3), false);
        handler.insertItem(1, new ItemStack(Items.DIRT, 3), false);
        player.containerMenu = new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.byId(2));
        dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.apply(player, 0, dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.CYCLE_EXTRACTION_FORWARD);
        require(handler.getExtractionMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16, "Ctrl+click did not cycle forward");
        dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.apply(player, 0, dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.CYCLE_EXTRACTION_BACKWARD);
        dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.apply(player, 0, dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.CYCLE_EXTRACTION_BACKWARD);
        require(handler.getExtractionMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_ALL, "Ctrl+right-click did not cycle back");
        dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.apply(player, 0, dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.CYCLE_PLACEMENT_BACKWARD);
        require(handler.getPlacementMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemPlacementMode.KEEP_ALL, "P+right-click did not cycle back");
        require(dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.apply(player, 1, dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.SELECT)
                && bag.getTag().getInt(DeepNullItem.SELECTED_SLOT_TAG) == 1, "Alt+click did not select");
        require(!dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.apply(player, 5, dev.deepdaddyttv.deepnullreforged.network.MenuSlotActionPacket.SELECT), "selected an empty slot");
        // Placement Keep 1 (default) leaves the last block in the Null.
        handler.extractItemIgnoreExtractionMode(1, 2, false);
        handler.setExtractionMode(1, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_NONE);
        require(handler.getPlaceableAmount(1) == 0 && handler.getPlaceableAmount(0) == 0, "placement ignored its kept amount");
        Level world = mock(Level.class);
        UseOnContext context = mock(UseOnContext.class);
        when(context.getPlayer()).thenReturn(player);
        when(context.getItemInHand()).thenReturn(bag);
        when(context.getLevel()).thenReturn(world);
        require(bag.getItem().useOn(context) == net.minecraft.world.InteractionResult.PASS, "placed the kept block");
    }
    private void installMessage() {
        Player player = player();
        Level world = mock(Level.class);
        player.level = world;
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[4].get());
        ItemStack upgrade = new ItemStack(ModContent.UPGRADES.get("energy_upgrade").get());
        when(player.getMainHandItem()).thenReturn(bag);
        when(player.getOffhandItem()).thenReturn(upgrade);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        when(player.blockPosition()).thenReturn(net.minecraft.core.BlockPos.ZERO);
        when(player.getCommandSenderWorld()).thenReturn(world);
        dev.deepdaddyttv.deepnullreforged.DeepNullEvents.installOffhandUpgrade(player);
        require(upgrade.isEmpty() && DeepNullData.hasUpgrade(bag, "energy_upgrade"), "upgrade not installed and consumed");
        ArgumentCaptor<net.minecraft.network.chat.Component> message = ArgumentCaptor.forClass(net.minecraft.network.chat.Component.class);
        verify(player).displayClientMessage(message.capture(), eq(false));
        require(message.getValue() instanceof net.minecraft.network.chat.TranslatableComponent
                && "upgrade.energy_upgrade.installed".equals(((net.minecraft.network.chat.TranslatableComponent) message.getValue()).getKey()),
                "install message was " + message.getValue());
    }
    private void savedCountByte() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.CLAY, 128), false);
        handler.insertItem(1, new ItemStack(Items.DIRT, 40), false);
        net.minecraft.nbt.ListTag items = handler.serializeNBT().getList("Items", 10);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag entry = items.getCompound(i);
            int extended = entry.getInt("ExtendedCount");
            require(entry.getByte("Count") == Math.min(extended, 127), "Count byte " + entry.getByte("Count") + " for " + extended);
        }
        ItemStack reloaded = ItemStack.of(bag.save(new CompoundTag()));
        DeepNullItemHandler after = ((DeepNullItem) reloaded.getItem()).createHandler(reloaded);
        require(after.getStackInSlot(0).getCount() == 128 && after.getStackInSlot(1).getCount() == 40, "counts changed on reload");
    }
    private void fluidCoherence() {
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        IFluidHandler cached = ((DampNullItem) bag.getItem()).createHandler(bag);
        DampNullFluidHandler direct = ((DampNullItem) bag.getItem()).createHandler(bag);
        direct.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
        cached.fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE);
        direct.drain(new FluidStack(Fluids.WATER, 250), EXECUTE);
        ItemStack saved = ItemStack.of(bag.save(new CompoundTag()));
        IFluidHandler restored = ((DampNullItem) saved.getItem()).createHandler(saved);
        require(restored.drain(new FluidStack(Fluids.WATER, 1000), SIMULATE).getAmount() == 750, "water lost");
        require(restored.drain(new FluidStack(Fluids.LAVA, 1000), SIMULATE).getAmount() == 1000, "lava lost");
    }
    private void replacedTags() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        DeepNullItemHandler cached = ((DeepNullItem) bag.getItem()).createHandler(bag);
        cached.insertItem(0, new ItemStack(Items.CLAY, 500000), false);
        ItemStack changed = bag.copy();
        ((DeepNullItem) changed.getItem()).createHandler(changed).extractItem(0, 64, false);
        bag.setTag(changed.getTag().copy());
        require(cached.getStackInSlot(0).getCount() == 499936, "item capability ignored replaced tag");
        cached.insertItem(1, new ItemStack(Items.DIRT, 1), false);
        require(((DeepNullItem) bag.copy().getItem()).createHandler(bag.copy()).getStackInSlot(0).getCount() == 499936,
                "item mutation overwrote replaced tag");
        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler fluids = ((DampNullItem) damp.getItem()).createHandler(damp);
        fluids.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
        ItemStack updated = damp.copy();
        ((DampNullItem) updated.getItem()).createHandler(updated).drain(250, EXECUTE);
        damp.setTag(updated.getTag().copy());
        require(fluids.drain(1000, SIMULATE).getAmount() == 750, "fluid capability ignored replaced tag");
        damp.setTag(new CompoundTag());
        require(fluids.drain(1000, SIMULATE).isEmpty(), "cleared tag retained fluid");
    }
    private void fluidBoundaries() {
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler fluids = ((DampNullItem) bag.getItem()).createHandler(bag);
        FluidStack tagged = new FluidStack(Fluids.WATER, 17000);
        tagged.getOrCreateTag().putString("variant", "test");
        require(fluids.fill(tagged, SIMULATE) == 17000, "simulated fill rejected");
        require(fluids.drain(Integer.MAX_VALUE, SIMULATE).isEmpty(), "simulation changed storage");
        require(fluids.fill(tagged, EXECUTE) == 17000 && tagged.getAmount() == 17000, "fill changed caller fluid");
        require(fluids.drain(new FluidStack(Fluids.WATER, 1000), EXECUTE).isEmpty(), "mixed distinct fluid tags");
        fluids.getFluidInTank(0).setAmount(1);
        require(fluids.drain(Integer.MAX_VALUE, SIMULATE).getAmount() == 17000, "getter exposed mutable storage");
        int capacity = fluids.getTanks() * fluids.getTankCapacity(0);
        FluidStack large = tagged.copy();
        large.setAmount(Integer.MAX_VALUE);
        require(fluids.fill(large, SIMULATE) == capacity - 17000, "simulated capacity incorrect");
        require(fluids.fill(large, EXECUTE) == capacity - 17000, "fill capacity incorrect");
        require(fluids.fill(tagged, EXECUTE) == 0, "full tank accepted fluid");
        require(fluids.drain(0, EXECUTE).isEmpty(), "zero drain changed fluid");
        require(fluids.drain(Integer.MAX_VALUE, EXECUTE).getAmount() == capacity, "full drain incorrect");
        ItemStack creative = new ItemStack(ModContent.DAMP_NULLS[6].get());
        DampNullFluidHandler infinite = ((DampNullItem) creative.getItem()).createHandler(creative);
        infinite.fill(tagged, EXECUTE);
        require(infinite.drain(Integer.MAX_VALUE, EXECUTE).getAmount() == Integer.MAX_VALUE, "creative output capped");
        require(infinite.drain(1000, SIMULATE).getAmount() == 1000, "creative seed consumed");
    }
    private void tankTransfer(boolean creative, boolean client) {
        tankTransfer(creative, client, 0, 4000, client ? 4000 : 0);
    }
    private void transferBoundaries() {
        for (boolean creative : new boolean[]{false, true}) {
            tankTransfer(creative, false, 143500, 4000, 3500);
            tankTransfer(creative, false, 1000, 0, 1000);
            tankTransfer(creative, false, 144000, 10000, 10000);
        }
    }
    private void tankTransfer(boolean creative, boolean client, int initialStored, int initialSource, int finalSource) {
        Player player = player();
        player.abilities.instabuild = creative;
        Level world = mock(Level.class);
        field(world, Level.class, "isClientSide", client);
        player.level = world;
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        ((DampNullItem) bag.getItem()).createHandler(bag).fill(new FluidStack(Fluids.WATER, initialStored), EXECUTE);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        FluidTank source = new FluidTank(10000);
        source.fill(new FluidStack(Fluids.WATER, initialSource), EXECUTE);
        BlockEntity tile = mock(BlockEntity.class);
        when(tile.getType()).thenReturn((BlockEntityType) BlockEntityType.FURNACE);
        TEST_TANKS.put(tile, source);
        // A furnace stands in for another mod's tank: the test fallback provider finds the tank by its block entity.
        when(world.getBlockState(BlockPos.ZERO)).thenReturn(Blocks.FURNACE.defaultBlockState());
        when(world.getBlockEntity(BlockPos.ZERO)).thenReturn(tile);
        UseOnContext context = mock(UseOnContext.class);
        when(context.getPlayer()).thenReturn(player);
        when(context.getLevel()).thenReturn(world);
        when(context.getItemInHand()).thenReturn(bag);
        when(context.getHand()).thenReturn(InteractionHand.MAIN_HAND);
        when(context.getClickedPos()).thenReturn(BlockPos.ZERO);
        when(context.getClickedFace()).thenReturn(Direction.UP);
        bag.getItem().useOn(context);
        // If the interaction replaced the held stack, inspect that actual result.
        ItemStack held = bag;
        if (!mockingDetails(player).getInvocations().isEmpty()) {
            for (org.mockito.invocation.Invocation invocation : mockingDetails(player).getInvocations()) {
                if (invocation.getMethod().getName().equals("setItemInHand")) held = (ItemStack) invocation.getArgument(1);
            }
        }
        int stored = ((DampNullItem) held.getItem()).createHandler(held).drain(Integer.MAX_VALUE, SIMULATE).getAmount();
        require(stored + source.getFluidAmount() == initialStored + initialSource, "tank interaction destroyed fluid");
        require(source.getFluidAmount() == finalSource, "wrong logical-side transfer or amount");
    }
    private void fluidOverflow() {
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        for (int i = 0; i < 17; i++) require(handler.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 1000, "pickup " + i + " refused");
        require(handler.getFluidInTank(0).getAmount() == 16000 && handler.getFluidInTank(1).getAmount() == 1000, "matching tank packing");
        require(handler.drain(new FluidStack(Fluids.WATER, 17000), SIMULATE).getAmount() == 17000, "cross-tank simulated drain");
        require(handler.drain(new FluidStack(Fluids.WATER, 17000), EXECUTE).getAmount() == 17000, "cross-tank drain");
        require(handler.drain(1, SIMULATE).isEmpty(), "drain left phantom fluid");
    }
    private void dockBreak() {
        Level world = mock(Level.class);
        field(world, Level.class, "random", new Random(1));
        when(world.getGameRules()).thenReturn(new GameRules());
        for (boolean damp : new boolean[]{false, true}) {
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            ItemStack bag = new ItemStack(damp ? ModContent.DAMP_NULLS[5].get() : ModContent.DEEP_NULLS[5].get());
            bag.getOrCreateTag().putString("RegressionMarker", "keep me");
            if (damp) ((DampNullItem) bag.getItem()).createHandler(bag).fill(new FluidStack(Fluids.WATER, 500000), EXECUTE);
            else ((DeepNullItem) bag.getItem()).createHandler(bag).insertItem(0, new ItemStack(Items.CLAY, 500000), false);
            ItemStack expected = bag.copy();
            require(dock.insertNull(bag), "dock insertion failed");
            require(bag.isEmpty(), "dock duplicated inserted Null");
            CompoundTag saved = dock.save(new CompoundTag());
            DeepNullDockBlockEntity loaded = new DeepNullDockBlockEntity();
            loaded.load(ModContent.DEEP_NULL_DOCK.get().defaultBlockState(), saved);
            when(world.getBlockEntity(BlockPos.ZERO)).thenReturn(loaded);
            clearInvocations(world);
            ModContent.DEEP_NULL_DOCK.get().onRemove(ModContent.DEEP_NULL_DOCK.get().defaultBlockState(), world, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), false);
            ArgumentCaptor<Entity> drop = ArgumentCaptor.forClass(Entity.class);
            verify(world, times(1)).addFreshEntity(drop.capture());
            require(ItemStack.matches(expected, ((ItemEntity) drop.getValue()).getItem()), "dock dropped a different Null");
            require(loaded.getNull().isEmpty(), "dock did not consume drop");
            ModContent.DEEP_NULL_DOCK.get().onRemove(ModContent.DEEP_NULL_DOCK.get().defaultBlockState(), world, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), false);
            verify(world, times(1)).addFreshEntity(any(Entity.class));
        }
    }

    // ---- Null Workbench ----
    private static NullWorkbenchBlockEntity workbench() {
        BlockState state = ModContent.NULL_WORKBENCH.get().defaultBlockState();
        Level level = mock(Level.class);
        when(level.getBlockState(any(BlockPos.class))).thenReturn(state);
        NullWorkbenchBlockEntity bench = new NullWorkbenchBlockEntity();
        bench.setLevelAndPosition(level, BlockPos.ZERO);
        field(bench, BlockEntity.class, "blockState", state);
        return bench;
    }
    private static void tick(NullWorkbenchBlockEntity bench, int ticks) {
        for (int i = 0; i < ticks; i++) bench.tick();
    }
    private void workbenchCraft() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        items.insertItem(0, new ItemStack(Items.REDSTONE, 20), false);
        items.insertItem(1, new ItemStack(Items.COAL_BLOCK, 10), false);
        items.insertItem(2, new ItemStack(Items.GLASS), false);
        items.insertItem(3, new ItemStack(Items.RED_DYE), false);
        tick(bench, 71);
        require(items.getStackInSlot(4).isEmpty() && bench.getCraftProgress() == 71, "crafted before 72 ticks");
        tick(bench, 1);
        require(items.getStackInSlot(4).getItem() == ModContent.DEEP_NULLS[0].get(), "no Redstone DeepNull made");
        require(items.getStackInSlot(0).getCount() == 4 && items.getStackInSlot(1).isEmpty()
                && items.getStackInSlot(2).isEmpty() && items.getStackInSlot(3).isEmpty(), "wrong ingredients used");
        tick(bench, 100);
        require(items.getStackInSlot(4).getCount() == 1, "crafted without a full recipe");
        items.extractItem(4, 1, false);
        items.insertItem(0, new ItemStack(ModContent.DEEP_NULLS[2].get()), false);
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
        items.insertItem(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()), false);
        tick(bench, 72);
        require(items.getStackInSlot(4).getItem() == ModContent.DAMP_NULLS[2].get(), "no Iron DampNull made");
        items.insertItem(0, new ItemStack(Items.DIAMOND, 16), false);
        items.insertItem(1, new ItemStack(Items.COAL_BLOCK, 10), false);
        items.insertItem(2, new ItemStack(Items.GLASS_PANE), false);
        items.insertItem(3, new ItemStack(Items.CYAN_DYE), false);
        tick(bench, 72);
        require(items.getStackInSlot(4).getItem() == ModContent.DAMP_NULLS[2].get(), "crafted onto a different output");
        items.extractItem(4, 1, false);
        tick(bench, 72);
        require(items.getStackInSlot(4).getItem() == ModContent.PANELS[4].get() && items.getStackInSlot(4).getCount() == 5, "no Diamond panels made");
    }
    private void workbenchSync() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        ItemStack source = new ItemStack(ModContent.DEEP_NULLS[4].get());
        DeepNullItemHandler sourceHandler = ((DeepNullItem) source.getItem()).createHandler(source);
        sourceHandler.insertItem(3, new ItemStack(Items.COBBLESTONE, 100), false);
        sourceHandler.setExtractionMode(3, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_ALL);
        sourceHandler.setExtractionMode(7, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_64);
        source.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 3);
        DeepNullData.setFlag(source, DeepNullData.AUTO_PICKUP, false);
        DeepNullStyle.setStyle(source, 0x123456, 0x654321, StyleGlassVariant.PICKAXE);
        require(!items.insertItem(5, new ItemStack(Items.DIRT), true).isEmpty(), "Null slot took dirt");
        items.insertItem(5, source.copy(), false);
        items.insertItem(6, new ItemStack(ModContent.SYNCHRONIZER.get()), false);
        require(!bench.canRestore() && bench.startBackup(), "backup did not start");
        tick(bench, 60);
        ItemStack synchronizer = items.getStackInSlot(8);
        require(SynchronizerItem.hasConfiguration(synchronizer) && SynchronizerItem.matchesNullType(synchronizer, false), "Synchronizer holds no DeepNull settings");
        require(ItemStack.matches(items.getStackInSlot(7), source), "backup changed the Null");
        require(items.getStackInSlot(5).isEmpty() && items.getStackInSlot(6).isEmpty(), "inputs not moved to outputs");

        ItemStack target = new ItemStack(ModContent.DEEP_NULLS[4].get());
        DeepNullItemHandler targetHandler = ((DeepNullItem) target.getItem()).createHandler(target);
        targetHandler.insertItem(3, new ItemStack(Items.DIRT, 7), false);
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(8, ItemStack.EMPTY);
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(7, ItemStack.EMPTY);
        items.insertItem(5, target, false);
        items.insertItem(6, synchronizer.copy(), false);
        require(bench.startRestore(), "restore did not start");
        tick(bench, 59);
        require(items.getStackInSlot(7).isEmpty(), "restore finished early");
        tick(bench, 1);
        ItemStack restored = items.getStackInSlot(7);
        DeepNullItemHandler restoredHandler = ((DeepNullItem) restored.getItem()).createHandler(restored);
        require(restoredHandler.getStackInSlot(3).getItem() == Items.DIRT && restoredHandler.getStackInSlot(3).getCount() == 7, "restore changed contents");
        require(restoredHandler.getExtractionMode(3) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_ALL, "extraction mode not restored");
        require(restoredHandler.getExtractionMode(7) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_64, "empty slot's extraction mode not restored");
        require(restored.getTag().getInt(DeepNullItem.SELECTED_SLOT_TAG) == 3 && !DeepNullData.isAutoPickupEnabled(restored), "toggles not restored");
        require(DeepNullStyle.frameColor(restored) == 0x123456 && DeepNullStyle.variant(restored) == StyleGlassVariant.PICKAXE, "style not restored");
        require(SynchronizerItem.hasConfiguration(items.getStackInSlot(8)), "restore used up the Synchronizer settings");

        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[4].get());
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(7, ItemStack.EMPTY);
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(6, items.getStackInSlot(8).copy());
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(8, ItemStack.EMPTY);
        items.insertItem(5, damp, false);
        require(!bench.canRestore(), "DeepNull settings restore onto a DampNull");
    }
    private void workbenchStyle() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        items.insertItem(5, new ItemStack(ModContent.DEEP_NULLS[1].get()), false);
        require(DeepNullStyle.modelValue(items.getStackInSlot(5)) == 0.0F, "plain Null uses styled model");
        require(!items.insertItem(9, new ItemStack(Items.DIRT), true).isEmpty(), "style slot took dirt");
        items.insertItem(9, new ItemStack(Items.CREEPER_HEAD, 2), false);
        require(bench.applyStyleColors(0xFF0000, 0x00FF00), "style not applied");
        ItemStack styled = items.getStackInSlot(5);
        require(DeepNullStyle.variant(styled) == StyleGlassVariant.CREEPER && DeepNullStyle.glassColor(styled) == 0x00FF00
                && DeepNullStyle.modelValue(styled) == StyleGlassVariant.CREEPER.modelValue(), "creeper style missing");
        require(items.getStackInSlot(9).getCount() == 1, "modifier not consumed once");
        require(bench.resetStyleColors() && !DeepNullStyle.hasCustomStyle(items.getStackInSlot(5)) && !items.getStackInSlot(5).hasTag(), "reset left style data");
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(5, new ItemStack(ModContent.DAMP_NULLS[1].get()));
        require(!bench.applyStyleColors(0xFF0000, 0x00FF00), "creeper glass applied to a DampNull");
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) items).setStackInSlot(9, new ItemStack(Items.COD));
        require(bench.applyStyleColors(0xFFFFFF, 0x0000FF) && DeepNullStyle.variant(items.getStackInSlot(5)) == StyleGlassVariant.FISH, "fish glass missing");
    }
    private void workbenchAutomation() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        BlockState state = bench.getBlockState();
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant> storage =
                bench.getAutomationStorage();
        require(storage != null, "workbench exposes no item storage");
        try (Transaction tx = Transaction.openOuter()) {
            require(storage.insert(ItemVariant.of(Items.REDSTONE), 16, tx) == 16, "inputs refused redstone");
            require(storage.insert(ItemVariant.of(Items.COAL_BLOCK), 10, tx) == 10, "inputs refused coal");
            storage.insert(ItemVariant.of(Items.GLASS), 1, tx);
            storage.insert(ItemVariant.of(Items.RED_DYE), 1, tx);
            tx.commit();
        }
        tick(bench, 30);
        try (Transaction tx = Transaction.openOuter()) {
            storage.insert(ItemVariant.of(Items.REDSTONE), 1, tx);
        }
        require(bench.getCraftProgress() == 30 && items.getStackInSlot(0).getCount() == 16, "aborted insert changed the machine");
        tick(bench, 42);
        try (Transaction tx = Transaction.openOuter()) {
            require(storage.extract(ItemVariant.of(ModContent.DEEP_NULLS[0].get()), 1, tx) == 1, "output not extractable");
            tx.commit();
        }
        require(items.getStackInSlot(4).isEmpty(), "output still present");
        items.insertItem(5, new ItemStack(ModContent.DEEP_NULLS[0].get()), false);
        try (Transaction tx = Transaction.openOuter()) {
            require(storage.extract(ItemVariant.of(ModContent.DEEP_NULLS[0].get()), 1, tx) == 0, "automation pulled the styled Null");
        }
    }

    // ---- Docking station ----
    private void dockAutoExport() {
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        try (Transaction tx = Transaction.openOuter()) {
            require(dock.getItemStorage(Direction.UP).insert(ItemVariant.of(ModContent.DEEP_NULLS[2].get()), 1, tx) == 1, "empty dock refused a Null from a hopper");
            tx.commit();
        }
        require(dock.getNull().getItem() == ModContent.DEEP_NULLS[2].get(), "hopper did not dock the Null");
        try (Transaction tx = Transaction.openOuter()) {
            require(dock.getItemStorage(Direction.UP).insert(ItemVariant.of(Items.CLAY), 10, tx) == 10, "docked Null refused items");
            tx.commit();
        }
        try (Transaction tx = Transaction.openOuter()) {
            require(dock.getItemStorage(Direction.UP).extract(ItemVariant.of(Items.CLAY), 10, tx) == 9, "a hopper could not pull past Keep 1 with Auto-Export off");
        }
        dock.setAutoExportEnabled(true);
        try (Transaction tx = Transaction.openOuter()) {
            require(dock.getItemStorage(Direction.UP).extract(ItemVariant.of(Items.CLAY), 10, tx) == 9, "Auto-Export ignored Keep 1");
        }
        // Storage mods see stored minus Keep; with networkedStorageCompatibility off they see the full amount.
        IItemHandler view = dock.getAutomationItems();
        require(view.getStackInSlot(0).getCount() == 9, "automation saw the kept clay");
        DeepNullConfig.setNetworkedStorageCompatibilityForTests(false);
        try {
            require(view.getStackInSlot(0).getCount() == 10, "networkedStorageCompatibility off still hid the kept clay");
            require(view.extractItem(0, 64, true).getCount() == 9, "networkedStorageCompatibility off let automation take the kept clay");
        } finally {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setNetworkedStorageCompatibilityForTests(true);
        }
        // Writing back the visible part keeps the hidden kept item.
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) view).setStackInSlot(0, ItemStack.EMPTY);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 1, "writing the visible slot dropped the kept clay");
        ((dev.deepdaddyttv.deepnullreforged.platform.items.IItemHandlerModifiable) view).setStackInSlot(0, new ItemStack(Items.CLAY, 4));
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 5, "writing the visible slot lost the kept clay");
        CompoundTag saved = dock.save(new CompoundTag());
        DeepNullDockBlockEntity loaded = new DeepNullDockBlockEntity();
        loaded.load(ModContent.DEEP_NULL_DOCK.get().defaultBlockState(), saved);
        require(loaded.isAutoExportEnabled(), "Auto-Export not saved");

        DeepNullDockBlockEntity damp = new DeepNullDockBlockEntity();
        ItemStack dampNull = new ItemStack(ModContent.DAMP_NULLS[2].get());
        ((DampNullItem) dampNull.getItem()).createHandler(dampNull).fill(new FluidStack(Fluids.WATER, 5000), EXECUTE);
        require(damp.insertNull(dampNull), "dock refused DampNull");
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> fluids = damp.getFluidStorage(Direction.UP);
        require(fluids != null, "docked DampNull exposes no fluids");
        try (Transaction tx = Transaction.openOuter()) {
            require(fluids.extract(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER), 81000, tx) == 81000, "a pipe could not drain with Auto-Export off");
            require(fluids.insert(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER), 81000, tx) == 81000, "docked DampNull refused fluid");
        }
        damp.setAutoExportEnabled(true);
        try (Transaction tx = Transaction.openOuter()) {
            require(fluids.extract(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER), 81000, tx) == 81000, "Auto-Export did not drain fluid");
        }

        DeepNullDockBlockEntity energy = new DeepNullDockBlockEntity();
        ItemStack charged = new ItemStack(ModContent.DEEP_NULLS[4].get());
        DeepNullData.addUpgrade(charged, "energy_upgrade");
        ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).receiveEnergy(1000, false);
        energy.insertNull(charged);
        require(team.reborn.energy.Energy.valid(energy), "dock exposes no energy");
        require(team.reborn.energy.Energy.of(energy).getMaxOutput() > 0, "a machine could not draw energy with Auto-Export off");
        require(team.reborn.energy.Energy.of(energy).getMaxInput() > 0, "the dock took no energy in with Auto-Export off");
        energy.setAutoExportEnabled(true);
        // While it pushes, the dock takes no energy back (a battery that sends to its neighbours would undo it).
        int before = ((DeepNullItem) energy.getNull().getItem()).createEnergyStorage(energy.getNull()).getEnergyStored();
        require(team.reborn.energy.Energy.of(energy).getMaxInput() == 0
                && team.reborn.energy.Energy.of(energy).insert(500) == 0
                && ((DeepNullItem) energy.getNull().getItem()).createEnergyStorage(energy.getNull()).getEnergyStored() == before,
                "an Auto-Export dock accepted energy back");
        require(team.reborn.energy.Energy.of(energy).getMaxOutput() > 0, "Auto-Export did not open energy output: stored " + team.reborn.energy.Energy.of(energy).getEnergy() + " cap " + DeepNullConfig.getEnergyCapacity(DeepNullTier.GOLD) + " rate " + DeepNullConfig.getEnergyTransfer(DeepNullTier.GOLD));
    }
    private static final BlockPos EXPORT_TARGET = new BlockPos(0, 1, 0);
    private static final java.util.concurrent.atomic.AtomicReference<Object> EXPORT_SINK = new java.util.concurrent.atomic.AtomicReference<Object>();
    private static boolean exportLookupsRegistered;

    @SuppressWarnings("unchecked")
    private static void registerExportLookups() {
        if (exportLookupsRegistered) return;
        exportLookupsRegistered = true;
        net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.registerFallback((world, pos, state, be, side) ->
                pos.equals(EXPORT_TARGET) && EXPORT_SINK.get() instanceof net.minecraft.world.Container
                        ? net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage.of((net.minecraft.world.Container) EXPORT_SINK.get(), side) : null);
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerFallback((world, pos, state, be, side) ->
                pos.equals(EXPORT_TARGET) && EXPORT_SINK.get() instanceof net.fabricmc.fabric.api.transfer.v1.storage.Storage
                        ? (net.fabricmc.fabric.api.transfer.v1.storage.Storage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>) EXPORT_SINK.get() : null);
    }

    private void missingSelectedTagReadsSlotZero() {
        // As made by /give or /item: contents, but no SelectedSlot key.
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        DeepNullItem item = (DeepNullItem) bag.getItem();
        item.createHandler(bag).insertItem(0, new ItemStack(Items.COBBLESTONE, 32), false);
        bag.getOrCreateTag().remove(DeepNullItem.SELECTED_SLOT_TAG);
        require(!bag.getTag().contains(DeepNullItem.SELECTED_SLOT_TAG), "SelectedSlot tag still present");
        DeepNullItemHandler handler = item.createHandler(bag);
        require(handler.getSelectedSlot() == 0, "missing tag read as slot " + handler.getSelectedSlot());
        int hudSlot = Math.max(0, Math.min(handler.getSlots() - 1, bag.getOrCreateTag().getInt(DeepNullItem.SELECTED_SLOT_TAG)));
        require(hudSlot == 0 && handler.getStackInSlot(hudSlot).getCount() == 32,
                "HUD peek found nothing selected: slot " + hudSlot + " holds " + handler.getStackInSlot(hudSlot));
    }

    /** Picks up {@code incoming} with a compressing Null at slot 0; returns what stays on the ground. */
    private static int compressingPickup(ItemStack bag, ItemStack incoming, int size, ItemStack result) {
        Player player = player();
        Level world = mock(Level.class);
        player.level = world;
        net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
        when(world.getRecipeManager()).thenReturn(recipes);
        net.minecraft.world.item.crafting.CraftingRecipe recipe = mock(net.minecraft.world.item.crafting.CraftingRecipe.class);
        when(recipe.assemble(any())).thenAnswer(call -> result.copy());
        final Item input = incoming.getItem();
        when(recipes.getRecipeFor(any(), any(), eq(world))).thenAnswer(call -> {
            net.minecraft.world.Container grid = call.getArgument(1);
            return grid.getContainerSize() == size * size && grid.getItem(0).getItem() == input
                    ? java.util.Optional.of(recipe) : java.util.Optional.empty();
        });
        player.inventory.setItem(0, bag);
        ItemEntity entity = mock(ItemEntity.class);
        when(entity.getItem()).thenReturn(incoming);
        return dev.deepdaddyttv.deepnullreforged.DeepNullEvents.onPickup(player, entity) ? 0 : incoming.getCount();
    }

    private void compressionWithoutRoom() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            for (boolean voids : new boolean[]{false, true}) {
                setConfig("serverVoidFullItemsOnPickup", voids);
                // Room for no blocks, 3 blocks and every block the 64 ingots make.
                for (int room : new int[]{0, 3, 7}) {
                    ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
                    DeepNullData.addUpgrade(bag, "basic_compression_upgrade");
                    DeepNullData.addUpgrade(bag, "advanced_compression_upgrade");
                    DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                    int blocks = handler.getSlotLimit(1) - room;
                    handler.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 64));
                    handler.setStackInSlot(1, new ItemStack(Items.IRON_BLOCK, blocks));
                    int ground = compressingPickup(bag, new ItemStack(Items.IRON_INGOT, 64), 3, new ItemStack(Items.IRON_BLOCK));
                    int ingots = handler.getStackInSlot(0).getCount();
                    int made = handler.getStackInSlot(1).getCount() - blocks;
                    require(ground == 0 && made == room && ingots == 128 - room * 9, "room for " + room + " blocks: made " + made
                            + ", " + ingots + " ingots stored, " + ground + " left on the ground");
                }
            }
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }

    private void compressionPartialCraft() {
        // 4 stone make 4 stone bricks. With room for 6 bricks only one craft fits; the other 12 stone stay stone.
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
        DeepNullData.addUpgrade(bag, "basic_compression_upgrade");
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        int bricks = handler.getSlotLimit(1) - 6;
        handler.setStackInSlot(0, new ItemStack(Items.STONE, 64));
        handler.setStackInSlot(1, new ItemStack(Items.STONE_BRICKS, bricks));
        int ground = compressingPickup(bag, new ItemStack(Items.STONE, 16), 2, new ItemStack(Items.STONE_BRICKS, 4));
        int stone = handler.getStackInSlot(0).getCount();
        int made = handler.getStackInSlot(1).getCount() - bricks;
        require(ground == 0 && made == 4 && stone == 64 + 12, "16 stone became " + made + " bricks and " + (stone - 64) + " stone, "
                + ground + " left on the ground");
    }

    private void heldNullSharedAccessors() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        DeepNullData.addUpgrade(bag, "energy_upgrade");
        player.inventory.setItem(0, bag);
        DeepNullItem item = (DeepNullItem) bag.getItem();
        // Every accessor is opened before anything changes, so a stale copy would overwrite the others' changes.
        DeepNullItemHandler first = item.createHandler(player.inventory.getItem(0));
        DeepNullItemHandler second = item.createHandler(player.inventory.getItem(0));
        dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage energyA =
                new dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage(bag, item.getTier());
        dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage energyB =
                new dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage(bag, item.getTier());
        first.insertItem(1, new ItemStack(Items.DIAMOND, 500000), false);
        int charged = energyA.receiveEnergy(1000, false);
        second.insertItem(2, new ItemStack(Items.DIRT, 8), false);
        second.setExtractionMode(2, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_NONE);
        charged += energyB.receiveEnergy(500, false);
        require(first.extractItem(2, 8, false).getCount() == 8, "the first accessor missed the second's items or settings");
        require(second.extractItem(2, 8, false).isEmpty(), "extracted items could be taken twice");
        DeepNullItemHandler reloaded = item.createHandler(ItemStack.of(bag.save(new CompoundTag())));
        require(reloaded.getStackInSlot(1).getCount() == 500000 && reloaded.getStackInSlot(2).isEmpty(), "held items were overwritten");
        require(charged == 1500 && energyA.getEnergyStored() == 1500 && energyA.extractEnergy(1500, false) == 1500
                && energyB.extractEnergy(1500, false) == 0, "held energy was overwritten");

        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[5].get());
        DampNullItem dampItem = (DampNullItem) damp.getItem();
        dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler tanksA = dampItem.createHandler(damp);
        dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler tanksB = dampItem.createHandler(damp);
        require(tanksA.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 1000, "first fill");
        require(tanksB.fill(new FluidStack(Fluids.WATER, 2000), EXECUTE) == 2000, "second fill");
        require(tanksB.fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE) == 1000, "lava fill");
        require(tanksA.drain(new FluidStack(Fluids.WATER, 5000), EXECUTE).getAmount() == 3000, "held fluid was overwritten");
        require(tanksB.drain(new FluidStack(Fluids.WATER, 5000), EXECUTE).isEmpty(), "drained fluid could be drained twice");
        require(dampItem.createHandler(ItemStack.of(damp.save(new CompoundTag()))).drain(5000, SIMULATE).getAmount() == 1000, "the other tank was lost");
    }

    private void enderSimulationCreatesNothing() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            CompoundTag storage = new CompoundTag();
            net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(36, ItemStack.EMPTY);
            items.set(0, new ItemStack(Items.IRON_BLOCK));
            items.set(1, new ItemStack(Items.STONE_BRICKS));
            storage.put("Items", EnderLink.writeItems(items));
            EnderChannels.Channel channel = EnderChannels.get().create(false, DeepNullTier.GOLD, null, BlockPos.ZERO);
            channel.setStorage(storage);
            ItemStack card = enderCard();
            EnderUpgradeItem.setChannel(card, channel.id(), false, DeepNullTier.GOLD);
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
            require(DeepNullUpgrades.installStack(bag, card), "the linked card did not install");
            DeepNullData.addUpgrade(bag, "advanced_compression_upgrade");
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            DeepNullItemHandler other = ((DeepNullItem) bag.getItem()).createHandler(bag);
            require(handler.getStackInSlot(0).getCount() == 1, "the Null does not show the channel");

            // A trial leaves the shared storage exactly as it was.
            CompoundTag before = channel.storage().copy();
            require(handler.canAcceptMatching(new ItemStack(Items.IRON_BLOCK, 5)), "trial refused");
            require(handler.insertItem(5, new ItemStack(Items.IRON_BLOCK, 5), true).isEmpty(), "trial into an empty slot refused");
            require(handler.extractItemIgnoreExtractionMode(0, 1, true).getCount() == 1, "trial extraction refused");
            require(channel.storage().equals(before), "a simulated insert was saved to the channel");

            require(compressingPickup(bag, new ItemStack(Items.IRON_INGOT, 9), 3, new ItemStack(Items.IRON_BLOCK)) == 0, "nine ingots were not taken");
            require(channelCount(channel, Items.IRON_BLOCK) == 2, "nine ingots made " + (channelCount(channel, Items.IRON_BLOCK) - 1) + " blocks");
            require(other.getStackInSlot(0).getCount() == 2, "a second accessor missed the change");

            // Auto-Smelting: 3 cobblestone smelt into exactly 3 stone bricks (stand-in recipe).
            DeepNullData.addUpgrade(bag, "auto_smelting_upgrade");
            require(smeltingPickup(bag, new ItemStack(Items.COBBLESTONE, 3), new ItemStack(Items.STONE_BRICKS)) == 0, "the smelted items were not all taken");
            require(channelCount(channel, Items.STONE_BRICKS) == 4, "3 items smelted into " + (channelCount(channel, Items.STONE_BRICKS) - 1));

            // Stoneworks: every block made uses one cobblestone.
            ItemStack works = new ItemStack(ModContent.DEEP_NULLS[3].get());
            ItemStack copy = enderCard();
            EnderUpgradeItem.setChannel(copy, channel.id(), false, DeepNullTier.GOLD);
            require(DeepNullUpgrades.installStack(works, copy), "the second card did not install");
            DeepNullData.addUpgrade(works, "stoneworks_upgrade");
            DeepNullItemHandler worksHandler = ((DeepNullItem) works.getItem()).createHandler(works);
            worksHandler.insertItem(4, new ItemStack(Items.COBBLESTONE, 40), false);
            dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.setTargetAmount(works, 4);
            require(dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(worksHandler, null,
                    dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water.NONE), "Stoneworks made nothing");
            require(channelCount(channel, Items.DIRT) == 4 && channelCount(channel, Items.GRAVEL) == 4 && channelCount(channel, Items.SAND) == 4
                    && channelCount(channel, Items.COBBLESTONE) == 28, "Stoneworks on a channel did not use one cobblestone per block");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private static int channelCount(EnderChannels.Channel channel, Item item) {
        int total = 0;
        for (ItemStack stack : EnderLink.readItems(channel.storage().getList("Items", 10), 36)) {
            if (stack.getItem() == item) total += stack.getCount();
        }
        return total;
    }

    private static int smeltingPickup(ItemStack bag, ItemStack incoming, ItemStack result) {
        Player player = player();
        Level world = mock(Level.class);
        player.level = world;
        net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
        when(world.getRecipeManager()).thenReturn(recipes);
        net.minecraft.world.item.crafting.SmeltingRecipe recipe = mock(net.minecraft.world.item.crafting.SmeltingRecipe.class);
        when(recipe.getResultItem()).thenReturn(result);
        when(recipes.getRecipeFor(any(), any(), eq(world))).thenAnswer(call ->
                call.getArgument(0) == net.minecraft.world.item.crafting.RecipeType.SMELTING
                        ? java.util.Optional.of(recipe) : java.util.Optional.empty());
        player.inventory.setItem(0, bag);
        ItemEntity entity = mock(ItemEntity.class);
        when(entity.getItem()).thenReturn(incoming);
        return dev.deepdaddyttv.deepnullreforged.DeepNullEvents.onPickup(player, entity) ? 0 : incoming.getCount();
    }

    private void blockedSmeltingStoresRaw() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            for (boolean voids : new boolean[]{false, true}) {
                setConfig("serverVoidFullItemsOnPickup", voids);
                for (int perItem : new int[]{1, 3}) {
                    for (int room : new int[]{0, 5, 192}) {
                        String label = "room for " + room + ", " + perItem + " glass per sand: ";
                        ItemStack bag = smeltingNull(room);
                        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                        int glass = handler.getStackInSlot(1).getCount();
                        int smelted = Math.min(64, room / perItem);
                        int ground = smeltingPickup(bag, new ItemStack(Items.SAND, 64), new ItemStack(Items.GLASS, perItem));
                        require(ground == 0, label + ground + " sand left on the ground");
                        require(handler.getStackInSlot(1).getCount() - glass == smelted * perItem, label + "made " + (handler.getStackInSlot(1).getCount() - glass) + " glass");
                        require(handler.getStackInSlot(0).getCount() - 64 == 64 - smelted, label + "stored " + (handler.getStackInSlot(0).getCount() - 64) + " sand");
                    }
                }
            }
            // Raw items short of room too: five smelt, ten fit raw and the rest stays on the ground.
            setConfig("serverVoidFullItemsOnPickup", false);
            ItemStack tight = smeltingNull(5);
            DeepNullItemHandler handler = ((DeepNullItem) tight.getItem()).createHandler(tight);
            handler.setStackInSlot(0, new ItemStack(Items.SAND, handler.getSlotLimit(0) - 10));
            int ground = smeltingPickup(tight, new ItemStack(Items.SAND, 64), new ItemStack(Items.GLASS));
            require(ground == 49 && handler.getStackInSlot(0).getCount() == handler.getSlotLimit(0)
                    && handler.getStackInSlot(1).getCount() == handler.getSlotLimit(1), "tight Null left " + ground + " sand, expected 49");
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }

    /** An auto-smelting Gold Null with 64 sand in slot 0 and glass in slot 1 with {@code room} spaces left. */
    private static ItemStack smeltingNull(int room) {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
        DeepNullData.addUpgrade(bag, "auto_smelting_upgrade");
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.setStackInSlot(0, new ItemStack(Items.SAND, 64));
        handler.setStackInSlot(1, new ItemStack(Items.GLASS, handler.getSlotLimit(1) - room));
        return bag;
    }

    private void rightClickTakesHalf() {
        // stored, kept, expected in the cursor
        int[][] cases = {{40, 0, 20}, {41, 0, 21}, {1, 0, 1}, {64, 0, 32}, {100, 0, 50}, {500, 0, 64}, {40, 16, 20}, {40, 30, 10}, {40, 1, 20}, {1, 1, 0}, {Integer.MAX_VALUE, 0, 64}};
        for (int[] each : cases) {
            Player player = player();
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            handler.setStackInSlot(0, new ItemStack(Items.DIRT, each[0]));
            handler.setCustomExtractionMinimum(0, each[1]);
            DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.EMERALD);
            menu.clicked(0, 1, ClickType.PICKUP, player);
            int taken = player.inventory.getCarried().getCount();
            require(taken == each[2] && handler.getStackInSlot(0).getCount() == each[0] - taken,
                    "right-click on " + each[0] + " keeping " + each[1] + " took " + taken + ", expected " + each[2]);
        }
        // Creative storage is endless, so its stored count doesn't matter: half a stack.
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[6].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.setStackInSlot(0, new ItemStack(Items.DIRT));
        new DeepNullMenu(1, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.CREATIVE).clicked(0, 1, ClickType.PICKUP, player);
        require(player.inventory.getCarried().getCount() == 32, "creative right-click took " + player.inventory.getCarried().getCount());
    }

    private void filteredPullKeepsItems() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        storage.insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
        storage.insertItem(1, new ItemStack(Items.DIRT, 10), false);
        DeepNullData.addUpgrade(bag, "filter_upgrade");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setStack(bag, false, 0, new ItemStack(Items.COBBLESTONE));

        // The Null holds cobblestone but its blacklist now blocks more of it; the dirt still comes in.
        dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler chest = new dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler(2);
        chest.insertItem(0, new ItemStack(Items.COBBLESTONE, 32), false);
        chest.insertItem(1, new ItemStack(Items.DIRT, 5), false);
        require(NullTransfers.itemsFromTargetMatching(storage, chest), "the allowed item was not pulled");
        require(chest.getStackInSlot(0).getCount() == 32 && chest.getStackInSlot(1).isEmpty()
                && storage.getStackInSlot(0).getCount() == 10 && storage.getStackInSlot(1).getCount() == 15,
                "a blocked item left the chest: " + chest.getStackInSlot(0) + ", Null " + storage.getStackInSlot(0));

        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, storage, InteractionHand.MAIN_HAND, DeepNullTier.IRON);
        player.inventory.setItem(3, new ItemStack(Items.COBBLESTONE, 20));
        menu.clicked(1, 3, ClickType.SWAP, player);
        require(player.inventory.getItem(3).getItem() == Items.COBBLESTONE && player.inventory.getItem(3).getCount() == 20
                && storage.getStackInSlot(1).getCount() == 15, "swapping in a blocked item moved something");
        menu.quickMoveStack(player, DeepNullTier.IRON.slots() + 27 + 3);
        require(player.inventory.getItem(3).getCount() == 20 && storage.getStackInSlot(0).getCount() == 10, "shift-clicking a blocked item lost it");
    }

    private void thrownItemsWait() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            setConfig("serverVoidFullItemsOnPickup", true);
            Player player = player();
            Level world = mock(Level.class);
            player.level = world;
            field(player, Entity.class, "random", new Random());
            net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
            when(world.getRecipeManager()).thenReturn(recipes);
            when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
            when(player.drop(any(ItemStack.class), anyBoolean())).thenCallRealMethod();
            when(player.drop(any(ItemStack.class), anyBoolean(), anyBoolean())).thenCallRealMethod();
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
            player.inventory.setItem(0, bag);
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));
            handler.setStackInSlot(1, new ItemStack(Items.SAND, handler.getSlotLimit(1)));
            CompoundTag before = bag.getTag().copy();

            // Q calls drop(stack, false, true); clicking outside a screen calls drop(stack, true).
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), false, true)) == 100, "an item thrown with Q did not wait 5 seconds");
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), true)) == 100, "an item dropped from a screen did not wait 5 seconds");
            require(pickupDelay(player.drop(new ItemStack(Items.DIRT, 5), false, true)) == 40, "an item no Null takes lost its normal delay");
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), true, false)) == 40, "a death drop was treated as thrown");
            require(pickupDelay(player.drop(new ItemStack(Items.SAND, 5), false, true)) == 100, "a full Null that voids the item did not count");
            setConfig("serverVoidFullItemsOnPickup", false);
            require(pickupDelay(player.drop(new ItemStack(Items.SAND, 5), false, true)) == 40, "a full Null that leaves the item counted");
            bag.getOrCreateTag().putBoolean(DeepNullData.AUTO_PICKUP, false);
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), false, true)) == 40, "a Null with auto-pickup off counted");
            bag.getOrCreateTag().putBoolean(DeepNullData.AUTO_PICKUP, true);
            require(handler.getStackInSlot(0).getCount() == 10 && bag.getTag().getCompound(DeepNullItemHandler.INVENTORY_TAG)
                    .equals(before.getCompound(DeepNullItemHandler.INVENTORY_TAG)), "checking a thrown item changed the Null");

            // Items the Null would compress wait too, and nothing is crafted while checking.
            DeepNullData.addUpgrade(bag, "advanced_compression_upgrade");
            handler.setStackInSlot(2, new ItemStack(Items.IRON_BLOCK));
            net.minecraft.world.item.crafting.CraftingRecipe recipe = mock(net.minecraft.world.item.crafting.CraftingRecipe.class);
            when(recipe.assemble(any())).thenAnswer(call -> new ItemStack(Items.IRON_BLOCK));
            when(recipes.getRecipeFor(any(), any(), eq(world))).thenAnswer(call -> java.util.Optional.of(recipe));
            require(pickupDelay(player.drop(new ItemStack(Items.IRON_INGOT, 9), false, true)) == 100, "ingots the Null compresses did not wait");
            require(handler.getStackInSlot(2).getCount() == 1, "checking a thrown stack crafted a block");
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }

    private static int pickupDelay(ItemEntity entity) {
        try {
            Field delay = ItemEntity.class.getDeclaredField("pickupDelay");
            delay.setAccessible(true);
            return delay.getInt(entity);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private void dockScreenAfterRollback() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            for (boolean linked : new boolean[]{false, true}) {
                String label = linked ? "Ender-linked Null: " : "plain Null: ";
                Player player = player();
                Level level = mock(Level.class);
                player.level = level;
                DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
                when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
                if (linked) {
                    EnderChannels.Channel channel = EnderChannels.get().create(false, DeepNullTier.GOLD, null, BlockPos.ZERO);
                    ItemStack card = enderCard();
                    EnderUpgradeItem.setChannel(card, channel.id(), false, DeepNullTier.GOLD);
                    require(DeepNullUpgrades.installStack(bag, card), "the linked card did not install");
                }
                DeepNullItemHandler setup = ((DeepNullItem) bag.getItem()).createHandler(bag);
                setup.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
                setup.setCustomExtractionMinimum(0, 0);
                require(dock.insertNull(bag), "dock refused the Null");
                DeepNullMenu menu = DeepNullMenu.forDock(1, player.inventory, dock.createNullHandler(), DeepNullTier.GOLD, BlockPos.ZERO);
                net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant> pipe = dock.getItemStorage(Direction.UP);
                ItemVariant cobble = ItemVariant.of(Items.COBBLESTONE);

                // The screen reads the Null in the middle of the attempt too, so it has seen contents that get undone.
                tryAndRollBack(pipe, cobble, menu);
                require(menu.stillValid(player) && menu.getHandler().getStackInSlot(0).getCount() == 64, label + "the attempt changed the screen");
                menu.clicked(0, 1, ClickType.PICKUP, player);
                require(player.inventory.getCarried().getCount() == 32 && docked(dock, 0) == 32,
                        label + "took " + player.inventory.getCarried().getCount() + ", dock kept " + docked(dock, 0));

                tryAndRollBack(pipe, cobble, menu);
                menu.clicked(0, 0, ClickType.PICKUP, player);
                require(player.inventory.getCarried().isEmpty() && docked(dock, 0) == 64, label + "items put in were lost: dock holds " + docked(dock, 0));

                try (Transaction tx = Transaction.openOuter()) {
                    require(pipe.insert(cobble, 10, tx) == 10, label + "the real insert was refused");
                    tx.commit();
                }
                require(menu.getHandler().getStackInSlot(0).getCount() == 74 && docked(dock, 0) == 74, label + "the screen missed a real insert");
            }

            // The DampNull screen, with a bucket's worth of water tried in and out first.
            Player player = player();
            Level level = mock(Level.class);
            player.level = level;
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
            ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[2].get());
            ((DampNullItem) damp.getItem()).createHandler(damp).fill(new FluidStack(Fluids.WATER, 3000), EXECUTE);
            require(dock.insertNull(damp), "dock refused the DampNull");
            DampNullFluidHandler open = ((DampNullItem) dock.getNull().getItem()).createHandler(dock.getNull());
            net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant water = net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.of(Fluids.WATER);
            try (Transaction tx = Transaction.openOuter()) {
                dock.getFluidStorage(Direction.UP).insert(water, 81000L, tx);
                dock.getFluidStorage(Direction.UP).extract(water, 81000L * 2, tx);
                require(open.getFluidInTank(0).getAmount() == 2000, "the attempt was not visible while open");
            }
            require(open.drain(new FluidStack(Fluids.WATER, 1000), EXECUTE).getAmount() == 1000, "drain failed");
            require(((DampNullItem) dock.getNull().getItem()).createHandler(dock.getNull()).getFluidInTank(0).getAmount() == 2000,
                    "fluid taken after an undone transfer stayed in the dock too");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private static void tryAndRollBack(net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant> pipe, ItemVariant item, DeepNullMenu menu) {
        int before = menu.getHandler().getStackInSlot(0).getCount();
        try (Transaction tx = Transaction.openOuter()) {
            pipe.insert(item, 10, tx);
            pipe.extract(item, 5, tx);
            require(menu.getHandler().getStackInSlot(0).getCount() == before + 5, "the attempt did not happen");
        }
        try (Transaction tx = Transaction.openOuter()) {
            pipe.extract(item, 5, tx);
        }
    }

    private static int docked(DeepNullDockBlockEntity dock, int slot) {
        return dock.createNullHandler().getStackInSlot(slot).getCount();
    }

    private void dockAutoExportPushesContents() {
        registerExportLookups();
        Level level = mock(Level.class);
        when(level.getBlockState(any(BlockPos.class))).thenReturn(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        when(level.getGameTime()).thenReturn(0L);
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        dock.setLevelAndPosition(level, BlockPos.ZERO);
        field(dock, BlockEntity.class, "blockState", ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
        ItemStack nul = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) nul.getItem()).createHandler(nul).insertItem(0, new ItemStack(Items.COBBLESTONE, 100), false);
        require(dock.insertNull(nul), "dock refused the Null");
        net.minecraft.world.SimpleContainer chest = new net.minecraft.world.SimpleContainer(27);
        EXPORT_SINK.set(chest);
        try {
            dock.tick();
            require(chest.isEmpty(), "items were pushed with Auto-Export off");
            dock.setAutoExportEnabled(true);
            dock.tick();
            require(chest.countItem(Items.COBBLESTONE) == DeepNullDockBlockEntity.EXPORT_ITEMS, "Auto-Export pushed "
                    + chest.countItem(Items.COBBLESTONE) + " cobblestone in one push");
            when(level.getGameTime()).thenReturn(1L);
            dock.tick();
            require(chest.countItem(Items.COBBLESTONE) == DeepNullDockBlockEntity.EXPORT_ITEMS, "Auto-Export pushed between intervals");
            when(level.getGameTime()).thenReturn(8L);
            for (int i = 0; i < 4; i++) dock.tick();
            ItemStack docked = dock.getNull();
            require(chest.countItem(Items.COBBLESTONE) == 99 && ((DeepNullItem) docked.getItem()).createHandler(docked).getStackInSlot(0).getCount() == 1,
                    "Auto-Export did not leave the Keep 1 amount: chest " + chest.countItem(Items.COBBLESTONE));

            // A docked DampNull pushes its fluids.
            net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> tank =
                    new net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>() {
                        @Override protected net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant getBlankVariant() { return net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.blank(); }
                        @Override protected long getCapacity(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) { return 81000L * 16; }
                    };
            EXPORT_SINK.set(tank);
            DeepNullDockBlockEntity dampDock = new DeepNullDockBlockEntity();
            dampDock.setLevelAndPosition(level, BlockPos.ZERO);
            field(dampDock, BlockEntity.class, "blockState", ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
            ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[2].get());
            ((DampNullItem) damp.getItem()).createHandler(damp).fill(new FluidStack(Fluids.WATER, 3000), EXECUTE);
            require(dampDock.insertNull(damp), "dock refused the DampNull");
            dampDock.setAutoExportEnabled(true);
            dampDock.tick();
            require(tank.amount == DeepNullDockBlockEntity.EXPORT_DROPLETS && tank.variant.isOf(Fluids.WATER), "Auto-Export pushed " + tank.amount + " droplets of fluid");

            // A small tank fills up: what doesn't fit stays in the DampNull, nothing is lost.
            net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant> small =
                    new net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage<net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant>() {
                        @Override protected net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant getBlankVariant() { return net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant.blank(); }
                        @Override protected long getCapacity(net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant variant) { return 81000L * 2 + 40500L; }
                    };
            EXPORT_SINK.set(small);
            DeepNullDockBlockEntity smallDock = new DeepNullDockBlockEntity();
            smallDock.setLevelAndPosition(level, BlockPos.ZERO);
            field(smallDock, BlockEntity.class, "blockState", ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
            ItemStack smallDamp = new ItemStack(ModContent.DAMP_NULLS[2].get());
            ((DampNullItem) smallDamp.getItem()).createHandler(smallDamp).fill(new FluidStack(Fluids.WATER, 5000), EXECUTE);
            require(smallDock.insertNull(smallDamp), "dock refused the small-tank DampNull");
            smallDock.setAutoExportEnabled(true);
            for (int i = 0; i < 6; i++) smallDock.tick();
            ItemStack left = smallDock.getNull();
            int remaining = ((DampNullItem) left.getItem()).createHandler(left).getFluidInTank(0).getAmount();
            require(small.amount == 81000L * 2 + 40500L && remaining == 2500,
                    "a full tank lost the overflow: tank " + small.amount / 81 + " mB, DampNull " + remaining + " mB (expected 2500 + 2500)");
        } finally {
            EXPORT_SINK.set(null);
        }
    }

    private void dockEnergyPush() {
        final double[] sink = {0.0D};
        final BlockEntity target = mock(BlockEntity.class);
        team.reborn.energy.Energy.registerHolder(holder -> holder == target, holder -> new team.reborn.energy.EnergyStorage() {
            @Override public double getStored(team.reborn.energy.EnergySide side) { return sink[0]; }
            @Override public void setStored(double amount) { sink[0] = amount; }
            @Override public double getMaxStoredPower() { return 1000000.0D; }
            @Override public team.reborn.energy.EnergyTier getTier() { return team.reborn.energy.EnergyTier.INFINITE; }
        });
        Level level = mock(Level.class);
        DeepNullDockBlockEntity other = new DeepNullDockBlockEntity();
        when(level.getBlockState(any(BlockPos.class))).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
        when(level.getBlockEntity(any(BlockPos.class))).thenAnswer(invocation -> {
            BlockPos pos = invocation.getArgument(0);
            if (pos.equals(BlockPos.ZERO.above())) return target;
            if (pos.equals(BlockPos.ZERO.below())) return other;
            return null;
        });
        // Off the Auto-Export item interval, so only the energy push runs against this mock world.
        when(level.getGameTime()).thenReturn(1L);
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        dock.setLevelAndPosition(level, BlockPos.ZERO);
        ItemStack charged = new ItemStack(ModContent.DEEP_NULLS[4].get());
        DeepNullData.addUpgrade(charged, "energy_upgrade");
        DeepNullTier tier = DeepNullTier.DIAMOND;
        int rate = DeepNullConfig.getEnergyTransfer(tier);
        ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).receiveEnergy(rate, false);
        ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).receiveEnergy(rate, false);
        int stored = ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).getEnergyStored();
        dock.insertNull(charged);
        dock.tick();
        require(sink[0] == 0.0D, "energy pushed with Auto-Export off");
        dock.setAutoExportEnabled(true);
        dock.tick();
        require(rate > 0 && stored > rate, "test Null holds too little energy");
        int expected = Math.min(rate, stored);
        require(sink[0] == expected, "pushed " + sink[0] + " instead of " + expected);
        require(((DeepNullItem) dock.getNull().getItem()).createEnergyStorage(dock.getNull()).getEnergyStored() == stored - expected, "Null energy not reduced");
    }
    private void dockMenu() {
        Player player = player();
        Level level = mock(Level.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        ItemStack docked = new ItemStack(ModContent.DEEP_NULLS[2].get());
        dock.insertNull(docked);
        DeepNullMenu menu = DeepNullMenu.forDock(1, player.inventory, dock.createNullHandler(), DeepNullTier.IRON, BlockPos.ZERO);
        require(menu.stillValid(player), "dock menu invalid at the dock");
        try (Transaction tx = Transaction.openOuter()) {
            dock.getItemStorage(Direction.UP).insert(ItemVariant.of(Items.CLAY), 5, tx);
        }
        require(menu.stillValid(player), "aborted transfer closed the dock menu");
        menu.getHandler().insertItem(0, new ItemStack(Items.DIRT, 3), false);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 3, "menu edit missed the docked Null");
        require(menu.slots.get(menu.slots.size() - 9).mayPickup(player), "dock menu locked the hotbar");
        dock.removeNull();
        require(!menu.stillValid(player), "menu stayed open after the Null left");
        // Shift + right-click with an item in hand takes the Null back (vanilla skips Block.use there).
        ItemStack again = new ItemStack(ModContent.DEEP_NULLS[2].get());
        dock.insertNull(again);
        when(player.isSecondaryUseActive()).thenReturn(true);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(Items.DIRT));
        when(player.addItem(any(ItemStack.class))).thenReturn(true);
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.ZERO, Direction.UP, BlockPos.ZERO, false);
        net.minecraft.world.InteractionResult result = dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock
                .sneakRetrieve(player, level, InteractionHand.MAIN_HAND, hit);
        require(result.consumesAction() && dock.getNull().isEmpty(), "Shift + right-click with an item did not take the Null back: " + result + " " + dock.getNull());
    }
    private void upgradeRules() {
        ItemStack iron = new ItemStack(ModContent.DEEP_NULLS[2].get());
        require(!DeepNullUpgrades.install(iron, DeepNullUpgradeType.ENERGY), "Iron took an Energy Upgrade");
        require(DeepNullUpgrades.install(iron, DeepNullUpgradeType.FILTER), "Iron refused a Filter Upgrade");
        require(!DeepNullUpgrades.install(new ItemStack(ModContent.DEEP_NULLS[0].get()), DeepNullUpgradeType.FILTER), "Redstone took a Filter Upgrade");
        require(!DeepNullUpgrades.install(new ItemStack(ModContent.DEEP_NULLS[4].get()), DeepNullUpgradeType.DEEP_ENERGY), "Diamond took Deep Energy");
        ItemStack emerald = new ItemStack(ModContent.DEEP_NULLS[5].get());
        require(DeepNullUpgrades.install(emerald, DeepNullUpgradeType.DEEP_ENERGY), "Emerald refused Deep Energy");
        require(DeepNullUpgrades.hasEnergy(emerald) && new DeepNullEnergyStorage(emerald, DeepNullTier.EMERALD).getMaxEnergyStored() > 0,
                "Deep Energy alone gave no energy storage");
        require(!DeepNullUpgrades.install(emerald, DeepNullUpgradeType.ENERGY), "shared energy slot took a second upgrade");
        java.util.List<DeepNullUpgradeType> damp = DeepNullUpgrades.visibleTypes(DeepNullTier.REDSTONE, true);
        require(damp.equals(java.util.Arrays.asList(DeepNullUpgradeType.STONE_GENERATOR, DeepNullUpgradeType.SPONGE, DeepNullUpgradeType.ENDER)),
                "DampNull upgrade slots were " + damp);
        require(!DeepNullUpgrades.visibleTypes(DeepNullTier.REDSTONE, false).contains(DeepNullUpgradeType.FILTER)
                && DeepNullUpgrades.visibleTypes(DeepNullTier.DIAMOND, false).contains(DeepNullUpgradeType.ENERGY),
                "DeepNull upgrade slots ignore the tier");
        // A Null from before shared slots that holds both energy upgrades shows Deep Energy first, then Energy.
        ItemStack legacy = new ItemStack(ModContent.DEEP_NULLS[5].get());
        DeepNullData.addUpgrade(legacy, "energy_upgrade");
        DeepNullData.addUpgrade(legacy, "deep_energy_upgrade");
        DeepNullUpgradeHandler handler = new DeepNullUpgradeHandler(() -> legacy, DeepNullTier.EMERALD, false, () -> { });
        require(handler.extractItem(2, 1, false).getItem() == ModContent.UPGRADES.get("deep_energy_upgrade").get(), "legacy slot did not give Deep Energy first");
        require(handler.extractItem(2, 1, false).getItem() == ModContent.UPGRADES.get("energy_upgrade").get(), "legacy slot lost the Energy Upgrade");
        require(handler.getStackInSlot(2).isEmpty() && DeepNullData.upgrades(legacy).isEmpty(), "legacy slot kept an upgrade");
    }
    private void upgradeMenu() {
        Player player = player();
        player.level = mock(Level.class);
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        player.inventory.setItem(player.inventory.selected, bag);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        DeepNullUpgradeMenu menu = DeepNullUpgradeMenu.forHand(1, player.inventory, DeepNullTier.EMERALD, false, InteractionHand.MAIN_HAND);
        require(menu.getUpgradeSlotCount() == 9, "Emerald showed " + menu.getUpgradeSlotCount() + " upgrade slots");
        int energySlot = 2;
        require(menu.getUpgradeTypeAt(energySlot) == DeepNullUpgradeType.ENERGY, "energy slot moved");
        int playerStart = menu.getUpgradeSlotCount();
        // Shift-click an Energy Upgrade in, then swap it for Deep Energy by clicking with it on the cursor.
        player.inventory.setItem(9, new ItemStack(ModContent.UPGRADES.get("energy_upgrade").get()));
        menu.quickMoveStack(player, playerStart);
        require(DeepNullData.hasUpgrade(bag, "energy_upgrade") && player.inventory.getItem(9).isEmpty(), "shift-click did not install");
        player.inventory.setCarried(new ItemStack(ModContent.UPGRADES.get("deep_energy_upgrade").get()));
        menu.clicked(energySlot, 0, ClickType.PICKUP, player);
        require(DeepNullData.hasUpgrade(bag, "deep_energy_upgrade") && !DeepNullData.hasUpgrade(bag, "energy_upgrade")
                && player.inventory.getCarried().getItem() == ModContent.UPGRADES.get("energy_upgrade").get(), "swap failed");
        player.inventory.setCarried(new ItemStack(ModContent.UPGRADES.get("filter_upgrade").get()));
        menu.clicked(energySlot, 0, ClickType.PICKUP, player);
        require(player.inventory.getCarried().getItem() == ModContent.UPGRADES.get("filter_upgrade").get()
                && !DeepNullData.hasUpgrade(bag, "filter_upgrade"), "filter went into the energy slot");
        player.inventory.setCarried(ItemStack.EMPTY);
        menu.quickMoveStack(player, energySlot);
        require(!DeepNullUpgrades.hasEnergy(bag) && player.inventory.contains(new ItemStack(ModContent.UPGRADES.get("deep_energy_upgrade").get())),
                "shift-click did not remove Deep Energy");
        require(!menu.slots.get(menu.slots.size() - 9 + player.inventory.selected).mayPickup(player), "held Null's hotbar slot was unlocked");
        require(menu.stillValid(player), "menu closed while the Null was held");
    }
    private void workbenchStyleRefund() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandlerModifiable items = (IItemHandlerModifiable) bench.getItemHandler();
        Player player = player();
        player.level = bench.getLevel();
        items.setStackInSlot(5, new ItemStack(ModContent.DEEP_NULLS[1].get()));
        items.setStackInSlot(9, new ItemStack(Items.DIAMOND_PICKAXE));
        require(bench.applyStyleColors(0xFF0000, 0x00FF00, player) && items.getStackInSlot(9).isEmpty(), "pickaxe not used");
        require(DeepNullStyle.variant(items.getStackInSlot(5)) == StyleGlassVariant.PICKAXE, "pickaxe glass missing");
        require(bench.resetStyleColors(player) && player.inventory.countItem(Items.DIAMOND_PICKAXE) == 1, "Reset did not hand back the pickaxe");
        require(!items.getStackInSlot(5).hasTag(), "Reset left the remembered item");
        require(bench.applyStyleColors(0x00FF00, 0x0000FF, player) && player.inventory.countItem(Items.DIAMOND_PICKAXE) == 1
                && DeepNullStyle.variant(items.getStackInSlot(5)) == StyleGlassVariant.DEFAULT, "Apply after Reset used a style item");
        // Applying a new variant hands back the item behind the old one.
        items.setStackInSlot(9, new ItemStack(Items.CREEPER_HEAD));
        bench.applyStyleColors(0x00FF00, 0x0000FF, player);
        player.inventory.clearContent();
        items.setStackInSlot(9, new ItemStack(Items.IRON_PICKAXE));
        require(bench.applyStyleColors(0x00FF00, 0x0000FF, player) && player.inventory.countItem(Items.CREEPER_HEAD) == 1, "old style item not handed back");
    }
    private void workbenchTabShiftClick() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        Player player = player();
        player.level = bench.getLevel();
        NullWorkbenchMenu menu = new NullWorkbenchMenu(1, player.inventory, bench);
        int first = NullWorkbenchBlockEntity.SLOT_COUNT;
        player.inventory.setItem(9, new ItemStack(ModContent.DEEP_NULLS[1].get()));
        menu.quickMoveStack(player, first);
        require(!items.getStackInSlot(0).isEmpty() && items.getStackInSlot(5).isEmpty(), "Craft tab sent the Null to the Sync slot");
        require(menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_STYLE), "tab button refused");
        player.inventory.setItem(9, new ItemStack(ModContent.SYNCHRONIZER.get()));
        menu.quickMoveStack(player, first);
        require(items.getStackInSlot(6).isEmpty() && !player.inventory.getItem(9).isEmpty(), "Style tab took a Synchronizer");
        player.inventory.setItem(10, new ItemStack(Items.CREEPER_HEAD));
        menu.quickMoveStack(player, first + 1);
        require(items.getStackInSlot(9).getItem() == Items.CREEPER_HEAD, "Style tab refused a style item");
        menu.clickMenuButton(player, NullWorkbenchMenu.BUTTON_TAB_BASE + NullWorkbenchMenu.TAB_SYNC);
        menu.quickMoveStack(player, first);
        require(items.getStackInSlot(6).getItem() == ModContent.SYNCHRONIZER.get(), "Sync tab refused the Synchronizer");
    }
    private void workbenchJeiTransfer() {
        Player player = player();
        player.level = mock(Level.class);
        NullWorkbenchBlockEntity bench = workbench();
        dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu(0, player.inventory, bench);
        dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes.CraftRecipe recipe =
                dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer.findRecipe(net.minecraft.core.Registry.ITEM.getKey(ModContent.DEEP_NULLS[0].get()));
        require(recipe != null && recipe.result().getItem() == ModContent.DEEP_NULLS[0].get(), "no Workbench recipe for the Redstone DeepNull");
        player.inventory.setItem(0, new ItemStack(Items.REDSTONE, 20));
        player.inventory.setItem(1, new ItemStack(Items.COAL_BLOCK, 10));
        player.inventory.setItem(2, new ItemStack(Items.GLASS));
        require(!dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer.canTransfer(menu, player, recipe), "a recipe with a missing dye could transfer");
        player.inventory.setItem(3, new ItemStack(Items.RED_DYE, 2));
        require(dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer.executeTransfer(menu, player, recipe), "the transfer was refused");
        IItemHandler items = bench.getItemHandler();
        require(items.getStackInSlot(0).getItem() == Items.REDSTONE && items.getStackInSlot(0).getCount() == 16
                && items.getStackInSlot(1).getCount() == 10 && items.getStackInSlot(2).getItem() == Items.GLASS
                && items.getStackInSlot(3).getItem() == Items.RED_DYE && items.getStackInSlot(3).getCount() == 1,
                "the Craft inputs were not filled with the recipe amounts");
        require(player.inventory.getItem(0).getCount() == 4 && player.inventory.getItem(1).isEmpty()
                && player.inventory.getItem(3).getCount() == 1, "the inventory did not give up exactly the recipe amounts");
    }

    private DeepNullMenu heldMenu(Player player, ItemStack bag, DeepNullItemHandler handler) {
        player.inventory.setItem(0, bag);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        return new DeepNullMenu(3, player.inventory, handler, InteractionHand.MAIN_HAND, DeepNullTier.REDSTONE);
    }
    private static boolean action(DeepNullMenu menu, long nonce, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction action, int source, int target) {
        return dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket.apply(menu,
                new dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket(menu.containerId, nonce, action.id(), source, target));
    }
    private void storageShortcuts() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 40), false);
        handler.insertItem(2, new ItemStack(Items.COBBLESTONE, 20), false);
        handler.insertItem(4, new ItemStack(Items.DIRT, 10), false);
        handler.setExtractionMode(0, ItemExtractionMode.KEEP_16);
        handler.setCustomExtractionMinimum(4, 7);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        DeepNullMenu menu = heldMenu(player, bag, handler);
        dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction swap = dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SWAP;
        require(action(menu, 1, swap, 0, 1), "swap into an empty slot failed");
        require(handler.getStackInSlot(1).getCount() == 40 && handler.getStackInSlot(0).isEmpty(), "swap moved the wrong stacks");
        require(handler.getExtractionMode(1) == ItemExtractionMode.KEEP_16, "swap left the extraction mode behind");
        require(handler.getSelectedSlot() == 1, "selection did not follow the swapped item");
        require(!action(menu, 1, swap, 1, 0), "a replayed nonce was accepted");
        require(action(menu, 2, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.MERGE, 2, 1), "merge failed");
        require(handler.getStackInSlot(1).getCount() == 60 && handler.getStackInSlot(2).isEmpty(), "merge moved the wrong amount");
        require(!action(menu, 3, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.MERGE, 4, 1), "merged different items");
        require(!action(menu, 4, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SORT, 1, 1), "sorted from an occupied slot");
        require(action(menu, 5, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SORT, 0, 0), "sort failed");
        require(handler.getStackInSlot(0).getCount() == 60 && handler.getStackInSlot(1).getItem() == Items.DIRT
                && handler.getStackInSlot(4).isEmpty(), "sort did not close the gaps in order");
        require(handler.getExtractionMode(1) == ItemExtractionMode.CUSTOM && handler.getExtractionMinimum(1) == 7, "sort dropped slot settings");
        require(!action(menu, 6, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.CLEAR, 0, 1), "clear accepted two slots");
        require(action(menu, 7, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.CLEAR, 1, 1), "clear failed");
        require(handler.getStackInSlot(1).isEmpty(), "clear left the stack");
        require(action(menu, 8, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.CYCLE_FORWARD, 0, 0), "cycle failed");
        require(handler.getExtractionMode(0) == ItemExtractionMode.KEEP_64, "cycle went to the wrong mode");
        require(!action(menu, 9, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SELECT, 3, 3), "selected an empty slot");
        require(action(menu, 10, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SELECT, 0, 0) && handler.getSelectedSlot() == 0, "select failed");
        require(!dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket.apply(menu,
                new dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket(menu.containerId + 1, 11, swap.id(), 0, 1)), "acted on another container");
    }
    private static dev.deepdaddyttv.deepnullreforged.network.ExtractionEditResultPacket edit(DeepNullMenu menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket packet) {
        return dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.apply(menu, packet);
    }
    private void extractionEditor() {
        Player player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.COBBLESTONE, 100), false);
        handler.insertItem(1, new ItemStack(Items.DIRT, 100), false);
        handler.setExtractionMode(1, ItemExtractionMode.KEEP_ALL);
        DeepNullMenu menu = heldMenu(player, bag, handler);
        int id = menu.containerId;
        dev.deepdaddyttv.deepnullreforged.network.ExtractionEditResultPacket begin = edit(menu,
                dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.begin(id, 1, 0, false));
        require(begin.success && begin.modeId == ItemExtractionMode.KEEP_1.protocolId() && begin.minimum == 1, "begin did not report the slot's limit");
        dev.deepdaddyttv.deepnullreforged.network.ExtractionEditResultPacket set = edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.set(id, 1, ItemExtractionMode.CUSTOM, 37));
        require(set.success, "set failed");
        require(set.slots.length == 1 && set.slots[0] == 0 && set.slotModeIds[0] == ItemExtractionMode.CUSTOM.protocolId() && set.slotAmounts[0] == 37,
                "set did not send the applied setting back");
        ItemStack clientCopy = new ItemStack(ModContent.DEEP_NULLS[0].get());
        DeepNullItemHandler clientHandler = ((DeepNullItem) clientCopy.getItem()).createHandler(clientCopy);
        clientHandler.insertItem(0, new ItemStack(Items.COBBLESTONE, 100), false);
        DeepNullMenu clientMenu = new DeepNullMenu(id, player().inventory, clientHandler, InteractionHand.MAIN_HAND, DeepNullTier.REDSTONE);
        clientMenu.acceptExtractionSettings(set.slots, set.slotModeIds, set.slotAmounts);
        require(clientHandler.getExtractionMode(0) == ItemExtractionMode.CUSTOM && clientHandler.getExtractionMinimum(0) == 37, "the client copy kept the old setting");
        require(handler.getExtractionMode(0) == ItemExtractionMode.CUSTOM && handler.getExtractionMinimum(0) == 37, "custom amount not applied");
        require(handler.getExtractionMode(1) == ItemExtractionMode.KEEP_ALL, "single-slot edit changed another slot");
        require(edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.simple(id, 1, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.UNDO)).success, "undo failed");
        require(handler.getExtractionMode(0) == ItemExtractionMode.KEEP_1, "undo did not restore the limit");
        require(!edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.begin(id, 1, 0, true)).success, "reused an edit id");
        require(edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.begin(id, 2, 0, true)).success, "Apply All begin failed");
        require(edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.set(id, 2, ItemExtractionMode.KEEP_NONE, 0)).success, "Apply All set failed");
        require(handler.getExtractionMode(0) == ItemExtractionMode.KEEP_NONE && handler.getExtractionMode(1) == ItemExtractionMode.KEEP_NONE, "Apply All missed a slot");
        require(edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.simple(id, 2, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.UNDO)).success, "Apply All undo failed");
        require(handler.getExtractionMode(0) == ItemExtractionMode.KEEP_1 && handler.getExtractionMode(1) == ItemExtractionMode.KEEP_ALL, "Apply All undo did not restore each slot");
        handler.setStackInSlot(1, new ItemStack(Items.SAND, 5));
        require(!edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.set(id, 2, ItemExtractionMode.KEEP_64, 0)).success, "edit survived a changed slot");
        require(handler.getExtractionMode(0) == ItemExtractionMode.KEEP_1, "a stale edit changed settings");
        require(edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.begin(id, 3, 0, false)).success
                && edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.simple(id, 3, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.INVALIDATE)).success
                && !edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.set(id, 3, ItemExtractionMode.KEEP_64, 0)).success,
                "an invalidated edit still applied");
        require(edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.begin(id, 4, 0, true)).success
                && edit(menu, dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.set(id, 4, ItemExtractionMode.KEEP_ALL, handler.getSlotLimit(0))).success,
                "Do not extract was refused");
        require(handler.getExtractionMode(0) == ItemExtractionMode.KEEP_ALL, "Do not extract was stored as " + handler.getExtractionMode(0));
        dev.deepdaddyttv.deepnullreforged.network.ExtractionEditResultPacket reopened = edit(menu,
                dev.deepdaddyttv.deepnullreforged.network.ExtractionEditPacket.begin(id, 5, 0, false));
        require(reopened.modeId == ItemExtractionMode.KEEP_ALL.protocolId(), "the editor reopened Do not extract as mode " + reopened.modeId);
    }

    private void workbenchDampNullKeepsContents() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandlerModifiable items = (IItemHandlerModifiable) bench.getItemHandler();
        ItemStack filled = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) filled.getItem()).createHandler(filled).insertItem(0, new ItemStack(Items.COBBLESTONE, 32), false);
        items.setStackInSlot(0, filled);
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        tick(bench, 80);
        require(items.getStackInSlot(4).isEmpty(), "made a DampNull from a Null that holds items");
        require(((DeepNullItem) items.getStackInSlot(0).getItem()).createHandler(items.getStackInSlot(0)).getStackInSlot(0).getCount() == 32, "the Null lost its items");
        require(!items.getStackInSlot(1).isEmpty(), "the Fluid Upgrade was used");
        // Upgrades a DampNull can't hold queue behind the output slot and come out one at a time (main 052e2c0).
        // A card linked to an item channel comes back still linked.
        DeepNullUpgradeType[] unsupported = {DeepNullUpgradeType.FILTER, DeepNullUpgradeType.AUTO_FEEDING,
                DeepNullUpgradeType.AUTO_SMELTING, DeepNullUpgradeType.BASIC_COMPRESSION};
        ItemStack filtered = new ItemStack(ModContent.DEEP_NULLS[2].get());
        for (DeepNullUpgradeType type : unsupported) require(DeepNullUpgrades.install(filtered, type), type + " install failed");
        require(DeepNullUpgrades.install(filtered, DeepNullUpgradeType.ENDER), "Ender install failed");
        java.util.UUID itemChannel = java.util.UUID.randomUUID();
        ItemStack linkedCard = DeepNullUpgrades.itemFor(DeepNullUpgradeType.ENDER);
        dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.setChannel(linkedCard, itemChannel, false, DeepNullTier.values()[2]);
        filtered.getOrCreateTag().put(dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.CARD_TAG,
                dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.linkData(linkedCard));
        items.setStackInSlot(0, filtered);
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        tick(bench, 80);
        ItemStack refunded = items.getStackInSlot(4).copy();
        require(refunded.getItem() == ModContent.DAMP_NULLS[2].get(), "a Null with a Filter did not craft into a DampNull");
        require(items.getStackInSlot(0).isEmpty() && items.getStackInSlot(1).isEmpty() && items.getStackInSlot(2).isEmpty()
                && items.getStackInSlot(3).isEmpty(), "something was handed back into the grid");
        require(bench.getQueuedOutputCount() == unsupported.length + 1, "expected the four upgrades and the linked card queued, got " + bench.getQueuedOutputCount());
        // Saved with the block.
        NullWorkbenchBlockEntity reloaded = workbench();
        reloaded.load(reloaded.getBlockState(), bench.save(new CompoundTag()));
        require(reloaded.getQueuedOutputCount() == bench.getQueuedOutputCount(), "the queue was not saved");
        // A new craft waits while the queue has items.
        items.setStackInSlot(4, ItemStack.EMPTY);
        items.setStackInSlot(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        java.util.List<ItemStack> handedBack = new java.util.ArrayList<ItemStack>();
        for (int i = 0; i < unsupported.length + 1; i++) {
            tick(bench, 1);
            ItemStack next = items.getStackInSlot(4);
            require(next.getCount() == 1 && !(next.getItem() instanceof DampNullItem), "queued upgrade " + i + " did not come out alone");
            handedBack.add(next.copy());
            items.setStackInSlot(4, ItemStack.EMPTY);
        }
        require(bench.getQueuedOutputCount() == 0 && !items.getStackInSlot(0).isEmpty(), "the next craft did not wait for the queue");
        require(!DeepNullUpgrades.has(refunded, DeepNullUpgradeType.ENDER), "the DampNull kept a card on an item channel");
        for (DeepNullUpgradeType type : unsupported) {
            require(!DeepNullUpgrades.has(refunded, type), "the DampNull kept " + type);
            boolean back = false;
            for (ItemStack stack : handedBack) back |= DeepNullUpgrades.typeOf(stack) == type;
            require(back, type + " did not come out of the output slot");
        }
        boolean cardBack = false;
        for (ItemStack stack : handedBack) {
            cardBack |= DeepNullUpgrades.typeOf(stack) == DeepNullUpgradeType.ENDER
                    && itemChannel.equals(dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem.getChannel(stack));
        }
        require(cardBack, "the linked Ender card did not come back on its item channel");
        // Breaking the Workbench drops anything still queued.
        require(reloaded.takeQueuedOutput().size() == unsupported.length + 1 && reloaded.getQueuedOutputCount() == 0,
                "the queue was not handed out for dropping");
        for (int slot = 0; slot < 5; slot++) items.setStackInSlot(slot, ItemStack.EMPTY);
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        ItemStack ender = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ender.setHoverName(new net.minecraft.network.chat.TextComponent("Tank"));
        require(DeepNullUpgrades.install(ender, DeepNullUpgradeType.ENDER), "Ender install failed");
        items.setStackInSlot(0, ender);
        tick(bench, 80);
        ItemStack damp = items.getStackInSlot(4);
        require(damp.getItem() == ModContent.DAMP_NULLS[2].get(), "an empty Null with a DampNull-safe upgrade made nothing");
        require(DeepNullUpgrades.has(damp, DeepNullUpgradeType.ENDER), "the Ender Upgrade did not carry over");
        require(damp.hasCustomHoverName() && "Tank".equals(damp.getHoverName().getString()), "the DampNull lost the Null's name");
        require(items.getStackInSlot(0).isEmpty() && items.getStackInSlot(1).isEmpty(), "the inputs were not used");
    }

    private void workbenchShiftClickCancels() {
        Player player = player();
        player.level = mock(Level.class);
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandlerModifiable items = (IItemHandlerModifiable) bench.getItemHandler();
        dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu(0, player.inventory, bench);
        items.setStackInSlot(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        tick(bench, 40);
        require(bench.getCraftProgress() == 40, "DampNull craft did not start");
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, player);
        require(items.getStackInSlot(0).isEmpty(), "shift-click left the Null in the input");
        tick(bench, 80);
        require(items.getStackInSlot(4).isEmpty(), "the craft finished after its Null was shift-clicked out");
    }

    private void dockHopperRollbackKeepsItems() {
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        ItemStack nul = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) nul.getItem()).createHandler(nul).insertItem(0, new ItemStack(Items.COBBLESTONE, 19), false);
        require(dock.insertNull(nul), "dock refused the Null");
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant> storage = dock.getItemStorage(Direction.DOWN);
        int moved = 0;
        for (int i = 0; i < 40; i++) {
            // A hopper tries a move that gets rolled back (target full), then a real one.
            try (Transaction tx = Transaction.openOuter()) {
                storage.extract(ItemVariant.of(Items.COBBLESTONE), 1, tx);
            }
            try (Transaction tx = Transaction.openOuter()) {
                try (Transaction nested = tx.openNested()) {
                    storage.extract(ItemVariant.of(Items.COBBLESTONE), 1, nested);
                }
                long got = storage.extract(ItemVariant.of(Items.COBBLESTONE), 1, tx);
                tx.commit();
                moved += got;
            }
        }
        // The same drain through Fabric's own move into a chest-like container.
        net.minecraft.world.SimpleContainer chest = new net.minecraft.world.SimpleContainer(27);
        net.fabricmc.fabric.api.transfer.v1.storage.Storage<ItemVariant> chestStorage =
                net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage.of(chest, null);
        ItemStack again = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) again.getItem()).createHandler(again).insertItem(0, new ItemStack(Items.COBBLESTONE, 19), false);
        DeepNullDockBlockEntity second = new DeepNullDockBlockEntity();
        require(second.insertNull(again), "dock refused the second Null");
        for (int i = 0; i < 40; i++) {
            net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil.move(second.getItemStorage(Direction.DOWN), chestStorage, v -> true, 1, null);
        }
        ItemStack secondNull = second.getNull();
        int kept = ((DeepNullItem) secondNull.getItem()).createHandler(secondNull).getStackInSlot(0).getCount();
        require(chest.countItem(Items.COBBLESTONE) == 18 && kept == 1,
                "StorageUtil.move put " + chest.countItem(Items.COBBLESTONE) + " in the chest and left " + kept);
        ItemStack docked = dock.getNull();
        int left = ((DeepNullItem) docked.getItem()).createHandler(docked).getStackInSlot(0).getCount();
        require(moved == 18 && left == 1, "a hopper draining 19 cobblestone with Keep 1 moved " + moved + " and left " + left);
    }

    private void dockInsertPrefersMatchingSlot() {
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        ItemStack nul = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) nul.getItem()).createHandler(nul).insertItem(3, new ItemStack(Items.COBBLESTONE, 5), false);
        require(dock.insertNull(nul), "dock refused the Null");
        IItemHandler items = dock.getAutomationItems();
        require(items.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), true).getCount() == 4, "an empty slot took cobblestone while slot 3 has room");
        ItemStack remaining = new ItemStack(Items.COBBLESTONE, 10);
        for (int slot = 0; slot < items.getSlots() && !remaining.isEmpty(); slot++) remaining = items.insertItem(slot, remaining, false);
        require(remaining.isEmpty(), "hopper-style insert left cobblestone over");
        require(items.insertItem(0, new ItemStack(Items.DIRT, 2), false).isEmpty(), "an empty slot refused a new item");
        require(items.getStackInSlot(3).getCount() == 14, "cobblestone did not join its slot (15 stored, Keep 1 hidden)");
        require(items.getStackInSlot(0).getItem() == Items.DIRT, "slot 0 does not hold the dirt");
        require(items.getStackInSlot(1).isEmpty(), "another slot was used");
        // The same order through the Transfer API storage that Fabric hoppers use.
        try (Transaction tx = Transaction.openOuter()) {
            require(dock.getItemStorage(Direction.UP).insert(ItemVariant.of(Items.COBBLESTONE), 3, tx) == 3, "storage refused cobblestone");
            tx.commit();
        }
        require(items.getStackInSlot(3).getCount() == 17 && items.getStackInSlot(1).isEmpty(), "storage insert started a new slot");
    }

    private void dockScreenKeepAmounts() {
        Player player = player();
        Level level = mock(Level.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
        DeepNullItemHandler handler = dock.createNullHandler();
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        handler.setExtractionMode(0, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16);
        DeepNullMenu menu = DeepNullMenu.forDock(1, player.inventory, handler, DeepNullTier.IRON, BlockPos.ZERO);
        menu.clicked(0, 1, net.minecraft.world.inventory.ClickType.THROW, player);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "Ctrl+Q from the dock screen took the kept items");
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        menu.quickMoveStack(player, 0);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "shift-click from the dock screen took the kept items");
        require(player.inventory.countItem(Items.COBBLESTONE) == 24, "the player did not get only the extra 24");
        player.inventory.setItem(0, new ItemStack(Items.DIRT, 5));
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.SWAP, player);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "a hotbar swap took the kept items");
        require(player.inventory.getItem(0).getCount() == 5 && player.inventory.getItem(0).getItem() == Items.DIRT, "the hotbar item moved");
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.SWAP, player);
        require(player.inventory.getItem(0).getItem() == Items.COBBLESTONE && player.inventory.getItem(0).getCount() == 24, "key 1 did not give the cobblestone past Keep 16");
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "key 1 took the kept items");
        require(dock.createNullHandler().containsMatching(new ItemStack(Items.DIRT)), "the dirt did not go into the Null");
        menu.clicked(0, 1, net.minecraft.world.inventory.ClickType.SWAP, player);
        require(player.inventory.getItem(1).isEmpty(), "key 2 took items at the keep amount");
        menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
        require(player.inventory.getCarried().isEmpty(), "picking up from a slot at its keep amount took items");
    }

    /** A bucket-pickup block whose takeLiquid hands back whatever the test sets, like some mods' fluids. */
    private static final class PickupBlock extends net.minecraft.world.level.block.Block implements net.minecraft.world.level.block.BucketPickup {
        net.minecraft.world.level.material.Fluid gives = Fluids.FLOWING_WATER;
        int taken;
        PickupBlock() { super(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of(net.minecraft.world.level.material.Material.WATER)); }
        @Override
        public net.minecraft.world.level.material.Fluid takeLiquid(net.minecraft.world.level.LevelAccessor world, BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            taken++;
            return gives;
        }
    }

    private void dampNullSourcePickup() {
        PickupBlock block = new PickupBlock();
        net.minecraft.world.level.block.state.BlockState state = block.defaultBlockState();
        BlockPos pos = new BlockPos(1, 64, 1);
        Level world = mock(Level.class);
        Player player = player();
        when(world.getBlockState(pos)).thenReturn(state);
        when(world.getFluidState(pos)).thenReturn(Fluids.WATER.getSource(false));
        when(world.mayInteract(any(), any())).thenReturn(true);

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        // Every tank but the first is full of lava, so lava has nowhere to go later.
        for (int tank = 1; tank < handler.getTanks(); tank++) handler.fillTank(tank, new FluidStack(Fluids.LAVA, Integer.MAX_VALUE), EXECUTE);
        require(dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.tryPickUpFluid(bag, player, world, pos, net.minecraft.core.Direction.UP, handler).isSuccess(),
                "a flowing pickup was not stored");
        require(handler.getFluidInTank(0).getFluid() == Fluids.WATER && handler.getFluidInTank(0).getAmount() == 1000,
                "stored the flowing variant instead of the water source");

        // The pickup hands back a fluid the tanks refuse (full lava tanks, voiding off): the block goes back.
        block.gives = Fluids.LAVA;
        Object voiding = staticField("serverVoidFullFluidsOnSponge");
        try {
            setConfig("serverVoidFullFluidsOnSponge", false);
            require(!dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.tryPickUpFluid(bag, player, world, pos, net.minecraft.core.Direction.UP,
                    DampNullItem.pickupHandler(handler)).isSuccess(), "a refused pickup counted as stored");
        } finally {
            setConfig("serverVoidFullFluidsOnSponge", voiding);
        }
        verify(world).setBlock(pos, state, 11);
        require(handler.getFluidInTank(0).getAmount() == 1000, "the refused pickup changed the tanks");

        // Nothing comes back from the block: nothing stored.
        block.gives = Fluids.EMPTY;
        require(!dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.tryPickUpFluid(bag, player, world, pos, net.minecraft.core.Direction.UP, handler).isSuccess(),
                "an empty pickup counted as stored");

        // Tanks that can't take the bucket never touch the block.
        ItemStack full = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler fullTanks = ((DampNullItem) full.getItem()).createHandler(full);
        for (int tank = 0; tank < fullTanks.getTanks(); tank++) fullTanks.fillTank(tank, new FluidStack(Fluids.LAVA, Integer.MAX_VALUE), EXECUTE);
        int before = block.taken;
        require(!dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.tryPickUpFluid(full, player, world, pos, net.minecraft.core.Direction.UP, fullTanks).isSuccess()
                && block.taken == before, "full tanks still took the source");
    }

    private void workbenchHalvesResolveMain() {
        BlockPos main = new BlockPos(10, 64, 10);
        for (net.minecraft.core.Direction facing : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            net.minecraft.world.level.block.state.BlockState state = ModContent.NULL_WORKBENCH.get().defaultBlockState()
                    .setValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.FACING, facing);
            BlockPos extension = main.relative(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.extensionDirection(facing));
            require(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.resolveMainPos(state, main).equals(main)
                    && dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.resolveMainPos(state.setValue(
                            dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.PART,
                            dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.EXTENSION), extension).equals(main),
                    "the second Workbench half does not lead hoppers to the main half facing " + facing);
        }
    }

    private void dampNullPlacesLikeBucket() {
        BlockPos grass = new BlockPos(0, 64, 4);
        BlockPos slab = new BlockPos(2, 64, 4);
        Level world = mock(Level.class);
        Player player = player();
        net.minecraft.world.level.dimension.DimensionType dimension = mock(net.minecraft.world.level.dimension.DimensionType.class);
        when(world.dimensionType()).thenReturn(dimension);
        field(player, Entity.class, "level", world);
        when(world.getBlockState(any())).thenReturn(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        when(world.isEmptyBlock(any())).thenReturn(true);
        when(world.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
        when(world.getBlockState(grass)).thenReturn(net.minecraft.world.level.block.Blocks.GRASS.defaultBlockState());
        when(world.isEmptyBlock(grass)).thenReturn(false);
        net.minecraft.world.level.block.state.BlockState slabState = net.minecraft.world.level.block.Blocks.STONE_SLAB.defaultBlockState();
        when(world.getBlockState(slab)).thenReturn(slabState);
        when(world.isEmptyBlock(slab)).thenReturn(false);
        @SuppressWarnings("unchecked")
        net.minecraft.world.level.TickList<net.minecraft.world.level.material.Fluid> liquidTicks = mock(net.minecraft.world.level.TickList.class);
        when(world.getLiquidTicks()).thenReturn(liquidTicks);
        when(world.setBlock(any(), any(), anyInt())).thenReturn(true);
        when(world.clip(any())).thenReturn(net.minecraft.world.phys.BlockHitResult.miss(
                net.minecraft.world.phys.Vec3.ZERO, net.minecraft.core.Direction.UP, BlockPos.ZERO));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        ((DampNullItem) bag.getItem()).createHandler(bag).fillTank(0, new FluidStack(Fluids.WATER, 4000), EXECUTE);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        when(player.getMainHandItem()).thenReturn(bag);

        // A replaceable block stays; the water goes on the clicked face, as a water bucket does.
        require(bag.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(0.5, 64.5, 4.5), net.minecraft.core.Direction.UP, grass, false))).consumesAction(),
                "clicking grass placed nothing");
        verify(world, never()).setBlock(eq(grass), any(), anyInt());
        verify(world, never()).destroyBlock(eq(grass), anyBoolean());
        verify(world).setBlock(eq(grass.above()), any(), anyInt());

        // A waterloggable block takes the water in place.
        require(bag.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(2.5, 64.5, 4.5), net.minecraft.core.Direction.UP, slab, false))).consumesAction(),
                "clicking a slab placed nothing");
        verify(world).setBlock(eq(slab), eq(slabState.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true)), anyInt());
        verify(world, never()).setBlock(eq(slab.above()), any(), anyInt());
    }

    private void dampNullPlacesIntoAimedFlowingWater() {
        BlockPos floor = new BlockPos(0, 63, 2);
        BlockPos flowing = floor.above();
        Level world = mock(Level.class);
        Player player = player();
        net.minecraft.world.level.dimension.DimensionType dimension = mock(net.minecraft.world.level.dimension.DimensionType.class);
        when(world.dimensionType()).thenReturn(dimension);
        field(player, Entity.class, "level", world);
        when(world.getBlockState(any())).thenReturn(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        when(world.isEmptyBlock(any())).thenReturn(true);
        when(world.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
        when(world.getBlockState(floor)).thenReturn(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        when(world.isEmptyBlock(floor)).thenReturn(false);
        when(world.getBlockState(flowing)).thenReturn(Fluids.FLOWING_WATER.getFlowing(5, false).createLegacyBlock());
        when(world.isEmptyBlock(flowing)).thenReturn(false);
        when(world.getFluidState(flowing)).thenReturn(Fluids.FLOWING_WATER.getFlowing(5, false));
        when(world.setBlock(any(), any(), anyInt())).thenReturn(true);
        // The source-only ray passes through flowing water and misses.
        when(world.clip(any())).thenReturn(net.minecraft.world.phys.BlockHitResult.miss(
                net.minecraft.world.phys.Vec3.ZERO, net.minecraft.core.Direction.UP, BlockPos.ZERO));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        handler.fillTank(0, new FluidStack(Fluids.WATER, 2000), EXECUTE);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        when(player.getMainHandItem()).thenReturn(bag);

        net.minecraft.world.item.context.UseOnContext context = new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(new net.minecraft.world.phys.Vec3(0.5, 64, 2.5), net.minecraft.core.Direction.UP, floor, false));
        require(bag.getItem().useOn(context).consumesAction(), "clicking the floor under flowing water placed nothing");
        verify(world).setBlock(eq(flowing), any(), anyInt());
        verify(world, never()).setBlock(eq(floor), any(), anyInt());
        require(((DampNullItem) bag.getItem()).createHandler(bag).getFluidInTank(0).getAmount() == 1000, "placing did not drain one bucket");

        // Aiming at air places nothing along the ray (main line).
        require(!bag.getItem().use(world, player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                || ((DampNullItem) bag.getItem()).createHandler(bag).getFluidInTank(0).getAmount() == 1000, "use() placed fluid");
        verify(world, times(1)).setBlock(any(), any(), anyInt());
    }

    private void dampNullPickupVoidsFullTank() {
        PickupBlock block = new PickupBlock();
        block.gives = Fluids.WATER;
        net.minecraft.world.level.block.state.BlockState state = block.defaultBlockState();
        BlockPos pos = new BlockPos(3, 64, 3);
        Level world = mock(Level.class);
        Player player = player();
        when(world.getBlockState(pos)).thenReturn(state);
        when(world.getFluidState(pos)).thenReturn(Fluids.WATER.getSource(false));
        when(world.mayInteract(any(), any())).thenReturn(true);

        // A full water tank with free tanks beside it: the water is voided, no second water tank starts.
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        int capacity = handler.getTankCapacity(0);
        handler.fillTank(0, new FluidStack(Fluids.WATER, capacity), EXECUTE);
        int taken = block.taken;
        require(dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.tryPickUpFluid(bag, player, world, pos, net.minecraft.core.Direction.UP,
                DampNullItem.pickupHandler(handler)).isSuccess() && block.taken == taken + 1, "a full water tank did not void the picked-up water");
        for (int tank = 1; tank < handler.getTanks(); tank++) {
            require(handler.getFluidInTank(tank).isEmpty(), "picking up water into a full water tank started tank " + tank);
        }
        require(handler.getFluidInTank(0).getAmount() == capacity, "the full water tank changed");

        // Every tank full, one of them water: picking up water voids it.
        for (int tank = 1; tank < handler.getTanks(); tank++) handler.fillTank(tank, new FluidStack(Fluids.LAVA, Integer.MAX_VALUE), EXECUTE);
        require(dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.tryPickUpFluid(bag, player, world, pos, net.minecraft.core.Direction.UP,
                DampNullItem.pickupHandler(handler)).isSuccess() && block.taken == taken + 2, "all tanks full did not void the held fluid");
        require(handler.getFluidInTank(0).getAmount() == capacity && handler.getFluidInTank(1).getFluid() == Fluids.LAVA, "voiding changed the tanks");

        // A partly filled water tank tops up instead of starting another.
        ItemStack partial = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler partialTanks = ((DampNullItem) partial.getItem()).createHandler(partial);
        partialTanks.fillTank(0, new FluidStack(Fluids.WATER, capacity - 400), EXECUTE);
        require(partialTanks.fillPickup(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 1000
                && partialTanks.getFluidInTank(0).getAmount() == capacity && partialTanks.getFluidInTank(1).isEmpty(),
                "a nearly full water tank spilled into a second tank");
        // Pipes and tanks (plain fill) still overflow into a free tank.
        require(partialTanks.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE) == 1000 && partialTanks.getFluidInTank(1).getAmount() == 1000,
                "plain fills no longer use free tanks");
    }

    private void dampNullRefusedSourcePlacesNothing() {
        BlockPos pos = new BlockPos(2, 64, 2);
        Level world = mock(Level.class);
        Player player = player();
        when(world.getBlockState(any())).thenReturn(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        when(world.isEmptyBlock(any())).thenReturn(true);
        when(world.mayInteract(any(), any())).thenReturn(true);
        when(world.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
        when(world.getFluidState(pos)).thenReturn(Fluids.LAVA.getSource(false));
        when(world.getBlockState(pos)).thenReturn(net.minecraft.world.level.block.Blocks.LAVA.defaultBlockState());
        when(world.clip(any())).thenReturn(new net.minecraft.world.phys.BlockHitResult(
                new net.minecraft.world.phys.Vec3(2.5, 65, 2.5), net.minecraft.core.Direction.UP, pos, false));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        handler.fillTank(0, new FluidStack(Fluids.WATER, 2000), EXECUTE);
        // No tank holds lava and none is free, so the aimed lava source is refused.
        for (int tank = 1; tank < handler.getTanks(); tank++) handler.fillTank(tank, new FluidStack(Fluids.WATER, Integer.MAX_VALUE), EXECUTE);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        when(player.getMainHandItem()).thenReturn(bag);

        net.minecraft.world.InteractionResultHolder<ItemStack> result = bag.getItem().use(world, player, InteractionHand.MAIN_HAND);
        require(!result.getResult().consumesAction(), "a refused source pickup still counted as a use");
        DampNullFluidHandler after = ((DampNullItem) bag.getItem()).createHandler(bag);
        require(after.getFluidInTank(0).getFluid() == Fluids.WATER && after.getFluidInTank(0).getAmount() == 2000,
                "a refused source pickup placed the selected fluid instead");
        verify(world, never()).setBlock(any(), any(), org.mockito.ArgumentMatchers.anyInt());
    }

    private void clientSidedLookup() {
        Level client = mock(Level.class);
        field(client, Level.class, "isClientSide", true);
        when(client.isClientSide()).thenReturn(true);
        when(client.getBlockState(any())).thenReturn(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        BlockPos pos = new BlockPos(0, 64, 0);
        boolean threw = false;
        try {
            net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.find(client, pos, net.minecraft.core.Direction.UP);
        } catch (IllegalArgumentException expected) {
            threw = true;
        }
        require(threw, "Fabric API's client fallback no longer throws; the guard may be unneeded");
        require(dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.getFluidHandler(client, pos, net.minecraft.core.Direction.UP) == null,
                "a client-side fluid lookup did not fall back to no storage");
        require(dev.deepdaddyttv.deepnullreforged.platform.fluids.FluidUtil.clientSafe(client,
                () -> net.fabricmc.fabric.api.transfer.v1.item.ItemStorage.SIDED.find(client, pos, net.minecraft.core.Direction.UP)) == null,
                "a client-side item lookup did not fall back to no storage");
    }

    private void pickupNearlyFullNoVoid() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            setConfig("serverVoidFullItemsOnPickup", false);
            Player player = player();
            Level world = mock(Level.class);
            player.level = world;
            net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
            when(world.getRecipeManager()).thenReturn(recipes);
            when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
            player.inventory.setItem(0, bag);
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            int limit = handler.getSlotLimit(0);
            handler.insertItem(0, new ItemStack(Items.COBBLESTONE, limit - 12), false);
            ItemEntity pickup = new ItemEntity(world, 0.5D, 0.5D, 0.5D, new ItemStack(Items.COBBLESTONE, 20));
            pickup.setNoPickUpDelay();
            pickup.playerTouch(player);
            DeepNullItemHandler after = ((DeepNullItem) bag.getItem()).createHandler(bag);
            require(after.getStackInSlot(0).getCount() == limit, "the Null did not fill to its limit");
            int carried = 0;
            for (int slot = 1; slot < player.inventory.getContainerSize(); slot++) {
                ItemStack stack = player.inventory.getItem(slot);
                if (stack.getItem() == Items.COBBLESTONE) carried += stack.getCount();
            }
            require(carried == 8, "the inventory got " + carried + " cobblestone instead of the 8 that did not fit");
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }

    private void pickupFilteredOverflowNeverStartsSlot() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            for (boolean voidOn : new boolean[]{false, true}) {
                setConfig("serverVoidFullItemsOnPickup", voidOn);
                Player player = player();
                Level world = mock(Level.class);
                player.level = world;
                net.minecraft.world.item.crafting.RecipeManager recipes = mock(net.minecraft.world.item.crafting.RecipeManager.class);
                when(world.getRecipeManager()).thenReturn(recipes);
                when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
                require(DeepNullUpgrades.install(bag, DeepNullUpgradeType.FILTER), "Filter install failed");
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, false, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST);
                player.inventory.setItem(0, bag);
                DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                int limit = handler.getSlotLimit(0);
                handler.insertItem(0, new ItemStack(Items.EMERALD_BLOCK, limit - 2), false);
                ItemEntity first = new ItemEntity(world, 0.5D, 0.5D, 0.5D, new ItemStack(Items.EMERALD_BLOCK, 5));
                first.setNoPickUpDelay();
                first.playerTouch(player);
                ItemEntity second = new ItemEntity(world, 0.5D, 0.5D, 0.5D, new ItemStack(Items.EMERALD_BLOCK, 3));
                second.setNoPickUpDelay();
                second.playerTouch(player);
                DeepNullItemHandler after = ((DeepNullItem) bag.getItem()).createHandler(bag);
                require(after.getStackInSlot(0).getCount() == limit, "the slot did not fill to its limit (void " + voidOn + ")");
                for (int slot = 1; slot < after.getSlots(); slot++) {
                    require(after.getStackInSlot(slot).isEmpty(), "filtered pickup overflow started slot " + slot + " (void " + voidOn + ")");
                }
                int carried = 0;
                for (int slot = 1; slot < player.inventory.getContainerSize(); slot++) {
                    ItemStack stack = player.inventory.getItem(slot);
                    if (stack.getItem() == Items.EMERALD_BLOCK) carried += stack.getCount();
                }
                require(carried == (voidOn ? 0 : 6), "the inventory got " + carried + " emerald blocks (void " + voidOn + ")");
            }
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }

    private void offhandUpgradeInstall() {
        Player player = player();
        player.level = mock(Level.class);
        ItemStack held = new ItemStack(ModContent.DEEP_NULLS[3].get());
        ItemStack filters = new ItemStack(ModContent.UPGRADES.get("filter_upgrade").get(), 2);
        when(player.getMainHandItem()).thenReturn(held);
        when(player.getOffhandItem()).thenReturn(filters);
        require(dev.deepdaddyttv.deepnullreforged.DeepNullEvents.installOffhandUpgrade(player), "the off-hand Filter Upgrade was not installed");
        require(DeepNullUpgrades.has(held, DeepNullUpgradeType.FILTER) && filters.getCount() == 1, "the install did not use one upgrade");
        require(dev.deepdaddyttv.deepnullreforged.DeepNullEvents.installOffhandUpgrade(player) && filters.getCount() == 1, "a filled slot took a second upgrade, or the click opened the Null");
        ItemStack sponge = new ItemStack(ModContent.UPGRADES.get("sponge_upgrade").get());
        when(player.getOffhandItem()).thenReturn(sponge);
        require(dev.deepdaddyttv.deepnullreforged.DeepNullEvents.installOffhandUpgrade(player) && sponge.getCount() == 1, "a DeepNull took a Sponge Upgrade, or the click opened the Null");
        require(!DeepNullUpgrades.has(held, DeepNullUpgradeType.SPONGE), "the Sponge Upgrade was installed");
    }

    private void bucketUpgradeTargets() {
        require(DeepNullItem.isStoredBucket(new ItemStack(Items.BUCKET, 16)) && DeepNullItem.isStoredBucket(new ItemStack(Items.WATER_BUCKET))
                && DeepNullItem.isStoredBucket(new ItemStack(Items.LAVA_BUCKET)), "a bucket was not usable through the Bucket Upgrade");
        require(!DeepNullItem.isStoredBucket(new ItemStack(Items.MILK_BUCKET)) && !DeepNullItem.isStoredBucket(new ItemStack(Items.COBBLESTONE)),
                "milk or a block counted as a bucket");
    }

    private void dockCrouchInstallsUpgrade() {
        Player player = player();
        Level level = mock(Level.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[3].get()));
        when(player.isShiftKeyDown()).thenReturn(true);
        when(player.isSecondaryUseActive()).thenReturn(true);
        ItemStack upgrade = new ItemStack(ModContent.UPGRADES.get("filter_upgrade").get());
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(upgrade);
        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.ZERO, net.minecraft.core.Direction.UP, BlockPos.ZERO, false);
        dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.sneakRetrieve(player, level, InteractionHand.MAIN_HAND, hit);
        require(!dock.getNull().isEmpty(), "an upgrade took the Null out of the dock");
        require(DeepNullUpgrades.has(dock.getNull(), DeepNullUpgradeType.FILTER), "the docked Null did not get the upgrade");
        require(upgrade.isEmpty(), "the upgrade was not used");
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(new ItemStack(Items.CREEPER_HEAD));
        dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.sneakRetrieve(player, level, InteractionHand.MAIN_HAND, hit);
        require(dock.getNull().isEmpty(), "another item no longer takes the Null out");
    }

    private void dockOutlineFitsModel() {
        Level level = mock(Level.class);
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        net.minecraft.world.level.block.state.BlockState state = ModContent.DEEP_NULL_DOCK.get().defaultBlockState();
        net.minecraft.world.phys.shapes.VoxelShape empty = state.getShape(level, BlockPos.ZERO);
        require(empty.max(net.minecraft.core.Direction.Axis.Y) == 3.0D / 16.0D, "an empty dock is not 3 px tall");
        require(!containsPixel(empty, 1, 2, 1), "the outline covers the empty corner of the base plate");
        require(containsPixel(empty, 8, 2, 8), "the cradle is outside the outline");
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
        net.minecraft.world.phys.shapes.VoxelShape filled = state.getShape(level, BlockPos.ZERO);
        require(filled.max(net.minecraft.core.Direction.Axis.Y) == 12.0D / 16.0D, "the upright docked Null does not top out at 12 px");
        require(containsPixel(filled, 8, 8, 8), "the docked Null is outside the outline");
        require(!containsPixel(filled, 1, 10, 1), "the outline overhangs past the Null");
        require(!containsPixel(filled, 2, 8, 2) && !containsPixel(filled, 13, 8, 13), "the corners around the spinning Null are not open for clicks");
        require(containsPixel(filled, 2, 8, 8), "the Null's reach mid-spin is not covered");
        require(!state.getCollisionShape(level, BlockPos.ZERO).isEmpty(), "the dock lost its collision");
    }
    private void dockFacing() {
        net.minecraft.core.Direction N = net.minecraft.core.Direction.NORTH, D = net.minecraft.core.Direction.DOWN;
        Level level = mock(Level.class);
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock block = ModContent.DEEP_NULL_DOCK.get();
        net.minecraft.world.item.context.BlockPlaceContext wallClick = mock(net.minecraft.world.item.context.BlockPlaceContext.class);
        when(wallClick.getClickedFace()).thenReturn(N);
        net.minecraft.world.level.block.state.BlockState wall = block.getStateForPlacement(wallClick);
        require(wall.getValue(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING) == N, "a wall dock does not point out of the wall");
        net.minecraft.world.phys.shapes.VoxelShape wallEmpty = wall.getShape(level, BlockPos.ZERO);
        require(containsPixel(wallEmpty, 8, 8, 15), "the base plate is not against the wall");
        require(!containsPixel(wallEmpty, 8, 8, 8), "an empty wall dock is more than 3 px deep");
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
        net.minecraft.world.phys.shapes.VoxelShape wallFilled = wall.getShape(level, BlockPos.ZERO);
        require(containsPixel(wallFilled, 8, 8, 5), "the docked Null does not stick out of the wall");
        require(!containsPixel(wallFilled, 8, 8, 3), "the outline goes past the Null");
        require(!containsPixel(wallFilled, 2, 2, 8), "the corners are not open on a wall");
        net.minecraft.world.level.block.state.BlockState roof = wall.setValue(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING, D);
        net.minecraft.world.phys.shapes.VoxelShape roofFilled = roof.getShape(level, BlockPos.ZERO);
        require(roofFilled.max(net.minecraft.core.Direction.Axis.Y) == 1.0D && roofFilled.min(net.minecraft.core.Direction.Axis.Y) == 4.0D / 16.0D,
                "a ceiling dock does not hang 12 px down");
        // The renderer's turn must match the model and outline for every facing.
        for (net.minecraft.core.Direction facing : net.minecraft.core.Direction.values()) {
            for (float[] p : new float[][]{{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}) {
                double[] v = dev.deepdaddyttv.deepnullreforged.block.DockFacing.rotate(
                        dev.deepdaddyttv.deepnullreforged.block.DockFacing.rotation(facing), p[0], p[1], p[2]);
                double[] want = dev.deepdaddyttv.deepnullreforged.block.DockFacing.turnPoint(p[0] + 0.5D, p[1] + 0.5D, p[2] + 0.5D, facing);
                require(Math.abs(v[0] - (want[0] - 0.5D)) < 1.0E-4 && Math.abs(v[1] - (want[1] - 0.5D)) < 1.0E-4 && Math.abs(v[2] - (want[2] - 0.5D)) < 1.0E-4,
                        "the docked Null's turn does not match the model for " + facing);
            }
        }
    }
    private void shiftTransferModes() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        require(NullTransfers.outputMode(bag) == TransferOutputMode.ALL && NullTransfers.directionMode(bag) == TransferDirectionMode.OMNIDIRECTIONAL,
                "a new Null does not start on Transfer All and Omnidirectional");
        bag.getOrCreateTag().putBoolean(NullTransfers.LOCKED_TAG, true);
        require(NullTransfers.outputMode(bag) == TransferOutputMode.LOCKED, "an old locked Null lost its lock");
        NullTransfers.setOutputMode(bag, TransferOutputMode.MATCHING);
        require(NullTransfers.outputMode(bag) == TransferOutputMode.MATCHING && !bag.getTag().contains(NullTransfers.LOCKED_TAG),
                "the output mode was not saved");
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        storage.insertItem(0, new ItemStack(Items.COBBLESTONE, 64), false);
        storage.insertItem(1, new ItemStack(Items.DIRT, 10), false);
        dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler chest = new dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler(4);
        chest.insertItem(0, new ItemStack(Items.DIRT, 1), false);
        require(!NullTransfers.itemsToTarget(storage, chest, TransferOutputMode.LOCKED), "a locked Null gave items away");
        require(NullTransfers.itemsToTarget(storage, chest, TransferOutputMode.MATCHING), "Transfer Matching moved nothing");
        int keptDirt = storage.getStackInSlot(1).getCount();
        require(storage.getStackInSlot(0).getCount() == 64 && keptDirt == storage.getExtractionMinimum(1),
                "Transfer Matching moved cobblestone the chest did not have, or went past the keep amount");
        require(NullTransfers.itemsToTarget(storage, chest, TransferOutputMode.ALL), "Transfer All moved nothing");
        require(storage.getStackInSlot(0).getCount() == storage.getExtractionMinimum(0), "Transfer All went past the keep amount");
        dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler barrel = new dev.deepdaddyttv.deepnullreforged.platform.items.ItemStackHandler(2);
        barrel.insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false);
        barrel.insertItem(1, new ItemStack(Items.STONE, 5), false);
        require(NullTransfers.itemsFromTargetMatching(storage, barrel), "the matching pull moved nothing");
        require(barrel.getStackInSlot(0).isEmpty() && barrel.getStackInSlot(1).getCount() == 5
                && storage.getStackInSlot(0).getCount() == storage.getExtractionMinimum(0) + 5, "the pull took a new item or lost cobblestone");
        NullTransfers.setDirectionMode(bag, TransferDirectionMode.INSERT.cycle());
        require(NullTransfers.directionMode(bag) == TransferDirectionMode.EXTRACT && !NullTransfers.directionMode(bag).allowsInsert(),
                "the direction mode was not saved");
    }

    private void shiftTransferFluids() {
        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[2].get());
        DampNullFluidHandler tanks = ((DampNullItem) damp.getItem()).createHandler(damp);
        tanks.fill(new FluidStack(Fluids.WATER, 4000), EXECUTE);
        FluidTank lavaTank = new FluidTank(8000);
        lavaTank.fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE);
        require(!NullTransfers.fluidsToTarget(tanks, lavaTank, TransferOutputMode.MATCHING), "Transfer Matching put water in a lava tank");
        FluidTank tank = new FluidTank(3000);
        require(NullTransfers.fluidsToTarget(tanks, tank, TransferOutputMode.ALL) && tank.getFluidAmount() == 3000
                && tanks.getFluidInTank(0).getAmount() == 1000, "Transfer All did not fill the tank");
        require(!NullTransfers.fluidsFromTargetMatching(tanks, lavaTank) && lavaTank.getFluidAmount() == 1000, "the matching pull took lava");
        require(NullTransfers.fluidsFromTargetMatching(tanks, tank) && tank.isEmpty() && tanks.getFluidInTank(0).getAmount() == 4000,
                "the matching pull did not bring the water back");
    }

    private void dampNullScreenTanks() {
        Player player = player();
        Level level = mock(Level.class);
        player.level = level;
        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[2].get());
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(damp);
        DampNullFluidHandler tanks = ((DampNullItem) damp.getItem()).createHandler(damp);
        tanks.fill(new FluidStack(Fluids.WATER, 3000), EXECUTE);
        tanks.fill(new FluidStack(Fluids.LAVA, 2000), EXECUTE);
        dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu(
                1, player.inventory, ((DampNullItem) damp.getItem()).getTier(), InteractionHand.MAIN_HAND, null);
        require(menu.applyStorageAction(1, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SWAP.id(), 0, 4),
                "swap with an empty tank failed");
        DampNullFluidHandler view = ((DampNullItem) damp.getItem()).createHandler(damp);
        require(view.getFluidInTank(0).isEmpty() && view.getFluidInTank(4).getAmount() == 3000, "the swap did not move the water");
        require(!menu.applyStorageAction(1, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SWAP.id(), 4, 0),
                "a reused action number ran twice");
        view.fillTank(0, new FluidStack(Fluids.WATER, 500), EXECUTE);
        require(menu.applyStorageAction(2, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.MERGE.id(), 0, 4)
                && view.getFluidInTank(0).isEmpty() && view.getFluidInTank(4).getAmount() == 3500, "merge did not combine the water");
        require(!menu.applyStorageAction(3, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.MERGE.id(), 1, 4),
                "lava merged into water");
        require(menu.applyStorageAction(4, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.SELECT.id(), 4, 4)
                && damp.getTag().getInt(dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu.SELECTED_TANK_TAG) == 4, "select did not save the tank");
        require(menu.applyStorageAction(5, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction.CLEAR.id(), 1, 1)
                && view.getFluidInTank(1).isEmpty(), "clear left the lava");
        // A water bucket on the cursor pours into the clicked tank; lava does not mix into it.
        player.inventory.setCarried(new ItemStack(Items.WATER_BUCKET));
        require(menu.depositCarried(4) && view.getFluidInTank(4).getAmount() == 4500
                && player.inventory.getCarried().getItem() == Items.BUCKET, "the bucket did not pour into the clicked tank");
        player.inventory.setCarried(new ItemStack(Items.LAVA_BUCKET));
        require(!menu.depositCarried(4), "lava poured into the water tank");
        player.inventory.setCarried(ItemStack.EMPTY);
        // Shift-clicking a bucket in the inventory pours it into a matching or empty tank.
        player.inventory.setItem(9, new ItemStack(Items.LAVA_BUCKET));
        menu.quickMoveStack(player, 0);
        require(player.inventory.getItem(9).getItem() == Items.BUCKET && view.getFluidInTank(0).getFluid() == Fluids.LAVA,
                "shift-clicking a lava bucket did not fill the first empty tank");
    }

    private void filterUpgrade() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        require(storage.insertItem(0, new ItemStack(Items.DIRT, 4), true).isEmpty(), "a Null without a Filter refused dirt");
        DeepNullData.addUpgrade(bag, "filter_upgrade");
        require(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.mode(bag, false) == dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST
                && storage.insertItem(0, new ItemStack(Items.DIRT, 4), true).isEmpty(), "a new filter did not start as an empty blacklist that lets items in");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, false, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.WHITELIST);
        require(!storage.insertItem(0, new ItemStack(Items.DIRT, 4), true).isEmpty(), "an empty whitelist let dirt in");
        Player player = player();
        Level level = mock(Level.class);
        player.level = level;
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bag);
        dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu(
                1, player.inventory, DeepNullTier.IRON, InteractionHand.MAIN_HAND, null, false,
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.stacks(bag, false),
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.mode(bag, false));
        menu.setGhost(0, new ItemStack(Items.COBBLESTONE, 12));
        require(menu.stillValid(player) && dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.stacks(bag, false).get(0).getCount() == 1,
                "the ghost was not saved as a single item");
        require(storage.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), false).isEmpty()
                && !storage.insertItem(1, new ItemStack(Items.DIRT, 4), true).isEmpty(), "the whitelist did not decide what entered");
        menu.setMode(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST);
        require(storage.insertItem(1, new ItemStack(Items.DIRT, 4), false).isEmpty()
                && !storage.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), true).isEmpty(), "the blacklist did not flip the rule");
        menu.setMode(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BUILDER);
        require(storage.insertItem(2, new ItemStack(Items.STONE, 1), true).isEmpty()
                && !storage.insertItem(2, new ItemStack(Items.STICK, 1), true).isEmpty(), "the Builder preset did not take only blocks");
        require(menu.freeGhostSlot(new ItemStack(Items.COBBLESTONE)) == -1 && menu.freeGhostSlot(new ItemStack(Items.DIRT)) == 1,
                "shift-click ghost placement picked the wrong slot");
        DeepNullData.addUpgrade(bag, "auto_smelting_upgrade");
        require(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.passesAutoSmelt(bag, new ItemStack(Items.IRON_ORE)),
                "a new auto-smelt filter blocked smelting");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, true, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.MINER);
        require(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.mode(bag, true) == dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST,
                "the auto-smelt filter took a preset mode");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, true, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.WHITELIST);
        require(!dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.passesAutoSmelt(bag, new ItemStack(Items.IRON_ORE)),
                "an empty auto-smelt whitelist still smelted");
    }

    private void stoneworksCycle() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        storage.insertItem(0, new ItemStack(Items.COBBLESTONE, 40), false);
        require(!dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null,
                dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water.NONE), "Stoneworks ran without the upgrade");
        DeepNullData.addUpgrade(bag, "stoneworks_upgrade");
        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.setTargetAmount(bag, 4);
        require(dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null,
                dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water.NONE), "Stoneworks made nothing");
        require(storedCount(storage, Items.DIRT) == 4 && storedCount(storage, Items.GRAVEL) == 4 && storedCount(storage, Items.SAND) == 4,
                "Stoneworks did not stop each output at the target");
        require(storedCount(storage, Items.CLAY) == 0 && storedCount(storage, Items.GLASS) == 0,
                "clay without water or glass without Auto-Smelting was made");
        require(storedCount(storage, Items.COBBLESTONE) == 28, "each block did not use exactly one cobblestone");
        require(!dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null,
                dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water.NONE), "Stoneworks kept going past the target");

        int[] water = {1000};
        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water tank = new dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water() {
            @Override public boolean has(int amount) { return water[0] >= amount; }
            @Override public void use(int amount) { water[0] -= amount; }
        };
        DeepNullData.addUpgrade(bag, "auto_smelting_upgrade");
        require(dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null, tank), "clay and glass were not made");
        require(storedCount(storage, Items.CLAY) == 4 && water[0] == 0 && storedCount(storage, Items.GLASS) == 4,
                "clay did not take 250 mB each or glass was not made");

        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.toggleMonitoring(bag, dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial.DIRT);
        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null, tank);
        require(storedCount(storage, Items.COBBLESTONE) == 1 && storedCount(storage, Items.DIRT) == 4 + 19,
                "an unmonitored output did not use all cobblestone down to the Keep 1");
    }

    private void stoneworksDockedClay() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullData.addUpgrade(bag, "stoneworks_upgrade");
        for (dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial material : dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial.values()) {
            if (material != dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial.CLAY) {
                dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.setMonitoring(bag, material, true);
            }
        }
        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.setTargetAmount(bag, 0);
        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.setMonitoring(bag, dev.deepdaddyttv.deepnullreforged.inventory.StoneworksMaterial.CLAY, false);
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        storage.insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false);

        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[0].get());
        ((dev.deepdaddyttv.deepnullreforged.item.DampNullItem) damp.getItem()).createHandler(damp)
                .fill(new FluidStack(Fluids.WATER, 600), IFluidHandler.FluidAction.EXECUTE);
        DeepNullDockBlockEntity waterDock = new DeepNullDockBlockEntity();
        require(waterDock.insertNull(damp), "dock refused the DampNull");
        BlockPos pos = new BlockPos(0, 64, 0);
        Level world = mock(Level.class);
        when(world.isLoaded(any(BlockPos.class))).thenReturn(true);
        when(world.getBlockEntity(any(BlockPos.class))).thenAnswer(call ->
                new BlockPos(1, 65, 1).equals(call.getArgument(0)) ? waterDock : null);
        dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.Water nearby =
                dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.nearbyDockWater(world, pos);
        require(dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null, nearby), "the docked Null made no clay");
        require(storedCount(storage, Items.CLAY) == 2 && storedCount(storage, Items.COBBLESTONE) == 3, "clay did not stop when the water ran out");
        ItemStack docked = waterDock.getNull();
        require(((dev.deepdaddyttv.deepnullreforged.item.DampNullItem) docked.getItem()).createHandler(docked)
                .getFluidInTank(0).getAmount() == 100, "the docked DampNull's water was not used");
        when(world.getBlockEntity(any(BlockPos.class))).thenReturn(null);
        require(!dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.runCycle(storage, null,
                dev.deepdaddyttv.deepnullreforged.inventory.Stoneworks.nearbyDockWater(world, pos)), "clay was made with no DampNull nearby");
    }

    private static int storedCount(DeepNullItemHandler storage, net.minecraft.world.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            if (storage.getStackInSlot(slot).getItem() == item) total += storage.getStackInSlot(slot).getCount();
        }
        return total;
    }

    private static ItemStack enderCard() {
        return new ItemStack(ModContent.UPGRADES.get("ender_upgrade").get());
    }

    private static UseOnContext dockClick(Player player, Level level, ItemStack held) {
        when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(held);
        return new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(net.minecraft.world.phys.Vec3.ZERO, Direction.UP, BlockPos.ZERO, false));
    }

    private void enderChannels() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            Player player = player();
            Level level = mock(Level.class);
            player.level = level;
            when(player.isShiftKeyDown()).thenReturn(true);
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
            ItemStack origin = new ItemStack(ModContent.DEEP_NULLS[2].get());
            ((DeepNullItem) origin.getItem()).createHandler(origin).insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
            require(dock.insertNull(origin), "dock refused the Null");

            // Crouch-click the dock with a blank card: the docked Null starts a channel and its items move into it.
            ItemStack card = enderCard();
            require(card.getItem().useOn(dockClick(player, level, card)).consumesAction(), "the card did not link");
            UUID channel = EnderUpgradeItem.getChannel(card);
            require(channel != null && card.getItem().isFoil(card), "a linked card has no channel or does not glow");
            EnderChannels.Channel stored = EnderChannels.get().channel(channel);
            require(stored != null && EnderLink.readItems(stored.storage().getList("Items", 10), 27).get(0).getCount() == 10, "the channel does not hold the docked items");
            require(dock.getNull().getTag().getCompound(DeepNullItemHandler.INVENTORY_TAG).getList("Items", 10).isEmpty(), "the docked Null kept its own copy");
            require(dock.createNullHandler().getStackInSlot(0).getCount() == 10, "the docked Null does not show the channel");

            // A second Null takes the card: its own items merge into the channel and it sees the same storage.
            ItemStack second = new ItemStack(ModContent.DEEP_NULLS[2].get());
            ((DeepNullItem) second.getItem()).createHandler(second).insertItem(0, new ItemStack(Items.DIRT, 5), false);
            require(DeepNullUpgrades.installStack(second, card), "the linked card did not install");
            DeepNullItemHandler secondView = ((DeepNullItem) second.getItem()).createHandler(second);
            require(secondView.getStackInSlot(0).getItem() == Items.COBBLESTONE && secondView.getStackInSlot(1).getItem() == Items.DIRT,
                    "the second Null does not see the channel with its dirt merged in");
            secondView.insertItem(2, new ItemStack(Items.STONE, 3), false);
            require(dock.createNullHandler().getStackInSlot(2).getCount() == 3, "the docked Null did not see stone added through the card");
            require(EnderLink.mirror(second) != null, "the client copy of the channel was not written");

            // Taking the card out shows the Null's own (now empty) storage, and the card keeps its channel.
            ItemStack removed = DeepNullUpgrades.uninstall(second, DeepNullUpgradeType.ENDER);
            require(channel.equals(EnderUpgradeItem.getChannel(removed)), "the removed card lost its channel");
            require(((DeepNullItem) second.getItem()).createHandler(second).getStackInSlot(0).isEmpty(), "the Null kept showing the channel after the card came out");

            // A card for another tier does nothing in this Null.
            ItemStack gold = new ItemStack(ModContent.DEEP_NULLS[3].get());
            require(DeepNullUpgrades.installStack(gold, removed.copy()), "the card did not install in a Gold Null");
            require(((DeepNullItem) gold.getItem()).createHandler(gold).getStackInSlot(0).isEmpty(), "a Gold Null showed an Iron channel");

            // The Workbench copies a linked card onto a blank one and keeps the original.
            NullWorkbenchBlockEntity bench = workbench();
            IItemHandler grid = bench.getItemHandler();
            grid.insertItem(0, removed, false);
            grid.insertItem(1, enderCard(), false);
            tick(bench, 80);
            ItemStack copy = grid.getStackInSlot(NullWorkbenchBlockEntity.OUTPUT_SLOT);
            require(channel.equals(EnderUpgradeItem.getChannel(copy)), "the Workbench did not copy the card");
            require(grid.getStackInSlot(1).isEmpty() && channel.equals(EnderUpgradeItem.getChannel(grid.getStackInSlot(0))),
                    "the copy did not use up the blank card or lost the original");

            // Unlink from the second Null: the channel ends and its contents move into that Null.
            require(DeepNullUpgrades.installStack(second, copy), "the copied card did not install");
            require(EnderLink.unlink(second, player) == EnderLink.UnlinkResult.UNLINKED_HERE, "unlink did not move the contents here");
            require(EnderChannels.get().channel(channel) == null, "the channel was not deleted");
            DeepNullItemHandler after = ((DeepNullItem) second.getItem()).createHandler(second);
            require(after.getStackInSlot(0).getCount() == 10 && after.getStackInSlot(1).getCount() == 5 && after.getStackInSlot(2).getCount() == 3,
                    "the unlinked contents did not land in the Null");
            require(!EnderUpgradeItem.isLinked(DeepNullUpgrades.itemFor(second, DeepNullUpgradeType.ENDER)), "the card stayed linked after Unlink");
            require(dock.createNullHandler().getStackInSlot(0).isEmpty() && !EnderLink.isOnChannel(dock.getNull()),
                    "the original Null still showed the deleted channel");

            // Relinking a card whose old channel is empty deletes that channel.
            ItemStack relink = enderCard();
            relink.getItem().useOn(dockClick(player, level, relink));
            UUID first = EnderUpgradeItem.getChannel(relink);
            DeepNullDockBlockEntity other = new DeepNullDockBlockEntity();
            other.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
            EnderLink.linkDockedNull(other, relink);
            require(EnderChannels.get().channel(first) == null && EnderChannels.get().size() == 1, "the empty old channel was kept");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private void enderDampChannels() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            ItemStack origin = new ItemStack(ModContent.DAMP_NULLS[2].get());
            ((DampNullItem) origin.getItem()).createHandler(origin).fill(new FluidStack(Fluids.WATER, 4000), EXECUTE);
            require(dock.insertNull(origin), "dock refused the DampNull");
            ItemStack card = enderCard();
            UUID channel = EnderLink.linkDockedNull(dock, card);
            require(channel != null && EnderUpgradeItem.linkedFluidOnly(card), "the DampNull card did not link");
            ItemStack second = new ItemStack(ModContent.DAMP_NULLS[2].get());
            require(DeepNullUpgrades.installStack(second, card), "the card did not install in a DampNull");
            require(((DampNullItem) second.getItem()).createHandler(second).getFluidInTank(0).getAmount() == 4000, "the DampNull does not see the shared water");
            ((DampNullItem) second.getItem()).createHandler(second).fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
            require(((DampNullItem) dock.getNull().getItem()).createHandler(dock.getNull()).getFluidInTank(0).getAmount() == 5000, "the docked DampNull missed the fill");
            // The second DampNull's own first tank is full, so the channel's water has nowhere to go.
            DeepNullUpgrades.uninstall(second, DeepNullUpgradeType.ENDER);
            ((DampNullItem) second.getItem()).createHandler(second).fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE);
            DeepNullUpgrades.installStack(second, card);
            require(EnderLink.unlink(second, null) == EnderLink.UnlinkResult.TANKS_IN_THE_WAY, "unlink ignored a full tank");
            require(EnderLink.unlink(dock.getNull(), null) == EnderLink.UnlinkResult.UNLINKED_HERE, "the original DampNull could not unlink");
            require(((DampNullItem) dock.getNull().getItem()).createHandler(dock.getNull()).getFluidInTank(0).getAmount() == 5000, "the water did not return");
            require(((DampNullItem) second.getItem()).createHandler(second).getFluidInTank(0).getFluid() == Fluids.LAVA, "the second DampNull lost its own lava");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private void enderDockCrouchLinks() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            Player player = player();
            Level level = mock(Level.class);
            player.level = level;
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
            dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
            when(player.isShiftKeyDown()).thenReturn(true);
            when(player.isSecondaryUseActive()).thenReturn(true);
            ItemStack card = enderCard();
            when(player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(card);
            BlockHitResult hit = new BlockHitResult(net.minecraft.world.phys.Vec3.ZERO, Direction.UP, BlockPos.ZERO, false);
            require(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.sneakRetrieve(player, level, InteractionHand.MAIN_HAND, hit) == net.minecraft.world.InteractionResult.PASS,
                    "the dock took the Ender Upgrade's crouch-click");
            require(!dock.getNull().isEmpty() && !DeepNullUpgrades.has(dock.getNull(), DeepNullUpgradeType.ENDER), "the crouch-click installed the card");
            require(card.getItem().useOn(dockClick(player, level, card)).consumesAction() && EnderUpgradeItem.isLinked(card), "the card did not link");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private static boolean containsPixel(net.minecraft.world.phys.shapes.VoxelShape shape, int x, int y, int z) {
        double px = (x + 0.5D) / 16.0D, py = (y + 0.5D) / 16.0D, pz = (z + 0.5D) / 16.0D;
        for (net.minecraft.world.phys.AABB box : shape.toAabbs()) if (box.contains(px, py, pz)) return true;
        return false;
    }

}

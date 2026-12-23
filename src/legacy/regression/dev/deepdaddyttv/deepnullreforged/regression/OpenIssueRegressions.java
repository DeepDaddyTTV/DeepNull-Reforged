package dev.deepdaddyttv.deepnullreforged.regression;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullStyle;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.SynchronizerItem;
import net.minecraft.block.BlockState;
import dev.deepdaddyttv.deepnullreforged.capability.DampNullFluidHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullItemHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullData;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeHandler;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullUpgradeMenu;
import dev.deepdaddyttv.deepnullreforged.capability.DeepNullEnergyStorage;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import dev.deepdaddyttv.deepnullreforged.registry.ModContent;
import net.minecraft.block.Blocks;
import net.minecraft.data.DirectoryCache;
import net.minecraft.data.IDataProvider;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerAbilities;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.container.ClickType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.nbt.CompoundNBT;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.GatherDataEvent;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import org.mockito.ArgumentCaptor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderChannels;
import dev.deepdaddyttv.deepnullreforged.inventory.EnderLink;
import dev.deepdaddyttv.deepnullreforged.inventory.NullTransfers;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import dev.deepdaddyttv.deepnullreforged.item.EnderUpgradeItem;
import java.util.UUID;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@Mod.EventBusSubscriber(modid = DeepNullReforged.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OpenIssueRegressions implements IDataProvider {
    @SubscribeEvent public static void gather(GatherDataEvent event) {
        if (event.includeServer()) event.getGenerator().addProvider(new OpenIssueRegressions());
    }
    @Override public String getName() { return "Forge 1.16.5 open-issue regressions"; }
    @Override public void run(DirectoryCache cache) throws java.io.IOException {
        List<String> failures = new ArrayList<>();
        check(failures, "22/large and low-stack drops", this::drops);
        check(failures, "22/cursor and creative drops", this::dropBoundaries);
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
        check(failures, "storage/right-clicking a slot takes half of what is stored, up to a stack and within Keep", this::rightClickTakesHalf);
        check(failures, "dock/automation pulls with Auto-Export off and sees stored minus keep", this::dockAutoExport);
        check(failures, "dock/Auto-Export pushes energy to neighbours at the Null's rate", this::dockEnergyPush);
        check(failures, "upgrades/tier rules and shared slots", this::upgradeRules);
        check(failures, "upgrades/screen installs, swaps and removes upgrades", this::upgradeMenu);
        check(failures, "dock/menu stays bound to the docked Null through aborted transfers", this::dockMenu);
        check(failures, "workbench/craft tab makes Nulls, panels and DampNulls", this::workbenchCraft);
        check(failures, "workbench/sync backs up and restores settings, keeps contents", this::workbenchSync);
        check(failures, "workbench/style applies colours and glass, reset clears them", this::workbenchStyle);
        check(failures, "workbench/automation fills inputs, empties output, simulations change nothing", this::workbenchAutomation);
        check(failures, "workbench/style Reset and replaced glass hand back the style item", this::workbenchStyleRefund);
        check(failures, "workbench/shift-click fills the open tab's slots", this::workbenchTabShiftClick);
        check(failures, "jei/Workbench page transfer fills the Craft inputs from the inventory", this::workbenchJeiTransfer);
        check(failures, "jei/crafting transfer takes from carried Nulls within Keep and returns the grid to them on close", this::craftingTransferFromNulls);
        check(failures, "storage/swap, merge, sort, clear, select and cycle shortcuts", this::storageShortcuts);
        check(failures, "storage/custom extraction editor sets, applies to all and undoes", this::extractionEditor);
        check(failures, "dock/Shift-right-click with a held item takes the docked Null back", this::dockSneakRetrieve);
        check(failures, "workbench/DampNull craft refuses held items and keeps upgrades", this::workbenchDampNullKeepsContents);
        check(failures, "workbench/DampNull craft hands a linked Ender card back on its channel through the output queue", this::workbenchDampNullHandsBackLinkedEnderCard);
        check(failures, "workbench/shift-clicking an input out cancels the craft", this::workbenchShiftClickCancels);
        check(failures, "dock/hoppers fill the matching slot before an empty one", this::dockInsertPrefersMatchingSlot);
        check(failures, "dock/a hopper draining a docked Null (19 cobblestone, Keep 1) moves 18 and loses nothing", this::dockHopperDrainLosesNothing);
        check(failures, "dock/Auto-Export pushes stored items into touching inventories, within Keep, only when it is on", this::dockAutoExportPushesItems);
        check(failures, "dock screen/shift-click, Ctrl+Q, pickup and hotbar swap leave the keep amount", this::dockScreenKeepAmounts);
        check(failures, "upgrades/off-hand install uses the Upgrades screen rules", this::offhandUpgradeInstall);
        check(failures, "dock/crouch right-click with an upgrade installs it", this::dockCrouchInstallsUpgrade);
        check(failures, "dock/outline follows the model and the docked Null", this::dockOutlineFitsModel);
        check(failures, "transfer/Shift+right-click modes: All, Matching and Locked, keep amounts and matching pulls", this::shiftTransferModes);
        check(failures, "transfer/DampNull Shift+right-click moves fluids out and pulls only matching fluids back", this::shiftTransferFluids);
        check(failures, "dampnull screen/tank swap, merge, clear and select, and buckets pour into the clicked tank", this::dampNullScreenTanks);
        check(failures, "filter/whitelist, blacklist and presets decide what enters; the auto-smelt filter decides what smelts", this::filterUpgrade);
        check(failures, "filter/a refill never takes an item the Null refuses out of a block that can't take it back", this::refillLeavesRefusedItems);
        check(failures, "stoneworks/cobble becomes each monitored output up to the target; clay takes water, glass Auto-Smelting", this::stoneworksCycle);
        check(failures, "stoneworks/a docked Null makes clay from a DampNull docked in a touching dock", this::stoneworksDockedClay);
        check(failures, "bucket upgrade/stored buckets and fluid containers count as usable buckets, milk does not", this::bucketUpgradeTargets);
        check(failures, "chemical upgrade/DampNull tanks hold a fluid or a Mekanism gas, never both, and gases save, swap, drain and clear", this::dampNullGasTanks);
        check(failures, "pickup/a nearly full Null with voiding off takes what fits and the inventory gets only the rest (no dupe)", this::pickupNoDupe);
        check(failures, "pickup/with a Filter, a full slot's overflow never starts a second slot: voided when voiding is on, carried when off", this::pickupFilterOverflowNeverStartsSecondSlot);
        check(failures, "pickup/items thrown with Q or from a screen wait 5 seconds when a Null would take them back", this::thrownItemsWait);
        check(failures, "dampnull pickup/a source is only removed when its fluid is stored, flowing pickups store the source, refusals put the block back", this::dampNullSourcePickup);
        check(failures, "dampnull pickup/aiming at a source the tanks refuse places nothing", this::dampNullRefusedSourcePlacesNothing);
        check(failures, "dampnull place/clicking a block fills the aimed flowing water, not along a source-only ray", this::dampNullPlacesIntoAimedFlowingWater);
        check(failures, "dampnull place/like a bucket: grass and snow stay and the fluid goes on the clicked face; a slab is waterlogged", this::dampNullPlacesLikeABucket);
        check(failures, "transfer/AE2 and RS blocks other than the ME Chest, interfaces and cable bus parts are not Shift+right-click targets", this::storageNetworkNonTargets);
        check(failures, "workbench/hoppers on either half reach the Workbench storage", this::workbenchBothHalvesExposeStorage);
        check(failures, "ender/channels share storage, cards copy in the Workbench, Unlink returns the contents", this::enderChannels);
        check(failures, "ender/DampNull channels share tanks and Unlink needs free tanks", this::enderDampChannels);
        check(failures, "ender/crouch-click a dock with an Ender Upgrade links it instead of installing", this::enderDockCrouchLinks);
        check(failures, "compression/no room for the compressed item stores the raw items, a partly fitting batch converts only what fits", this::compressionWithoutRoom);
        check(failures, "auto-smelting/no room for the smelted item stores the raw items, a partly fitting batch smelts only what fits", this::autoSmeltingWithoutRoom);
        check(failures, "compression/a recipe that makes several items never adds output it was not paid for", this::compressionPartialCraft);
        check(failures, "held Null/two item, fluid and energy accessors keep each other's changes", this::heldNullSharedAccessors);
        check(failures, "ender/simulated inserts, compression, Auto-Smelting and Stoneworks add nothing extra to the channel", this::enderSimulationCreatesNothing);
        if (!failures.isEmpty()) throw new IllegalStateException(String.join("; ", failures));
        java.nio.file.Path report = java.nio.file.Paths.get(System.getProperty("deepnull.regressionReport"));
        java.nio.file.Files.createDirectories(report.getParent());
        java.nio.file.Files.write(report, "All Forge issue regressions passed. See run-data/logs/latest.log for cases.\n"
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
    private static PlayerEntity player() {
        PlayerEntity player = mock(PlayerEntity.class);
        field(player, PlayerEntity.class, "inventory", new PlayerInventory(player));
        field(player, PlayerEntity.class, "abilities", new PlayerAbilities());
        field(player, Entity.class, "position", net.minecraft.util.math.vector.Vector3d.ZERO);
        when(player.getPersistentData()).thenReturn(new CompoundNBT());
        return player;
    }
    private void drops() {
        for (Item item : new Item[]{Items.ENDER_PEARL, Items.CLAY, Items.DIAMOND_PICKAXE}) {
            for (int button : new int[]{1, 0, 2}) {
                PlayerEntity player = player();
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
                DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                handler.insertItem(0, new ItemStack(item, 500000), false);
                DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.EMERALD);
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
        IItemHandler cached = bag.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);
        DeepNullItemHandler gui = ((DeepNullItem) bag.getItem()).createHandler(bag);
        gui.insertItem(8, new ItemStack(Items.CLAY, 500000), false);
        cached.insertItem(0, new ItemStack(Items.DIRT, 3), false);
        require(cached.getStackInSlot(8).getCount() == 500000, "cached capability lost GUI contents");
        gui.extractItem(8, 64, false);
        ItemStack saved = ItemStack.of(bag.save(new CompoundNBT()));
        IItemHandler restored = saved.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);
        require(restored.getStackInSlot(0).getCount() == 3, "GUI overwrote capability mutation");
        require(restored.getStackInSlot(8).getCount() == 499936, "reloaded count incorrect");
    }
    private void dropBoundaries() {
        PlayerEntity player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[6].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.ENDER_PEARL, 16), false);
        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.CREATIVE);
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
        PlayerEntity player = player();
        World world = mock(World.class);
        player.level = world;
        net.minecraft.item.crafting.RecipeManager recipes = mock(net.minecraft.item.crafting.RecipeManager.class);
        when(world.getRecipeManager()).thenReturn(recipes);
        when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
        DeepNullData.addUpgrade(bag, "basic_compression_upgrade");
        DeepNullData.addUpgrade(bag, "advanced_compression_upgrade");
        player.inventory.setItem(0, bag);
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.CLAY, 128), false);
        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.GOLD);
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(player.inventory.getCarried().getCount() == 64, "withdraw failed");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        require(player.inventory.getCarried().isEmpty() && handler.getStackInSlot(0).getCount() == 128, "reinsertion failed");
        ItemEntity entity = mock(ItemEntity.class);
        when(entity.getItem()).thenReturn(new ItemStack(Items.CLAY, 64));
        net.minecraftforge.event.entity.player.EntityItemPickupEvent event =
                new net.minecraftforge.event.entity.player.EntityItemPickupEvent(player, entity);
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onPickup(event);
        require(event.isCanceled() && handler.getStackInSlot(0).getCount() == 192, "matching pickup failed");
        verify(entity).remove();
    }
    /** A bucket-pickup block whose takeLiquid hands back whatever the test sets, like some mods' fluids. */
    private static final class PickupBlock extends net.minecraft.block.Block implements net.minecraft.block.IBucketPickupHandler {
        net.minecraft.fluid.Fluid gives = Fluids.FLOWING_WATER;
        int taken;
        PickupBlock() { super(net.minecraft.block.AbstractBlock.Properties.of(net.minecraft.block.material.Material.WATER)); }
        @Override
        public net.minecraft.fluid.Fluid takeLiquid(net.minecraft.world.IWorld world, net.minecraft.util.math.BlockPos pos, BlockState state) {
            taken++;
            return gives;
        }
    }

    private void dampNullSourcePickup() {
        PickupBlock block = new PickupBlock();
        BlockState state = block.defaultBlockState();
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(1, 64, 1);
        World world = mock(World.class);
        when(world.getBlockState(pos)).thenReturn(state);
        when(world.getFluidState(pos)).thenReturn(Fluids.WATER.getSource(false));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        // Every tank but the first is full of water, so lava has nowhere to go later.
        for (int tank = 1; tank < handler.getTanks(); tank++) handler.fillTank(tank, new FluidStack(Fluids.WATER, Integer.MAX_VALUE), EXECUTE);
        require(DampNullItem.pickUpSource(world, pos, handler, null) == DampNullItem.PickupResult.STORED, "a flowing pickup was not stored");
        require(handler.getFluidInTank(0).getFluid() == Fluids.WATER && handler.getFluidInTank(0).getAmount() == 1000,
                "stored " + handler.getFluidInTank(0).getFluid().getRegistryName() + " instead of the water source");

        // The pickup hands back a fluid the tanks refuse: the block goes back.
        block.gives = Fluids.LAVA;
        require(DampNullItem.pickUpSource(world, pos, handler, null) == DampNullItem.PickupResult.REFUSED, "a refused pickup counted as stored");
        verify(world).setBlock(pos, state, 11);
        require(handler.getFluidInTank(0).getAmount() == 1000, "the refused pickup changed the tanks");

        // Nothing comes back from the block: nothing stored.
        block.gives = Fluids.EMPTY;
        require(DampNullItem.pickUpSource(world, pos, handler, null) == DampNullItem.PickupResult.REFUSED, "an empty pickup counted as stored");

        // Tanks that can't take the bucket never touch the block.
        ItemStack full = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler fullTanks = ((DampNullItem) full.getItem()).createHandler(full);
        for (int tank = 0; tank < fullTanks.getTanks(); tank++) fullTanks.fillTank(tank, new FluidStack(Fluids.LAVA, Integer.MAX_VALUE), EXECUTE);
        int before = block.taken;
        require(DampNullItem.pickUpSource(world, pos, fullTanks, null) == DampNullItem.PickupResult.REFUSED && block.taken == before,
                "full tanks still took the source");
    }

    private void dampNullPlacesIntoAimedFlowingWater() {
        net.minecraft.util.math.BlockPos floor = new net.minecraft.util.math.BlockPos(0, 63, 2);
        net.minecraft.util.math.BlockPos flowing = floor.above();
        World world = mock(World.class);
        PlayerEntity player = player();
        net.minecraft.world.DimensionType dimension = mock(net.minecraft.world.DimensionType.class);
        when(world.dimensionType()).thenReturn(dimension);
        player.level = world;
        when(player.getAttribute(any())).thenReturn(new net.minecraft.entity.ai.attributes.ModifiableAttributeInstance(
                net.minecraftforge.common.ForgeMod.REACH_DISTANCE.get(), attribute -> { }));
        when(world.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        when(world.isEmptyBlock(any())).thenReturn(true);
        when(world.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
        when(world.getBlockState(floor)).thenReturn(Blocks.STONE.defaultBlockState());
        when(world.isEmptyBlock(floor)).thenReturn(false);
        when(world.getBlockState(flowing)).thenReturn(Fluids.FLOWING_WATER.getFlowing(5, false).createLegacyBlock());
        when(world.isEmptyBlock(flowing)).thenReturn(false);
        when(world.getFluidState(flowing)).thenReturn(Fluids.FLOWING_WATER.getFlowing(5, false));
        when(world.setBlock(any(), any(), anyInt())).thenReturn(true);
        // The source-only ray passes through flowing water and misses.
        when(world.clip(any())).thenReturn(net.minecraft.util.math.BlockRayTraceResult.miss(
                net.minecraft.util.math.vector.Vector3d.ZERO, net.minecraft.util.Direction.UP, net.minecraft.util.math.BlockPos.ZERO));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        handler.fillTank(0, new FluidStack(Fluids.WATER, 2000), EXECUTE);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        when(player.getMainHandItem()).thenReturn(bag);

        net.minecraft.item.ItemUseContext context = new net.minecraft.item.ItemUseContext(player, Hand.MAIN_HAND,
                new net.minecraft.util.math.BlockRayTraceResult(new net.minecraft.util.math.vector.Vector3d(0.5, 64, 2.5),
                        net.minecraft.util.Direction.UP, floor, false));
        require(bag.getItem().useOn(context).consumesAction(), "clicking the floor under flowing water placed nothing");
        verify(world).setBlock(eq(flowing), any(), anyInt());
        verify(world, never()).setBlock(eq(floor), any(), anyInt());
        require(((DampNullItem) bag.getItem()).createHandler(bag).getFluidInTank(0).getAmount() == 1000, "placing did not drain one bucket");

        // Aiming at air places nothing along the ray (main line).
        bag.getItem().use(world, player, Hand.MAIN_HAND);
        require(((DampNullItem) bag.getItem()).createHandler(bag).getFluidInTank(0).getAmount() == 1000, "use() placed fluid along the ray");
        verify(world, times(1)).setBlock(any(), any(), anyInt());
    }

    private void dampNullPlacesLikeABucket() {
        World world = mock(World.class);
        PlayerEntity player = player();
        net.minecraft.world.DimensionType dimension = mock(net.minecraft.world.DimensionType.class);
        when(world.dimensionType()).thenReturn(dimension);
        player.level = world;
        when(player.getAttribute(any())).thenReturn(new net.minecraft.entity.ai.attributes.ModifiableAttributeInstance(
                net.minecraftforge.common.ForgeMod.REACH_DISTANCE.get(), attribute -> { }));
        when(world.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        when(world.isEmptyBlock(any())).thenReturn(true);
        when(world.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
        when(world.setBlock(any(), any(), anyInt())).thenReturn(true);
        when(world.clip(any())).thenReturn(net.minecraft.util.math.BlockRayTraceResult.miss(
                net.minecraft.util.math.vector.Vector3d.ZERO, net.minecraft.util.Direction.UP, net.minecraft.util.math.BlockPos.ZERO));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        handler.fillTank(0, new FluidStack(Fluids.WATER, 4000), EXECUTE);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        when(player.getMainHandItem()).thenReturn(bag);

        // Replaceable blocks (grass, a snow layer) stay; the water goes on the clicked face, as a water bucket does.
        net.minecraft.block.Block[] blocks = {Blocks.GRASS, Blocks.SNOW};
        for (int i = 0; i < blocks.length; i++) {
            net.minecraft.util.math.BlockPos clicked = new net.minecraft.util.math.BlockPos(1, 64, 1 + 2 * i);
            when(world.getBlockState(clicked)).thenReturn(blocks[i].defaultBlockState());
            when(world.isEmptyBlock(clicked)).thenReturn(false);
            net.minecraft.item.ItemUseContext context = new net.minecraft.item.ItemUseContext(player, Hand.MAIN_HAND,
                    new net.minecraft.util.math.BlockRayTraceResult(net.minecraft.util.math.vector.Vector3d.atCenterOf(clicked),
                            net.minecraft.util.Direction.UP, clicked, false));
            require(bag.getItem().useOn(context).consumesAction(), "clicking " + blocks[i].getRegistryName() + " placed nothing");
            verify(world, never()).setBlock(eq(clicked), any(), anyInt());
            verify(world).setBlock(eq(clicked.above()), any(), anyInt());
        }

        // A waterloggable block takes the water in place.
        net.minecraft.util.math.BlockPos slab = new net.minecraft.util.math.BlockPos(3, 64, 1);
        when(world.getBlockState(slab)).thenReturn(Blocks.STONE_SLAB.defaultBlockState());
        when(world.getLiquidTicks()).thenReturn(mock(net.minecraft.world.ITickList.class));
        when(world.isEmptyBlock(slab)).thenReturn(false);
        net.minecraft.item.ItemUseContext slabClick = new net.minecraft.item.ItemUseContext(player, Hand.MAIN_HAND,
                new net.minecraft.util.math.BlockRayTraceResult(net.minecraft.util.math.vector.Vector3d.atCenterOf(slab),
                        net.minecraft.util.Direction.UP, slab, false));
        require(bag.getItem().useOn(slabClick).consumesAction(), "clicking a slab placed nothing");
        verify(world).setBlock(eq(slab), argThat(state -> state.getBlock() == Blocks.STONE_SLAB
                && state.getValue(net.minecraft.state.properties.BlockStateProperties.WATERLOGGED)), anyInt());
        verify(world, never()).setBlock(eq(slab.above()), any(), anyInt());
        require(((DampNullItem) bag.getItem()).createHandler(bag).getFluidInTank(0).getAmount() == 1000, "three buckets were not used");
    }

    private void dampNullRefusedSourcePlacesNothing() {
        net.minecraft.util.math.BlockPos pos = new net.minecraft.util.math.BlockPos(2, 64, 2);
        World world = mock(World.class);
        PlayerEntity player = player();
        when(world.getBlockState(any())).thenReturn(Blocks.AIR.defaultBlockState());
        when(world.isEmptyBlock(any())).thenReturn(true);
        when(world.mayInteract(any(), any())).thenReturn(true);
        when(world.getFluidState(any())).thenReturn(Fluids.EMPTY.defaultFluidState());
        when(world.getFluidState(pos)).thenReturn(Fluids.LAVA.getSource(false));
        when(world.getBlockState(pos)).thenReturn(Blocks.LAVA.defaultBlockState());
        when(player.getAttribute(any())).thenReturn(new net.minecraft.entity.ai.attributes.ModifiableAttributeInstance(
                net.minecraftforge.common.ForgeMod.REACH_DISTANCE.get(), attribute -> { }));
        when(world.clip(any())).thenReturn(new net.minecraft.util.math.BlockRayTraceResult(
                new net.minecraft.util.math.vector.Vector3d(2.5, 65, 2.5), net.minecraft.util.Direction.UP, pos, false));

        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        handler.fillTank(0, new FluidStack(Fluids.WATER, 2000), EXECUTE);
        for (int tank = 1; tank < handler.getTanks(); tank++) handler.fillTank(tank, new FluidStack(Fluids.LAVA, Integer.MAX_VALUE), EXECUTE);
        bag.getOrCreateTag().putInt(DeepNullItem.SELECTED_SLOT_TAG, 0);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        when(player.getMainHandItem()).thenReturn(bag);

        net.minecraft.util.ActionResult<ItemStack> result = bag.getItem().use(world, player, Hand.MAIN_HAND);
        require(!result.getResult().consumesAction(), "a refused source pickup still counted as a use");
        DampNullFluidHandler after = ((DampNullItem) bag.getItem()).createHandler(bag);
        require(after.getFluidInTank(0).getFluid() == Fluids.WATER && after.getFluidInTank(0).getAmount() == 2000,
                "a refused source pickup placed the selected fluid instead");
        verify(world, never()).setBlock(any(), any(), anyInt());
    }

    private void pickupNoDupe() {
        PlayerEntity player = player();
        World world = mock(World.class);
        player.level = world;
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
        player.inventory.setItem(0, bag);
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        int limit = handler.getSlotLimit(0);
        handler.insertItem(0, new ItemStack(Items.COBBLESTONE, limit - 12), false);
        // The real pickup path: ItemEntity.playerTouch fires the pickup event, then adds its own stack.
        ItemEntity pickup = new ItemEntity(world, 0.0D, 0.0D, 0.0D, new ItemStack(Items.COBBLESTONE, 20));
        pickup.setNoPickUpDelay();
        // Data runs stop before Forge starts its event bus; start it so the real pickup event reaches the handler.
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.start();
        Object voidBefore = staticField("serverVoidFullItemsOnPickup");
        setConfig("serverVoidFullItemsOnPickup", false);
        try {
            pickup.playerTouch(player);
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voidBefore);
        }
        DeepNullItemHandler after = ((DeepNullItem) bag.getItem()).createHandler(bag);
        require(after.getStackInSlot(0).getCount() == limit, "the Null did not fill to its limit: " + after.getStackInSlot(0).getCount());
        int carried = 0;
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack stack = player.inventory.getItem(slot);
            if (stack.getItem() == Items.COBBLESTONE) carried += stack.getCount();
        }
        require(carried == 8, "the inventory got " + carried + " cobblestone, expected the 8 that didn't fit");
        require(pickup.removed, "the item entity stayed on the ground");
    }
    private void pickupFilterOverflowNeverStartsSecondSlot() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.start();
        Object voidBefore = staticField("serverVoidFullItemsOnPickup");
        try {
            for (boolean voiding : new boolean[]{false, true}) {
                PlayerEntity player = player();
                World world = mock(World.class);
                player.level = world;
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
                require(DeepNullUpgrades.install(bag, DeepNullUpgradeType.FILTER), "Filter install failed");
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, false, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST);
                player.inventory.setItem(0, bag);
                DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                int limit = handler.getSlotLimit(0);
                handler.insertItem(0, new ItemStack(Items.EMERALD_BLOCK, limit - 2), false);
                setConfig("serverVoidFullItemsOnPickup", voiding);
                ItemEntity pickup = new ItemEntity(world, 0.0D, 0.0D, 0.0D, new ItemStack(Items.EMERALD_BLOCK, 5));
                pickup.setNoPickUpDelay();
                pickup.playerTouch(player);
                DeepNullItemHandler after = ((DeepNullItem) bag.getItem()).createHandler(bag);
                require(after.getStackInSlot(0).getCount() == limit, "the slot did not fill to its limit (void " + voiding + ")");
                for (int slot = 1; slot < after.getSlots(); slot++) {
                    require(after.getStackInSlot(slot).isEmpty(), "the overflow started a second Null slot (void " + voiding + ", slot " + slot + ")");
                }
                int carried = 0;
                for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
                    ItemStack stack = player.inventory.getItem(slot);
                    if (stack.getItem() == Items.EMERALD_BLOCK) carried += stack.getCount();
                }
                require(carried == (voiding ? 0 : 3), "the inventory got " + carried + " emerald blocks with voiding " + (voiding ? "on" : "off"));
                require(pickup.removed, "the item entity stayed on the ground (void " + voiding + ")");
            }
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voidBefore);
        }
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
                PlayerEntity player = player();
                World world = mock(World.class);
                player.level = world;
                net.minecraft.item.crafting.RecipeManager recipes = mock(net.minecraft.item.crafting.RecipeManager.class);
                when(world.getRecipeManager()).thenReturn(recipes);
                when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
                ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
                player.inventory.setItem(0, bag);
                DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                handler.insertItem(0, new ItemStack(Items.CLAY, 100), false);
                ItemEntity entity = mock(ItemEntity.class);
                ItemStack ground = new ItemStack(Items.CLAY, 64);
                when(entity.getItem()).thenReturn(ground);
                net.minecraftforge.event.entity.player.EntityItemPickupEvent event =
                        new net.minecraftforge.event.entity.player.EntityItemPickupEvent(player, entity);
                new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onPickup(event);
                int stored = handler.getStackInSlot(0).getCount();
                if (mode == 0) {
                    require(!event.isCanceled() && stored == 100, "disabled pickup still collected");
                } else if (mode == 1) {
                    require(!event.isCanceled() && stored == 128, "full Null without voiding did not leave overflow");
                    // The entity's own stack shrinks in place: vanilla adds that same stack after the event.
                    require(ground.getCount() == 36, "wrong overflow left on ground");
                    verify(entity, never()).setItem(any());
                } else {
                    require(event.isCanceled() && stored == 128, "voiding pickup did not absorb overflow");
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
            ItemStack reloaded = ItemStack.of(bag.save(new CompoundNBT()));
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
    private static net.minecraft.entity.player.ServerPlayerEntity serverPlayer() {
        net.minecraft.entity.player.ServerPlayerEntity player = mock(net.minecraft.entity.player.ServerPlayerEntity.class);
        field(player, PlayerEntity.class, "inventory", new PlayerInventory(player));
        when(player.getPersistentData()).thenReturn(new CompoundNBT());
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
        named.setHoverName(new net.minecraft.util.text.StringTextComponent("named"));
        handler.insertItem(15, named, false);
        require(handler.findMatchingSlot(named) == 15, "exact tag match preferred");
        require(handler.findMatchingSlot(new ItemStack(Items.STONE)) == 7, "plain match");
        require(handler.findMatchingSlot(new ItemStack(Items.SAND)) == -1, "no match");
        ItemStack empty = new ItemStack(ModContent.DEEP_NULLS[0].get());
        require(((DeepNullItem) empty.getItem()).createHandler(empty).findNextOccupiedSlot(3, true) == 3, "empty Null keeps selection");
    }
    private void hotkeyActions() {
        net.minecraft.entity.player.ServerPlayerEntity player = serverPlayer();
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
            PlayerEntity player = player();
            World world = mock(World.class);
            player.level = world;
            net.minecraft.item.crafting.RecipeManager recipes = mock(net.minecraft.item.crafting.RecipeManager.class);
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
            net.minecraftforge.event.entity.player.EntityItemPickupEvent event =
                    new net.minecraftforge.event.entity.player.EntityItemPickupEvent(player, entity);
            new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onPickup(event);
            int stored = handler.getStackInSlot(0).getCount();
            if (mode == 0) require(event.isCanceled() && stored == 16, "default pickup failed");
            else require(!event.isCanceled() && stored == 10, "disabled pickup still collected, mode " + mode);
        }
        PlayerEntity original = player();
        dev.deepdaddyttv.deepnullreforged.player.DeepNullPlayerState.setGlobalAutoPickupEnabled(original, false);
        PlayerEntity clone = player();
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
        DeepNullItemHandler restored = ((DeepNullItem) bag.getItem()).createHandler(ItemStack.of(bag.save(new CompoundNBT())));
        require(restored.getExtractionMinimum(0) == 4 && restored.extractItem(0, 64, true).getCount() == 6, "custom amount not persisted");
        require(restored.getPlacementMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemPlacementMode.KEEP_NONE, "placement not persisted");
        require(handler.setCustomExtractionMinimum(0, 16) && handler.getExtractionMode(0)
                == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16, "16 did not snap to Keep 16");
        handler.extractItemIgnoreExtractionMode(0, 10, false);
        require(handler.getExtractionMode(0) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16, "emptied slot forgot its mode");
        handler.setCustomExtractionMinimum(0, 5);
        DeepNullItemHandler reopened = ((DeepNullItem) bag.getItem()).createHandler(ItemStack.of(bag.save(new CompoundNBT())));
        require(reopened.getExtractionMinimum(0) == 5, "empty slot's custom amount lost on reload");
        reopened.insertItem(0, new ItemStack(Items.DIRT, 20), false);
        require(reopened.extractItem(0, 64, true).getCount() == 15, "refilled slot ignored the remembered amount");
    }
    private void extractionPaths() {
        PlayerEntity player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.DIRT, 10), false);
        DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.byId(2));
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
        IItemHandler automation = dock.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, Direction.UP).orElseThrow(AssertionError::new);
        dock.setAutoExportEnabled(true);
        require(automation.extractItem(0, 64, false).getCount() == 4, "dock automation emptied a Keep 1 slot");
        require(automation.extractItem(0, 64, false).isEmpty(), "dock automation took the kept item");
        ItemStack held = new ItemStack(ModContent.DEEP_NULLS[2].get());
        IItemHandler capability = held.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY).orElseThrow(AssertionError::new);
        capability.insertItem(0, new ItemStack(Items.CLAY, 5), false);
        require(capability.extractItem(0, 64, false).getCount() == 4, "held capability ignored Keep 1");
    }
    private void modeClicks() {
        PlayerEntity player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.STONE, 3), false);
        handler.insertItem(1, new ItemStack(Items.DIRT, 3), false);
        player.containerMenu = new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.byId(2));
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
        World world = mock(World.class);
        ItemUseContext context = mock(ItemUseContext.class);
        when(context.getPlayer()).thenReturn(player);
        when(context.getItemInHand()).thenReturn(bag);
        when(context.getLevel()).thenReturn(world);
        require(bag.getItem().useOn(context) == net.minecraft.util.ActionResultType.PASS, "placed the kept block");
    }
    private void installMessage() {
        PlayerEntity player = player();
        World world = mock(World.class);
        player.level = world;
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[4].get());
        ItemStack upgrade = new ItemStack(ModContent.UPGRADES.get("energy_upgrade").get());
        when(player.getMainHandItem()).thenReturn(bag);
        when(player.getOffhandItem()).thenReturn(upgrade);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        when(player.blockPosition()).thenReturn(net.minecraft.util.math.BlockPos.ZERO);
        when(player.getCommandSenderWorld()).thenReturn(world);
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem event =
                new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem(player, Hand.MAIN_HAND);
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onInstallUpgrade(event);
        require(upgrade.isEmpty() && DeepNullData.hasUpgrade(bag, "energy_upgrade"), "upgrade not installed and consumed");
        ArgumentCaptor<net.minecraft.util.text.ITextComponent> message = ArgumentCaptor.forClass(net.minecraft.util.text.ITextComponent.class);
        verify(player).displayClientMessage(message.capture(), eq(false));
        require(message.getValue() instanceof net.minecraft.util.text.TranslationTextComponent
                && "upgrade.energy_upgrade.installed".equals(((net.minecraft.util.text.TranslationTextComponent) message.getValue()).getKey()),
                "install message was " + message.getValue());
    }
    private void savedCountByte() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.insertItem(0, new ItemStack(Items.CLAY, 128), false);
        handler.insertItem(1, new ItemStack(Items.DIRT, 40), false);
        net.minecraft.nbt.ListNBT items = handler.serializeNBT().getList("Items", 10);
        for (int i = 0; i < items.size(); i++) {
            CompoundNBT entry = items.getCompound(i);
            int extended = entry.getInt("ExtendedCount");
            require(entry.getByte("Count") == Math.min(extended, 127), "Count byte " + entry.getByte("Count") + " for " + extended);
        }
        ItemStack reloaded = ItemStack.of(bag.save(new CompoundNBT()));
        DeepNullItemHandler after = ((DeepNullItem) reloaded.getItem()).createHandler(reloaded);
        require(after.getStackInSlot(0).getCount() == 128 && after.getStackInSlot(1).getCount() == 40, "counts changed on reload");
    }
    private void fluidCoherence() {
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        IFluidHandler cached = bag.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElseThrow(AssertionError::new);
        DampNullFluidHandler direct = ((DampNullItem) bag.getItem()).createHandler(bag);
        direct.fill(new FluidStack(Fluids.WATER, 1000), EXECUTE);
        cached.fill(new FluidStack(Fluids.LAVA, 1000), EXECUTE);
        direct.drain(new FluidStack(Fluids.WATER, 250), EXECUTE);
        ItemStack saved = ItemStack.of(bag.save(new CompoundNBT()));
        IFluidHandler restored = saved.getCapability(CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY).orElseThrow(AssertionError::new);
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
        damp.setTag(new CompoundNBT());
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
        PlayerEntity player = player();
        player.abilities.instabuild = creative;
        World world = mock(World.class);
        field(world, World.class, "isClientSide", client);
        player.level = world;
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[0].get());
        ((DampNullItem) bag.getItem()).createHandler(bag).fill(new FluidStack(Fluids.WATER, initialStored), EXECUTE);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        when(player.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)).thenReturn(LazyOptional.of(() -> new net.minecraftforge.items.wrapper.PlayerInvWrapper(player.inventory)));
        FluidTank source = new FluidTank(10000);
        source.fill(new FluidStack(Fluids.WATER, initialSource), EXECUTE);
        TileEntity tile = mock(TileEntity.class);
        when(tile.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, Direction.UP)).thenReturn(LazyOptional.of(() -> source));
        when(world.getBlockState(BlockPos.ZERO)).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
        when(world.getBlockEntity(BlockPos.ZERO)).thenReturn(tile);
        ItemUseContext context = mock(ItemUseContext.class);
        when(context.getPlayer()).thenReturn(player);
        when(context.getLevel()).thenReturn(world);
        when(context.getItemInHand()).thenReturn(bag);
        when(context.getHand()).thenReturn(Hand.MAIN_HAND);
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
        World world = mock(World.class);
        field(world, World.class, "random", new Random(1));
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
            CompoundNBT saved = dock.save(new CompoundNBT());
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
        World level = mock(World.class);
        when(level.getBlockState(any(BlockPos.class))).thenReturn(state);
        NullWorkbenchBlockEntity bench = new NullWorkbenchBlockEntity();
        bench.setLevelAndPosition(level, BlockPos.ZERO);
        field(bench, TileEntity.class, "blockState", state);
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
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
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
        sourceHandler.setExtractionMode(5, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_64);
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
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(8, ItemStack.EMPTY);
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(7, ItemStack.EMPTY);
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
        require(restoredHandler.getExtractionMode(5) == dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_64, "mode on an empty slot not restored");
        require(restored.getTag().getInt(DeepNullItem.SELECTED_SLOT_TAG) == 3 && !DeepNullData.isAutoPickupEnabled(restored), "toggles not restored");
        require(DeepNullStyle.frameColor(restored) == 0x123456 && DeepNullStyle.variant(restored) == StyleGlassVariant.PICKAXE, "style not restored");
        require(SynchronizerItem.hasConfiguration(items.getStackInSlot(8)), "restore used up the Synchronizer settings");

        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[4].get());
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(7, ItemStack.EMPTY);
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(6, items.getStackInSlot(8).copy());
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(8, ItemStack.EMPTY);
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
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(5, new ItemStack(ModContent.DAMP_NULLS[1].get()));
        require(!bench.applyStyleColors(0xFF0000, 0x00FF00), "creeper glass applied to a DampNull");
        ((net.minecraftforge.items.IItemHandlerModifiable) items).setStackInSlot(9, new ItemStack(Items.COD));
        require(bench.applyStyleColors(0xFFFFFF, 0x0000FF) && DeepNullStyle.variant(items.getStackInSlot(5)) == StyleGlassVariant.FISH, "fish glass missing");
    }
    private void workbenchAutomation() {
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        IItemHandler automation = bench.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, Direction.DOWN).orElseThrow(AssertionError::new);
        require(automation.insertItem(0, new ItemStack(Items.REDSTONE, 16), false).isEmpty(), "inputs refused redstone");
        require(automation.insertItem(1, new ItemStack(Items.COAL_BLOCK, 10), false).isEmpty(), "inputs refused coal");
        automation.insertItem(2, new ItemStack(Items.GLASS), false);
        automation.insertItem(3, new ItemStack(Items.RED_DYE), false);
        require(!automation.insertItem(4, new ItemStack(Items.REDSTONE), false).isEmpty(), "automation inserted into the output");
        tick(bench, 30);
        automation.insertItem(0, new ItemStack(Items.REDSTONE), true);
        require(bench.getCraftProgress() == 30 && items.getStackInSlot(0).getCount() == 16, "simulated insert changed the machine");
        tick(bench, 42);
        require(automation.extractItem(4, 1, false).getItem() == ModContent.DEEP_NULLS[0].get(), "output not extractable");
        require(items.getStackInSlot(4).isEmpty(), "output still present");
        items.insertItem(5, new ItemStack(ModContent.DEEP_NULLS[0].get()), false);
        require(automation.getSlots() == 5 && automation.extractItem(5, 1, false).isEmpty(), "automation pulled the styled Null");
    }

    // ---- Docking station ----
    private void dockAutoExportPushesItems() {
        for (boolean exporting : new boolean[]{false, true}) {
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            ItemStack nul = new ItemStack(ModContent.DEEP_NULLS[2].get());
            DeepNullItemHandler stored = ((DeepNullItem) nul.getItem()).createHandler(nul);
            stored.insertItem(0, new ItemStack(Items.COBBLESTONE, 19), false);
            stored.insertItem(1, new ItemStack(Items.DIRT, 100), false);
            require(dock.insertNull(nul), "dock refused the Null");
            dock.setAutoExportEnabled(exporting);
            World level = mock(World.class);
            BlockPos pos = new BlockPos(0, 64, 0);
            net.minecraftforge.items.ItemStackHandler chest = new net.minecraftforge.items.ItemStackHandler(27);
            TileEntity chestTile = mock(TileEntity.class);
            doReturn(net.minecraftforge.common.util.LazyOptional.of(() -> chest)).when(chestTile).getCapability(any(), any());
            when(level.getBlockEntity(pos.relative(Direction.NORTH))).thenReturn(chestTile);
            when(level.getBlockEntity(pos.relative(Direction.EAST))).thenReturn(new DeepNullDockBlockEntity());
            when(level.getGameTime()).thenReturn(0L);
            when(level.getBlockState(pos)).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
            dock.setLevelAndPosition(level, pos);
            for (int push = 0; push < 4; push++) dock.tick();
            int cobble = 0;
            int dirt = 0;
            for (int slot = 0; slot < chest.getSlots(); slot++) {
                if (chest.getStackInSlot(slot).getItem() == Items.COBBLESTONE) cobble += chest.getStackInSlot(slot).getCount();
                if (chest.getStackInSlot(slot).getItem() == Items.DIRT) dirt += chest.getStackInSlot(slot).getCount();
            }
            DeepNullItemHandler after = dock.createNullHandler();
            if (!exporting) {
                require(cobble == 0 && dirt == 0, "the dock pushed items with Auto-Export off");
                continue;
            }
            require(cobble == 18 && after.getStackInSlot(0).getCount() == 1, "Auto-Export moved " + cobble + " cobblestone and left " + after.getStackInSlot(0).getCount() + " (expected 18 and Keep 1)");
            require(dirt == 99 && after.getStackInSlot(1).getCount() == 1, "Auto-Export moved " + dirt + " dirt (expected 99 over four pushes of 64)");
        }
    }

    private void dockHopperDrainLosesNothing() {
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        ItemStack nul = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) nul.getItem()).createHandler(nul).insertItem(0, new ItemStack(Items.COBBLESTONE, 19), false);
        require(dock.insertNull(nul), "dock refused the Null");
        IItemHandler source = dockItems(dock);
        net.minecraftforge.items.ItemStackHandler hopper = new net.minecraftforge.items.ItemStackHandler(5);
        net.minecraftforge.items.ItemStackHandler chest = new net.minecraftforge.items.ItemStackHandler(27);
        // Forge's VanillaInventoryCodeHooks.extractHook, one item per hopper tick, then the hopper empties into a chest.
        for (int tick = 0; tick < 200; tick++) {
            boolean moved = false;
            for (int i = 0; i < source.getSlots() && !moved; i++) {
                ItemStack extract = source.extractItem(i, 1, true);
                if (extract.isEmpty()) continue;
                for (int j = 0; j < hopper.getSlots(); j++) {
                    ItemStack dest = hopper.getStackInSlot(j);
                    if (dest.isEmpty() || (dest.getCount() < dest.getMaxStackSize() && net.minecraftforge.items.ItemHandlerHelper.canItemStacksStack(extract, dest))) {
                        extract = source.extractItem(i, 1, false);
                        if (dest.isEmpty()) hopper.setStackInSlot(j, extract);
                        else hopper.setStackInSlot(j, net.minecraftforge.items.ItemHandlerHelper.copyStackWithSize(dest, dest.getCount() + 1));
                        moved = true;
                        break;
                    }
                }
            }
            for (int j = 0; j < hopper.getSlots(); j++) {
                ItemStack left = net.minecraftforge.items.ItemHandlerHelper.insertItemStacked(chest, hopper.extractItem(j, 1, false), false);
                require(left.isEmpty(), "the chest refused cobblestone");
            }
        }
        int inChest = 0;
        for (int j = 0; j < chest.getSlots(); j++) inChest += chest.getStackInSlot(j).getCount();
        int inDock = dock.createNullHandler().getStackInSlot(0).getCount();
        require(inChest == 18 && inDock == 1, "the hopper drain ended with " + inChest + " in the chest and " + inDock + " in the dock (expected 18 and 1)");
    }

    private static IItemHandler dockItems(DeepNullDockBlockEntity dock) {
        return dock.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, Direction.UP).orElseThrow(AssertionError::new);
    }
    private void dockAutoExport() {
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        require(dockItems(dock).insertItem(0, new ItemStack(ModContent.DEEP_NULLS[2].get()), false).isEmpty(), "empty dock refused a Null from a hopper");
        require(dock.getNull().getItem() == ModContent.DEEP_NULLS[2].get(), "hopper did not dock the Null");
        require(dockItems(dock).insertItem(0, new ItemStack(Items.CLAY, 10), false).isEmpty(), "docked Null refused items");
        require(dockItems(dock).extractItem(0, 10, true).getCount() == 9, "a pull with Auto-Export off ignored Keep 1 or took nothing");
        require(dockItems(dock).getStackInSlot(0).getCount() == 9, "automation did not see stored minus keep");
        dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setNetworkedStorageCompatibilityForTests(false);
        try {
            require(dockItems(dock).getStackInSlot(0).getCount() == 10, "with networkedStorageCompatibility off, automation did not see the full count");
            require(dockItems(dock).extractItem(0, 10, true).getCount() == 9, "with networkedStorageCompatibility off, a pull took the kept item");
        } finally {
            dev.deepdaddyttv.deepnullreforged.DeepNullConfig.setNetworkedStorageCompatibilityForTests(true);
        }
        dockItems(dock).extractItem(0, 9, false);
        require(dockItems(dock).getStackInSlot(0).isEmpty() && dock.createNullHandler().getStackInSlot(0).getCount() == 1, "a slot holding only kept items did not read as empty");
        ((net.minecraftforge.items.IItemHandlerModifiable) dockItems(dock)).setStackInSlot(0, new ItemStack(Items.CLAY, 5));
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 6, "a write through automation lost the kept item");
        ((net.minecraftforge.items.IItemHandlerModifiable) dockItems(dock)).setStackInSlot(0, ItemStack.EMPTY);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 1, "clearing through automation removed the kept item");
        dock.setAutoExportEnabled(true);
        CompoundNBT saved = dock.save(new CompoundNBT());
        DeepNullDockBlockEntity loaded = new DeepNullDockBlockEntity();
        loaded.load(ModContent.DEEP_NULL_DOCK.get().defaultBlockState(), saved);
        require(loaded.isAutoExportEnabled(), "Auto-Export not saved");

        DeepNullDockBlockEntity damp = new DeepNullDockBlockEntity();
        ItemStack dampNull = new ItemStack(ModContent.DAMP_NULLS[2].get());
        ((DampNullItem) dampNull.getItem()).createHandler(dampNull).fill(new FluidStack(Fluids.WATER, 5000), EXECUTE);
        require(damp.insertNull(dampNull), "dock refused DampNull");
        IFluidHandler fluids = damp.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, Direction.UP).orElseThrow(AssertionError::new);
        require(fluids.drain(1000, SIMULATE).getAmount() == 1000, "pipes could not drain with Auto-Export off");
        require(fluids.fill(new FluidStack(Fluids.WATER, 1000), SIMULATE) == 1000, "docked DampNull refused fluid");
        damp.setAutoExportEnabled(true);
        require(fluids.drain(1000, SIMULATE).getAmount() == 1000, "Auto-Export did not drain fluid");

        DeepNullDockBlockEntity energy = new DeepNullDockBlockEntity();
        ItemStack charged = new ItemStack(ModContent.DEEP_NULLS[4].get());
        DeepNullData.addUpgrade(charged, "energy_upgrade");
        ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).receiveEnergy(1000, false);
        energy.insertNull(charged);
        // Datagen runs without the energy capability registered, so read the dock's energy view directly.
        net.minecraftforge.energy.IEnergyStorage power = energy.getEnergyStorage();
        require(power.extractEnergy(100, true) > 0 && power.receiveEnergy(100, true) > 0, "machines could not draw energy with Auto-Export off");
        energy.setAutoExportEnabled(true);
        require(power.extractEnergy(100, true) > 0, "Auto-Export did not open energy output");
    }
    private void dockEnergyPush() {
        final net.minecraftforge.energy.EnergyStorage sink = new net.minecraftforge.energy.EnergyStorage(1000000);
        final TileEntity target = mock(TileEntity.class);
        when(target.getCapability(eq(net.minecraftforge.energy.CapabilityEnergy.ENERGY), any())).thenReturn(LazyOptional.of(() -> sink));
        World level = mock(World.class);
        DeepNullDockBlockEntity other = new DeepNullDockBlockEntity();
        when(level.getBlockState(any(BlockPos.class))).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
        when(level.getBlockEntity(any(BlockPos.class))).thenAnswer(invocation -> {
            BlockPos pos = invocation.getArgument(0);
            if (pos.equals(BlockPos.ZERO.above())) return target;
            if (pos.equals(BlockPos.ZERO.below())) return other;
            return null;
        });
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        dock.setLevelAndPosition(level, BlockPos.ZERO);
        ItemStack charged = new ItemStack(ModContent.DEEP_NULLS[4].get());
        DeepNullData.addUpgrade(charged, "energy_upgrade");
        int rate = DeepNullConfig.getEnergyTransfer(DeepNullTier.DIAMOND);
        ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).receiveEnergy(rate, false);
        ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).receiveEnergy(rate, false);
        int stored = ((DeepNullItem) charged.getItem()).createEnergyStorage(charged).getEnergyStored();
        dock.insertNull(charged);
        dock.tick();
        require(sink.getEnergyStored() == 0, "energy pushed with Auto-Export off");
        dock.setAutoExportEnabled(true);
        dock.tick();
        require(rate > 0 && stored > rate, "test Null holds too little energy");
        int expected = Math.min(rate, stored);
        require(sink.getEnergyStored() == expected, "pushed " + sink.getEnergyStored() + " instead of " + expected);
        require(((DeepNullItem) dock.getNull().getItem()).createEnergyStorage(dock.getNull()).getEnergyStored() == stored - expected, "Null energy not reduced");
    }
    private void dockMenu() {
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        ItemStack docked = new ItemStack(ModContent.DEEP_NULLS[2].get());
        dock.insertNull(docked);
        DeepNullMenu menu = DeepNullMenu.forDock(1, player.inventory, dock.createNullHandler(), DeepNullTier.IRON, BlockPos.ZERO);
        require(menu.stillValid(player), "dock menu invalid at the dock");
        dockItems(dock).insertItem(0, new ItemStack(Items.CLAY, 5), true);
        require(menu.stillValid(player), "simulated transfer closed the dock menu");
        menu.getHandler().insertItem(0, new ItemStack(Items.DIRT, 3), false);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 3, "menu edit missed the docked Null");
        require(menu.slots.get(menu.slots.size() - 9).mayPickup(player), "dock menu locked the hotbar");
        dock.removeNull();
        require(!menu.stillValid(player), "menu stayed open after the Null left");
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
        java.util.List<DeepNullUpgradeType> expectedDamp = dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isLoaded()
                ? java.util.Arrays.asList(DeepNullUpgradeType.STONE_GENERATOR, DeepNullUpgradeType.SPONGE, DeepNullUpgradeType.GAS, DeepNullUpgradeType.ENDER)
                : java.util.Arrays.asList(DeepNullUpgradeType.STONE_GENERATOR, DeepNullUpgradeType.SPONGE, DeepNullUpgradeType.ENDER);
        require(damp.equals(expectedDamp),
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
        PlayerEntity player = player();
        player.level = mock(World.class);
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
        player.inventory.setItem(player.inventory.selected, bag);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        DeepNullUpgradeMenu menu = DeepNullUpgradeMenu.forHand(1, player.inventory, DeepNullTier.EMERALD, false, Hand.MAIN_HAND);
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
    private static int countItem(PlayerEntity player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.inventory.getContainerSize(); slot++) {
            ItemStack stack = player.inventory.getItem(slot);
            if (stack.getItem() == item) count += stack.getCount();
        }
        return count;
    }
    private void workbenchStyleRefund() {
        PlayerEntity player = player();
        NullWorkbenchBlockEntity bench = workbench();
        net.minecraftforge.items.IItemHandlerModifiable items = (net.minecraftforge.items.IItemHandlerModifiable) bench.getItemHandler();
        items.setStackInSlot(5, new ItemStack(ModContent.DEEP_NULLS[1].get()));
        items.setStackInSlot(9, new ItemStack(Items.CREEPER_HEAD));
        require(bench.applyStyleColors(0x112233, 0x445566, player), "Apply with a creeper head");
        items.setStackInSlot(9, new ItemStack(Items.IRON_PICKAXE));
        require(bench.applyStyleColors(0x112233, 0x445566, player), "Apply with a pickaxe over the creeper glass");
        require(countItem(player, Items.CREEPER_HEAD) == 1, "replacing a glass variant did not hand back its item");
        require(bench.resetStyleColors(player), "Reset");
        require(DeepNullStyle.variant(items.getStackInSlot(5)) == StyleGlassVariant.DEFAULT && !items.getStackInSlot(5).hasTag(), "Reset left style data");
        require(countItem(player, Items.IRON_PICKAXE) == 1 && items.getStackInSlot(9).isEmpty(), "Reset did not hand the pickaxe to the player");
        require(bench.applyStyleColors(0x778899, 0x112233, player) && DeepNullStyle.variant(items.getStackInSlot(5)) == StyleGlassVariant.DEFAULT,
                "Apply after Reset used a glass item");
        require(bench.resetStyleColors(player) && countItem(player, Items.IRON_PICKAXE) == 1, "a second Reset refunded again");
    }
    private void workbenchTabShiftClick() {
        PlayerEntity player = player();
        player.level = mock(World.class);
        NullWorkbenchBlockEntity bench = workbench();
        IItemHandler items = bench.getItemHandler();
        dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu(0, player.inventory, bench);
        int hotbar = menu.slots.size() - 9;
        player.inventory.setItem(0, new ItemStack(ModContent.DEEP_NULLS[1].get()));
        menu.quickMoveStack(player, hotbar);
        require(items.getStackInSlot(0).getItem() == ModContent.DEEP_NULLS[1].get() && items.getStackInSlot(5).isEmpty(), "Craft tab did not take the Null into the grid");
        require(menu.clickMenuButton(player, dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu.BUTTON_TAB_BASE + dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu.TAB_SYNC), "switch to Sync");
        player.inventory.setItem(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
        menu.quickMoveStack(player, hotbar);
        require(items.getStackInSlot(5).getItem() == ModContent.DEEP_NULLS[2].get(), "Sync tab did not take the Null into the Null slot");
        require(menu.clickMenuButton(player, dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu.BUTTON_TAB_BASE + dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu.TAB_STYLE), "switch to Style");
        player.inventory.setItem(0, new ItemStack(ModContent.SYNCHRONIZER.get()));
        menu.quickMoveStack(player, hotbar);
        require(items.getStackInSlot(6).isEmpty() && !player.inventory.getItem(0).isEmpty(), "Style tab took a Synchronizer");
        player.inventory.setItem(0, new ItemStack(Items.CREEPER_HEAD));
        menu.quickMoveStack(player, hotbar);
        require(!items.getStackInSlot(9).isEmpty(), "Style tab did not take the style item");
    }
    private void craftingTransferFromNulls() {
        PlayerEntity player = player();
        when(player.getUUID()).thenReturn(java.util.UUID.randomUUID());
        player.level = mock(World.class);
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        storage.insertItem(0, new ItemStack(Items.OAK_PLANKS, 10), false);
        player.inventory.setItem(0, bag);
        player.inventory.setItem(1, new ItemStack(Items.OAK_PLANKS, 1));
        net.minecraft.inventory.container.WorkbenchContainer menu = new net.minecraft.inventory.container.WorkbenchContainer(7, player.inventory);
        field(player, PlayerEntity.class, "containerMenu", menu);
        net.minecraft.util.NonNullList<net.minecraft.item.crafting.Ingredient> ingredients =
                net.minecraft.util.NonNullList.withSize(2, net.minecraft.item.crafting.Ingredient.of(Items.OAK_PLANKS));
        net.minecraft.item.crafting.ShapedRecipe sticks = new net.minecraft.item.crafting.ShapedRecipe(
                new net.minecraft.util.ResourceLocation("minecraft", "stick"), "", 1, 2, ingredients, new ItemStack(Items.STICK, 4));
        dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.TransferPlan max =
                dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.planTransfer(menu, player, sticks, true);
        require(max != null && max.craftCount() == 5, "max transfer did not count the Null's extractable planks (Keep 1)");
        require(dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.executeTransfer(menu, player, sticks, false), "the transfer failed");
        require(menu.getSlot(1).getItem().getCount() == 1 && menu.getSlot(4).getItem().getCount() == 1
                && menu.getSlot(1).getItem().getItem() == Items.OAK_PLANKS, "the grid was not laid out as the recipe");
        require(player.inventory.getItem(1).isEmpty() && storage.getStackInSlot(0).getCount() == 9,
                "loose planks were not used before the Null's");

        dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.captureGrid(player);
        // Closing the table moves the grid into the inventory before the close event.
        player.inventory.setItem(5, new ItemStack(Items.OAK_PLANKS, 2));
        menu.getSlot(1).set(ItemStack.EMPTY);
        menu.getSlot(4).set(ItemStack.EMPTY);
        require(dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.returnOnClose(player, menu), "nothing went back on close");
        require(player.inventory.getItem(5).isEmpty() && storage.getStackInSlot(0).getCount() == 11,
                "the grid's planks did not go back into the Null");
        require(!dev.deepdaddyttv.deepnullreforged.inventory.NullCraftingTransfer.hasSession(player, menu.containerId), "the return session stayed open");
    }

    private void workbenchJeiTransfer() {
        PlayerEntity player = player();
        player.level = mock(World.class);
        NullWorkbenchBlockEntity bench = workbench();
        dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu(0, player.inventory, bench);
        dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchRecipes.CraftRecipe recipe =
                dev.deepdaddyttv.deepnullreforged.recipe.NullWorkbenchTransfer.findRecipe(ModContent.DEEP_NULLS[0].get().getRegistryName());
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

    private DeepNullMenu heldMenu(PlayerEntity player, ItemStack bag, DeepNullItemHandler handler) {
        player.inventory.setItem(0, bag);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        return new DeepNullMenu(3, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.REDSTONE);
    }
    private static boolean action(DeepNullMenu menu, long nonce, dev.deepdaddyttv.deepnullreforged.inventory.NullStorageAction action, int source, int target) {
        return dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket.apply(menu,
                new dev.deepdaddyttv.deepnullreforged.network.StorageActionPacket(menu.containerId, nonce, action.id(), source, target));
    }
    private void storageShortcuts() {
        PlayerEntity player = player();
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
        PlayerEntity player = player();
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
        DeepNullMenu clientMenu = new DeepNullMenu(id, player().inventory, clientHandler, Hand.MAIN_HAND, DeepNullTier.REDSTONE);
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
        net.minecraftforge.items.ItemStackHandler chest = new net.minecraftforge.items.ItemStackHandler(4);
        chest.insertItem(0, new ItemStack(Items.DIRT, 1), false);
        require(!NullTransfers.itemsToTarget(storage, chest, TransferOutputMode.LOCKED), "a locked Null gave items away");
        require(NullTransfers.itemsToTarget(storage, chest, TransferOutputMode.MATCHING), "Transfer Matching moved nothing");
        int keptDirt = storage.getStackInSlot(1).getCount();
        require(storage.getStackInSlot(0).getCount() == 64 && keptDirt == storage.getExtractionMinimum(1),
                "Transfer Matching moved cobblestone the chest did not have, or went past the keep amount");
        require(NullTransfers.itemsToTarget(storage, chest, TransferOutputMode.ALL), "Transfer All moved nothing");
        require(storage.getStackInSlot(0).getCount() == storage.getExtractionMinimum(0), "Transfer All went past the keep amount");
        net.minecraftforge.items.ItemStackHandler barrel = new net.minecraftforge.items.ItemStackHandler(2);
        barrel.insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false);
        barrel.insertItem(1, new ItemStack(Items.STONE, 5), false);
        require(NullTransfers.itemsFromTargetMatching(storage, barrel), "the matching pull moved nothing");
        require(barrel.getStackInSlot(0).isEmpty() && barrel.getStackInSlot(1).getCount() == 5
                && storage.getStackInSlot(0).getCount() == storage.getExtractionMinimum(0) + 5, "the pull took a new item or lost cobblestone");
        NullTransfers.setDirectionMode(bag, TransferDirectionMode.INSERT.cycle());
        require(NullTransfers.directionMode(bag) == TransferDirectionMode.EXTRACT && !NullTransfers.directionMode(bag).allowsInsert(),
                "the direction mode was not saved");
    }

    private void storageNetworkNonTargets() {
        for (String path : new String[]{"drive", "controller", "energy_cell", "io_port"}) {
            require(NullTransfers.isStorageNetworkNonTarget(new net.minecraft.util.ResourceLocation("appliedenergistics2", path)),
                    "AE2 " + path + " still counts as a transfer target");
        }
        for (String path : new String[]{"chest", "interface", "fluid_interface", "cable_bus"}) {
            require(!NullTransfers.isStorageNetworkNonTarget(new net.minecraft.util.ResourceLocation("appliedenergistics2", path)),
                    "AE2 " + path + " is no longer a transfer target");
        }
        require(NullTransfers.isStorageNetworkNonTarget(new net.minecraft.util.ResourceLocation("refinedstorage", "disk_drive"))
                && !NullTransfers.isStorageNetworkNonTarget(new net.minecraft.util.ResourceLocation("refinedstorage", "interface"))
                && !NullTransfers.isStorageNetworkNonTarget(new net.minecraft.util.ResourceLocation("minecraft", "chest")),
                "the Refined Storage or vanilla target rules are wrong");
        // The real click path: an AE2 drive exposes an item handler, but the click must fall through so the Null places.
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) bag.getItem()).createHandler(bag).insertItem(0, new ItemStack(Items.COBBLESTONE, 16), false);
        net.minecraft.block.Block drive = new net.minecraft.block.Block(net.minecraft.block.AbstractBlock.Properties.of(net.minecraft.block.material.Material.STONE));
        drive.setRegistryName("appliedenergistics2", "drive");
        net.minecraft.block.Block chestBlock = new net.minecraft.block.Block(net.minecraft.block.AbstractBlock.Properties.of(net.minecraft.block.material.Material.STONE));
        chestBlock.setRegistryName("appliedenergistics2", "chest");
        net.minecraftforge.items.ItemStackHandler cells = new net.minecraftforge.items.ItemStackHandler(4);
        TileEntity tile = mock(TileEntity.class);
        doReturn(net.minecraftforge.common.util.LazyOptional.of(() -> cells)).when(tile).getCapability(any(), any());
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        BlockPos pos = new BlockPos(0, 64, 0);
        when(level.getBlockEntity(pos)).thenReturn(tile);
        when(level.getBlockState(pos)).thenReturn(drive.defaultBlockState());
        ItemUseContext click = new ItemUseContext(player, Hand.MAIN_HAND,
                new BlockRayTraceResult(new Vector3d(0.5D, 65.0D, 0.5D), Direction.UP, pos, false));
        require(NullTransfers.tryShiftTransfer(click) == ActionResultType.PASS && cells.getStackInSlot(0).isEmpty(),
                "Shift+right-click on an AE2 drive moved items instead of placing");
        when(level.getBlockState(pos)).thenReturn(chestBlock.defaultBlockState());
        require(NullTransfers.tryShiftTransfer(click) == ActionResultType.CONSUME && !cells.getStackInSlot(0).isEmpty(),
                "Shift+right-click on an ME Chest did not transfer");
    }

    private void workbenchBothHalvesExposeStorage() {
        BlockPos mainPos = new BlockPos(10, 64, 10);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockState mainState = ModContent.NULL_WORKBENCH.get().defaultBlockState()
                    .setValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.FACING, facing);
            BlockState extensionState = mainState.setValue(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.PART,
                    dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchPart.EXTENSION);
            BlockPos extensionPos = mainPos.relative(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.extensionDirection(facing));
            require(dev.deepdaddyttv.deepnullreforged.block.NullWorkbenchBlock.resolveMainPos(extensionState, extensionPos).equals(mainPos),
                    "the second half facing " + facing + " looks for the main half in the wrong place");
            World level = mock(World.class);
            when(level.getBlockState(mainPos)).thenReturn(mainState);
            when(level.getBlockState(extensionPos)).thenReturn(extensionState);
            dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity main = new dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity();
            dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity extension = new dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity();
            main.setLevelAndPosition(level, mainPos);
            extension.setLevelAndPosition(level, extensionPos);
            when(level.getBlockEntity(mainPos)).thenReturn(main);
            when(level.getBlockEntity(extensionPos)).thenReturn(extension);
            for (Direction side : Direction.values()) {
                require(extension.getCapability(net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).isPresent()
                        && main.getCapability(net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).isPresent(),
                        "a hopper on the " + side + " of a Workbench facing " + facing + " found no storage");
            }
        }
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
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        ItemStack damp = new ItemStack(ModContent.DAMP_NULLS[2].get());
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(damp);
        DampNullFluidHandler tanks = ((DampNullItem) damp.getItem()).createHandler(damp);
        tanks.fill(new FluidStack(Fluids.WATER, 3000), EXECUTE);
        tanks.fill(new FluidStack(Fluids.LAVA, 2000), EXECUTE);
        dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.DampNullMenu(
                1, player.inventory, ((DampNullItem) damp.getItem()).getTier(), Hand.MAIN_HAND, null);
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
        require(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.mode(bag, false) == dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST,
                "a new filter did not start as a blacklist");
        require(storage.insertItem(0, new ItemStack(Items.DIRT, 4), true).isEmpty(), "a new (empty blacklist) filter refused dirt");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, false, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.WHITELIST);
        require(!storage.insertItem(0, new ItemStack(Items.DIRT, 4), true).isEmpty(), "an empty whitelist let dirt in");
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(bag);
        dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.DeepNullFilterMenu(
                1, player.inventory, DeepNullTier.IRON, Hand.MAIN_HAND, null, false,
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

    private void refillLeavesRefusedItems() {
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullItemHandler storage = ((DeepNullItem) bag.getItem()).createHandler(bag);
        storage.insertItem(0, new ItemStack(Items.DIRT, 4), false);
        storage.insertItem(1, new ItemStack(Items.COBBLESTONE, storage.getSlotLimit(1) - 10), false);
        DeepNullData.addUpgrade(bag, "filter_upgrade");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, false, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.WHITELIST);
        // Gives items but takes none, like a network that is full: anything taken out and refused would be lost.
        net.minecraftforge.items.ItemStackHandler source = new net.minecraftforge.items.ItemStackHandler(2) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        };
        source.setStackInSlot(0, new ItemStack(Items.DIRT, 32));
        source.setStackInSlot(1, new ItemStack(Items.COBBLESTONE, 64));
        require(!NullTransfers.itemsFromTargetMatching(storage, source), "a refused refill reported moving something");
        require(source.getStackInSlot(0).getCount() == 32 && source.getStackInSlot(1).getCount() == 64 && storage.getStackInSlot(0).getCount() == 4,
                "the refill took items the filter blocks");
        dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilters.setMode(bag, false, dev.deepdaddyttv.deepnullreforged.inventory.DeepNullFilterMode.BLACKLIST);
        require(NullTransfers.itemsFromTargetMatching(storage, source), "an allowed refill moved nothing");
        require(source.getStackInSlot(0).isEmpty() && storage.getStackInSlot(0).getCount() == 36, "the allowed refill did not move all the dirt");
        require(source.getStackInSlot(1).getCount() == 54 && storage.getStackInSlot(1).getCount() == storage.getSlotLimit(1), "a nearly full slot took more than it could hold");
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
        World world = mock(World.class);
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

    private void dampNullGasTanks() {
        ItemStack bag = new ItemStack(ModContent.DAMP_NULLS[4].get());
        DampNullFluidHandler handler = ((DampNullItem) bag.getItem()).createHandler(bag);
        int capacity = handler.getTankCapacity(0);
        require(handler.fillGas(0, "mekanism:hydrogen", 500, true) == 500, "gas fills an empty tank");
        require("mekanism:hydrogen".equals(handler.gasIn(0)) && handler.gasAmount(0) == 500, "gas is stored");
        require(handler.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "water still fits");
        require(handler.getFluidInTank(0).isEmpty() && handler.getFluidInTank(1).getAmount() == 1000, "water skips the gas tank");
        require(handler.fillTank(0, new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "no fluid into a gas tank");
        require(handler.fillGas(1, "mekanism:hydrogen", 100, false) == 0, "no gas into a fluid tank");
        require(handler.fillGas(0, "mekanism:oxygen", 100, false) == 0, "no second gas in one tank");
        require(handler.gasTankFor("mekanism:hydrogen") == 0 && handler.gasTankFor("mekanism:oxygen") == 2, "gas tank lookup");
        require(handler.fillGas(0, "mekanism:hydrogen", Long.MAX_VALUE / 4, true) == capacity - 500, "gas stops at capacity");
        DampNullFluidHandler reloaded = ((DampNullItem) bag.getItem()).createHandler(ItemStack.of(bag.save(new CompoundNBT())));
        require(reloaded.gasAmount(0) == capacity && reloaded.getFluidInTank(1).getAmount() == 1000, "gases survive a save");
        require(handler.swapTanks(0, 2) && handler.gasIn(0) == null && "mekanism:hydrogen".equals(handler.gasIn(2)), "gas tanks swap");
        require(handler.drainGas(2, 200, true) == 200 && handler.gasAmount(2) == capacity - 200, "gas drains");
        require(handler.clearTank(2) && handler.gasIn(2) == null, "clear empties a gas tank");
        CompoundNBT channelStorage = new CompoundNBT();
        net.minecraft.nbt.ListNBT gases = new net.minecraft.nbt.ListNBT();
        CompoundNBT entry = new CompoundNBT();
        entry.putString("Gas", "mekanism:hydrogen");
        entry.putLong("Amount", 10);
        gases.add(entry);
        channelStorage.put("Gases", gases);
        require(!dev.deepdaddyttv.deepnullreforged.inventory.EnderLink.isStorageEmpty(channelStorage), "an Ender channel holding gas is not empty");
        require(dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgrades.supports(DeepNullTier.DIAMOND, true,
                dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType.GAS)
                == dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isLoaded(), "Chemical Upgrade needs Mekanism");
        if (dev.deepdaddyttv.deepnullreforged.integration.mekanism.MekanismSupport.isLoaded()) MekanismGasRegression.run();
    }

    private void bucketUpgradeTargets() {
        require(DeepNullItem.isStoredBucket(new ItemStack(Items.BUCKET, 16)) && DeepNullItem.isStoredBucket(new ItemStack(Items.WATER_BUCKET))
                && DeepNullItem.isStoredBucket(new ItemStack(Items.LAVA_BUCKET)), "a bucket was not usable through the Bucket Upgrade");
        require(!DeepNullItem.isStoredBucket(new ItemStack(Items.MILK_BUCKET)) && !DeepNullItem.isStoredBucket(new ItemStack(Items.COBBLESTONE)),
                "milk or a block counted as a bucket");
    }

    private static int storedCount(DeepNullItemHandler storage, net.minecraft.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < storage.getSlots(); slot++) {
            if (storage.getStackInSlot(slot).getItem() == item) total += storage.getStackInSlot(slot).getCount();
        }
        return total;
    }

    private static ItemStack enderCard() {
        return new ItemStack(ModContent.UPGRADES.get("ender_upgrade").get());
    }

    private static ItemUseContext dockClick(PlayerEntity player, World level, ItemStack held) {
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(held);
        return new ItemUseContext(player, Hand.MAIN_HAND,
                new net.minecraft.util.math.BlockRayTraceResult(net.minecraft.util.math.vector.Vector3d.ZERO, Direction.UP, BlockPos.ZERO, false));
    }

    private void enderChannels() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            PlayerEntity player = player();
            World level = mock(World.class);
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
            PlayerEntity player = player();
            World level = mock(World.class);
            player.level = level;
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
            dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
            when(player.isShiftKeyDown()).thenReturn(true);
            when(player.isSecondaryUseActive()).thenReturn(true);
            ItemStack card = enderCard();
            when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(card);
            net.minecraft.util.math.BlockRayTraceResult hit = new net.minecraft.util.math.BlockRayTraceResult(net.minecraft.util.math.vector.Vector3d.ZERO, Direction.UP, BlockPos.ZERO, false);
            when(player.getCommandSenderWorld()).thenReturn(level);
            when(level.getBlockState(BlockPos.ZERO)).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
            net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event =
                    new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, Hand.MAIN_HAND, BlockPos.ZERO, hit);
            new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onSneakUseDock(event);
            require(!event.isCanceled(), "the dock took the Ender Upgrade's crouch-click");
            require(ModContent.DEEP_NULL_DOCK.get().use(ModContent.DEEP_NULL_DOCK.get().defaultBlockState(), level, BlockPos.ZERO, player, Hand.MAIN_HAND, hit) == net.minecraft.util.ActionResultType.PASS,
                    "the dock block took the Ender Upgrade's crouch-click");
            require(!dock.getNull().isEmpty() && !DeepNullUpgrades.has(dock.getNull(), DeepNullUpgradeType.ENDER), "the crouch-click installed the card");
            require(card.getItem().useOn(dockClick(player, level, card)).consumesAction() && EnderUpgradeItem.isLinked(card), "the card did not link");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private void dockSneakRetrieve() {
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        when(player.getCommandSenderWorld()).thenReturn(level);
        when(player.isShiftKeyDown()).thenReturn(true);
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(new ItemStack(Items.IRON_PICKAXE));
        net.minecraft.util.math.BlockRayTraceResult hit = new net.minecraft.util.math.BlockRayTraceResult(
                net.minecraft.util.math.vector.Vector3d.ZERO, net.minecraft.util.Direction.UP, BlockPos.ZERO, false);
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock empty =
                new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, Hand.MAIN_HAND, BlockPos.ZERO, hit);
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onSneakUseDock(empty);
        require(empty.getUseBlock() == net.minecraftforge.eventbus.api.Event.Result.DEFAULT, "an empty dock took a sneak-use from a held item");
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock loaded =
                new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, Hand.MAIN_HAND, BlockPos.ZERO, hit);
        when(level.getBlockState(BlockPos.ZERO)).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onSneakUseDock(loaded);
        require(loaded.isCanceled() && loaded.getCancellationResult().consumesAction(), "sneak-use with a held item skipped the loaded dock");
        require(dock.getNull().isEmpty(), "sneak-use with a pickaxe left the Null in the dock");
    }

    private void workbenchDampNullKeepsContents() {
        NullWorkbenchBlockEntity bench = workbench();
        net.minecraftforge.items.IItemHandlerModifiable items = (net.minecraftforge.items.IItemHandlerModifiable) bench.getItemHandler();
        ItemStack filled = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) filled.getItem()).createHandler(filled).insertItem(0, new ItemStack(Items.COBBLESTONE, 32), false);
        items.setStackInSlot(0, filled);
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        tick(bench, 80);
        require(items.getStackInSlot(4).isEmpty(), "made a DampNull from a Null that holds items");
        require(((DeepNullItem) items.getStackInSlot(0).getItem()).createHandler(items.getStackInSlot(0)).getStackInSlot(0).getCount() == 32, "the Null lost its items");
        require(!items.getStackInSlot(1).isEmpty(), "the Fluid Upgrade was used");
        // Upgrades a DampNull can't hold go back into the grid, and the ones it can hold carry over.
        ItemStack filtered = new ItemStack(ModContent.DEEP_NULLS[2].get());
        DeepNullTier dampTier = ((dev.deepdaddyttv.deepnullreforged.item.DampNullItem) ModContent.DAMP_NULLS[2].get()).getTier();
        java.util.List<DeepNullUpgradeType> refused = new java.util.ArrayList<>();
        for (DeepNullUpgradeType type : new DeepNullUpgradeType[]{DeepNullUpgradeType.FILTER, DeepNullUpgradeType.FLUID, DeepNullUpgradeType.AUTO_FEEDING}) {
            require(!DeepNullUpgrades.supports(dampTier, true, type) && DeepNullUpgrades.install(filtered, type), type + " is DampNull-safe or would not install");
            refused.add(type);
        }
        require(DeepNullUpgrades.install(filtered, DeepNullUpgradeType.ENDER), "Ender install beside the Filter failed");
        // Anything else in the grid means no recipe matches, so the Null and its upgrades stay put.
        items.setStackInSlot(0, filtered);
        items.setStackInSlot(2, new ItemStack(Items.DIRT, 64));
        tick(bench, 80);
        require(items.getStackInSlot(4).isEmpty() && items.getStackInSlot(0) == filtered && DeepNullUpgrades.has(filtered, DeepNullUpgradeType.FILTER),
                "crafted with another item in the grid, or the Null lost its upgrades");
        items.setStackInSlot(2, ItemStack.EMPTY);
        tick(bench, 80);
        ItemStack refunded = items.getStackInSlot(4);
        require(refunded.getItem() == ModContent.DAMP_NULLS[2].get() && DeepNullUpgrades.has(refunded, DeepNullUpgradeType.ENDER),
                "a Null with DampNull-unsafe upgrades made no DampNull, or lost its Ender Upgrade");
        require(bench.getQueuedOutputCount() == refused.size(), "the upgrades the DampNull can't hold were not queued behind the output");
        for (int slot = 0; slot < 4; slot++) require(items.getStackInSlot(slot).isEmpty(), "the craft left something in the grid");
        java.util.List<ItemStack> handedBack = takeQueuedOutput(bench, items);
        for (DeepNullUpgradeType type : refused) {
            require(!DeepNullUpgrades.has(refunded, type), type + " went onto the DampNull");
            int back = 0;
            for (ItemStack stack : handedBack) if (DeepNullUpgrades.typeOf(stack) == type) back += stack.getCount();
            require(back == 1, type + " did not come out of the output slot exactly once");
        }
        for (int slot = 0; slot < 4; slot++) items.setStackInSlot(slot, ItemStack.EMPTY);
        items.setStackInSlot(4, ItemStack.EMPTY);
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        ItemStack ender = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ender.setHoverName(new net.minecraft.util.text.StringTextComponent("Tank"));
        require(DeepNullUpgrades.install(ender, DeepNullUpgradeType.ENDER), "Ender install failed");
        items.setStackInSlot(0, ender);
        tick(bench, 80);
        ItemStack damp = items.getStackInSlot(4);
        require(damp.getItem() == ModContent.DAMP_NULLS[2].get(), "an empty Null with a DampNull-safe upgrade made nothing");
        require(DeepNullUpgrades.has(damp, DeepNullUpgradeType.ENDER), "the Ender Upgrade did not carry over");
        require(damp.hasCustomHoverName() && "Tank".equals(damp.getHoverName().getString()), "the DampNull lost the Null's name");
        require(items.getStackInSlot(0).isEmpty() && items.getStackInSlot(1).isEmpty(), "the inputs were not used");
    }

    /** Takes the output slot item by item while the Workbench hands queued items out, as a player would. */
    private java.util.List<ItemStack> takeQueuedOutput(NullWorkbenchBlockEntity bench, net.minecraftforge.items.IItemHandlerModifiable items) {
        java.util.List<ItemStack> taken = new java.util.ArrayList<>();
        items.setStackInSlot(4, ItemStack.EMPTY);
        for (int round = 0; round < 20 && bench.getQueuedOutputCount() + (items.getStackInSlot(4).isEmpty() ? 0 : 1) > 0; round++) {
            tick(bench, 1);
            if (!items.getStackInSlot(4).isEmpty()) {
                taken.add(items.getStackInSlot(4).copy());
                items.setStackInSlot(4, ItemStack.EMPTY);
            }
        }
        require(bench.getQueuedOutputCount() == 0, "items stayed queued behind the output slot");
        return taken;
    }

    private void workbenchDampNullHandsBackLinkedEnderCard() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            PlayerEntity player = player();
            World level = mock(World.class);
            player.level = level;
            when(player.isShiftKeyDown()).thenReturn(true);
            DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
            when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
            // The docked Null holds items, so the channel does too, as in game.
            ItemStack docked = new ItemStack(ModContent.DEEP_NULLS[2].get());
            ((DeepNullItem) docked.getItem()).createHandler(docked).insertItem(0, new ItemStack(Items.COBBLESTONE, 12), false);
            require(dock.insertNull(docked), "dock refused the Null");
            ItemStack card = enderCard();
            require(card.getItem().useOn(dockClick(player, level, card)).consumesAction(), "the card did not link");
            UUID channel = EnderUpgradeItem.getChannel(card);
            ItemStack linked = new ItemStack(ModContent.DEEP_NULLS[2].get());
            require(channel != null && DeepNullUpgrades.installStack(linked, card) && EnderLink.isOnChannel(linked), "the empty Null did not join the channel");
            require(DeepNullUpgrades.install(linked, DeepNullUpgradeType.FILTER), "Filter install failed");

            NullWorkbenchBlockEntity bench = workbench();
            net.minecraftforge.items.IItemHandlerModifiable items = (net.minecraftforge.items.IItemHandlerModifiable) bench.getItemHandler();
            items.setStackInSlot(0, linked);
            items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
            tick(bench, 80);
            ItemStack damp = items.getStackInSlot(4);
            require(damp.getItem() == ModContent.DAMP_NULLS[2].get(), "a Null on an item channel made no DampNull");
            require(!DeepNullUpgrades.has(damp, DeepNullUpgradeType.ENDER), "the item-channel card went onto the DampNull");
            require(bench.getQueuedOutputCount() == 2, "the Ender card and the Filter were not both queued");
            // Nothing new starts while items are queued, even with a full recipe in the grid.
            items.setStackInSlot(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
            items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
            tick(bench, 80);
            require(items.getStackInSlot(4) == damp && bench.getCraftProgress() == 0, "a new craft started before the queue was empty");
            items.setStackInSlot(0, ItemStack.EMPTY);
            items.setStackInSlot(1, ItemStack.EMPTY);
            // The queue survives a save and load.
            CompoundNBT saved = bench.save(new CompoundNBT());
            NullWorkbenchBlockEntity reloaded = workbench();
            reloaded.load(ModContent.NULL_WORKBENCH.get().defaultBlockState(), saved);
            require(reloaded.getQueuedOutputCount() == 2, "the output queue was not saved");
            java.util.List<ItemStack> handedBack = takeQueuedOutput(bench, items);
            boolean cardBack = false;
            boolean filterBack = false;
            for (ItemStack stack : handedBack) {
                if (stack.getItem() instanceof EnderUpgradeItem && channel.equals(EnderUpgradeItem.getChannel(stack))) cardBack = true;
                if (DeepNullUpgrades.typeOf(stack) == DeepNullUpgradeType.FILTER) filterBack = true;
            }
            require(cardBack && filterBack && handedBack.size() == 2, "expected the card on its channel and the Filter back, got " + handedBack);
            EnderChannels.Channel stored = EnderChannels.get().channel(channel);
            require(stored != null && EnderLink.readItems(stored.storage().getList("Items", 10), 27).get(0).getCount() == 12,
                    "the channel lost its items when the Null became a DampNull");
            // A Null with items of its own is still refused.
            ItemStack holding = new ItemStack(ModContent.DEEP_NULLS[2].get());
            ((DeepNullItem) holding.getItem()).createHandler(holding).insertItem(0, new ItemStack(Items.DIRT, 3), false);
            items.setStackInSlot(0, holding);
            items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
            tick(bench, 80);
            require(items.getStackInSlot(4).isEmpty(), "made a DampNull from a Null that holds items");
        } finally {
            EnderChannels.useForTests(null);
        }
    }

    private void workbenchShiftClickCancels() {
        PlayerEntity player = player();
        player.level = mock(World.class);
        NullWorkbenchBlockEntity bench = workbench();
        net.minecraftforge.items.IItemHandlerModifiable items = (net.minecraftforge.items.IItemHandlerModifiable) bench.getItemHandler();
        dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu menu = new dev.deepdaddyttv.deepnullreforged.menu.NullWorkbenchMenu(0, player.inventory, bench);
        items.setStackInSlot(0, new ItemStack(ModContent.DEEP_NULLS[2].get()));
        items.setStackInSlot(1, new ItemStack(ModContent.UPGRADES.get("fluid_upgrade").get()));
        tick(bench, 40);
        require(bench.getCraftProgress() == 40, "DampNull craft did not start");
        menu.clicked(0, 0, net.minecraft.inventory.container.ClickType.QUICK_MOVE, player);
        require(items.getStackInSlot(0).isEmpty(), "shift-click left the Null in the input");
        tick(bench, 80);
        require(items.getStackInSlot(4).isEmpty(), "the craft finished after its Null was shift-clicked out");
    }

    private void dockInsertPrefersMatchingSlot() {
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        ItemStack nul = new ItemStack(ModContent.DEEP_NULLS[2].get());
        ((DeepNullItem) nul.getItem()).createHandler(nul).insertItem(3, new ItemStack(Items.COBBLESTONE, 5), false);
        require(dock.insertNull(nul), "dock refused the Null");
        IItemHandler items = dockItems(dock);
        require(items.insertItem(0, new ItemStack(Items.COBBLESTONE, 4), true).getCount() == 4, "an empty slot took cobblestone while slot 3 has room");
        ItemStack remaining = new ItemStack(Items.COBBLESTONE, 10);
        for (int slot = 0; slot < items.getSlots() && !remaining.isEmpty(); slot++) remaining = items.insertItem(slot, remaining, false);
        require(remaining.isEmpty(), "hopper-style insert left cobblestone over");
        require(items.insertItem(0, new ItemStack(Items.DIRT, 2), false).isEmpty(), "an empty slot refused a new item");
        require(dock.createNullHandler().getStackInSlot(3).getCount() == 15, "cobblestone did not join its slot");
        require(items.getStackInSlot(0).getItem() == Items.DIRT, "slot 0 does not hold the dirt");
        require(items.getStackInSlot(1).isEmpty(), "another slot was used");
    }

    private void dockScreenKeepAmounts() {
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
        DeepNullItemHandler handler = dock.createNullHandler();
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        handler.setExtractionMode(0, dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode.KEEP_16);
        DeepNullMenu menu = DeepNullMenu.forDock(1, player.inventory, handler, DeepNullTier.IRON, BlockPos.ZERO);
        menu.clicked(0, 1, net.minecraft.inventory.container.ClickType.THROW, player);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "Ctrl+Q from the dock screen took the kept items");
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        menu.quickMoveStack(player, 0);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "shift-click from the dock screen took the kept items");
        require(player.inventory.countItem(Items.COBBLESTONE) == 24, "the player did not get only the extra 24");
        player.inventory.setItem(0, new ItemStack(Items.DIRT, 5));
        menu.clicked(0, 0, net.minecraft.inventory.container.ClickType.SWAP, player);
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "a hotbar swap took the kept items");
        require(player.inventory.getItem(0).getCount() == 5 && player.inventory.getItem(0).getItem() == Items.DIRT, "the hotbar item moved");
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 40));
        menu.clicked(0, 0, net.minecraft.inventory.container.ClickType.SWAP, player);
        require(player.inventory.getItem(0).getItem() == Items.COBBLESTONE && player.inventory.getItem(0).getCount() == 24, "key 1 did not give the cobblestone past Keep 16");
        require(dock.createNullHandler().getStackInSlot(0).getCount() == 16, "key 1 took the kept items");
        require(dock.createNullHandler().containsMatching(new ItemStack(Items.DIRT)), "the dirt did not go into the Null");
        menu.clicked(0, 1, net.minecraft.inventory.container.ClickType.SWAP, player);
        require(player.inventory.getItem(1).isEmpty(), "key 2 took items at the keep amount");
        menu.clicked(0, 0, net.minecraft.inventory.container.ClickType.PICKUP, player);
        require(player.inventory.getCarried().isEmpty(), "picking up from a slot at its keep amount took items");
    }

    private void offhandUpgradeInstall() {
        PlayerEntity player = player();
        player.level = mock(World.class);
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

    private void dockCrouchInstallsUpgrade() {
        PlayerEntity player = player();
        World level = mock(World.class);
        player.level = level;
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[3].get()));
        when(player.isShiftKeyDown()).thenReturn(true);
        ItemStack upgrade = new ItemStack(ModContent.UPGRADES.get("filter_upgrade").get());
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(upgrade);
        net.minecraft.util.math.BlockRayTraceResult hit = new net.minecraft.util.math.BlockRayTraceResult(
                net.minecraft.util.math.vector.Vector3d.ZERO, net.minecraft.util.Direction.UP, BlockPos.ZERO, false);
        when(player.getCommandSenderWorld()).thenReturn(level);
        when(level.getBlockState(BlockPos.ZERO)).thenReturn(ModContent.DEEP_NULL_DOCK.get().defaultBlockState());
        net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock install =
                new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, Hand.MAIN_HAND, BlockPos.ZERO, hit);
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onSneakUseDock(install);
        require(install.isCanceled(), "the crouch-click with an upgrade never reached the dock");
        require(!dock.getNull().isEmpty(), "an upgrade took the Null out of the dock");
        require(DeepNullUpgrades.has(dock.getNull(), DeepNullUpgradeType.FILTER), "the docked Null did not get the upgrade");
        require(upgrade.isEmpty(), "the upgrade was not used");
        when(player.getItemInHand(Hand.MAIN_HAND)).thenReturn(new ItemStack(Items.CREEPER_HEAD));
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onSneakUseDock(
                new net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player, Hand.MAIN_HAND, BlockPos.ZERO, hit));
        require(dock.getNull().isEmpty(), "another item no longer takes the Null out");
    }

    private void dockOutlineFitsModel() {
        World level = mock(World.class);
        DeepNullDockBlockEntity dock = new DeepNullDockBlockEntity();
        when(level.getBlockEntity(BlockPos.ZERO)).thenReturn(dock);
        net.minecraft.block.BlockState state = ModContent.DEEP_NULL_DOCK.get().defaultBlockState();
        net.minecraft.util.math.shapes.VoxelShape empty = state.getShape(level, BlockPos.ZERO);
        require(empty.max(net.minecraft.util.Direction.Axis.Y) == 3.0D / 16.0D, "an empty dock is not 3 px tall");
        require(!containsPixel(empty, 1, 2, 1), "the outline covers the empty corner of the base plate");
        require(containsPixel(empty, 8, 2, 8), "the cradle is outside the outline");
        dock.insertNull(new ItemStack(ModContent.DEEP_NULLS[2].get()));
        net.minecraft.util.math.shapes.VoxelShape filled = state.getShape(level, BlockPos.ZERO);
        require(filled.max(net.minecraft.util.Direction.Axis.Y) == 12.0D / 16.0D, "the upright docked Null does not top out at 12 px");
        require(containsPixel(filled, 8, 8, 8), "the docked Null is outside the outline");
        require(!containsPixel(filled, 1, 10, 1), "the outline overhangs past the Null");
        require(!containsPixel(filled, 2, 8, 2) && !containsPixel(filled, 13, 8, 13), "the corners around the spinning Null are not open");
        require(containsPixel(filled, 2, 8, 8), "the Null's reach mid-spin is not covered");
        net.minecraft.block.BlockState wall = state.setValue(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING, net.minecraft.util.Direction.NORTH);
        net.minecraft.util.math.shapes.VoxelShape wallFilled = wall.getShape(level, BlockPos.ZERO);
        require(containsPixel(wallFilled, 8, 8, 15), "a wall dock's base plate is not against the wall");
        require(containsPixel(wallFilled, 8, 8, 5) && !containsPixel(wallFilled, 8, 8, 3), "a wall dock's Null does not stick out 12 px");
        require(!containsPixel(wallFilled, 2, 2, 8), "a wall dock's corners are not open");
        net.minecraft.block.BlockState roof = state.setValue(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING, net.minecraft.util.Direction.DOWN);
        net.minecraft.util.math.shapes.VoxelShape roofFilled = roof.getShape(level, BlockPos.ZERO);
        require(roofFilled.max(net.minecraft.util.Direction.Axis.Y) == 1.0D && roofFilled.min(net.minecraft.util.Direction.Axis.Y) == 4.0D / 16.0D, "a ceiling dock does not hang 12 px down");
        require(ModContent.DEEP_NULL_DOCK.get().rotate(wall, net.minecraft.util.Rotation.CLOCKWISE_90)
                .getValue(dev.deepdaddyttv.deepnullreforged.block.DeepNullDockBlock.FACING) == net.minecraft.util.Direction.EAST, "rotating a wall dock did not turn it");
        require(!state.getCollisionShape(level, BlockPos.ZERO).isEmpty(), "the dock lost its collision");
    }
    private static boolean pickUp(PlayerEntity player, ItemEntity entity) {
        net.minecraftforge.event.entity.player.EntityItemPickupEvent event =
                new net.minecraftforge.event.entity.player.EntityItemPickupEvent(player, entity);
        new dev.deepdaddyttv.deepnullreforged.DeepNullEvents().onPickup(event);
        return event.isCanceled();
    }

    /** Picks up {@code incoming} with a compressing Null at slot 0; returns what stays on the ground. */
    private static int compressingPickup(ItemStack bag, ItemStack incoming, int size, ItemStack result) {
        PlayerEntity player = player();
        World world = mock(World.class);
        player.level = world;
        net.minecraft.item.crafting.RecipeManager recipes = mock(net.minecraft.item.crafting.RecipeManager.class);
        when(world.getRecipeManager()).thenReturn(recipes);
        net.minecraft.item.crafting.ICraftingRecipe recipe = mock(net.minecraft.item.crafting.ICraftingRecipe.class);
        when(recipe.assemble(any())).thenAnswer(call -> result.copy());
        final Item input = incoming.getItem();
        when(recipes.getRecipeFor(any(), any(), eq(world))).thenAnswer(call -> {
            net.minecraft.inventory.IInventory grid = call.getArgument(1);
            return grid.getContainerSize() == size * size && grid.getItem(0).getItem() == input
                    ? java.util.Optional.of(recipe) : java.util.Optional.empty();
        });
        player.inventory.setItem(0, bag);
        ItemEntity entity = mock(ItemEntity.class);
        when(entity.getItem()).thenReturn(incoming);
        return pickUp(player, entity) ? 0 : incoming.getCount();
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

    private void autoSmeltingWithoutRoom() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            for (boolean voids : new boolean[]{false, true}) {
                setConfig("serverVoidFullItemsOnPickup", voids);
                // Room for no smelted stone, 10 and all 64.
                for (int room : new int[]{0, 10, 64}) {
                    ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[3].get());
                    DeepNullData.addUpgrade(bag, "auto_smelting_upgrade");
                    DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
                    int stone = handler.getSlotLimit(1) - room;
                    handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 64));
                    handler.setStackInSlot(1, new ItemStack(Items.STONE, stone));
                    int ground = smeltingPickup(bag, new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.STONE));
                    int raw = handler.getStackInSlot(0).getCount();
                    int made = handler.getStackInSlot(1).getCount() - stone;
                    require(ground == 0 && made == room && raw == 128 - room, "room for " + room + " stone: smelted " + made
                            + ", " + raw + " cobblestone stored, " + ground + " left on the ground");
                }
            }
        } finally {
            setConfig("serverVoidFullItemsOnPickup", voiding);
        }
    }

    private void rightClickTakesHalf() {
        // Stored count, Keep amount, expected on the cursor after a right-click.
        for (int[] row : new int[][]{{40, 1, 20}, {41, 1, 21}, {1, 0, 1}, {1, 1, 0}, {40, 30, 10}, {64, 0, 32}, {500, 1, 64}, {Integer.MAX_VALUE, 0, 64}}) {
            PlayerEntity player = player();
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[5].get());
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, row[0]));
            handler.setCustomExtractionMinimum(0, row[1]);
            DeepNullMenu menu = new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.EMERALD);
            menu.clicked(0, 1, ClickType.PICKUP, player);
            int taken = player.inventory.getCarried().getCount();
            int left = handler.getStackInSlot(0).getCount();
            require(taken == row[2] && left == row[0] - taken, "right-clicking " + row[0] + " with Keep " + row[1] + " took " + taken
                    + " and left " + left + ", expected " + row[2]);
        }
        PlayerEntity player = player();
        ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[6].get());
        DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
        handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 1));
        new DeepNullMenu(1, player.inventory, handler, Hand.MAIN_HAND, DeepNullTier.CREATIVE).clicked(0, 1, ClickType.PICKUP, player);
        require(player.inventory.getCarried().getCount() == 32, "right-clicking endless storage took " + player.inventory.getCarried().getCount());
    }

    private void thrownItemsWait() {
        Object voiding = staticField("serverVoidFullItemsOnPickup");
        try {
            setConfig("serverVoidFullItemsOnPickup", true);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.start();
            PlayerEntity player = player();
            World world = mock(World.class);
            player.level = world;
            field(player, Entity.class, "random", new Random());
            net.minecraft.item.crafting.RecipeManager recipes = mock(net.minecraft.item.crafting.RecipeManager.class);
            when(world.getRecipeManager()).thenReturn(recipes);
            when(recipes.getRecipeFor(any(), any(), eq(world))).thenReturn(java.util.Optional.empty());
            when(player.drop(any(ItemStack.class), anyBoolean())).thenCallRealMethod();
            when(player.drop(any(ItemStack.class), anyBoolean(), anyBoolean())).thenCallRealMethod();
            when(player.captureDrops(any())).thenCallRealMethod();
            when(player.captureDrops()).thenCallRealMethod();
            when(player.drop(anyBoolean())).thenCallRealMethod();
            when(player.getCommandSenderWorld()).thenReturn(world);
            java.util.List<ItemEntity> spawned = new ArrayList<>();
            when(world.addFreshEntity(any())).thenAnswer(call -> spawned.add(call.getArgument(0)));
            ItemStack bag = new ItemStack(ModContent.DEEP_NULLS[0].get());
            player.inventory.setItem(0, bag);
            DeepNullItemHandler handler = ((DeepNullItem) bag.getItem()).createHandler(bag);
            handler.setStackInSlot(0, new ItemStack(Items.COBBLESTONE, 10));
            handler.setStackInSlot(1, new ItemStack(Items.SAND, handler.getSlotLimit(1)));
            CompoundNBT before = bag.getTag().copy();

            // The real Q path: drop the held stack through Forge's toss event.
            player.inventory.selected = 1;
            player.inventory.setItem(1, new ItemStack(Items.COBBLESTONE, 5));
            require(player.drop(true) && spawned.size() == 1 && player.inventory.getItem(1).isEmpty(), "Q did not throw the held stack");
            require(pickupDelay(spawned.get(0)) == 100, "an item thrown with Q did not wait 5 seconds");
            // Clicking outside a screen calls drop(stack, true); a death drops with drop(stack, true, false).
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), true)) == 100, "an item dropped from a screen did not wait 5 seconds");
            require(pickupDelay(player.drop(new ItemStack(Items.DIRT, 5), true)) == 40, "an item no Null takes lost its normal delay");
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), true, false)) == 40, "a death drop was treated as thrown");
            require(pickupDelay(player.drop(new ItemStack(Items.SAND, 5), true)) == 100, "a full Null that voids the item did not count");
            setConfig("serverVoidFullItemsOnPickup", false);
            require(pickupDelay(player.drop(new ItemStack(Items.SAND, 5), true)) == 40, "a full Null that leaves the item counted");
            bag.getOrCreateTag().putBoolean(DeepNullData.AUTO_PICKUP, false);
            require(pickupDelay(player.drop(new ItemStack(Items.COBBLESTONE, 5), true)) == 40, "a Null with auto-pickup off counted");
            bag.getOrCreateTag().putBoolean(DeepNullData.AUTO_PICKUP, true);
            require(handler.getStackInSlot(0).getCount() == 10 && bag.getTag().getCompound(DeepNullItemHandler.INVENTORY_TAG)
                    .equals(before.getCompound(DeepNullItemHandler.INVENTORY_TAG)), "checking a thrown item changed the Null");

            // Items the Null would compress wait too, and nothing is crafted while checking.
            DeepNullData.addUpgrade(bag, "advanced_compression_upgrade");
            handler.setStackInSlot(2, new ItemStack(Items.IRON_BLOCK));
            net.minecraft.item.crafting.ICraftingRecipe recipe = mock(net.minecraft.item.crafting.ICraftingRecipe.class);
            when(recipe.assemble(any())).thenAnswer(call -> new ItemStack(Items.IRON_BLOCK));
            when(recipes.getRecipeFor(any(), any(), eq(world))).thenAnswer(call -> java.util.Optional.of(recipe));
            require(pickupDelay(player.drop(new ItemStack(Items.IRON_INGOT, 9), true)) == 100, "ingots the Null compresses did not wait");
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

        // Auto-Smelting: one item smelts into 2 bricks (stand-in recipe). Room for 3 bricks fits one of 3 smelts.
        ItemStack smelter = new ItemStack(ModContent.DEEP_NULLS[3].get());
        DeepNullData.addUpgrade(smelter, "auto_smelting_upgrade");
        DeepNullItemHandler smelted = ((DeepNullItem) smelter.getItem()).createHandler(smelter);
        int before = smelted.getSlotLimit(0) - 3;
        smelted.setStackInSlot(0, new ItemStack(Items.STONE_BRICKS, before));
        int left = smeltingPickup(smelter, new ItemStack(Items.COBBLESTONE, 3), new ItemStack(Items.STONE_BRICKS, 2));
        int added = smelted.getStackInSlot(0).getCount() - before;
        require(left == 2 && added == 2, "3 items smelted into " + added + " bricks with " + left + " left on the ground");
    }

    private void heldNullSharedAccessors() {
        PlayerEntity player = player();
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
        DeepNullItemHandler reloaded = item.createHandler(ItemStack.of(bag.save(new CompoundNBT())));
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
        require(dampItem.createHandler(ItemStack.of(damp.save(new CompoundNBT()))).drain(5000, SIMULATE).getAmount() == 1000, "the other tank was lost");
    }

    private void enderSimulationCreatesNothing() {
        EnderChannels.useForTests(new EnderChannels());
        try {
            CompoundNBT storage = new CompoundNBT();
            net.minecraft.util.NonNullList<ItemStack> items = net.minecraft.util.NonNullList.withSize(36, ItemStack.EMPTY);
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
            CompoundNBT before = channel.storage().copy();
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
        PlayerEntity player = player();
        World world = mock(World.class);
        player.level = world;
        net.minecraft.item.crafting.RecipeManager recipes = mock(net.minecraft.item.crafting.RecipeManager.class);
        when(world.getRecipeManager()).thenReturn(recipes);
        net.minecraft.item.crafting.FurnaceRecipe recipe = mock(net.minecraft.item.crafting.FurnaceRecipe.class);
        when(recipe.getResultItem()).thenReturn(result);
        when(recipes.getRecipeFor(any(), any(), eq(world))).thenAnswer(call ->
                call.getArgument(0) == net.minecraft.item.crafting.IRecipeType.SMELTING
                        ? java.util.Optional.of(recipe) : java.util.Optional.empty());
        player.inventory.setItem(0, bag);
        ItemEntity entity = mock(ItemEntity.class);
        when(entity.getItem()).thenReturn(incoming);
        return pickUp(player, entity) ? 0 : incoming.getCount();
    }

    private static boolean containsPixel(net.minecraft.util.math.shapes.VoxelShape shape, int x, int y, int z) {
        double px = (x + 0.5D) / 16.0D, py = (y + 0.5D) / 16.0D, pz = (z + 0.5D) / 16.0D;
        for (net.minecraft.util.math.AxisAlignedBB box : shape.toAabbs()) if (box.contains(px, py, pz)) return true;
        return false;
    }

}

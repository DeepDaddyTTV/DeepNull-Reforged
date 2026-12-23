package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.entity.DampNullBalloon;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.menu.DeepNullMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

/** Balloon Upgrade: a thrown bucket is paid for only when its fluid is really placed, and never twice. */
@PrefixGameTestTemplate(false)
public final class BalloonGameTests {
    private static final int BUCKET = 1000;
    private static final BlockPos FLOOR = new BlockPos(3, 1, 3);
    private static final BlockPos LANDING = FLOOR.above();

    private BalloonGameTests() {
    }

    private static ItemStack dampNull(GameTestHelper helper, boolean balloon, Fluid fluid, int amount) {
        ItemStack stack = DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD);
        DeepNullInventory inventory = open(helper, stack);
        if (balloon) {
            helper.assertTrue(inventory.getUpgradeHandler().insertItem(DeepNullUpgradeType.BALLOON.slot(),
                    DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.BALLOON), false).isEmpty(), "A DampNull takes a Balloon Upgrade");
        }
        inventory.fillFluid(0, new FluidStack(fluid, amount), false);
        return stack;
    }

    private static DeepNullInventory open(GameTestHelper helper, ItemStack stack) {
        return new DeepNullInventory(DeepNullTier.GOLD, stack, helper.getLevel().registryAccess(), null);
    }

    private static int stored(GameTestHelper helper, ItemStack stack) {
        return open(helper, stack).getFluidInSlot(0).getAmount();
    }

    /** Runs the body with a real player whose first slot holds the given Null, over a stone floor in a glass pit. */
    private static void withPlayer(GameTestHelper helper, ItemStack stack, Consumer<ServerPlayer> body) {
        buildPit(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
            player.setPos(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.getInventory().selected = 0;
            player.getInventory().setItem(0, stack);
            body.accept(player);
        } finally {
            DeepNullGameTestSupport.leave(helper, player);
        }
        helper.succeed();
    }

    private static void buildPit(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(FLOOR.offset(-1, 0, -1), FLOOR.offset(1, 0, 1))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        for (BlockPos pos : List.of(LANDING.north(), LANDING.south(), LANDING.east(), LANDING.west())) {
            helper.setBlock(pos, Blocks.GLASS);
        }
    }

    private static DampNullBalloon balloon(GameTestHelper helper, ServerPlayer player, Fluid fluid) {
        DampNullBalloon balloon = new DampNullBalloon(helper.getLevel(), player, 0, 0, new FluidStack(fluid, BUCKET));
        BlockPos start = helper.absolutePos(LANDING.above(3));
        balloon.setPos(start.getX() + 0.5D, start.getY(), start.getZ() + 0.5D);
        balloon.setDeltaMovement(new Vec3(0.0D, -0.6D, 0.0D));
        return balloon;
    }

    private static void land(GameTestHelper helper, DampNullBalloon balloon) {
        for (int i = 0; i < 100 && !balloon.isRemoved(); i++) {
            balloon.tick();
        }
        helper.assertTrue(balloon.isRemoved(), "The balloon lands and is gone");
    }

    private static void drop(GameTestHelper helper, ServerPlayer player, Fluid fluid) {
        land(helper, balloon(helper, player, fluid));
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void landing_places_one_bucket_and_drains_one(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, 5 * BUCKET);
        withPlayer(helper, stack, player -> {
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.WATER, LANDING);
            helper.assertValueEqual(stored(helper, stack), 4 * BUCKET, "One bucket paid");
            drop(helper, player, Fluids.WATER);
            helper.assertValueEqual(stored(helper, stack), 4 * BUCKET, "Water landing in water is not wasted");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void balloons_in_flight_cannot_place_more_than_is_stored(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, BUCKET);
        withPlayer(helper, stack, player -> {
            DampNullBalloon first = balloon(helper, player, Fluids.WATER);
            DampNullBalloon second = balloon(helper, player, Fluids.WATER);
            land(helper, first);
            helper.assertBlockPresent(Blocks.WATER, LANDING);
            helper.setBlock(LANDING, Blocks.AIR);
            land(helper, second);
            helper.assertBlockPresent(Blocks.AIR, LANDING);
            helper.assertValueEqual(stored(helper, stack), 0, "The one bucket was used once");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void blocks_washed_away_drop_and_solid_waterloggables_fill(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, 5 * BUCKET);
        withPlayer(helper, stack, player -> {
            helper.setBlock(LANDING, Blocks.TORCH);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.WATER, LANDING);
            List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(LANDING)).inflate(2.0D),
                    item -> item.getItem().is(Items.TORCH));
            helper.assertValueEqual(drops.size(), 1, "The torch dropped");
            drops.forEach(ItemEntity::discard);

            helper.setBlock(LANDING, Blocks.OAK_SLAB);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockProperty(LANDING, BlockStateProperties.WATERLOGGED, true);
            helper.assertValueEqual(stored(helper, stack), 3 * BUCKET, "Two buckets paid");

            helper.setBlock(LANDING, Blocks.CHEST);
            helper.setBlock(LANDING.above(), Blocks.CHEST);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.CHEST, LANDING.above());
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void adventure_mode_and_placement_events_are_respected(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, 5 * BUCKET);
        withPlayer(helper, stack, player -> {
            player.setGameMode(GameType.ADVENTURE);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.AIR, LANDING);
            player.setGameMode(GameType.SURVIVAL);

            BlockPos guarded = helper.absolutePos(LANDING);
            Consumer<net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent> claim = event -> {
                if (event.getPos().equals(guarded)) {
                    event.setCanceled(true);
                }
            };
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                    net.neoforged.bus.api.EventPriority.NORMAL, false, net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent.class, claim);
            try {
                drop(helper, player, Fluids.WATER);
            } finally {
                net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(claim);
            }
            helper.assertBlockPresent(Blocks.AIR, LANDING);
            helper.assertValueEqual(stored(helper, stack), 5 * BUCKET, "Refused balloons cost nothing");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void only_a_matching_dampnull_pays(GameTestHelper helper) {
        ItemStack thrower = dampNull(helper, true, Fluids.WATER, 5 * BUCKET);
        withPlayer(helper, thrower, player -> {
            ItemStack lava = dampNull(helper, true, Fluids.LAVA, 5 * BUCKET);
            ItemStack plain = dampNull(helper, false, Fluids.WATER, 5 * BUCKET);
            player.getInventory().setItem(0, lava);
            player.getInventory().setItem(1, plain);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.AIR, LANDING);
            helper.assertValueEqual(stored(helper, lava), 5 * BUCKET, "Lava isn't touched by a water balloon");
            helper.assertValueEqual(stored(helper, plain), 5 * BUCKET, "A DampNull without the upgrade isn't touched");

            player.getInventory().setItem(9, thrower);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.WATER, LANDING);
            helper.assertValueEqual(stored(helper, thrower), 4 * BUCKET, "The thrower's DampNull pays from its new slot");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void an_open_screen_does_not_give_the_bucket_back(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, BUCKET);
        buildPit(helper);
        // A fake player: the mock client can't receive the menu's packets.
        ServerPlayer player = DeepNullGameTestSupport.fakePlayer(helper);
        player.getInventory().setItem(0, stack);
        DeepNullMenu menu = DeepNullMenu.forItem(1, player.getInventory(), 0, DeepNullTier.GOLD, DeepNullMenu.ViewMode.FLUID);
        player.containerMenu = menu;
        helper.assertValueEqual(menu.getDankInventory().getFluidInSlot(0).getAmount(), BUCKET, "The screen sees the water");
        drop(helper, player, Fluids.WATER);
        helper.assertBlockPresent(Blocks.WATER, LANDING);
        // A setting changed straight after the landing saves the screen's copy.
        menu.getDankInventory().setSelectedSlot(1);
        player.containerMenu = player.inventoryMenu;
        helper.assertValueEqual(stored(helper, player.getInventory().getItem(0)), 0, "The bucket stays spent");
        helper.succeed();
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void balloons_burst_on_another_fluid(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, 5 * BUCKET);
        withPlayer(helper, stack, player -> {
            helper.setBlock(LANDING, Blocks.LAVA);
            drop(helper, player, Fluids.WATER);
            helper.assertBlockPresent(Blocks.WATER, LANDING.above());
            helper.assertValueEqual(stored(helper, stack), 4 * BUCKET, "One bucket paid");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void right_click_throws_only_past_reach(GameTestHelper helper) {
        ItemStack stack = dampNull(helper, true, Fluids.WATER, 5 * BUCKET);
        withPlayer(helper, stack, player -> {
            // The runner can box a test in with barriers, which would be a block in reach.
            for (BlockPos above : BlockPos.betweenClosed(player.blockPosition().above(), player.blockPosition().above(8))) {
                helper.getLevel().setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
            }
            AABB around = player.getBoundingBox().inflate(4.0D);
            player.setXRot(90.0F);
            stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(DampNullBalloon.class, around).isEmpty(), "A block in reach is not a throw");
            player.setXRot(-90.0F);
            stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            List<DampNullBalloon> thrown = helper.getLevel().getEntitiesOfClass(DampNullBalloon.class, around);
            helper.assertValueEqual(thrown.size(), 1, "Aiming at the sky throws one");
            thrown.forEach(DampNullBalloon::discard);
            helper.assertValueEqual(stored(helper, stack), 5 * BUCKET, "Throwing alone costs nothing");

            open(helper, stack).drainFluid(0, 4 * BUCKET + 1, false);
            stack.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(DampNullBalloon.class, around).isEmpty(), "Less than a bucket can't be thrown");
        });
    }

    @GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE)
    public static void balloon_upgrade_is_for_dampnulls_and_has_a_recipe(GameTestHelper helper) {
        DeepNullInventory deepNull = new DeepNullInventory(DeepNullTier.GOLD, DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD), helper.getLevel().registryAccess(), null);
        helper.assertFalse(deepNull.getUpgradeHandler().insertItem(DeepNullUpgradeType.BALLOON.slot(),
                DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.BALLOON), false).isEmpty(), "A DeepNull refuses it");
        helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                .byKey(DeepNullReforged.id("balloon_upgrade")).isPresent(), "The recipe loads");
        helper.succeed();
    }
}

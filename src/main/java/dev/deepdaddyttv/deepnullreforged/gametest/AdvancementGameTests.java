package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.advancement.NullActionTrigger;
import dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements;
import dev.deepdaddyttv.deepnullreforged.block.entity.DeepNullDockBlockEntity;
import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.UpgradeInstall;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

/** The advancement tab: every file loads into one tree, and the mod's actions earn the right advancements. */
public final class AdvancementGameTests implements ChunkLoadedGameTest {
    public AdvancementGameTests() {
    }

    private static AdvancementHolder advancement(GameTestHelper helper, String path) {
        AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(DeepNullReforged.id(path));
        helper.assertTrue(holder != null, "Advancement " + path + " should load");
        return holder;
    }

    private static boolean done(GameTestHelper helper, ServerPlayer player, String path) {
        return player.getAdvancements().getOrStartProgress(advancement(helper, path)).isDone();
    }

    /** A real (not fake) player standing in this test's own area, removed again by {@link #leave}. */
    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos at = helper.absolutePos(new BlockPos(1, 1, 1));
        player.setPos(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D);
        player.getInventory().clearContent();
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }


    /** 1.21.1 reads the tab background as a full texture path (26.x takes a sprite id), else it draws missing texture. */
    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void advancement_tab_background_is_a_texture_path(GameTestHelper helper) {
        AdvancementHolder root = helper.getLevel().getServer().getAdvancements().get(DeepNullReforged.id("root"));
        helper.assertTrue(root != null, "The root advancement loads");
        var background = root.value().display().flatMap(display -> display.getBackground());
        helper.assertTrue(background.isPresent(), "The root advancement has a tab background");
        String path = background.get().getPath();
        helper.assertTrue(path.startsWith("textures/") && path.endsWith(".png"), "The tab background is a texture path: " + background.get());
        helper.assertTrue(AdvancementGameTests.class.getClassLoader().getResource("assets/" + background.get().getNamespace() + "/" + path) != null,
                "The tab background texture exists: " + background.get());
        helper.succeed();
    }
    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void every_advancement_loads_into_one_tree(GameTestHelper helper) {
        List<AdvancementHolder> ours = new ArrayList<>();
        for (AdvancementHolder holder : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            if (DeepNullReforged.MODID.equals(holder.id().getNamespace())) {
                ours.add(holder);
            }
        }
        int expected = 57;
        if (ModList.get().isLoaded("mekanism")) {
            expected++;
        }
        if (ModList.get().isLoaded("ae2") || ModList.get().isLoaded("refinedstorage")) {
            expected++;
        }
        if (ModList.get().isLoaded("ae2")) {
            expected++;
        }
        if (ModList.get().isLoaded("refinedstorage")) {
            expected++;
        }
        helper.assertTrue(ours.size() == expected, "Expected " + expected + " advancements, found " + ours.size());
        int roots = 0;
        for (AdvancementHolder holder : ours) {
            helper.assertTrue(holder.value().display().isPresent(), holder.id() + " should be shown in the tab");
            Optional<net.minecraft.resources.ResourceLocation> parent = holder.value().parent();
            if (parent.isEmpty()) {
                roots++;
                continue;
            }
            helper.assertTrue(DeepNullReforged.MODID.equals(parent.get().getNamespace()), holder.id() + " should hang off our own tab");
            helper.assertTrue(helper.getLevel().getServer().getAdvancements().get(parent.get()) != null, holder.id() + " has a missing parent");
        }
        helper.assertTrue(roots == 1, "The tab should have exactly one root, found " + roots);
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void null_action_matches_action_item_and_count(GameTestHelper helper) {
        var any = new NullActionTrigger.TriggerInstance(Optional.empty(), "docked", Optional.empty(), MinMaxBounds.Ints.ANY);
        helper.assertTrue(any.matches("docked", ItemStack.EMPTY, 0), "Same action matches");
        helper.assertFalse(any.matches("pickup", ItemStack.EMPTY, 0), "Another action doesn't");
        var three = new NullActionTrigger.TriggerInstance(Optional.empty(), "damp_fluids", Optional.empty(), MinMaxBounds.Ints.atLeast(3));
        helper.assertFalse(three.matches("damp_fluids", ItemStack.EMPTY, 2), "Two fluids is not three");
        helper.assertTrue(three.matches("damp_fluids", ItemStack.EMPTY, 3), "Three fluids is");
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void actions_earn_their_advancements(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            NullAdvancements.fire(player, NullAdvancements.DOCKED);
            helper.assertTrue(done(helper, player, "docking_procedure"), "Docking earns Docking Procedure");
            NullAdvancements.fire(player, NullAdvancements.UPGRADE_INSTALLED, DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.SPONGE), 1);
            helper.assertTrue(done(helper, player, "some_assembly_required"), "Any upgrade earns Some Assembly Required");
            helper.assertTrue(done(helper, player, "soak_it_up"), "A Sponge Upgrade earns Soak It Up");
            helper.assertFalse(done(helper, player, "bouncer"), "A Sponge Upgrade is not a Filter Upgrade");
            NullAdvancements.fire(player, NullAdvancements.UPGRADES_FULL, DeepNullGameTestSupport.deepNullStack(DeepNullTier.DIAMOND), 9);
            helper.assertFalse(done(helper, player, "fully_loaded"), "Fully Loaded needs a MK VI");
            NullAdvancements.fire(player, NullAdvancements.DAMP_FLUIDS, DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD), 2);
            helper.assertFalse(done(helper, player, "tank_farm"), "Two fluids is not enough for Tank Farm");
            NullAdvancements.fire(player, NullAdvancements.DAMP_FLUIDS, DeepNullGameTestSupport.dampNullStack(DeepNullTier.GOLD), 3);
            helper.assertTrue(done(helper, player, "tank_farm"), "Three fluids earns Tank Farm");
            NullAdvancements.fire(player, NullAdvancements.LOOTED + "_cake", DeepNullGameTestSupport.deepNullStack(DeepNullTier.GOLD), 1);
            helper.assertTrue(done(helper, player, "the_cake_isnt_a_lie"), "A looted CakeNull earns its advancement");
            helper.assertFalse(done(helper, player, "rare_collection"), "One rare Null is not the whole collection");
            NullAdvancements.fire(player, NullAdvancements.TRIMMED, new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE), 1);
            helper.assertTrue(done(helper, player, "trimmed"), "Any trim earns Trimmed");
            helper.assertFalse(done(helper, player, "haute_couture"), "One trim is not all of them");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void fake_players_earn_nothing(GameTestHelper helper) {
        ServerPlayer fake = net.fabricmc.fabric.api.entity.FakePlayer.get(helper.getLevel());
        NullAdvancements.fire(fake, NullAdvancements.DOCKED);
        helper.assertFalse(fake.getAdvancements().getOrStartProgress(advancement(helper, "docking_procedure")).isDone(),
                "A machine's fake player doesn't earn advancements");
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void audit_reports_a_fully_loaded_mk_vi(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.EMERALD);
            var registries = helper.getLevel().registryAccess();
            for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
                UpgradeInstall.tryInstall(nullStack, DeepNullGameTestSupport.upgradeStack(type), registries, false);
            }
            // The Ender card goes on by linking: crouch-click it on the docked Null.
            BlockPos pos = new BlockPos(2, 1, 2);
            helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
            var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            dock.setStoredDeepNull(nullStack);
            helper.assertTrue(DeepNullInventory.linkDockedNull(dock, DeepNullGameTestSupport.upgradeStack(DeepNullUpgradeType.ENDER), null) != null,
                    "The docked MK VI should link to an Ender card");
            DeepNullInventory inventory = dock.createInventory();
            for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
                if (inventory.supportsUpgrade(type) && type != DeepNullUpgradeType.ENDER) {
                    helper.assertFalse(inventory.getUpgradeHandler().getStackInSlot(type.slot()).isEmpty(),
                            "The Upgrades screen should take a " + type + " on a MK VI");
                }
            }
            NullAdvancements.audit(player, inventory);
            helper.assertTrue(done(helper, player, "linked_up"), "The audit reports the Ender link");
            helper.assertTrue(done(helper, player, "fully_loaded"), "Every slot filled on a MK VI earns Fully Loaded");
            helper.assertTrue(done(helper, player, "bouncer"), "The audit reports the Filter Upgrade");
            helper.assertTrue(done(helper, player, "close_enough"), "The audit reports the Fuzzy Upgrade");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void hopper_pulling_from_a_dock_counts_for_its_owner(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            BlockPos pos = new BlockPos(2, 1, 2);
            helper.setBlock(pos, ModBlocks.DEEP_NULL_DOCK.get());
            var dock = (DeepNullDockBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            ItemStack nullStack = DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON);
            DeepNullInventory inventory = new DeepNullInventory(DeepNullTier.IRON, nullStack, helper.getLevel().registryAccess(), null);
            inventory.insertItem(0, new ItemStack(Items.COBBLESTONE, 32), false);
            dock.setStoredDeepNull(nullStack);
            dock.setOwner(player.getUUID());
            var handler = dock.getAutomationHandler(null);
            ItemStack pulled = ItemStack.EMPTY;
            for (int slot = 0; slot < handler.getSlots() && pulled.isEmpty(); slot++) {
                pulled = handler.extractItem(slot, 1, false);
            }
            helper.assertFalse(pulled.isEmpty(), "The dock should hand out cobblestone");
            helper.assertTrue(done(helper, player, "hands_free"), "Automation pulling from your dock earns Hands Free");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void workbench_style_and_trim_count(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            NullWorkbenchBlockEntity workbench = DeepNullGameTestSupport.placeWorkbench(helper, new BlockPos(2, 1, 2));
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.NULL_SLOT, DeepNullGameTestSupport.deepNullStack(DeepNullTier.IRON));
            workbench.getItemHandler().setStackInSlot(NullWorkbenchBlockEntity.STYLE_TEMPLATE_SLOT, new ItemStack(Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE));
            helper.assertTrue(workbench.applyStyleColors(0x112233, 0x445566, player), "Style apply should succeed");
            helper.assertTrue(done(helper, player, "fashion_statement"), "Restyling earns Fashion Statement");
            helper.assertTrue(done(helper, player, "trimmed"), "Applying a template earns Trimmed");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void every_advancement_belongs_to_one_branch(GameTestHelper helper) {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (List<String> paths : NullAdvancements.BRANCHES.values()) {
            for (String path : paths) {
                helper.assertTrue(seen.add(path), path + " is in only one branch");
            }
        }
        for (AdvancementHolder holder : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
            String path = holder.id().getPath();
            if (!DeepNullReforged.MODID.equals(holder.id().getNamespace()) || path.equals("root")
                    || holder.id().equals(NullAdvancements.TREE_COMPLETE_ID)) {
                continue;
            }
            helper.assertTrue(NullAdvancements.branchOf(path) != null, path + " belongs to a branch");
        }
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void finishing_a_branch_gives_experience_once(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            List<String> ender = NullAdvancements.BRANCHES.get("ender");
            for (int index = 0; index < ender.size(); index++) {
                int before = player.totalExperience;
                AdvancementHolder holder = advancement(helper, ender.get(index));
                for (String criterion : holder.value().criteria().keySet()) {
                    player.getAdvancements().award(holder, criterion);
                }
                int gained = player.totalExperience - before;
                boolean last = index == ender.size() - 1;
                helper.assertValueEqual(gained, last ? NullAdvancements.BRANCH_XP : 0,
                        "XP after earning " + ender.get(index));
            }
            helper.assertTrue(NullAdvancements.isBranchComplete(player, "ender"), "The Ender branch is complete");
            helper.assertFalse(NullAdvancements.isBranchComplete(player, "tiers"), "Other branches aren't");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }

    @net.minecraft.gametest.framework.GameTest(template = DeepNullGameTestSupport.EMPTY_TEMPLATE, timeoutTicks = DeepNullGameTestSupport.TIMEOUT_TICKS)
    public static void earning_everything_completes_the_tree(GameTestHelper helper) {
        ServerPlayer player = player(helper);
        try {
            for (AdvancementHolder holder : helper.getLevel().getServer().getAdvancements().getAllAdvancements()) {
                if (!DeepNullReforged.MODID.equals(holder.id().getNamespace()) || holder.id().equals(NullAdvancements.TREE_COMPLETE_ID)) {
                    continue;
                }
                helper.assertFalse(done(helper, player, "null_and_void"), "Null and Void waits until everything else is earned");
                for (String criterion : holder.value().criteria().keySet()) {
                    player.getAdvancements().award(holder, criterion);
                }
            }
            helper.assertTrue(NullAdvancements.isTreeComplete(player), "Every other advancement is earned");
            helper.assertTrue(done(helper, player, "null_and_void"), "Earning the last one grants Null and Void");
        } finally {
            leave(helper, player);
        }
        helper.succeed();
    }
}

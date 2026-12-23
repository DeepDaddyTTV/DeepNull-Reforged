package dev.deepdaddyttv.deepnullreforged.advancement;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.inventory.ItemExtractionMode;
import dev.deepdaddyttv.deepnullreforged.item.DampNullItem;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.AdvancementEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's advancement tab. Most advancements use vanilla triggers; the rest wait for {@link NullActionTrigger},
 * which the code below fires when a player does something only the mod can see.
 */
public final class NullAdvancements {
    public static final DeferredRegister<CriterionTrigger<?>> TRIGGERS = DeferredRegister.create(Registries.TRIGGER_TYPE, DeepNullReforged.MODID);
    public static final DeferredHolder<CriterionTrigger<?>, NullActionTrigger> NULL_ACTION = TRIGGERS.register("null_action", NullActionTrigger::new);

    // Actions, as written in the advancement files.
    public static final String PICKUP = "pickup";
    public static final String SLOT_FULL = "slot_full";
    public static final String PLACE = "place";
    public static final String EXTRACTION_MODE = "extraction_mode";
    public static final String UPGRADE_INSTALLED = "upgrade_installed";
    public static final String UPGRADES_FULL = "upgrades_full";
    public static final String AUTO_SMELT = "auto_smelt";
    public static final String AUTO_FEED = "auto_feed";
    public static final String COMPRESS = "compress";
    public static final String DAMP_FLUIDS = "damp_fluids";
    public static final String CLAY = "clay";
    public static final String DAMP_RECIPE = "damp_recipe";
    public static final String ENDER_LINK = "ender_link";
    public static final String ENDER_COPY = "ender_copy";
    public static final String ENDER_UNLINK = "ender_unlink";
    public static final String DOCKED = "docked";
    public static final String DOCK_EXTRACT = "dock_extract";
    public static final String DOCK_SIDE = "dock_side";
    public static final String SYNC_PASTE = "sync_paste";
    public static final String NETWORK_TRANSFER = "network_transfer";
    public static final String CONTROLLER_LINK = "controller_link";
    public static final String CONTROLLER_UPGRADE = "controller_upgrade";
    public static final String STYLED = "styled";
    public static final String TRIMMED = "trimmed";
    public static final String WORKBENCH_DAMPNULL = "workbench_dampnull";
    public static final String LOOTED = "looted";
    public static final String TREE_COMPLETE = "tree_complete";

    /** The advancement for earning every other one in the tab. */
    public static final ResourceLocation TREE_COMPLETE_ID = ResourceLocation.fromNamespaceAndPath(DeepNullReforged.MODID, "null_and_void");

    /** Who is acting when the code that notices an action has no player of its own (pickups, a carried Null's tick). */
    private static final ThreadLocal<ServerPlayer> ACTOR = new ThreadLocal<>();

    /** Instances only listen for game events; see {@link #register}. */
    public NullAdvancements() {
    }

    public static void register(IEventBus modEventBus) {
        TRIGGERS.register(modEventBus);
    }

    public static void fire(@Nullable Player player, String action) {
        fire(player, action, ItemStack.EMPTY, 0);
    }

    public static void fire(@Nullable Player player, String action, ItemStack stack) {
        fire(player, action, stack, stack.getCount());
    }

    public static void fire(@Nullable Player player, String action, ItemStack stack, int count) {
        // Fake players (machines from other mods) don't earn advancements.
        if (player instanceof ServerPlayer serverPlayer && !(player instanceof FakePlayer)) {
            NULL_ACTION.get().trigger(serverPlayer, action, stack, count);
        }
    }

    /** Fires for the owner of a block (a dock), if they're online. */
    public static void fireForOwner(@Nullable Level level, @Nullable UUID owner, String action) {
        if (owner == null || level == null || level.isClientSide || level.getServer() == null) {
            return;
        }
        fire(level.getServer().getPlayerList().getPlayer(owner), action);
    }

    /** Fires for whoever {@link #runAs} named for the current code, if anyone. */
    public static void fireForActor(String action) {
        fire(ACTOR.get(), action);
    }

    /** Runs {@code work} with {@code player} as the actor for {@link #fireForActor}. */
    public static void runAs(@Nullable Player player, Runnable work) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            work.run();
            return;
        }
        ServerPlayer previous = ACTOR.get();
        ACTOR.set(serverPlayer);
        try {
            work.run();
        } finally {
            if (previous == null) {
                ACTOR.remove();
            } else {
                ACTOR.set(previous);
            }
        }
    }

    /**
     * Fires the actions that describe a Null's state: installed upgrades, full slots, extraction settings, fluids
     * held and an Ender link. Called for carried Nulls every few seconds and when a player closes a Null's screen.
     */
    public static void audit(@Nullable Player player, @Nullable DeepNullInventory inventory) {
        if (!(player instanceof ServerPlayer) || player instanceof FakePlayer || inventory == null) {
            return;
        }
        ItemStack nullStack = inventory.backingStack();
        DeepNullTier tier = inventory.tier();
        boolean fluidOnly = inventory.isFluidOnly();

        Set<Integer> neededSlots = new HashSet<>();
        Set<Integer> filledSlots = new HashSet<>();
        for (DeepNullUpgradeType type : DeepNullUpgradeType.values()) {
            if (!inventory.supportsUpgrade(type) || DisabledItems.isDisabled(type)) {
                continue;
            }
            neededSlots.add(type.slot());
            ItemStack upgrade = type.slot() < inventory.getUpgradeHandler().getSlots()
                    ? inventory.getUpgradeHandler().getStackInSlot(type.slot()) : ItemStack.EMPTY;
            // A linked Null's Ender card counts as installed whether or not it sits in the slot.
            if (!upgrade.isEmpty() || (type == DeepNullUpgradeType.ENDER && inventory.isOnEnderChannel())) {
                filledSlots.add(type.slot());
            }
        }
        for (int slot = 0; slot < inventory.getUpgradeHandler().getSlots(); slot++) {
            ItemStack upgrade = inventory.getUpgradeHandler().getStackInSlot(slot);
            if (!upgrade.isEmpty()) {
                fire(player, UPGRADE_INSTALLED, upgrade, 1);
            }
        }
        if (!neededSlots.isEmpty() && filledSlots.containsAll(neededSlots)) {
            fire(player, UPGRADES_FULL, nullStack, filledSlots.size());
        }
        if (inventory.isOnEnderChannel()) {
            fire(player, ENDER_LINK, nullStack, 1);
        }

        if (fluidOnly) {
            Set<Fluid> fluids = new HashSet<>();
            for (int tank = 0; tank < inventory.getFluidSlotCount(); tank++) {
                FluidStack fluid = inventory.getFluidInSlot(tank);
                if (!fluid.isEmpty()) {
                    fluids.add(fluid.getFluid());
                }
            }
            if (!fluids.isEmpty()) {
                fire(player, DAMP_FLUIDS, nullStack, fluids.size());
            }
            return;
        }

        boolean full = false;
        boolean customExtraction = false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stored = inventory.getStackInSlot(slot);
            if (stored.isEmpty()) {
                continue;
            }
            if (!tier.creative() && stored.getCount() >= inventory.getSlotLimit(slot)) {
                full = true;
            }
            if (inventory.getExtractionMode(slot) != ItemExtractionMode.KEEP_1) {
                customExtraction = true;
            }
        }
        if (full) {
            fire(player, SLOT_FULL, nullStack, 1);
        }
        if (customExtraction) {
            fire(player, EXTRACTION_MODE, nullStack, 1);
        }
    }

    /** Audits a carried Null without touching the real stack (building an inventory can tidy its data). */
    public static void auditCarried(ServerPlayer player, ItemStack stack) {
        if (stack.getItem() instanceof DeepNullItem deepNullItem && !(player instanceof FakePlayer)) {
            audit(player, new DeepNullInventory(deepNullItem.tier(), stack.copy(), player.level().registryAccess(), null));
        }
    }

    @SubscribeEvent
    public void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack result = event.getCrafting();
        if (result.isEmpty() || result.getItem() instanceof DeepNullItem) {
            return; // making a Null from a DampNull isn't using it as a bucket
        }
        Container grid = event.getInventory();
        for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            if (grid.getItem(slot).getItem() instanceof DampNullItem) {
                fire(event.getEntity(), DAMP_RECIPE, result);
                return;
            }
        }
    }

    @SubscribeEvent
    public void onAdvancementEarned(AdvancementEvent.AdvancementEarnEvent event) {
        AdvancementHolder earned = event.getAdvancement();
        if (!DeepNullReforged.MODID.equals(earned.id().getNamespace()) || earned.id().equals(TREE_COMPLETE_ID)
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        String branch = branchOf(earned.id().getPath());
        if (branch != null && isBranchComplete(player, branch)) {
            player.giveExperiencePoints(BRANCH_XP);
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    "advancements.deepnullreforged.branch_complete",
                    net.minecraft.network.chat.Component.translatable("advancements.deepnullreforged.branch." + branch),
                    BRANCH_XP).withStyle(net.minecraft.ChatFormatting.GREEN));
        }
        if (isTreeComplete(player)) {
            fire(player, TREE_COMPLETE);
        }
    }

    /** Experience for finishing every advancement in one branch of the tab. */
    public static final int BRANCH_XP = 100;

    /** The tab's branches, by advancement path. Advancements that didn't load (their mod is absent) are skipped. */
    public static final java.util.Map<String, List<String>> BRANCHES = java.util.Map.of(
            "tiers", List.of("pocket_dimension", "lapis_lining", "ironclad", "gilded_void", "diamond_in_the_deep", "bottomless"),
            "use", List.of("vacuum_sealed", "packed_to_the_brim", "straight_from_the_void", "keep_one_for_me"),
            "upgrades", List.of("core_curriculum", "some_assembly_required", "bouncer", "close_enough", "pocket_furnace",
                    "room_service", "squeeze_play", "under_pressure", "cobble_forever", "stonemason", "obsidian_on_tap",
                    "charged_up", "overcharged", "soak_it_up", "chemistry_set", "fully_loaded"),
            "dampnull", List.of("bucket_list", "making_a_splash", "tank_farm", "ocean_in_your_pocket", "hot_pocket",
                    "mud_season", "liquid_asset"),
            "ender", List.of("starbound", "linked_up", "shared_custody", "clean_break"),
            "docks", List.of("docking_procedure", "hands_free", "pick_a_side", "copy_that", "plugged_in", "mission_control",
                    "long_reach", "far_and_wide", "beyond_the_void"),
            "workbench", List.of("workshop", "fashion_statement", "trimmed", "haute_couture", "change_of_state"),
            "rare", List.of("finders_keepers", "the_cake_isnt_a_lie", "end_of_the_line", "portal_in_a_pocket", "touch_grass",
                    "rare_collection", "cable_ready", "refined_taste"));

    @Nullable
    public static String branchOf(String path) {
        for (var entry : BRANCHES.entrySet()) {
            if (entry.getValue().contains(path)) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** True once the player holds every loaded advancement in {@code branch}. */
    public static boolean isBranchComplete(ServerPlayer player, String branch) {
        MinecraftServer server = player.level().getServer();
        List<String> paths = BRANCHES.get(branch);
        if (server == null || paths == null) {
            return false;
        }
        PlayerAdvancements progress = player.getAdvancements();
        boolean any = false;
        for (String path : paths) {
            AdvancementHolder holder = server.getAdvancements().get(DeepNullReforged.id(path));
            if (holder == null) {
                continue;
            }
            any = true;
            if (!progress.getOrStartProgress(holder).isDone()) {
                return false;
            }
        }
        return any;
    }

    /** True once the player holds every advancement in the tab except the one for finishing it. */
    public static boolean isTreeComplete(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return false;
        }
        PlayerAdvancements progress = player.getAdvancements();
        boolean any = false;
        for (AdvancementHolder holder : server.getAdvancements().getAllAdvancements()) {
            if (!DeepNullReforged.MODID.equals(holder.id().getNamespace()) || holder.id().equals(TREE_COMPLETE_ID)
                    || holder.value().display().isEmpty()) {
                continue;
            }
            any = true;
            if (!progress.getOrStartProgress(holder).isDone()) {
                return false;
            }
        }
        return any;
    }
}

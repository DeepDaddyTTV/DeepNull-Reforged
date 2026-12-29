package dev.deepdaddyttv.deepnullreforged.gametest;

import dev.deepdaddyttv.deepnullreforged.block.entity.NullWorkbenchBlockEntity;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullTier;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.registry.ModBlocks;
import dev.deepdaddyttv.deepnullreforged.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.neoforged.fml.ModList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

final class DeepNullGameTestSupport {
    static final String EMPTY_TEMPLATE_NAMESPACE = "fabric-gametest-api-v1";
    static final String EMPTY_TEMPLATE = FabricGameTest.EMPTY_STRUCTURE;
    /** How long a test may wait for its chunks: 30 seconds, as each waiting tick is slowed to 25 ms. */
    static final int CHUNK_WAIT_TICKS = 1200;
    /** Every test's limit: the longest wait for chunks, plus time for the test itself. */
    static final int TIMEOUT_TICKS = 460 + CHUNK_WAIT_TICKS;

    private DeepNullGameTestSupport() {
    }

    static DeepNullInventory deepNullInventory(GameTestHelper helper, DeepNullTier tier) {
        return new DeepNullInventory(tier, deepNullStack(tier), helper.getLevel().registryAccess(), null);
    }

    static DeepNullInventory dampNullInventory(GameTestHelper helper, DeepNullTier tier) {
        return new DeepNullInventory(tier, dampNullStack(tier), helper.getLevel().registryAccess(), null);
    }

    static ItemStack deepNullStack(DeepNullTier tier) {
        return new ItemStack(switch (tier) {
            case REDSTONE -> ModItems.REDSTONE_DEEP_NULL.get();
            case LAPIS -> ModItems.LAPIS_DEEP_NULL.get();
            case IRON -> ModItems.IRON_DEEP_NULL.get();
            case GOLD -> ModItems.GOLD_DEEP_NULL.get();
            case DIAMOND -> ModItems.DIAMOND_DEEP_NULL.get();
            case EMERALD -> ModItems.EMERALD_DEEP_NULL.get();
            case CREATIVE -> ModItems.CREATIVE_DEEP_NULL.get();
        });
    }

    static ItemStack dampNullStack(DeepNullTier tier) {
        return new ItemStack(switch (tier) {
            case REDSTONE -> ModItems.REDSTONE_DAMP_NULL.get();
            case LAPIS -> ModItems.LAPIS_DAMP_NULL.get();
            case IRON -> ModItems.IRON_DAMP_NULL.get();
            case GOLD -> ModItems.GOLD_DAMP_NULL.get();
            case DIAMOND -> ModItems.DIAMOND_DAMP_NULL.get();
            case EMERALD -> ModItems.EMERALD_DAMP_NULL.get();
            case CREATIVE -> ModItems.CREATIVE_DAMP_NULL.get();
        });
    }

    static ItemStack panelStack(DeepNullTier tier, int count) {
        ItemStack stack = new ItemStack(switch (tier) {
            case REDSTONE -> ModItems.REDSTONE_PANEL.get();
            case LAPIS -> ModItems.LAPIS_PANEL.get();
            case IRON -> ModItems.IRON_PANEL.get();
            case GOLD -> ModItems.GOLD_PANEL.get();
            case DIAMOND -> ModItems.DIAMOND_PANEL.get();
            case EMERALD -> ModItems.EMERALD_PANEL.get();
            case CREATIVE -> throw new IllegalArgumentException("Creative tier has no craftable panel recipe");
        });
        stack.setCount(count);
        return stack;
    }

    static ItemStack upgradeStack(DeepNullUpgradeType type) {
        return new ItemStack(switch (type) {
            case FILTER -> ModItems.FILTER_UPGRADE.get();
            case FLUID -> ModItems.FLUID_UPGRADE.get();
            case ENERGY -> ModItems.ENERGY_UPGRADE.get();
            case DEEP_ENERGY -> ModItems.DEEP_ENERGY_UPGRADE.get();
            case AUTO_FEEDING -> ModItems.AUTO_FEEDING_UPGRADE.get();
            case AUTO_SMELTING -> ModItems.AUTO_SMELTING_UPGRADE.get();
            case BASIC_COMPRESSION -> ModItems.BASIC_COMPRESSION_UPGRADE.get();
            case ADVANCED_COMPRESSION -> ModItems.ADVANCED_COMPRESSION_UPGRADE.get();
            case STONE_GENERATOR -> ModItems.STONE_GENERATOR_UPGRADE.get();
            case OBSIDIAN_GENERATOR -> ModItems.OBSIDIAN_GENERATOR_UPGRADE.get();
            case SPONGE -> ModItems.SPONGE_UPGRADE.get();
            case GAS -> ModItems.GAS_UPGRADE.get();
            case STONEWORKS -> ModItems.STONEWORKS_UPGRADE.get();
            case ENDER -> ModItems.ENDER_UPGRADE.get();
            case FUZZY -> ModItems.FUZZY_UPGRADE.get();
            case UNLIMITED_WATER -> ModItems.UNLIMITED_WATER_UPGRADE.get();
            case UNLIMITED_LAVA -> ModItems.UNLIMITED_LAVA_UPGRADE.get();
            case BALLOON -> ModItems.BALLOON_UPGRADE.get();
        });
    }

    static int storedItemCount(DeepNullInventory inventory, Item item) {
        int total = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static final Map<GameTestHelper, ServerPlayer> TEST_PLAYERS = Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Force-loads the chunks round a test. Entities in a border chunk that isn't entity-ticking exist but are hidden from
     * entity lookups, so a test near a chunk edge could miss its own drops. Players keep the chunks round them ticking.
     */
    /** Keeps the chunks round a running test entity-ticking (distance 2 = entity-ticking level at the chunk itself). */
    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> TEST_AREA_TICKET =
            net.minecraft.server.level.TicketType.create("deepnullreforged_gametest_area",
                    java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    static void forceLoadAround(GameTestHelper helper) {
        var bounds = helper.getBounds().inflate(16.0D);
        int minX = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.minX);
        int maxX = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.maxX);
        int minZ = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.minZ);
        int maxZ = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                // A ticket of our own, not setChunkForced: the GameTest runner unforces a finished test's chunks,
                // which dropped the force for a neighbouring test still running on a shared chunk.
                net.minecraft.world.level.ChunkPos chunk = new net.minecraft.world.level.ChunkPos(x, z);
                helper.getLevel().getChunkSource().addRegionTicket(TEST_AREA_TICKET, chunk, 2, chunk);
            }
        }
    }

    /**
     * Fails (so a sequence keeps waiting) until every chunk that {@link #forceLoadAround} loaded ticks entities and has
     * them loaded. Until then its entities are hidden from lookups and its block entities don't tick.
     */
    static void assertEntityTickingAround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var bounds = helper.getBounds().inflate(16.0D);
        int minX = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.minX);
        int maxX = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.maxX);
        int minZ = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.minZ);
        int maxZ = net.minecraft.core.SectionPos.blockToSectionCoord(bounds.maxZ);
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (!level.isPositionEntityTicking(new BlockPos(x << 4, (int) bounds.minY, z << 4))
                        || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x, z))) {
                    slowDown(level);
                    throw new net.minecraft.gametest.framework.GameTestAssertException("Waiting for chunk " + x + ", " + z + " to tick entities");
                }
            }
        }
    }

    private static int lastSlowedTick = -1;

    /** The test server doesn't pause between ticks, so hundreds could pass in the time a chunk takes to load. */
    private static void slowDown(ServerLevel level) {
        int tick = level.getServer().getTickCount();
        if (tick == lastSlowedTick) {
            return;
        }
        lastSlowedTick = tick;
        try {
            Thread.sleep(25L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    static ServerPlayer fakePlayer(GameTestHelper helper) {
        // One player per test: tests run side by side, so each gets its own inventory, open menu and position.
        // Repeat calls in the same test get the same player.
        ServerPlayer player = TEST_PLAYERS.computeIfAbsent(helper, key ->
                ModList.get().isLoaded("cardinal-components-base") ? detachedPlayer(key) : key.makeMockServerPlayerInLevel());
        player.getInventory().clearContent();
        player.containerMenu = player.inventoryMenu;
        player.moveTo(
                helper.absolutePos(new BlockPos(1, 1, 1)).getX() + 0.5D,
                helper.absolutePos(new BlockPos(1, 1, 1)).getY(),
                helper.absolutePos(new BlockPos(1, 1, 1)).getZ() + 0.5D
        );
        return player;
    }

    /**
     * A player with a test connection that never joins the player list. The usual mock player joins, and Cardinal
     * Components (bundled with Trinkets) disconnects it at once because the mock client does not announce the
     * component sync channel; a real client does.
     */
    private static ServerPlayer detachedPlayer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mock-player"), false);
        ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        new ServerGamePacketListenerImpl(level.getServer(), connection, player, cookie);
        return player;
    }

    static NullWorkbenchBlockEntity placeWorkbench(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.NULL_WORKBENCH.get());
        ServerLevel level = helper.getLevel();
        if (!(level.getBlockEntity(helper.absolutePos(pos)) instanceof NullWorkbenchBlockEntity workbench)) {
            helper.fail("Null Workbench block entity was not created at " + pos);
            throw new IllegalStateException("Unreachable");
        }
        return workbench;
    }

    static void tickWorkbench(GameTestHelper helper, BlockPos pos, int ticks) {
        ServerLevel level = helper.getLevel();
        BlockPos absolutePos = helper.absolutePos(pos);
        if (!(level.getBlockEntity(absolutePos) instanceof NullWorkbenchBlockEntity workbench)) {
            helper.fail("Expected Null Workbench block entity at " + pos);
            return;
        }
        for (int i = 0; i < ticks; i++) {
            NullWorkbenchBlockEntity.serverTick(level, absolutePos, level.getBlockState(absolutePos), workbench);
        }
    }

    /** Spawns an item at a position relative to the test's own area, so parallel tests never share it. */
    public static ItemEntity itemInTestArea(GameTestHelper helper, double x, double y, double z, ItemStack stack) {
        Vec3 pos = helper.absoluteVec(new Vec3(x, y, z));
        return new ItemEntity(helper.getLevel(), pos.x, pos.y, pos.z, stack);
    }
}

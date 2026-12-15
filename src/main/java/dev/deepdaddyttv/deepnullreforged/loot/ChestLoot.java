package dev.deepdaddyttv.deepnullreforged.loot;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;
import java.util.Set;

/**
 * Adds DeepNull Panels and empty Nulls (up to MK III) to vanilla structure chests, on top of the chest's own loot.
 * Same tables, items and chances as the NeoForge global loot modifiers (data/deepnullreforged/loot_modifiers on main),
 * applied at roll time so the server's [loot] config takes effect without a reload.
 */
public final class ChestLoot {
    private record Rule(Set<ResourceKey<LootTable>> tables, List<String> items, float chance, int min, int max) {
    }

    private static final Set<ResourceKey<LootTable>> EARLY = Set.of(
            BuiltInLootTables.SIMPLE_DUNGEON, BuiltInLootTables.ABANDONED_MINESHAFT,
            BuiltInLootTables.DESERT_PYRAMID, BuiltInLootTables.JUNGLE_TEMPLE);
    private static final Set<ResourceKey<LootTable>> DEEP_PANELS = Set.of(
            BuiltInLootTables.STRONGHOLD_CORRIDOR, BuiltInLootTables.STRONGHOLD_CROSSING, BuiltInLootTables.STRONGHOLD_LIBRARY,
            BuiltInLootTables.WOODLAND_MANSION, BuiltInLootTables.ANCIENT_CITY, BuiltInLootTables.END_CITY_TREASURE);
    private static final Set<ResourceKey<LootTable>> MK2 = Set.of(
            BuiltInLootTables.STRONGHOLD_CORRIDOR, BuiltInLootTables.STRONGHOLD_CROSSING, BuiltInLootTables.STRONGHOLD_LIBRARY,
            BuiltInLootTables.WOODLAND_MANSION, BuiltInLootTables.BURIED_TREASURE);
    private static final Set<ResourceKey<LootTable>> MK3 = Set.of(
            BuiltInLootTables.ANCIENT_CITY, BuiltInLootTables.END_CITY_TREASURE, BuiltInLootTables.BASTION_TREASURE);

    private static final List<Rule> RULES = List.of(
            new Rule(EARLY, List.of("deep_null_panel_0", "deep_null_panel_1", "deep_null_panel_2"), 0.2F, 1, 3),
            new Rule(EARLY, List.of("deep_null_0", "damp_null_0"), 0.05F, 1, 1),
            new Rule(DEEP_PANELS, List.of("deep_null_panel_3", "deep_null_panel_4"), 0.1F, 1, 2),
            new Rule(MK2, List.of("deep_null_1", "damp_null_1"), 0.03F, 1, 1),
            new Rule(MK3, List.of("deep_null_2", "damp_null_2"), 0.015F, 1, 1)
    );

    private ChestLoot() {
    }

    public static void register() {
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> table.unwrapKey()
                .ifPresent(key -> addLoot(key, context.getRandom(), drops)));
    }

    private static void addLoot(ResourceKey<LootTable> table, RandomSource random, List<ItemStack> drops) {
        if (!DeepNullConfig.lootInChests()) {
            return;
        }
        for (Rule rule : RULES) {
            if (!rule.tables().contains(table) || rule.items().isEmpty()) {
                continue;
            }
            if (random.nextFloat() >= rule.chance() * DeepNullConfig.lootChanceMultiplier()) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getValue(DeepNullReforged.id(rule.items().get(random.nextInt(rule.items().size()))));
            int count = rule.min() + random.nextInt(rule.max() - rule.min() + 1);
            drops.add(new ItemStack(item, count));
        }
    }
}

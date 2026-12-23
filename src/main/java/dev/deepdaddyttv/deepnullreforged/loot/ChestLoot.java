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
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant;
import dev.deepdaddyttv.deepnullreforged.item.DeepNullItem;

import java.util.List;
import java.util.Set;

/**
 * Adds DeepNull Panels and empty Nulls (up to MK III) to vanilla structure chests, on top of the chest's own loot.
 * Same tables, items and chances as the NeoForge global loot modifiers (data/deepnullreforged/loot_modifiers on main),
 * applied at roll time so the server's [loot] config takes effect without a reload.
 */
public final class ChestLoot {
    private record Rule(Set<ResourceKey<LootTable>> tables, List<String> items, float chance, int min, int max,
                        String style, List<Content> contents) {
        Rule(Set<ResourceKey<LootTable>> tables, List<String> items, float chance, int min, int max) {
            this(tables, items, chance, min, max, "", List.of());
        }
    }

    /** One slot of a pre-filled Null: a random amount of the item between min and max. */
    private record Content(String id, int min, int max) {
        Content(Item item, int min, int max) {
            this(BuiltInRegistries.ITEM.getKey(item).toString(), min, max);
        }

        /** Looked up when the loot rolls, so a modded item needs no compile-time reference. */
        Item item() {
            return BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id));
        }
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
            new Rule(MK3, List.of("deep_null_2", "damp_null_2"), 0.015F, 1, 1),
            // The rare Nulls are loot only (no Workbench recipe): a Gold Null with its design, name and contents.
            new Rule(Set.of(BuiltInLootTables.ANCIENT_CITY), List.of("deep_null_3"), 0.0025F, 1, 1, "cake",
                    List.of(new Content(Items.CAKE, 16, 64))),
            new Rule(Set.of(BuiltInLootTables.END_CITY_TREASURE), List.of("deep_null_3"), 0.005F, 1, 1, "ender",
                    List.of(new Content(Items.ENDER_PEARL, 16, 64), new Content(Items.END_STONE, 256, 1024), new Content(Items.SHULKER_SHELL, 2, 8))),
            new Rule(Set.of(BuiltInLootTables.BASTION_TREASURE), List.of("deep_null_3"), 0.005F, 1, 1, "nether",
                    List.of(new Content(Items.NETHERRACK, 256, 1024), new Content(Items.BLAZE_ROD, 16, 48), new Content(Items.NETHER_WART, 32, 128))),
            new Rule(Set.of(BuiltInLootTables.SIMPLE_DUNGEON), List.of("deep_null_3"), 0.005F, 1, 1, "terra",
                    List.of(new Content(Items.GRASS_BLOCK, 64, 256), new Content(Items.POPPY, 16, 64), new Content(Items.DANDELION, 16, 64),
                            new Content(Items.OAK_SAPLING, 8, 32), new Content(Items.WHEAT_SEEDS, 32, 128))),
            // RSNull: only with Refined Storage installed (rare_rs_null on main, gated by mod_loaded).
            new Rule(Set.of(BuiltInLootTables.ANCIENT_CITY), List.of("deep_null_3"), 0.005F, 1, 1, "rs",
                    rsNullContents())
    );

    /**
     * RSNull load, all 36 slots: 5 stacks of plain cable and every RS cable colour (RS has no gray), with a second
     * stack of the common colours next to the first, all at 2048; then 64 of each device and processor.
     */
    private static List<Content> rsNullContents() {
        List<Content> contents = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) {
            contents.add(new Content("refinedstorage:cable", 2048, 2048));
        }
        Set<String> doubled = Set.of("white", "orange", "light_blue", "yellow", "lime", "cyan", "blue", "green", "red", "black");
        for (String colour : List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "light_gray",
                "cyan", "purple", "blue", "brown", "green", "red", "black")) {
            for (int i = doubled.contains(colour) ? 2 : 1; i > 0; i--) {
                contents.add(new Content("refinedstorage:" + colour + "_cable", 2048, 2048));
            }
        }
        for (String part : List.of("importer", "exporter", "interface", "basic_processor", "improved_processor", "advanced_processor")) {
            contents.add(new Content("refinedstorage:" + part, 64, 64));
        }
        return List.copyOf(contents);
    }

    private ChestLoot() {
    }

    public static void register() {
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> table.unwrapKey()
                .ifPresent(key -> addLoot(key, context, drops)));
    }

    private static void addLoot(ResourceKey<LootTable> table, LootContext context, List<ItemStack> drops) {
        RandomSource random = context.getRandom();
        if (!DeepNullConfig.lootInChests()) {
            return;
        }
        for (Rule rule : RULES) {
            if (!rule.tables().contains(table)) {
                continue;
            }
            if (!rule.style().isEmpty() && !StyleGlassVariant.byId(rule.style()).available()) {
                continue; // a network Null without its mod
            }
            List<Item> allowed = rule.items().stream()
                    .map(id -> BuiltInRegistries.ITEM.getValue(DeepNullReforged.id(id)))
                    .filter(item -> !DisabledItems.isDisabled(item))
                    .toList();
            if (allowed.isEmpty()) {
                continue;
            }
            if (random.nextFloat() >= rule.chance() * DeepNullConfig.lootChanceMultiplier()) {
                continue;
            }
            Item item = allowed.get(random.nextInt(allowed.size()));
            int count = rule.min() + random.nextInt(rule.max() - rule.min() + 1);
            ItemStack stack = new ItemStack(item, count);
            if (!rule.style().isEmpty() || !rule.contents().isEmpty()) {
                stack = prefilled(stack, rule, context);
            }
            drops.add(stack);
            // The player opening the chest finds it: a Null in loot, and which rare Null when it has a design.
            if (stack.getItem() instanceof DeepNullItem
                    && context.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY)
                    instanceof net.minecraft.world.entity.player.Player player) {
                dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.LOOTED, stack, 1);
                if (!rule.style().isEmpty()) {
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.LOOTED + "_" + rule.style(), stack, 1);
                }
            }
        }
    }

    /** A rare Null found in loot: its glass design (which names it, like the Workbench does) and its stored items. */
    private static ItemStack prefilled(ItemStack stack, Rule rule, LootContext context) {
        if (!(stack.getItem() instanceof DeepNullItem nullItem)) {
            return stack;
        }
        stack.setCount(1);
        DeepNullInventory inventory = new DeepNullInventory(nullItem.tier(), stack, context.getLevel().registryAccess(), null);
        int slot = 0;
        for (Content content : rule.contents()) {
            if (slot >= inventory.getSlots()) {
                break;
            }
            int amount = content.min() + context.getRandom().nextInt(Math.max(1, content.max() - content.min() + 1));
            int chunk = Math.max(1, new ItemStack(content.item()).getMaxStackSize());
            while (amount > 0) {
                int part = Math.min(chunk, amount);
                if (!inventory.insertItem(slot, new ItemStack(content.item(), part), false).isEmpty()) {
                    break;
                }
                amount -= part;
            }
            slot++;
        }
        if (!rule.style().isEmpty()) {
            StyleGlassVariant variant = StyleGlassVariant.byId(rule.style());
            inventory.setStyle(inventory.getFrameColor(), inventory.getGlassColor(), variant);
            // Legendary loot: item name + Epic rarity, the same marks the Workbench gives.
            StyleGlassVariant.applyRareMarks(stack, null, variant);
        }
        return inventory.backingStack();
    }
}

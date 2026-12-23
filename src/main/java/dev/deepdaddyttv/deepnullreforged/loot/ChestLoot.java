package dev.deepdaddyttv.deepnullreforged.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/**
 * Adds DeepNull Panels, empty MK I-III Nulls and the rare pre-filled Nulls to vanilla structure chests, as the NeoForge lines' global loot
 * modifiers do: one extra pool per group, rolled once, kept with the group's chance times the server's
 * {@code lootChanceMultiplier}, and nothing at all while {@code lootInChests} is off. The config is read each time a
 * chest is filled, so changing it needs no reload.
 */
public final class ChestLoot {
    private record Group(List<String> chests, List<String> items, float chance, int max, String style, List<Content> contents) {
        Group(List<String> chests, List<String> items, float chance, int max) {
            this(chests, items, chance, max, "", List.of());
        }
    }

    /** One slot of a pre-filled Null: a random amount of the item between min and max. */
    public record Content(String item, int min, int max) {
        static final Codec<Content> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("item").forGetter(Content::item),
                Codec.INT.fieldOf("min").forGetter(Content::min),
                Codec.INT.fieldOf("max").forGetter(Content::max)
        ).apply(i, Content::new));
    }

    private static final List<String> EARLY = List.of("simple_dungeon", "abandoned_mineshaft", "desert_pyramid", "jungle_temple");
    private static final List<Group> GROUPS = List.of(
            new Group(EARLY, List.of("deep_null_panel_0", "deep_null_panel_1", "deep_null_panel_2"), 0.2F, 3),
            new Group(List.of("stronghold_corridor", "stronghold_crossing", "stronghold_library", "woodland_mansion", "ancient_city", "end_city_treasure"),
                    List.of("deep_null_panel_3", "deep_null_panel_4"), 0.1F, 2),
            new Group(EARLY, List.of("deep_null_0", "damp_null_0"), 0.05F, 1),
            new Group(List.of("stronghold_corridor", "stronghold_crossing", "stronghold_library", "woodland_mansion", "buried_treasure"),
                    List.of("deep_null_1", "damp_null_1"), 0.03F, 1),
            new Group(List.of("ancient_city", "end_city_treasure", "bastion_treasure"), List.of("deep_null_2", "damp_null_2"), 0.015F, 1),
            // The rare Nulls are loot only: a Gold Null with its design, name and stored items, in its dimension's rarest chest.
            new Group(List.of("ancient_city"), List.of("deep_null_3"), 0.0025F, 1, "cake",
                    List.of(new Content("minecraft:cake", 16, 64))),
            new Group(List.of("end_city_treasure"), List.of("deep_null_3"), 0.005F, 1, "ender",
                    List.of(new Content("minecraft:ender_pearl", 16, 64), new Content("minecraft:end_stone", 256, 1024),
                            new Content("minecraft:shulker_shell", 2, 8))),
            new Group(List.of("bastion_treasure"), List.of("deep_null_3"), 0.005F, 1, "nether",
                    List.of(new Content("minecraft:netherrack", 256, 1024), new Content("minecraft:blaze_rod", 16, 48),
                            new Content("minecraft:nether_wart", 32, 128))),
            new Group(List.of("simple_dungeon"), List.of("deep_null_3"), 0.005F, 1, "terra",
                    List.of(new Content("minecraft:grass_block", 64, 256), new Content("minecraft:poppy", 16, 64),
                            new Content("minecraft:dandelion", 16, 64), new Content("minecraft:oak_sapling", 8, 32),
                            new Content("minecraft:wheat_seeds", 32, 128))),
            // Network Nulls: only added while their mod is installed.
            new Group(List.of("ancient_city"), List.of("deep_null_3"), 0.005F, 1, "ae2",
                    List.of(new Content("ae2:white_smart_cable", 2048, 2048),
                            new Content("ae2:orange_smart_cable", 2048, 2048),
                            new Content("ae2:magenta_smart_cable", 2048, 2048),
                            new Content("ae2:light_blue_smart_cable", 2048, 2048),
                            new Content("ae2:yellow_smart_cable", 2048, 2048),
                            new Content("ae2:lime_smart_cable", 2048, 2048),
                            new Content("ae2:pink_smart_cable", 2048, 2048),
                            new Content("ae2:gray_smart_cable", 2048, 2048),
                            new Content("ae2:light_gray_smart_cable", 2048, 2048),
                            new Content("ae2:cyan_smart_cable", 2048, 2048),
                            new Content("ae2:purple_smart_cable", 2048, 2048),
                            new Content("ae2:blue_smart_cable", 2048, 2048),
                            new Content("ae2:brown_smart_cable", 2048, 2048),
                            new Content("ae2:green_smart_cable", 2048, 2048),
                            new Content("ae2:red_smart_cable", 2048, 2048),
                            new Content("ae2:black_smart_cable", 2048, 2048),
                            new Content("ae2:fluix_smart_cable", 2048, 2048),
                            new Content("ae2:white_smart_dense_cable", 2048, 2048),
                            new Content("ae2:orange_smart_dense_cable", 2048, 2048),
                            new Content("ae2:magenta_smart_dense_cable", 2048, 2048),
                            new Content("ae2:light_blue_smart_dense_cable", 2048, 2048),
                            new Content("ae2:yellow_smart_dense_cable", 2048, 2048),
                            new Content("ae2:lime_smart_dense_cable", 2048, 2048),
                            new Content("ae2:pink_smart_dense_cable", 2048, 2048),
                            new Content("ae2:gray_smart_dense_cable", 2048, 2048),
                            new Content("ae2:light_gray_smart_dense_cable", 2048, 2048),
                            new Content("ae2:cyan_smart_dense_cable", 2048, 2048),
                            new Content("ae2:purple_smart_dense_cable", 2048, 2048),
                            new Content("ae2:blue_smart_dense_cable", 2048, 2048),
                            new Content("ae2:brown_smart_dense_cable", 2048, 2048),
                            new Content("ae2:green_smart_dense_cable", 2048, 2048),
                            new Content("ae2:red_smart_dense_cable", 2048, 2048),
                            new Content("ae2:black_smart_dense_cable", 2048, 2048),
                            new Content("ae2:fluix_smart_dense_cable", 2048, 2048),
                            new Content("ae2:matter_ball", 2048, 2048),
                            new Content("ae2:singularity", 64, 64))),
            new Group(List.of("ancient_city"), List.of("deep_null_3"), 0.005F, 1, "rs",
                    List.of(new Content("refinedstorage:cable", 2048, 2048),
                            new Content("refinedstorage:cable", 2048, 2048),
                            new Content("refinedstorage:cable", 2048, 2048),
                            new Content("refinedstorage:cable", 2048, 2048),
                            new Content("refinedstorage:cable", 2048, 2048),
                            new Content("refinedstorage:white_cable", 2048, 2048),
                            new Content("refinedstorage:white_cable", 2048, 2048),
                            new Content("refinedstorage:orange_cable", 2048, 2048),
                            new Content("refinedstorage:orange_cable", 2048, 2048),
                            new Content("refinedstorage:magenta_cable", 2048, 2048),
                            new Content("refinedstorage:light_blue_cable", 2048, 2048),
                            new Content("refinedstorage:light_blue_cable", 2048, 2048),
                            new Content("refinedstorage:yellow_cable", 2048, 2048),
                            new Content("refinedstorage:yellow_cable", 2048, 2048),
                            new Content("refinedstorage:lime_cable", 2048, 2048),
                            new Content("refinedstorage:lime_cable", 2048, 2048),
                            new Content("refinedstorage:pink_cable", 2048, 2048),
                            new Content("refinedstorage:light_gray_cable", 2048, 2048),
                            new Content("refinedstorage:cyan_cable", 2048, 2048),
                            new Content("refinedstorage:cyan_cable", 2048, 2048),
                            new Content("refinedstorage:purple_cable", 2048, 2048),
                            new Content("refinedstorage:blue_cable", 2048, 2048),
                            new Content("refinedstorage:blue_cable", 2048, 2048),
                            new Content("refinedstorage:brown_cable", 2048, 2048),
                            new Content("refinedstorage:green_cable", 2048, 2048),
                            new Content("refinedstorage:green_cable", 2048, 2048),
                            new Content("refinedstorage:red_cable", 2048, 2048),
                            new Content("refinedstorage:red_cable", 2048, 2048),
                            new Content("refinedstorage:black_cable", 2048, 2048),
                            new Content("refinedstorage:black_cable", 2048, 2048),
                            new Content("refinedstorage:importer", 64, 64),
                            new Content("refinedstorage:exporter", 64, 64),
                            new Content("refinedstorage:interface", 64, 64),
                            new Content("refinedstorage:basic_processor", 64, 64),
                            new Content("refinedstorage:improved_processor", 64, 64),
                            new Content("refinedstorage:advanced_processor", 64, 64))));

    /** Passes with the given chance times the configured multiplier, and never while chest loot is off. */
    public record ConfiguredChance(float chance) implements LootItemCondition {
        public static final MapCodec<ConfiguredChance> CODEC = Codec.floatRange(0.0F, 1.0F).fieldOf("chance").xmap(ConfiguredChance::new, ConfiguredChance::chance);
        public static final LootItemConditionType TYPE = new LootItemConditionType(CODEC);

        @Override
        public LootItemConditionType getType() {
            return TYPE;
        }

        @Override
        public boolean test(LootContext context) {
            return DeepNullConfig.lootInChests() && context.getRandom().nextFloat() < chance * DeepNullConfig.lootChanceMultiplier();
        }
    }

    /** Passes unless the server has turned this item off, so a chest never holds it. */
    public record ItemEnabled(ResourceLocation item) implements LootItemCondition {
        public static final MapCodec<ItemEnabled> CODEC = ResourceLocation.CODEC.fieldOf("item").xmap(ItemEnabled::new, ItemEnabled::item);
        public static final LootItemConditionType TYPE = new LootItemConditionType(CODEC);

        @Override
        public LootItemConditionType getType() {
            return TYPE;
        }

        @Override
        public boolean test(LootContext context) {
            return !DisabledItems.isDisabled(BuiltInRegistries.ITEM.get(item));
        }
    }

    /** Gives a looted Null its glass design (which names it, as the rare designs do) and fills its slots in order. */
    public record PrefilledNull(String style, List<Content> contents) implements net.minecraft.world.level.storage.loot.functions.LootItemFunction {
        public static final MapCodec<PrefilledNull> CODEC = com.mojang.serialization.codecs.RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.STRING.optionalFieldOf("style", "").forGetter(PrefilledNull::style),
                Content.CODEC.listOf().optionalFieldOf("contents", List.of()).forGetter(PrefilledNull::contents)
        ).apply(i, PrefilledNull::new));
        public static final net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<PrefilledNull> TYPE =
                new net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<>(CODEC);

        @Override
        public net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<PrefilledNull> getType() {
            return TYPE;
        }

        @Override
        public net.minecraft.world.item.ItemStack apply(net.minecraft.world.item.ItemStack stack, LootContext context) {
            if (!(stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem nullItem)) {
                return stack;
            }
            stack.setCount(1);
            var inventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(nullItem.tier(), stack, context.getLevel().registryAccess(), null);
            int slot = 0;
            for (Content content : contents) {
                if (slot >= inventory.getSlots()) {
                    break;
                }
                var item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(content.item()));
                int amount = content.min() + context.getRandom().nextInt(Math.max(1, content.max() - content.min() + 1));
                int chunk = Math.max(1, new net.minecraft.world.item.ItemStack(item).getMaxStackSize());
                while (amount > 0) {
                    int part = Math.min(chunk, amount);
                    if (!inventory.insertItem(slot, new net.minecraft.world.item.ItemStack(item, part), false).isEmpty()) {
                        break;
                    }
                    amount -= part;
                }
                slot++;
            }
            if (!style.isEmpty()) {
                var variant = dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.byId(style);
                inventory.setStyle(inventory.getFrameColor(), inventory.getGlassColor(), variant);
                // Item name + Epic rarity, the same marks the Workbench gives.
                dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.applyRareMarks(stack, null, variant);
            }
            return inventory.backingStack();
        }
    }

    /** The player opening the chest finds a Null: a Null in loot, and which rare Null when it has a design. */
    public record NullFound(String style) implements net.minecraft.world.level.storage.loot.functions.LootItemFunction {
        public static final MapCodec<NullFound> CODEC = Codec.STRING.optionalFieldOf("style", "").xmap(NullFound::new, NullFound::style);
        public static final net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<NullFound> TYPE =
                new net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<>(CODEC);

        @Override
        public net.minecraft.world.level.storage.loot.functions.LootItemFunctionType<NullFound> getType() {
            return TYPE;
        }

        @Override
        public net.minecraft.world.item.ItemStack apply(net.minecraft.world.item.ItemStack stack, LootContext context) {
            if (stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem
                    && context.getParamOrNull(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY)
                    instanceof net.minecraft.world.entity.player.Player player) {
                dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.LOOTED, stack, 1);
                if (!style.isEmpty()) {
                    dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.LOOTED + "_" + style, stack, 1);
                }
            }
            return stack;
        }
    }

    private ChestLoot() {
    }

    public static void register() {
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, DeepNullReforged.id("configured_chance"), ConfiguredChance.TYPE);
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, DeepNullReforged.id("item_enabled"), ItemEnabled.TYPE);
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, DeepNullReforged.id("prefilled_null"), PrefilledNull.TYPE);
        Registry.register(BuiltInRegistries.LOOT_FUNCTION_TYPE, DeepNullReforged.id("null_found"), NullFound.TYPE);
        Map<ResourceKey<LootTable>, List<Group>> byTable = new java.util.HashMap<>();
        for (Group group : GROUPS) {
            if (!group.style().isEmpty() && !dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.byId(group.style()).available()) {
                continue;
            }
            for (String chest : group.chests()) {
                byTable.computeIfAbsent(ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.withDefaultNamespace("chests/" + chest)), key -> new java.util.ArrayList<>()).add(group);
            }
        }
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            List<Group> groups = byTable.get(key);
            if (groups == null) {
                return;
            }
            for (Group group : groups) {
                tableBuilder.withPool(pool(group));
            }
        });
    }

    private static LootPool.Builder pool(Group group) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1)).when(() -> new ConfiguredChance(group.chance()));
        for (String item : group.items()) {
            LootItem.Builder<?> entry = LootItem.lootTableItem(BuiltInRegistries.ITEM.get(DeepNullReforged.id(item)));
            entry.when(() -> new ItemEnabled(DeepNullReforged.id(item)));
            if (group.max() > 1) {
                entry.apply(SetItemCountFunction.setCount(UniformGenerator.between(1, group.max())));
            }
            if (!group.style().isEmpty() || !group.contents().isEmpty()) {
                entry.apply(() -> new PrefilledNull(group.style(), group.contents()));
            }
            entry.apply(() -> new NullFound(group.style()));
            pool.add(entry);
        }
        return pool;
    }
}

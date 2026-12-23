package dev.deepdaddyttv.deepnullreforged.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.inventory.DisabledItems;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Adds one of {@code items} to a chest with the given chance (times the server's loot multiplier), on top of the
 * chest's own loot. Which chests is set by the loot table conditions in the modifier's JSON.
 */
public final class ChestLootModifier implements IGlobalLootModifier {
    // Written without LootModifier.codecStart and the LootModifier constructor: NeoForge changed both during 26.1
    // (0.8-beta has no priority, 26.1.2+ does), and calling either crashes on the other. Implementing the interface
    // directly keeps one JAR working on every 26.1 NeoForge.
    private static final int DEFAULT_PRIORITY = 1000;
    public static final MapCodec<ChestLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            IGlobalLootModifier.LOOT_CONDITIONS_CODEC.fieldOf("conditions").forGetter(m -> m.conditions),
            Codec.INT.optionalFieldOf("priority", DEFAULT_PRIORITY).forGetter(m -> m.priority),
            BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("items").forGetter(m -> m.items),
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(m -> m.chance),
            Codec.intRange(1, 64).optionalFieldOf("min", 1).forGetter(m -> m.min),
            Codec.intRange(1, 64).optionalFieldOf("max", 1).forGetter(m -> m.max),
            Codec.STRING.optionalFieldOf("style", "").forGetter(m -> m.style),
            Content.CODEC.listOf().optionalFieldOf("contents", List.of()).forGetter(m -> m.contents)
    ).apply(instance, ChestLootModifier::new));

    /** One slot of a pre-filled Null: a random amount of the item between min and max. */
    public record Content(Item item, int min, int max) {
        public static final Codec<Content> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Content::item),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("min").forGetter(Content::min),
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("max").forGetter(Content::max)
        ).apply(i, Content::new));
    }

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DeepNullReforged.MODID);
    public static final Supplier<MapCodec<ChestLootModifier>> CHEST_LOOT = SERIALIZERS.register("chest_loot", () -> CODEC);

    private final LootItemCondition[] conditions;
    private final java.util.function.Predicate<LootContext> combinedConditions;
    private final int priority;
    private final List<Item> items;
    private final float chance;
    private final int min;
    private final int max;
    private final String style;
    private final List<Content> contents;

    public ChestLootModifier(LootItemCondition[] conditions, int priority, List<Item> items, float chance, int min, int max,
                             String style, List<Content> contents) {
        this.style = style;
        this.contents = List.copyOf(contents);
        this.conditions = conditions;
        this.combinedConditions = context -> {
            for (LootItemCondition condition : conditions) {
                if (!condition.test(context)) return false;
            }
            return true;
        };
        this.priority = priority;
        this.items = List.copyOf(items);
        this.chance = chance;
        this.min = min;
        this.max = Math.max(min, max);
    }

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }

    /** Only called by NeoForge 26.1.2 and newer; 0.8-beta has no priority. Not marked @Override for that reason. */
    public int priority() {
        return priority;
    }

    @Override
    public ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!combinedConditions.test(context)) {
            return generatedLoot;
        }
        List<Item> allowed = items.stream().filter(item -> !DisabledItems.isDisabled(item)).toList();
        if (!DeepNullConfig.lootInChests() || allowed.isEmpty()) {
            return generatedLoot;
        }
        if (context.getRandom().nextFloat() >= chance * DeepNullConfig.lootChanceMultiplier()) {
            return generatedLoot;
        }
        Item item = allowed.get(context.getRandom().nextInt(allowed.size()));
        int count = min + context.getRandom().nextInt(max - min + 1);
        ItemStack stack = new ItemStack(item, count);
        if (!style.isEmpty() || !contents.isEmpty()) {
            stack = prefilled(stack, context);
        }
        generatedLoot.add(stack);
        // The player opening the chest finds it: a Null in loot, and which rare Null when it has a design.
        if (stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem
                && context.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY)
                instanceof net.minecraft.world.entity.player.Player player) {
            dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.LOOTED, stack, 1);
            if (!style.isEmpty()) {
                dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.fire(player, dev.deepdaddyttv.deepnullreforged.advancement.NullAdvancements.LOOTED + "_" + style, stack, 1);
            }
        }
        return generatedLoot;
    }

    /** A rare Null found in loot: its glass design (which names it, like the Workbench does) and its stored items. */
    private ItemStack prefilled(ItemStack stack, LootContext context) {
        if (!(stack.getItem() instanceof dev.deepdaddyttv.deepnullreforged.item.DeepNullItem nullItem)) {
            return stack;
        }
        stack.setCount(1);
        var inventory = new dev.deepdaddyttv.deepnullreforged.inventory.DeepNullInventory(
                nullItem.tier(), stack, context.getLevel().registryAccess(), null);
        int slot = 0;
        for (Content content : contents) {
            if (slot >= inventory.getSlots()) break;
            int amount = content.min() + context.getRandom().nextInt(Math.max(1, content.max() - content.min() + 1));
            int chunk = Math.max(1, new ItemStack(content.item()).getMaxStackSize());
            while (amount > 0) {
                int part = Math.min(chunk, amount);
                ItemStack rest = inventory.insertItem(slot, new ItemStack(content.item(), part), false);
                if (!rest.isEmpty()) break;
                amount -= part;
            }
            slot++;
        }
        if (!style.isEmpty()) {
            var variant = dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.byId(style);
            inventory.setStyle(inventory.getFrameColor(), inventory.getGlassColor(), variant);
            // Legendary loot: item name + Epic rarity, the same marks the Workbench gives.
            dev.deepdaddyttv.deepnullreforged.inventory.StyleGlassVariant.applyRareMarks(stack, null, variant);
        }
        return inventory.backingStack();
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}

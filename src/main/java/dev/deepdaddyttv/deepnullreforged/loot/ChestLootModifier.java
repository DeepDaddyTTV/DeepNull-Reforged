package dev.deepdaddyttv.deepnullreforged.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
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
import net.neoforged.neoforge.common.loot.LootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Adds one of {@code items} to a chest with the given chance (times the server's loot multiplier), on top of the
 * chest's own loot. Which chests is set by the loot table conditions in the modifier's JSON.
 */
public final class ChestLootModifier extends LootModifier {
    public static final MapCodec<ChestLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> codecStart(instance).and(instance.group(
            BuiltInRegistries.ITEM.byNameCodec().listOf().fieldOf("items").forGetter(m -> m.items),
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(m -> m.chance),
            Codec.intRange(1, 64).optionalFieldOf("min", 1).forGetter(m -> m.min),
            Codec.intRange(1, 64).optionalFieldOf("max", 1).forGetter(m -> m.max)
    )).apply(instance, ChestLootModifier::new));

    private static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DeepNullReforged.MODID);
    public static final Supplier<MapCodec<ChestLootModifier>> CHEST_LOOT = SERIALIZERS.register("chest_loot", () -> CODEC);

    private final List<Item> items;
    private final float chance;
    private final int min;
    private final int max;

    public ChestLootModifier(java.util.Optional<net.minecraft.core.Holder<LootItemCondition>> condition, int priority, List<Item> items, float chance, int min, int max) {
        super(condition, priority);
        this.items = List.copyOf(items);
        this.chance = chance;
        this.min = min;
        this.max = Math.max(min, max);
    }

    public static void register(IEventBus modEventBus) {
        SERIALIZERS.register(modEventBus);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (!DeepNullConfig.lootInChests() || items.isEmpty()) {
            return generatedLoot;
        }
        if (context.getRandom().nextFloat() >= chance * DeepNullConfig.lootChanceMultiplier()) {
            return generatedLoot;
        }
        Item item = items.get(context.getRandom().nextInt(items.size()));
        int count = min + context.getRandom().nextInt(max - min + 1);
        generatedLoot.add(new ItemStack(item, count));
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}

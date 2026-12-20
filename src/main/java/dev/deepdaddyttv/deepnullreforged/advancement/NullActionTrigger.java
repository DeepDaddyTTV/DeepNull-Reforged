package dev.deepdaddyttv.deepnullreforged.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.predicates.ContextAwarePredicate;
import net.minecraft.advancements.predicates.entity.EntityPredicate;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;

/**
 * One trigger for everything only the mod can see: picking up into a Null, docking it, linking an Ender card and so
 * on. Each advancement names the action it waits for, and can add an item and a count to match.
 *
 * <pre>{"trigger": "deepnullreforged:null_action", "conditions": {"action": "upgrade_installed", "item": {...}}}</pre>
 */
public class NullActionTrigger extends SimpleCriterionTrigger<NullActionTrigger.TriggerInstance> {
    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String action, ItemStack stack, int count) {
        trigger(player, instance -> instance.matches(action, stack, count));
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, String action, Optional<ItemPredicate> item,
                                  MinMaxBounds.Ints count) implements SimpleCriterionTrigger.SimpleInstance {
        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.fieldOf("action").forGetter(TriggerInstance::action),
                ItemPredicate.CODEC.optionalFieldOf("item").forGetter(TriggerInstance::item),
                MinMaxBounds.Ints.CODEC.optionalFieldOf("count", MinMaxBounds.Ints.ANY).forGetter(TriggerInstance::count)
        ).apply(i, TriggerInstance::new));

        public boolean matches(String action, ItemStack stack, int count) {
            return this.action.equals(action)
                    && (item.isEmpty() || item.get().test((ItemInstance) stack))
                    && this.count.matches(count);
        }
    }
}

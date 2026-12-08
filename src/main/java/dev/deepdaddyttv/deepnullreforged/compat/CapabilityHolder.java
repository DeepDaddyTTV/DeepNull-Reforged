package dev.deepdaddyttv.deepnullreforged.compat;

import net.minecraft.core.Direction;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Hands out one LazyOptional per capability and side, and invalidates them all on demand. */
public final class CapabilityHolder {
    private final Map<Key, LazyOptional<?>> optionals = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T> LazyOptional<T> get(Capability<T> capability, @Nullable Direction side, Supplier<@Nullable T> factory) {
        Key key = new Key(capability, side);
        LazyOptional<?> existing = optionals.get(key);
        if (existing != null && existing.isPresent()) {
            return (LazyOptional<T>) existing;
        }
        T value = factory.get();
        if (value == null) {
            optionals.remove(key);
            return LazyOptional.empty();
        }
        LazyOptional<T> created = LazyOptional.of(() -> value);
        optionals.put(key, created);
        return created;
    }

    public void invalidate() {
        optionals.values().forEach(LazyOptional::invalidate);
        optionals.clear();
    }

    private record Key(Capability<?> capability, @Nullable Direction side) {
    }
}

package dev.deepdaddyttv.deepnullreforged.platform;

import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** A registered game object, kept behind {@code get()} so the shared code reads as it does on Forge. */
public final class RegistryObject<T> implements Supplier<T> {
    private final ResourceLocation id;
    private final T value;

    RegistryObject(ResourceLocation id, T value) {
        this.id = id;
        this.value = value;
    }

    public static <T> RegistryObject<T> of(ResourceLocation id, T value) {
        return new RegistryObject<T>(id, value);
    }

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public T get() {
        return value;
    }
}

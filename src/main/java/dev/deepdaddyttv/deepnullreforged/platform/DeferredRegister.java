package dev.deepdaddyttv.deepnullreforged.platform;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** Registers entries straight into the vanilla registry; Fabric mods register during initialization. */
public final class DeferredRegister<T> {
    private final Registry<? super T> registry;
    private final String namespace;

    private DeferredRegister(Registry<? super T> registry, String namespace) {
        this.registry = registry;
        this.namespace = namespace;
    }

    public static <T> DeferredRegister<T> create(Registry<? super T> registry, String namespace) {
        return new DeferredRegister<T>(registry, namespace);
    }

    public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> factory) {
        ResourceLocation id = new ResourceLocation(namespace, name);
        I value = factory.get();
        Registry.register(registry, id, value);
        return RegistryObject.of(id, value);
    }
}

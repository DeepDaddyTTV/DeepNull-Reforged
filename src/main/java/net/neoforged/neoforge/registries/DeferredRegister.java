package net.neoforged.neoforge.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class DeferredRegister<T> {
    private final ResourceKey<? extends Registry<T>> registryKey;
    private final String namespace;
    private final List<DeferredHolder<T, ? extends T>> entries = new ArrayList<>();
    private boolean registered;

    protected DeferredRegister(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        this.registryKey = registryKey;
        this.namespace = namespace;
    }

    public static <T> DeferredRegister<T> create(ResourceKey<? extends Registry<T>> registryKey, String namespace) {
        return new DeferredRegister<>(registryKey, namespace);
    }

    public static Items createItems(String namespace) {
        return new Items(namespace);
    }

    public static Blocks createBlocks(String namespace) {
        return new Blocks(namespace);
    }

    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> supplier) {
        return add(new DeferredHolder<>(id(name), supplier));
    }

    public void register() {
        if (registered) {
            return;
        }

        Registry<T> registry = resolveRegistry();
        for (DeferredHolder<T, ? extends T> entry : entries) {
            entry.register(registry);
        }

        registered = true;
    }

    protected final ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(namespace, name);
    }

    protected final <H extends DeferredHolder<T, ? extends T>> H add(H holder) {
        entries.add(holder);
        return holder;
    }

    @SuppressWarnings("unchecked")
    private Registry<T> resolveRegistry() {
        if (Registry.ITEM_REGISTRY.equals(registryKey)) {
            return (Registry<T>) Registry.ITEM;
        }
        if (Registry.BLOCK_REGISTRY.equals(registryKey)) {
            return (Registry<T>) Registry.BLOCK;
        }
        if (Registry.BLOCK_ENTITY_TYPE_REGISTRY.equals(registryKey)) {
            return (Registry<T>) Registry.BLOCK_ENTITY_TYPE;
        }
        if (Registry.MENU_REGISTRY.equals(registryKey)) {
            return (Registry<T>) Registry.MENU;
        }
        if (Registry.RECIPE_SERIALIZER_REGISTRY.equals(registryKey)) {
            return (Registry<T>) Registry.RECIPE_SERIALIZER;
        }

        throw new IllegalStateException("Unsupported registry key: " + registryKey.location());
    }

    public static final class Items extends DeferredRegister<Item> {
        private Items(String namespace) {
            super(Registry.ITEM_REGISTRY, namespace);
        }

        public <I extends Item> DeferredItem<I> register(String name, Supplier<? extends I> supplier) {
            return add(new DeferredItem<>(id(name), supplier));
        }
    }

    public static final class Blocks extends DeferredRegister<Block> {
        private Blocks(String namespace) {
            super(Registry.BLOCK_REGISTRY, namespace);
        }

        public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> supplier) {
            return add(new DeferredBlock<>(id(name), supplier));
        }
    }
}

package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Item groups that take one space in a filter list. A preset is stored by name and checked against each item, so it
 * covers items from mods added later and adds almost nothing to the Null's data.
 */
public enum FilterPreset {
    MINER("miner", () -> Items.IRON_PICKAXE),
    HERBALIST("herbalist", () -> Items.OAK_SAPLING),
    HUNTER("hunter", () -> Items.BOW),
    NETWORK_ENGINEER("network_engineer", () -> Items.COMPARATOR),
    CONNECTIONS("connections", () -> Items.LIGHTNING_ROD),
    BUILDER("builder", () -> Items.BRICKS),
    PLAIN_STONES("plain_stones", () -> Items.STONE),
    WORN_GEAR("worn_gear", () -> Items.CHAINMAIL_CHESTPLATE);

    private final String id;
    private final Supplier<Item> icon;

    FilterPreset(String id, Supplier<Item> icon) {
        this.id = id;
        this.icon = icon;
    }

    public String id() {
        return id;
    }

    public ItemStack icon() {
        return new ItemStack(icon.get());
    }

    public Component displayName() {
        return Component.translatable("filter.preset." + id);
    }

    public Component description() {
        return Component.translatable("filter.preset." + id + ".desc");
    }

    public static @Nullable FilterPreset byName(String name) {
        for (FilterPreset preset : values()) {
            if (preset.id.equals(name)) {
                return preset;
            }
        }
        return null;
    }

    public boolean matches(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return switch (this) {
            case MINER -> isMinerItem(stack);
            case HERBALIST -> isHerbalistItem(stack);
            case HUNTER -> isHunterItem(stack);
            case NETWORK_ENGINEER -> isNetworkEngineerItem(stack);
            case CONNECTIONS -> isConnectionsItem(stack);
            case BUILDER -> stack.getItem() instanceof BlockItem;
            case PLAIN_STONES -> isPlainStone(stack);
            case WORN_GEAR -> isWornGear(stack);
        };
    }

    private static boolean isPlainStone(ItemStack stack) {
        return stack.is(ConventionalItemTags.STONES) || stack.is(ConventionalItemTags.COBBLESTONES)
                || stack.is(Items.CALCITE) || stack.is(Items.DRIPSTONE_BLOCK) || stack.is(Items.BLACKSTONE)
                || stack.is(Items.BASALT) || stack.is(Items.SMOOTH_BASALT);
    }

    /** Used tools, weapons and armour, such as mob drops. Anything enchanted or named is left out: it may matter. */
    private static boolean isWornGear(ItemStack stack) {
        return stack.isDamaged() && !stack.isEnchanted() && !stack.has(DataComponents.CUSTOM_NAME);
    }

    private static boolean isMinerItem(ItemStack stack) {
        return hasAnyTagToken(stack, "ore", "ores", "stone", "sand", "gravel", "dirt", "clay", "deepslate", "cobblestone")
                || pathContains(stack, "ore", "stone", "sand", "gravel", "dirt", "clay");
    }

    private static boolean isHerbalistItem(ItemStack stack) {
        return hasAnyTagToken(stack, "sapling", "saplings", "flower", "flowers", "crop", "crops", "seed", "seeds", "mushroom", "mushrooms", "leaf", "leaves", "plant", "plants")
                || pathContains(stack, "sapling", "flower", "crop", "seed", "mushroom", "leaf", "plant");
    }

    private static boolean isHunterItem(ItemStack stack) {
        return hasAnyTagToken(stack, "mob", "drop", "drops", "bone", "bones", "leather", "feather", "string", "gunpowder", "rotten_flesh", "ender_pearl", "slimeball", "blaze", "ghast", "membrane", "shulker", "spider_eye", "ink_sac", "prismarine")
                || pathContains(stack, "bone", "leather", "feather", "string", "gunpowder", "rotten_flesh", "ender_pearl", "slime_ball", "blaze", "ghast", "membrane", "shulker_shell", "spider_eye", "ink_sac", "prismarine");
    }

    private static boolean isNetworkEngineerItem(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String namespace = key.getNamespace();
        return "ae2".equals(namespace) || "refinedstorage".equals(namespace);
    }

    private static boolean isConnectionsItem(ItemStack stack) {
        return matchesConnectionsIdentifier(BuiltInRegistries.ITEM.getKey(stack.getItem()))
                || hasAnyTagWord(stack, "pipe", "connector", "wire", "cable", "conduit", "duct", "tube", "transporter", "conductor", "plug", "point", "tunnel", "bus");
    }

    static boolean matchesConnectionsIdentifier(ResourceLocation key) {
        String namespace = key.getNamespace();
        String path = key.getPath().toLowerCase(Locale.ROOT);

        if (hasAnyPathWord(path, "pipe", "connector", "wire", "cable", "conduit", "duct", "tube", "transporter", "conductor", "plug", "point")) {
            return true;
        }

        return switch (namespace) {
            case "ae2" -> hasAnyPathWord(path, "bus", "tunnel", "p2p", "anchor");
            case "refinedstorage", "refinedstorageaddons" -> hasAnyPathWord(path, "external", "importer", "exporter", "constructor", "destructor", "detector", "interface");
            case "mekanism" -> hasAnyPathWord(path, "transmitter");
            case "xnet" -> hasAnyPathWord(path, "router", "channel");
            case "laserio" -> hasAnyPathWord(path, "node");
            case "fluxnetworks" -> hasAnyPathWord(path, "controller");
            default -> false;
        };
    }

    private static boolean hasAnyTagToken(ItemStack stack, String... tokens) {
        return tagLocations(stack)
                .map(ResourceLocation::getPath)
                .map(path -> path.toLowerCase(Locale.ROOT))
                .anyMatch(path -> containsAny(path, tokens));
    }

    private static boolean hasAnyTagWord(ItemStack stack, String... words) {
        return tagLocations(stack)
                .map(ResourceLocation::getPath)
                .map(path -> path.toLowerCase(Locale.ROOT))
                .anyMatch(path -> hasAnyPathWord(path, words));
    }

    private static boolean pathContains(ItemStack stack, String... tokens) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return containsAny(key.getPath().toLowerCase(Locale.ROOT), tokens);
    }

    private static boolean containsAny(String value, String... tokens) {
        for (String token : tokens) {
            if (value.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnyPathWord(String value, String... words) {
        String[] parts = value.toLowerCase(Locale.ROOT).split("[^a-z0-9]+");
        for (String part : parts) {
            for (String word : words) {
                if (part.equals(word)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Stream<ResourceLocation> tagLocations(ItemStack stack) {
        Stream<ResourceLocation> itemTags = stack.getTags().map(TagKey::location);
        if (!(stack.getItem() instanceof BlockItem blockItem)) {
            return itemTags;
        }
        Block block = blockItem.getBlock();
        Stream<ResourceLocation> blockTags = block.builtInRegistryHolder().tags().map(TagKey::location);
        return Stream.concat(itemTags, blockTags).distinct();
    }
}

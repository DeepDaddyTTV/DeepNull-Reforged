package dev.deepdaddyttv.deepnullreforged.inventory;

import net.minecraft.block.Block;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Filter Upgrade modes (main line): ghost-slot whitelist and blacklist, plus presets that match by tags and ids. */
public enum DeepNullFilterMode {
    WHITELIST("whitelist"),
    BLACKLIST("blacklist"),
    MINER("miner"),
    HERBALIST("herbalist"),
    HUNTER("hunter"),
    NETWORK_ENGINEER("network_engineer"),
    CONNECTIONS("connections"),
    BUILDER("builder");

    private final String id;

    DeepNullFilterMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public ITextComponent displayName() {
        return new TranslationTextComponent("filter.mode." + id);
    }

    public boolean usesGhostSlots() {
        return this == WHITELIST || this == BLACKLIST;
    }

    public boolean matchesPreset(ItemStack stack) {
        if (stack.isEmpty() || usesGhostSlots()) return false;
        switch (this) {
            case MINER: return isMinerItem(stack);
            case HERBALIST: return isHerbalistItem(stack);
            case HUNTER: return isHunterItem(stack);
            case NETWORK_ENGINEER: return isNetworkEngineerItem(stack);
            case CONNECTIONS: return isConnectionsItem(stack);
            case BUILDER: return stack.getItem() instanceof BlockItem;
            default: return false;
        }
    }

    public DeepNullFilterMode cycle(boolean forward) {
        DeepNullFilterMode[] values = values();
        int next = forward ? ordinal() + 1 : ordinal() - 1;
        if (next < 0) next = values.length - 1;
        else if (next >= values.length) next = 0;
        return values[next];
    }

    public static DeepNullFilterMode byId(int id) {
        DeepNullFilterMode[] values = values();
        return id < 0 || id >= values.length ? WHITELIST : values[id];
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
        ResourceLocation key = stack.getItem().getRegistryName();
        return key != null && ("ae2".equals(key.getNamespace()) || "appliedenergistics2".equals(key.getNamespace())
                || "refinedstorage".equals(key.getNamespace()));
    }

    private static boolean isConnectionsItem(ItemStack stack) {
        ResourceLocation key = stack.getItem().getRegistryName();
        return (key != null && matchesConnectionsIdentifier(key))
                || hasAnyTagWord(stack, "pipe", "connector", "wire", "cable", "conduit", "duct", "tube", "transporter", "conductor", "plug", "point", "tunnel", "bus");
    }

    static boolean matchesConnectionsIdentifier(ResourceLocation key) {
        String namespace = key.getNamespace();
        String path = key.getPath().toLowerCase(Locale.ROOT);
        if (hasAnyPathWord(path, "pipe", "connector", "wire", "cable", "conduit", "duct", "tube", "transporter", "conductor", "plug", "point")) return true;
        switch (namespace) {
            case "ae2":
            case "appliedenergistics2":
                return hasAnyPathWord(path, "bus", "tunnel", "p2p", "anchor");
            case "refinedstorage":
            case "refinedstorageaddons":
                return hasAnyPathWord(path, "external", "importer", "exporter", "constructor", "destructor", "detector", "interface");
            case "mekanism": return hasAnyPathWord(path, "transmitter");
            case "xnet": return hasAnyPathWord(path, "router", "channel");
            case "laserio": return hasAnyPathWord(path, "node");
            case "fluxnetworks": return hasAnyPathWord(path, "controller");
            default: return false;
        }
    }

    private static boolean hasAnyTagToken(ItemStack stack, String... tokens) {
        for (ResourceLocation tag : tagLocations(stack)) if (containsAny(tag.getPath().toLowerCase(Locale.ROOT), tokens)) return true;
        return false;
    }

    private static boolean hasAnyTagWord(ItemStack stack, String... words) {
        for (ResourceLocation tag : tagLocations(stack)) if (hasAnyPathWord(tag.getPath(), words)) return true;
        return false;
    }

    private static boolean pathContains(ItemStack stack, String... tokens) {
        ResourceLocation key = stack.getItem().getRegistryName();
        return key != null && containsAny(key.getPath().toLowerCase(Locale.ROOT), tokens);
    }

    private static boolean containsAny(String value, String... tokens) {
        for (String token : tokens) if (value.contains(token)) return true;
        return false;
    }

    private static boolean hasAnyPathWord(String value, String... words) {
        for (String part : value.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            for (String word : words) if (part.equals(word)) return true;
        }
        return false;
    }

    private static Set<ResourceLocation> tagLocations(ItemStack stack) {
        Set<ResourceLocation> tags = new HashSet<>(stack.getItem().getTags());
        if (stack.getItem() instanceof BlockItem) {
            Block block = ((BlockItem) stack.getItem()).getBlock();
            tags.addAll(block.getTags());
        }
        return tags;
    }
}

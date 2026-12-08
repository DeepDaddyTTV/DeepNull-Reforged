package dev.deepdaddyttv.deepnullreforged.inventory;

/**
 * The upgrade slots of the main line's Upgrades screen. Energy and Deep Energy share one slot, and so do the stone
 * and obsidian generators: the second of each pair is not shown on its own and goes into its partner's slot.
 */
public enum DeepNullUpgradeType {
    FILTER(0, "filter_upgrade"),
    FLUID(1, "fluid_upgrade"),
    ENERGY(2, "energy_upgrade"),
    DEEP_ENERGY(2, "deep_energy_upgrade"),
    AUTO_FEEDING(4, "auto_feeding_upgrade"),
    AUTO_SMELTING(5, "auto_smelting_upgrade"),
    BASIC_COMPRESSION(6, "basic_compression_upgrade"),
    ADVANCED_COMPRESSION(7, "advanced_compression_upgrade"),
    STONE_GENERATOR(8, "stone_generator_upgrade"),
    OBSIDIAN_GENERATOR(8, "obsidian_generator_upgrade"),
    SPONGE(10, "sponge_upgrade"),
    GAS(11, "gas_upgrade"),
    STONEWORKS(12, "stoneworks_upgrade"),
    ENDER(13, "ender_upgrade");

    private final int slot;
    private final String itemId;

    DeepNullUpgradeType(int slot, String itemId) {
        this.slot = slot;
        this.itemId = itemId;
    }

    public int slot() {
        return slot;
    }

    public String itemId() {
        return itemId;
    }

    public boolean isUpgradeScreenRepresentative() {
        return this != DEEP_ENERGY && this != OBSIDIAN_GENERATOR;
    }

    public boolean usesSharedSlot() {
        return this == ENERGY || this == DEEP_ENERGY || this == STONE_GENERATOR || this == OBSIDIAN_GENERATOR;
    }

    /** The upgrade a filled shared slot shows first: the advanced one of the pair. */
    public DeepNullUpgradeType sharedPartner() {
        switch (this) {
            case ENERGY: return DEEP_ENERGY;
            case DEEP_ENERGY: return ENERGY;
            case STONE_GENERATOR: return OBSIDIAN_GENERATOR;
            case OBSIDIAN_GENERATOR: return STONE_GENERATOR;
            default: return this;
        }
    }

    public boolean isSupportedBy(DeepNullTier tier, boolean fluidOnly) {
        if (fluidOnly) {
            switch (this) {
                case STONE_GENERATOR:
                case OBSIDIAN_GENERATOR:
                case SPONGE:
                case GAS:
                case ENDER:
                    return true;
                default:
                    return false;
            }
        }
        switch (this) {
            case FILTER: return tier.supportsFilterUpgrade();
            case ENERGY: return tier.supportsEnergyUpgrade();
            case DEEP_ENERGY: return tier.supportsDeepEnergyUpgrade();
            case FLUID:
            case AUTO_FEEDING:
            case AUTO_SMELTING:
            case BASIC_COMPRESSION:
            case ADVANCED_COMPRESSION:
            case STONEWORKS:
            case ENDER:
                return true;
            default:
                return false;
        }
    }

    public static DeepNullUpgradeType byItemId(String itemId) {
        for (DeepNullUpgradeType type : values()) {
            if (type.itemId.equals(itemId)) return type;
        }
        return null;
    }
}

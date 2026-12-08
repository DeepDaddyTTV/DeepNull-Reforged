package dev.deepdaddyttv.deepnullreforged.inventory;

import dev.deepdaddyttv.deepnullreforged.DeepNullConfig;
import net.minecraft.world.item.Rarity;

public enum DeepNullTier {
    // Capacities, tank counts and generator rates come from the server config (DeepNullConfig).
    REDSTONE(0, 1, Rarity.COMMON),
    LAPIS(1, 2, Rarity.UNCOMMON),
    IRON(2, 3, Rarity.UNCOMMON),
    GOLD(3, 4, Rarity.RARE),
    DIAMOND(4, 5, Rarity.RARE),
    EMERALD(5, 6, Rarity.EPIC),
    CREATIVE(6, 6, Rarity.EPIC);

    private final int id;
    private final int rows;
    private final Rarity rarity;

    DeepNullTier(int id, int rows, Rarity rarity) {
        this.id = id;
        this.rows = rows;
        this.rarity = rarity;
    }

    public int id() { return id; }
    public int rows() { return rows; }
    public int slots() { return rows * 9; }
    public int itemCapacity() { return DeepNullConfig.getItemCapacity(this); }
    public int fluidCapacity() { return DeepNullConfig.getFluidCapacity(this); }
    public int tanks() { return DeepNullConfig.getDampNullTankCount(this); }
    public int stoneRate() { return DeepNullConfig.getStoneGenerationRate(this); }
    public int spongeLimit() { return DeepNullConfig.getSpongeAbsorbLimit(this); }
    public Rarity rarity() { return rarity; }
    public boolean creative() { return this == CREATIVE; }
    public String deepNullId() { return "deep_null_" + id; }
    public String dampNullId() { return "damp_null_" + id; }
    public String panelId() { return "deep_null_panel_" + id; }

    // Which upgrades each tier accepts (main line).
    public boolean supportsFilterUpgrade() { return this == IRON || this == GOLD || this == DIAMOND || this == EMERALD || this == CREATIVE; }
    public boolean supportsEnergyUpgrade() { return this == DIAMOND || this == EMERALD || this == CREATIVE; }
    public boolean supportsDeepEnergyUpgrade() { return this == EMERALD; }

    public DeepNullTier next() {
        if (this == REDSTONE) return LAPIS;
        if (this == LAPIS) return IRON;
        if (this == IRON) return GOLD;
        if (this == GOLD) return DIAMOND;
        if (this == DIAMOND) return EMERALD;
        return this;
    }

    public static DeepNullTier byId(int id) {
        for (DeepNullTier tier : values()) {
            if (tier.id == id) return tier;
        }
        return REDSTONE;
    }
}

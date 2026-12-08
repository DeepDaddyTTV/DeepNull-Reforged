package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.compat.Components;

import dev.deepdaddyttv.deepnullreforged.inventory.DeepNullUpgradeType;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferDirectionMode;
import dev.deepdaddyttv.deepnullreforged.inventory.TransferOutputMode;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.client.KeyMapping;

import java.util.Locale;

final class ClientUiText {
    private ClientUiText() {
    }

    static Component transferOutputModeMessage(boolean fluidOnly, TransferOutputMode mode) {
        return Components.translatable(fluidOnly ? "dn.fluid_output_mode.desc" : "dn.item_output_mode.desc")
                .append(": ")
                .append(Components.translatable(mode.translationKey()));
    }

    static Component transferDirectionModeMessage(boolean fluidOnly, TransferDirectionMode mode) {
        return Components.translatable(fluidOnly ? "dn.fluid_transfer_direction.desc" : "dn.item_transfer_direction.desc")
                .append(": ")
                .append(Components.translatable(mode.translationKey()));
    }

    static Component upgradeScreenTitle(boolean fluidOnly) {
        return fluidOnly
                ? Components.translatable("dn.dampnull_upgrades_screen.desc")
                : Components.translatable("dn.upgrades_screen.desc");
    }

    static MutableComponent upgradeKindText(boolean fluidOnly, DeepNullUpgradeType type) {
        if (fluidOnly) {
            return type == DeepNullUpgradeType.ENDER
                    ? Components.translatable("upgrade.kind.anynull")
                    : Components.translatable("upgrade.kind.dampnull");
        }
        return switch (type) {
            case STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS -> Components.translatable("upgrade.kind.dampnull");
            case ENDER -> Components.translatable("upgrade.kind.anynull");
            default -> Components.translatable("upgrade.kind.deepnull");
        };
    }

    static Component supportedTierText(DeepNullUpgradeType type) {
        return switch (type) {
            case FILTER -> Components.translatable("upgrade.tiers.iron_plus");
            case FLUID, AUTO_FEEDING, AUTO_SMELTING, BASIC_COMPRESSION, ADVANCED_COMPRESSION, STONEWORKS, STONE_GENERATOR, OBSIDIAN_GENERATOR, SPONGE, GAS, ENDER ->
                    Components.translatable("upgrade.tiers.every_tier");
            case ENERGY -> Components.translatable("upgrade.tiers.diamond_plus");
            case DEEP_ENERGY -> Components.translatable("upgrade.tiers.emerald_only");
        };
    }

    static String shortcutKeyToken(KeyMapping keyMapping) {
        return keyMapping == null ? "?" : shortcutKeyToken(keyMapping.getTranslatedKeyMessage().getString());
    }

    static String shortcutKeyToken(String rawKeyName) {
        if (rawKeyName == null || rawKeyName.trim().isEmpty()) {
            return "?";
        }
        String normalized = rawKeyName.trim();
        return switch (normalized.toLowerCase(Locale.ROOT)) {
            case "grave accent" -> "`";
            case "delete" -> "Del";
            case "escape" -> "Esc";
            case "backspace" -> "Bksp";
            case "left control", "right control", "control" -> "Ctrl";
            case "left alt", "right alt", "alt" -> "Alt";
            case "left shift", "right shift", "shift" -> "Shift";
            case "page up" -> "PgUp";
            case "page down" -> "PgDn";
            case "caps lock" -> "Caps";
            case "insert" -> "Ins";
            default -> normalized.length() == 1 ? normalized.toUpperCase(Locale.ROOT) : normalized;
        };
    }
}

package dev.deepdaddyttv.deepnullreforged.menu;

import dev.deepdaddyttv.deepnullreforged.UiTheme;

import java.util.function.Supplier;

/**
 * Where a Null screen puts its slots. Legacy and Legacy Reimagined space slots 21 px apart; the other themes use 18 px
 * like a chest. Slot positions only matter on the client, so a menu built on the server always uses {@link #LEGACY}.
 *
 * @param pitch            distance between neighbouring slots
 * @param storageX         x of the first storage and inventory slot
 * @param energyStorageX   the same with the energy column shown
 * @param storageY         y of the first storage row
 * @param inventoryYBase   player inventory y, before adding {@code pitch} per storage row
 * @param hotbarYBase      hotbar y, before adding {@code pitch} per storage row
 * @param width            screen width
 * @param energyWidth      screen width with the energy column
 * @param heightBase       screen height, before adding {@code pitch} per storage row
 */
public record NullLayout(
        int pitch,
        int storageX,
        int energyStorageX,
        int storageY,
        int inventoryYBase,
        int hotbarYBase,
        int width,
        int energyWidth,
        int heightBase
) {
    public static final NullLayout LEGACY = new NullLayout(21, 9, 59, 19, 28, 95, 202, 252, 120);
    public static final NullLayout VANILLA = new NullLayout(18, 8, 34, 18, 31, 89, 176, 202, 114);

    private static volatile Supplier<UiTheme> clientTheme = () -> UiTheme.LEGACY;

    public static NullLayout of(UiTheme theme) {
        return theme.usesLegacyLayout() ? LEGACY : VANILLA;
    }

    /** Set once by the client so menus decoded from the network are laid out for the chosen theme. */
    public static void setClientThemeSource(Supplier<UiTheme> source) {
        clientTheme = source;
    }

    /** The theme chosen on this client (Legacy on a server, where no client has set it). */
    public static UiTheme clientTheme() {
        return clientTheme.get();
    }

    /** The layout for a menu built on the client. */
    public static NullLayout client() {
        return of(clientTheme.get());
    }

    public int inventoryY(int rows) {
        return inventoryYBase + rows * pitch;
    }

    public int hotbarY(int rows) {
        return hotbarYBase + rows * pitch;
    }

    public int height(int rows) {
        return heightBase + rows * pitch;
    }

    public int storageX(boolean energy) {
        return energy ? energyStorageX : storageX;
    }

    public int width(boolean energy) {
        return energy ? energyWidth : width;
    }

    public boolean isLegacy() {
        return this == LEGACY;
    }
}

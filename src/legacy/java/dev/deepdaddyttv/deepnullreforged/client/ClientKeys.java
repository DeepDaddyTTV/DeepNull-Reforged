package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.fml.client.registry.ClientRegistry;

/** Main-line DeepNull key bindings available on 1.16.5. All are unbound by default, as on main. */
public final class ClientKeys {
    private static final String CATEGORY = "key.categories.deepnullreforged";

    public static final KeyBinding NEXT_ITEM = unbound("key.next_item.desc");
    public static final KeyBinding PREVIOUS_ITEM = unbound("key.previous_item.desc");
    public static final KeyBinding OPEN_DEEP_NULL = unbound("key.open_deepnull.desc");
    public static final KeyBinding TOGGLE_HUD = unbound("key.toggle_hud.desc");
    public static final KeyBinding TOGGLE_AUTO_PICKUP = unbound("key.toggle_auto_pickup.desc");
    public static final KeyBinding TOGGLE_GLOBAL_AUTO_PICKUP = unbound("key.toggle_global_auto_pickup.desc");
    public static final KeyBinding TOGGLE_AUTO_FEEDING = unbound("key.toggle_auto_feeding.desc");
    public static final KeyBinding TOGGLE_AUTO_SMELTING = unbound("key.toggle_auto_smelting.desc");

    private ClientKeys() {
    }

    public static void register() {
        for (KeyBinding key : new KeyBinding[]{NEXT_ITEM, PREVIOUS_ITEM, OPEN_DEEP_NULL, TOGGLE_HUD, TOGGLE_AUTO_PICKUP,
                TOGGLE_GLOBAL_AUTO_PICKUP, TOGGLE_AUTO_FEEDING, TOGGLE_AUTO_SMELTING}) {
            ClientRegistry.registerKeyBinding(key);
        }
    }

    private static KeyBinding unbound(String description) {
        return new KeyBinding(description, InputMappings.Type.KEYSYM, InputMappings.UNKNOWN.getValue(), CATEGORY);
    }
}

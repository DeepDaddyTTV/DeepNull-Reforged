package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

/** Main-line DeepNull key bindings available on 1.16.5. All are unbound by default, as on main. */
public final class ClientKeys {
    private static final String CATEGORY = "key.categories.deepnullreforged";

    public static final KeyMapping NEXT_ITEM = unbound("key.next_item.desc");
    public static final KeyMapping PREVIOUS_ITEM = unbound("key.previous_item.desc");
    public static final KeyMapping OPEN_DEEP_NULL = unbound("key.open_deepnull.desc");
    public static final KeyMapping TOGGLE_HUD = unbound("key.toggle_hud.desc");
    public static final KeyMapping TOGGLE_AUTO_PICKUP = unbound("key.toggle_auto_pickup.desc");
    public static final KeyMapping TOGGLE_GLOBAL_AUTO_PICKUP = unbound("key.toggle_global_auto_pickup.desc");
    public static final KeyMapping TOGGLE_AUTO_FEEDING = unbound("key.toggle_auto_feeding.desc");
    public static final KeyMapping TOGGLE_AUTO_SMELTING = unbound("key.toggle_auto_smelting.desc");

    private ClientKeys() {
    }

    public static void register() {
        for (KeyMapping key : new KeyMapping[]{NEXT_ITEM, PREVIOUS_ITEM, OPEN_DEEP_NULL, TOGGLE_HUD, TOGGLE_AUTO_PICKUP,
                TOGGLE_GLOBAL_AUTO_PICKUP, TOGGLE_AUTO_FEEDING, TOGGLE_AUTO_SMELTING}) {
            KeyBindingHelper.registerKeyBinding(key);
        }
    }

    private static KeyMapping unbound(String description) {
        return new KeyMapping(description, InputConstants.Type.KEYSYM, InputConstants.UNKNOWN.getValue(), CATEGORY);
    }
}

package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.client.util.InputMappings;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** Main-line DeepNull key bindings available on 1.16.5. Held-item keys are unbound by default and storage-screen shortcuts are bound, as on main. */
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
    // Transfer Lock gets a default key (N; K clashes with Crafting Tweaks) so it works without visiting Controls.
    public static final KeyBinding TOGGLE_TRANSFER_LOCK = new KeyBinding("key.toggle_transfer_lock.desc", InputMappings.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);
    public static final KeyBinding TOGGLE_TRANSFER_DIRECTION = unbound("key.toggle_transfer_direction.desc");

    // Storage-screen shortcuts, bound by default as on the main line.
    public static final KeyBinding NULL_SHORTCUT_SWAP = bound("key.null_shortcut_swap.desc", GLFW.GLFW_KEY_TAB);
    public static final KeyBinding NULL_SHORTCUT_MERGE = bound("key.null_shortcut_merge.desc", GLFW.GLFW_KEY_GRAVE_ACCENT);
    public static final KeyBinding NULL_SHORTCUT_CLEAR = bound("key.null_shortcut_clear.desc", GLFW.GLFW_KEY_DELETE);
    public static final KeyBinding NULL_SHORTCUT_SELECT = bound("key.null_shortcut_select.desc", GLFW.GLFW_KEY_LEFT_ALT);
    public static final KeyBinding NULL_SHORTCUT_CYCLE = bound("key.null_shortcut_cycle_extract_limit.desc", GLFW.GLFW_KEY_LEFT_CONTROL);

    private ClientKeys() {
    }

    public static void register() {
        for (KeyBinding key : new KeyBinding[]{NEXT_ITEM, PREVIOUS_ITEM, OPEN_DEEP_NULL, TOGGLE_HUD, TOGGLE_AUTO_PICKUP,
                TOGGLE_GLOBAL_AUTO_PICKUP, TOGGLE_AUTO_FEEDING, TOGGLE_AUTO_SMELTING, TOGGLE_TRANSFER_LOCK, TOGGLE_TRANSFER_DIRECTION,
                NULL_SHORTCUT_SWAP, NULL_SHORTCUT_MERGE, NULL_SHORTCUT_CLEAR, NULL_SHORTCUT_SELECT, NULL_SHORTCUT_CYCLE}) {
            ClientRegistry.registerKeyBinding(key);
        }
    }

    private static KeyBinding bound(String description, int key) {
        return new KeyBinding(description, KeyConflictContext.GUI, InputMappings.Type.KEYSYM, key, CATEGORY);
    }

    private static KeyBinding unbound(String description) {
        return new KeyBinding(description, InputMappings.Type.KEYSYM, InputMappings.UNKNOWN.getValue(), CATEGORY);
    }
}

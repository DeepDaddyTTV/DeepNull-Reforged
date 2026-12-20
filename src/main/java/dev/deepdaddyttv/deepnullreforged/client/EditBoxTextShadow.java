package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.gui.components.EditBox;

/**
 * Text shadow switch for edit boxes. Minecraft 1.21.1 always draws edit box text with a shadow; later versions have
 * EditBox#setTextShadow. Black text on the light Vanilla theme needs the shadow off. A client mixin adds the switch.
 */
public interface EditBoxTextShadow {
    void deepnull$setTextShadow(boolean shadow);

    static void set(EditBox box, boolean shadow) {
        ((EditBoxTextShadow) box).deepnull$setTextShadow(shadow);
    }
}

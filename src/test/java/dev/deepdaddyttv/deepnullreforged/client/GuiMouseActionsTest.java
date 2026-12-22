package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiMouseActionsTest {
    /** Mouse-button key bindings show as conflicts with attack, use and pick block in the Controls menu. */
    @Test
    void noKeyBindingDefaultsToAMouseButton() throws IllegalAccessException {
        int checked = 0;
        for (Field field : ClientModEvents.class.getDeclaredFields()) {
            if (field.getType() == KeyMapping.class) {
                KeyMapping mapping = (KeyMapping) field.get(null);
                assertNotEquals(InputConstants.Type.MOUSE, mapping.getDefaultKey().getType(),
                        mapping.getName() + " must not be a mouse key binding");
                checked++;
            }
        }
        assertTrue(checked > 0, "The key bindings were found");
    }

    @Test
    void screensUseTheLeftRightAndMiddleButtons() {
        assertTrue(ClientModEvents.isPrimaryGuiButton(0));
        assertTrue(ClientModEvents.isSecondaryGuiButton(1));
        assertTrue(ClientModEvents.isTertiaryGuiButton(2));
        assertFalse(ClientModEvents.isPrimaryGuiButton(1));
        assertFalse(ClientModEvents.isSecondaryGuiButton(2));
        assertFalse(ClientModEvents.isTertiaryGuiButton(0));
    }
}

package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ControlsMenuTest {
    @Test
    void noControlsMenuEntryDefaultsToAMouseButton() throws IllegalAccessException {
        int checked = 0;
        for (Field field : ClientModEvents.class.getDeclaredFields()) {
            if (field.getType() == KeyMapping.class) {
                KeyMapping mapping = (KeyMapping) field.get(null);
                assertNotEquals(InputConstants.Type.MOUSE, mapping.getDefaultKey().getType(),
                        mapping.getName() + " would conflict with attack, use or pick block in the Controls menu");
                checked++;
            }
        }
        assertTrue(checked > 0, "The key bindings must be found");
    }

    @Test
    void nullScreensUseTheFixedMouseButtons() {
        for (int button = GLFW.GLFW_MOUSE_BUTTON_1; button <= GLFW.GLFW_MOUSE_BUTTON_LAST; button++) {
            assertEquals(button == GLFW.GLFW_MOUSE_BUTTON_LEFT, ClientModEvents.isPrimaryGuiButton(button));
            assertEquals(button == GLFW.GLFW_MOUSE_BUTTON_RIGHT, ClientModEvents.isSecondaryGuiButton(button));
            assertEquals(button == GLFW.GLFW_MOUSE_BUTTON_MIDDLE, ClientModEvents.isTertiaryGuiButton(button));
        }
    }
}

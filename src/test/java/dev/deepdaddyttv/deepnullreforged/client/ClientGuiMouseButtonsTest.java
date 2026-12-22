package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientGuiMouseButtonsTest {
    /** The Controls menu marks any two bindings on the same button as a conflict, so ours must not use the mouse. */
    @Test
    void noKeyBindingUsesAMouseButton() throws IllegalAccessException {
        for (Field field : ClientModEvents.class.getFields()) {
            if (field.get(null) instanceof KeyMapping mapping) {
                assertNotEquals(InputConstants.Type.MOUSE, mapping.getDefaultKey().getType(), field.getName());
            }
        }
    }

    @Test
    void nullScreenKeepsItsMouseButtons() {
        assertTrue(ClientModEvents.isPrimaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertTrue(ClientModEvents.isSecondaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        assertTrue(ClientModEvents.isTertiaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_MIDDLE));
        assertFalse(ClientModEvents.isPrimaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        assertFalse(ClientModEvents.isSecondaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_MIDDLE));
        assertFalse(ClientModEvents.isTertiaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_LEFT));
    }
}

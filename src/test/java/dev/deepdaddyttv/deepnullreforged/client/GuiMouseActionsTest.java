package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GuiMouseActionsTest {
    @Test
    void noMouseButtonIsAKeyMapping() throws IllegalAccessException {
        // A mouse key mapping shows in the Controls menu as a conflict with Attack, Use Item or Pick Block.
        List<String> mouseMappings = new ArrayList<>();
        for (Field field : ClientModEvents.class.getDeclaredFields()) {
            if (field.getType() == KeyMapping.class
                    && ((KeyMapping) field.get(null)).getDefaultKey().getType() == InputConstants.Type.MOUSE) {
                mouseMappings.add(field.getName());
            }
        }
        assertEquals(List.of(), mouseMappings);
    }

    @Test
    void screensUseTheNormalMouseButtons() {
        assertTrue(ClientModEvents.isPrimaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_LEFT));
        assertTrue(ClientModEvents.isSecondaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        assertTrue(ClientModEvents.isTertiaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_MIDDLE));
        assertFalse(ClientModEvents.isPrimaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_RIGHT));
        assertFalse(ClientModEvents.isTertiaryGuiButton(GLFW.GLFW_MOUSE_BUTTON_LEFT));
    }
}

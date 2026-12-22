package dev.deepdaddyttv.deepnullreforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClientGuiMouseActionTest {
    /** Vanilla attack, use and pick block sit on mouse 1-3; a mapping of ours there shows as a conflict in Key Binds. */
    @Test
    void noKeyMappingSitsOnAMouseButton() throws IllegalAccessException {
        List<String> onMouse = new ArrayList<>();
        int mappings = 0;
        for (Field field : ClientModEvents.class.getDeclaredFields()) {
            if (field.getType() == KeyMapping.class) {
                field.setAccessible(true);
                KeyMapping mapping = (KeyMapping) field.get(null);
                mappings++;
                if (mapping.getDefaultKey().getType() == InputConstants.Type.MOUSE) {
                    onMouse.add(mapping.getName());
                }
            }
        }
        assertTrue(mappings > 0, "The key mappings are found");
        assertEquals(List.of(), onMouse, "Key mappings on mouse buttons");
    }

    @Test
    void nullScreensStillReadTheThreeMouseButtons() {
        assertTrue(ClientModEvents.isPrimaryGuiButton(InputConstants.MOUSE_BUTTON_LEFT));
        assertTrue(ClientModEvents.isSecondaryGuiButton(InputConstants.MOUSE_BUTTON_RIGHT));
        assertTrue(ClientModEvents.isTertiaryGuiButton(InputConstants.MOUSE_BUTTON_MIDDLE));
        assertFalse(ClientModEvents.isPrimaryGuiButton(InputConstants.MOUSE_BUTTON_RIGHT));
        assertFalse(ClientModEvents.isSecondaryGuiButton(InputConstants.MOUSE_BUTTON_MIDDLE));
        assertFalse(ClientModEvents.isTertiaryGuiButton(InputConstants.MOUSE_BUTTON_LEFT));
    }
}

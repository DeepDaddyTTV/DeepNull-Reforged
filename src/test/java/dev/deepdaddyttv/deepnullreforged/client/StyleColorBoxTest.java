package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.testutil.MinecraftBootstrap;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Typing in a colour box of the Workbench's Style tab. */
class StyleColorBoxTest {
    @BeforeAll
    static void bootstrapMinecraft() {
        MinecraftBootstrap.ensureBootstrapped();
    }

    private static EditBox box(String value, int cursor) {
        Font font = new Font(null) {
            @Override
            public String plainSubstrByWidth(String text, int width) {
                return text;
            }

            @Override
            public String plainSubstrByWidth(String text, int width, boolean tail) {
                return text;
            }

            @Override
            public int width(String text) {
                return text.length();
            }
        };
        EditBox box = new EditBox(font, 0, 0, 60, 12, Component.empty());
        box.setMaxLength(7);
        box.setResponder(text -> NullWorkbenchScreen.sanitizeHexBox(box, text));
        box.setValue(value);
        box.setCursorPosition(cursor);
        box.setHighlightPos(cursor);
        return box;
    }

    private static void check(EditBox box, String value, int cursor) {
        assertEquals(value, box.getValue());
        assertEquals(cursor, box.getCursorPosition());
        assertEquals("", box.getHighlighted());
    }

    @Test
    void lowercaseLettersKeepTheCursorInPlace() {
        EditBox box = box("#1234", 3);
        box.insertText("a");
        check(box, "#12A34", 4);
        box.insertText("b");
        check(box, "#12AB34", 5);
    }

    @Test
    void charactersThatAreDroppedDontMoveTheCursor() {
        EditBox box = box("#1234", 3);
        box.insertText("z");
        check(box, "#1234", 3);
        box.insertText("xf");
        check(box, "#12F34", 4);
    }

    @Test
    void newValuesPutTheCursorAtTheEnd() {
        EditBox box = box("#1234", 3);
        box.setValue("#aabbcc");
        check(box, "#AABBCC", 7);
    }
}

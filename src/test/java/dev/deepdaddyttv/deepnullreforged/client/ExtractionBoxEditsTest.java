package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtractionBoxEditsTest {
    @Test
    void aClickThatRepeatsTheShownCapacityIsNotAnEdit() {
        var edits = new ExtractionBoxEdits();
        // Do not extract on a 1152-item slot shows its capacity in the box.
        edits.shown("1152");
        assertFalse(edits.accept("1152"), "a cursor move repeating the shown value must not save a typed amount");
        assertTrue(edits.accept("115"), "deleting a digit is a real edit");
        assertTrue(edits.accept("1152"), "typing the capacity back in is a real edit");
        assertFalse(edits.accept("1152"));
    }

    @Test
    void valuesTheScreenSetsAreNotEdits() {
        var edits = new ExtractionBoxEdits();
        edits.shown("64");
        assertFalse(edits.accept("64"));
        edits.shown("0");
        assertFalse(edits.accept("0"));
        assertTrue(edits.accept("32"));
    }

    @Test
    void clearingTheFieldAndTypingTheSameValueIsAnEdit() {
        var edits = new ExtractionBoxEdits();
        edits.shown("1152");
        assertTrue(edits.accept(""), "clearing the field is an edit");
        assertTrue(edits.accept("1152"), "typing the capacity back in after clearing counts");
    }
}

package dev.deepdaddyttv.deepnullreforged.item;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpgradeTooltipWrapTest {
    @Test
    void longDescriptionsBreakBetweenWordsWithinTheWidth() {
        String text = "Links this Null to a shared Ender channel. Every Null holding a card on the same channel sees the same storage, across dimensions.";
        List<String> lines = DeepNullUpgradeItem.wrapWords(text, DeepNullUpgradeItem.TOOLTIP_WRAP);
        assertTrue(lines.size() > 1);
        for (String line : lines) {
            assertTrue(line.length() <= DeepNullUpgradeItem.TOOLTIP_WRAP, line);
        }
        assertEquals(text, String.join(" ", lines));
    }

    @Test
    void shortTextAndOverlongWordsStayWhole() {
        assertEquals(List.of("Short"), DeepNullUpgradeItem.wrapWords("Short", 40));
        assertEquals(List.of(""), DeepNullUpgradeItem.wrapWords("", 40));
        String word = "x".repeat(50);
        assertEquals(List.of("a", word, "b"), DeepNullUpgradeItem.wrapWords("a " + word + " b", 40));
    }
}

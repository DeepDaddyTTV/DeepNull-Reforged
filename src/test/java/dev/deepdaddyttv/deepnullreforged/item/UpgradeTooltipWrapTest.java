package dev.deepdaddyttv.deepnullreforged.item;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UpgradeTooltipWrapTest {
    @Test
    void longDescriptionsBreakBetweenWordsWithinTheWidth() {
        String text = "Links this Null to a shared Ender channel. Every Null holding a card on the same channel sees the same storage, across dimensions.";
        List<String> lines = TooltipWrap.wrapWords(text, TooltipWrap.WIDTH);
        assertTrue(lines.size() > 1);
        for (String line : lines) {
            assertTrue(line.length() <= TooltipWrap.WIDTH, line);
        }
        assertEquals(text, String.join(" ", lines));
    }

    @Test
    void shortTextAndOverlongWordsStayWhole() {
        assertEquals(List.of("Short"), TooltipWrap.wrapWords("Short", 40));
        assertEquals(List.of(""), TooltipWrap.wrapWords("", 40));
        String word = "x".repeat(50);
        assertEquals(List.of("a", word, "b"), TooltipWrap.wrapWords("a " + word + " b", 40));
    }
}

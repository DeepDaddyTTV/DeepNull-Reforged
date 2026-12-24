package dev.deepdaddyttv.deepnullreforged.item;

import java.util.ArrayList;
import java.util.List;

/** Breaks tooltip text between words. Kept free of game classes so it can be unit tested. */
public final class TooltipWrap {
    /** Longest tooltip line, in characters, before it wraps. Unwrapped descriptions ran off narrow screens. */
    public static final int WIDTH = 40;

    private TooltipWrap() {
    }

    public static List<String> wrapWords(String text, int width) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.isEmpty()) {
                continue;
            }
            if (line.length() > 0 && line.length() + 1 + word.length() > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(word);
        }
        if (line.length() > 0 || lines.isEmpty()) {
            lines.add(line.toString());
        }
        return lines;
    }
}

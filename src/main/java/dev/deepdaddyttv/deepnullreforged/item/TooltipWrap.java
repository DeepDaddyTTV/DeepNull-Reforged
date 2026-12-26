package dev.deepdaddyttv.deepnullreforged.item;

import java.util.ArrayList;
import java.util.List;

/** Breaks tooltip text between words. Kept free of game classes so it can be unit tested. */
public final class TooltipWrap {
    /** Longest tooltip line, in characters. Minecraft 26.4 wraps slot tooltips at 170 pixels itself; longer lines broke twice. */
    public static final int WIDTH = 28;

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

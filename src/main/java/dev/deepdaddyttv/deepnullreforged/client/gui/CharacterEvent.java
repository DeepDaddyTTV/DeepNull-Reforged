package dev.deepdaddyttv.deepnullreforged.client.gui;

/** A typed character, as the newer screen calls pass it. */
public record CharacterEvent(int codepoint, int modifiers) {
    public CharacterEvent(char codePoint, int modifiers) {
        this((int) codePoint, modifiers);
    }

    public String codepointAsString() {
        return Character.toString(codepoint);
    }
}

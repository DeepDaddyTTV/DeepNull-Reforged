package dev.deepdaddyttv.deepnullreforged.client.input;

/** A typed character, so screen code can share one shape across game versions. */
public record CharacterEvent(char codepoint, int modifiers) {
}

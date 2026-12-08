package dev.deepdaddyttv.deepnullreforged.client.input;

/** A mouse button press or release in GUI coordinates, so screen code can share one shape across game versions. */
public record MouseButtonEvent(double x, double y, int button) {
}

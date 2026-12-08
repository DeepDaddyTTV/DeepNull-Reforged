package dev.deepdaddyttv.deepnullreforged.client;

import net.minecraft.client.renderer.Rect2i;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class TankHitboxes {
    private final List<Rect2i> windows;
    private final Map<Integer, Rect2i> bySlotOrigin = new HashMap<>();

    TankHitboxes(List<Rect2i> windows) {
        this.windows = windows;
    }

    void bind(int slot, int x, int y) {
        bySlotOrigin.put(key(x, y), windows.get(slot));
    }

    @Nullable Rect2i forSlot(int x, int y) {
        return bySlotOrigin.get(key(x, y));
    }

    int indexAt(double x, double y) {
        for (int i = 0; i < windows.size(); i++) {
            if (contains(windows.get(i), x, y)) return i;
        }
        return -1;
    }

    static boolean contains(Rect2i tank, double x, double y) {
        return x >= tank.getX() && x < tank.getX() + tank.getWidth()
                && y >= tank.getY() && y < tank.getY() + tank.getHeight();
    }

    private static int key(int x, int y) {
        return (y << 16) | (x & 0xFFFF);
    }
}

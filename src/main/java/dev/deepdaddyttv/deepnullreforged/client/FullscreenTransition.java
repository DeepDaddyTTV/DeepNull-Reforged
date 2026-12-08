package dev.deepdaddyttv.deepnullreforged.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.Platform;

final class FullscreenTransition {
    private static int previousWidth, previousHeight, ticks;
    private static boolean fullscreen;

    private FullscreenTransition() {}

    static void tick(Minecraft client) {
        if (Platform.get() != Platform.WINDOWS) return;
        var window = client.getWindow();
        if (!window.isFullscreen()) {
            fullscreen = false;
            var target = client.getMainRenderTarget();
            previousWidth = target.width == window.getWidth() ? target.width : 0;
            previousHeight = target.height == window.getHeight() ? target.height : 0;
            return;
        }
        if (!fullscreen) {
            fullscreen = true;
            ticks = 0;
        }
        // Let the native mode switch, resize callback and first rendered frames complete.
        if (ticks >= 40 || ++ticks % 10 != 0 || previousWidth <= 0 || previousHeight <= 0 || window.isMinimized()) return;
        long handle = window.handle();
        if (GLFW.glfwGetWindowMonitor(handle) == 0L) return;
        int[] width = {0}, height = {0};
        GLFW.glfwGetFramebufferSize(handle, width, height);
        var target = client.getMainRenderTarget();
        if (ticks == 10) {
            DeepNullReforged.LOGGER.info("Fullscreen transition: windowed {}x{}, native {}x{}, Minecraft {}x{}, target {}x{}",
                    previousWidth, previousHeight, width[0], height[0], window.getWidth(), window.getHeight(), target.width, target.height);
        }
        if (!stale(previousWidth, previousHeight, width[0], height[0], window.getWidth(), window.getHeight(), target.width, target.height)) return;
        ticks = 40;
        window.setWidth(width[0]);
        window.setHeight(height[0]);
        ((dev.deepdaddyttv.deepnullreforged.fabric.mixin.client.WindowAccessor) (Object) window).deepnullreforged$setResized(true); // Recreate render targets on the normal render pass, not inside this tick.
        client.resizeGui();
        DeepNullReforged.LOGGER.info("Recovered stale windowed framebuffer after fullscreen switch: {}x{}", width[0], height[0]);
    }

    static boolean stale(int oldW, int oldH, int nativeW, int nativeH, int cachedW, int cachedH, int targetW, int targetH) {
        if (oldW <= 0 || oldH <= 0 || nativeW <= 0 || nativeH <= 0 || (oldW == nativeW && oldH == nativeH)) return false;
        boolean oldCache = cachedW == oldW && cachedH == oldH;
        boolean oldTarget = targetW == oldW && targetH == oldH;
        boolean nativeCache = cachedW == nativeW && cachedH == nativeH;
        boolean nativeTarget = targetW == nativeW && targetH == nativeH;
        return (oldCache && (oldTarget || nativeTarget)) || (nativeCache && oldTarget);
    }
}

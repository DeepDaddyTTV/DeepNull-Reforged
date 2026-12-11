package dev.deepdaddyttv.deepnullreforged.fabric.client;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import dev.deepdaddyttv.deepnullreforged.fabric.DeepNullCiSmoke;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.NoticeWithLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;

public final class DeepNullCiSmokeClient {
    private static final String CLIENT_ENV = "DEEPNULL_CI_SMOKE_CLIENT";
    private static boolean stopRequested;
    private static String lastScreenName = "<none>";

    private DeepNullCiSmokeClient() {
    }

    public static void initialize() {
        stopRequested = false;
        lastScreenName = "<none>";
    }

    public static void onScreenSet(Minecraft minecraft, Screen screen) {
        if (!DeepNullCiSmoke.enabled(CLIENT_ENV) || stopRequested) {
            return;
        }

        String screenName = screen == null ? "<none>" : screen.getClass().getName();
        if (!screenName.equals(lastScreenName)) {
            lastScreenName = screenName;
            DeepNullReforged.LOGGER.info("DeepNull Fabric CI smoke: current screen {}", screenName);
        }

        if (isSmokeSuccessScreen(screen)) {
            auditInput(minecraft);
            // Load every mixin target now, so a client mixin that names a missing method fails here
            // instead of the first time a player opens a container.
            org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
            stopRequested = true;
            DeepNullReforged.LOGGER.info("DeepNull Fabric CI smoke: client reached menu screen {}, shutting down", screenName);
            minecraft.stop();
        }
    }

    /** #23: none of our key mappings may sit on mouse 1-3, and screens must still read those buttons. */
    private static void auditInput(Minecraft minecraft) {
        for (net.minecraft.client.KeyMapping mapping : minecraft.options.keyMappings) {
            if (DeepNullReforged.MODID.equals(mapping.getCategory().id().getNamespace())
                    && mapping.saveString().startsWith("key.mouse.")) {
                throw new IllegalStateException("DeepNull key mapping " + mapping.getName() + " is bound to a mouse button");
            }
        }
        if (!dev.deepdaddyttv.deepnullreforged.client.ClientModEvents.isPrimaryGuiButton(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT)
                || !dev.deepdaddyttv.deepnullreforged.client.ClientModEvents.isSecondaryGuiButton(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT)
                || !dev.deepdaddyttv.deepnullreforged.client.ClientModEvents.isTertiaryGuiButton(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_MIDDLE)) {
            throw new IllegalStateException("GUI mouse actions no longer match screen buttons");
        }
    }

    private static boolean isSmokeSuccessScreen(Screen screen) {
        return screen instanceof TitleScreen
                || screen instanceof AccessibilityOnboardingScreen
                || screen instanceof NoticeWithLinkScreen;
    }
}

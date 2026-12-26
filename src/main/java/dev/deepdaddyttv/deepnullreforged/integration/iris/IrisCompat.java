package dev.deepdaddyttv.deepnullreforged.integration.iris;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;

/** Asks Iris about shader packs. Reflection keeps Iris optional: without it, no shader pack is ever on. */
public final class IrisCompat {
    private static final BooleanSupplier SHADER_PACK_IN_USE = findShaderPackCheck();

    private IrisCompat() {
    }

    /** Whether Iris is drawing the world with a shader pack right now. Players can switch packs at any time. */
    public static boolean isShaderPackInUse() {
        return SHADER_PACK_IN_USE.getAsBoolean();
    }

    private static BooleanSupplier findShaderPackCheck() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return () -> false;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            Method check = apiClass.getMethod("isShaderPackInUse");
            return () -> {
                try {
                    return (boolean) check.invoke(api);
                } catch (ReflectiveOperationException | RuntimeException e) {
                    return true;
                }
            };
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            DeepNullReforged.LOGGER.warn("Could not ask Iris whether a shader pack is on; assuming one is", e);
            return () -> true;
        }
    }
}

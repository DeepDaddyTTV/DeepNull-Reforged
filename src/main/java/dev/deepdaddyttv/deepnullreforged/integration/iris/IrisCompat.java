package dev.deepdaddyttv.deepnullreforged.integration.iris;

import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Method;
import java.util.function.BooleanSupplier;

/**
 * Tells Iris which shader-pack program draws our own render pipelines. Iris only knows vanilla's pipelines; a pipeline
 * it doesn't know is drawn with the vanilla shader into the shader pack's buffers, where packs like Complementary
 * paint over it, so it never shows. Reflection keeps Iris optional: nothing happens when it isn't installed.
 */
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

    /** Draw {@code pipeline} with the shader pack's program named {@code program} (an IrisProgram constant, e.g. LINES). */
    public static void assignPipeline(Object pipeline, String program) {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<?> programClass = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object irisProgram = Enum.valueOf((Class<? extends Enum>) programClass.asSubclass(Enum.class), program);
            for (Method method : apiClass.getMethods()) {
                // Matched by name: the pipeline class moved between Minecraft versions.
                if (method.getName().equals("assignPipeline") && method.getParameterCount() == 2
                        && method.getParameterTypes()[0].isInstance(pipeline) && method.getParameterTypes()[1] == programClass) {
                    method.invoke(api, pipeline, irisProgram);
                    return;
                }
            }
            DeepNullReforged.LOGGER.warn("Iris has no assignPipeline for {}; the highlight may not draw with shaders on", pipeline);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            DeepNullReforged.LOGGER.warn("Could not register {} with Iris; it may not draw with shaders on", pipeline, e);
        }
    }
}

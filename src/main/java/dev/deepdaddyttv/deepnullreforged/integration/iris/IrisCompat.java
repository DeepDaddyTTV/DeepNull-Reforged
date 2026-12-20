package dev.deepdaddyttv.deepnullreforged.integration.iris;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.deepdaddyttv.deepnullreforged.DeepNullReforged;
import net.neoforged.fml.ModList;

/**
 * Tells Iris which shader-pack program draws our own render pipelines. Iris only knows vanilla's pipelines; a pipeline
 * it doesn't know is drawn with the vanilla shader into the shader pack's buffers, where packs like Complementary
 * paint over it, so it never shows. Reflection keeps Iris optional: nothing happens when it isn't installed.
 */
public final class IrisCompat {
    private IrisCompat() {
    }

    /** Draw {@code pipeline} with the shader pack's program named {@code program} (an IrisProgram constant, e.g. LINES). */
    public static void assignPipeline(RenderPipeline pipeline, String program) {
        if (!ModList.get().isLoaded("iris")) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Class<?> programClass = Class.forName("net.irisshaders.iris.api.v0.IrisProgram");
            Object api = apiClass.getMethod("getInstance").invoke(null);
            @SuppressWarnings({"unchecked", "rawtypes"})
            Object irisProgram = Enum.valueOf((Class<? extends Enum>) programClass.asSubclass(Enum.class), program);
            apiClass.getMethod("assignPipeline", RenderPipeline.class, programClass).invoke(api, pipeline, irisProgram);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            DeepNullReforged.LOGGER.warn("Could not register {} with Iris; it may not draw with shaders on", pipeline.getLocation(), e);
        }
    }
}

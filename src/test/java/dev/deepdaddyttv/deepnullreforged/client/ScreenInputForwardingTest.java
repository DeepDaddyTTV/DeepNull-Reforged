package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ShimContainerScreen turns the vanilla key and character callbacks into final methods that forward to the event
 * versions. An event version that calls the vanilla overload again (super.keyPressed(key, scancode, modifiers))
 * loops until the game crashes with a StackOverflowError on the first key press, so none may.
 */
class ScreenInputForwardingTest {
    private static final List<String> SCREENS = List.of(
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullScreen",
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullFluidScreen",
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullUpgradeScreen",
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullFilterScreen",
            "dev/deepdaddyttv/deepnullreforged/client/NullWorkbenchScreen",
            "dev/deepdaddyttv/deepnullreforged/client/NullControllerScreen");

    // The vanilla overloads ShimContainerScreen makes final.
    private static final Map<String, String> FORWARDED = Map.of(
            "keyPressed", "(III)Z",
            "keyReleased", "(III)Z",
            "charTyped", "(CI)Z");

    @Test
    void eventHandlersNeverCallTheForwardingOverloads() throws Exception {
        List<String> loops = new ArrayList<>();
        for (String screen : SCREENS) {
            try (InputStream in = getClass().getClassLoader().getResourceAsStream(screen + ".class")) {
                assertNotNull(in, "Missing class " + screen);
                new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                    @Override
                    public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                        if (!FORWARDED.containsKey(name) || FORWARDED.get(name).equals(descriptor)) {
                            return null;
                        }
                        return new MethodVisitor(Opcodes.ASM9) {
                            @Override
                            public void visitMethodInsn(int opcode, String owner, String called, String calledDescriptor, boolean isInterface) {
                                // A super call, or a call on this screen or another of ours, reaches the final forwarder.
                                boolean onScreen = opcode == Opcodes.INVOKESPECIAL || SCREENS.contains(owner)
                                        || owner.equals("dev/deepdaddyttv/deepnullreforged/client/gui/ShimContainerScreen");
                                if (onScreen && called.equals(name) && FORWARDED.get(name).equals(calledDescriptor)) {
                                    loops.add(screen + "." + name + descriptor + " calls " + owner + "." + called + calledDescriptor);
                                }
                            }
                        };
                    }
                }, 0);
            }
        }
        assertTrue(loops.isEmpty(), "Event handlers call back into the forwarding overloads: " + loops);
    }
}

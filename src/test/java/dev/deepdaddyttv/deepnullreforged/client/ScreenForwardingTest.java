package dev.deepdaddyttv.deepnullreforged.client;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ShimContainerScreen turns the vanilla drawing, mouse, key and character callbacks into final methods that forward to
 * the hooks our screens override. A screen that calls one of those final methods again, such as super.render from
 * extractRenderState or super.keyPressed(key, scancode, modifiers), loops until the game crashes with a
 * StackOverflowError, so none may.
 */
class ScreenForwardingTest {
    private static final String SHIM = "dev/deepdaddyttv/deepnullreforged/client/gui/ShimContainerScreen";
    private static final List<String> SCREENS = List.of(
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullScreen",
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullFluidScreen",
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullUpgradeScreen",
            "dev/deepdaddyttv/deepnullreforged/client/DeepNullFilterScreen",
            "dev/deepdaddyttv/deepnullreforged/client/NullWorkbenchScreen",
            "dev/deepdaddyttv/deepnullreforged/client/NullControllerScreen");

    @Test
    void screensNeverCallTheFinalForwarders() throws Exception {
        Set<String> forwarders = new HashSet<>();
        read(SHIM, new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                if ((access & Opcodes.ACC_FINAL) != 0) {
                    forwarders.add(name + descriptor);
                }
                return null;
            }
        });
        assertFalse(forwarders.isEmpty(), "ShimContainerScreen has no final methods to check");

        List<String> loops = new ArrayList<>();
        for (String screen : SCREENS) {
            read(screen, new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitMethodInsn(int opcode, String owner, String called, String calledDescriptor, boolean isInterface) {
                            // A super call, or a call on this screen or another of ours, reaches the final forwarder.
                            boolean onScreen = SCREENS.contains(owner) || owner.equals(SHIM);
                            if (onScreen && forwarders.contains(called + calledDescriptor)) {
                                loops.add(screen + "." + name + descriptor + " calls " + owner + "." + called + calledDescriptor);
                            }
                        }
                    };
                }
            });
        }
        assertTrue(loops.isEmpty(), "Screens call back into the forwarding methods: " + loops);
    }

    private static void read(String name, ClassVisitor visitor) throws Exception {
        try (InputStream in = ScreenForwardingTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            assertNotNull(in, "Missing class " + name);
            new ClassReader(in).accept(visitor, 0);
        }
    }
}

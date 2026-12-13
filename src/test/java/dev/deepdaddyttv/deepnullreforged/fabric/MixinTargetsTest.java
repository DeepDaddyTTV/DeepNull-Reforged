package dev.deepdaddyttv.deepnullreforged.fabric;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks every common and client mixin against the Minecraft classes it targets. The GameTest server only applies
 * common mixins, so a client mixin naming a method that does not exist would otherwise only show up as a client
 * crash at startup.
 */
class MixinTargetsTest {
    private static final String CONFIG = "deepnullreforged.fabric.mixins.json";

    @Test
    void everyInjectorTargetsAnExistingMethod() throws Exception {
        JsonObject config;
        try (InputStream in = MixinTargetsTest.class.getClassLoader().getResourceAsStream(CONFIG)) {
            assertNotNull(in, CONFIG + " should be on the test classpath");
            config = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        String mixinPackage = config.get("package").getAsString();
        List<String> mixins = new ArrayList<>();
        for (String side : new String[] {"mixins", "client", "server"}) {
            JsonArray entries = config.getAsJsonArray(side);
            if (entries != null) {
                for (JsonElement entry : entries) {
                    mixins.add(mixinPackage + "." + entry.getAsString());
                }
            }
        }
        assertTrue(mixins.size() > 0, "Mixin config lists no mixins");

        List<String> problems = new ArrayList<>();
        ClassLoader loader = MixinTargetsTest.class.getClassLoader();
        for (String mixinName : mixins) {
            Class<?> mixin = Class.forName(mixinName, false, loader);
            List<Class<?>> targets = new ArrayList<>();
            boolean pseudo = isPseudo(mixinName, loader);
            boolean optionalTargetMissing = false;
            for (String target : mixinTargets(mixinName, loader)) {
                try {
                    targets.add(Class.forName(target, false, loader));
                } catch (ClassNotFoundException missing) {
                    // A @Pseudo mixin targets another mod that isn't on the test classpath; its INVOKE targets in
                    // Minecraft are still checked below.
                    if (!pseudo) {
                        throw missing;
                    }
                    optionalTargetMissing = true;
                }
            }
            if (targets.isEmpty() && !optionalTargetMissing) {
                problems.add(mixinName + " has no @Mixin target");
                continue;
            }
            for (Method handler : mixin.getDeclaredMethods()) {
                Inject inject = handler.getAnnotation(Inject.class);
                Redirect redirect = handler.getAnnotation(Redirect.class);
                if (inject == null && redirect == null) {
                    continue;
                }
                String[] methods = inject != null ? inject.method() : redirect.method();
                At[] ats = inject != null ? inject.at() : new At[] {redirect.at()};
                for (Class<?> target : targets) {
                    for (String selector : methods) {
                        List<Method> candidates = matching(target, selector);
                        if (candidates.isEmpty()) {
                            problems.add(mixinName + "." + handler.getName() + ": no method '" + selector + "' in " + target.getName());
                            continue;
                        }
                        if (inject != null && candidates.stream().noneMatch(candidate -> injectSignatureFits(handler, candidate))) {
                            problems.add(mixinName + "." + handler.getName() + ": parameters do not match '" + selector + "' in " + target.getName());
                        }
                    }
                }
                for (At at : ats) {
                    if ("INVOKE".equals(at.value()) && !invokeTargetExists(at.target(), loader)) {
                        problems.add(mixinName + "." + handler.getName() + ": INVOKE target not found: " + at.target());
                    }
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    /** @Pseudo is kept only in the class file too. */
    private static boolean isPseudo(String mixinName, ClassLoader loader) throws Exception {
        boolean[] pseudo = {false};
        try (InputStream in = loader.getResourceAsStream(mixinName.replace('.', '/') + ".class")) {
            assertNotNull(in, "Class file for " + mixinName);
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (Type.getDescriptor(org.spongepowered.asm.mixin.Pseudo.class).equals(descriptor)) {
                        pseudo[0] = true;
                    }
                    return null;
                }
            }, ClassReader.SKIP_CODE);
        }
        return pseudo[0];
    }

    /** @Mixin is kept only in the class file, so read it with ASM. */
    private static List<String> mixinTargets(String mixinName, ClassLoader loader) throws Exception {
        List<String> targets = new ArrayList<>();
        try (InputStream in = loader.getResourceAsStream(mixinName.replace('.', '/') + ".class")) {
            assertNotNull(in, "Class file for " + mixinName);
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                    if (!Type.getDescriptor(Mixin.class).equals(descriptor)) {
                        return null;
                    }
                    return new AnnotationVisitor(Opcodes.ASM9) {
                        @Override
                        public AnnotationVisitor visitArray(String name) {
                            return new AnnotationVisitor(Opcodes.ASM9) {
                                @Override
                                public void visit(String unused, Object value) {
                                    if (value instanceof Type type) {
                                        targets.add(type.getClassName());
                                    } else if (value instanceof String target) {
                                        targets.add(target.replace('/', '.'));
                                    }
                                }
                            };
                        }
                    };
                }
            }, ClassReader.SKIP_CODE);
        }
        return targets;
    }

    private static List<Method> matching(Class<?> owner, String selector) {
        int paren = selector.indexOf('(');
        String name = paren < 0 ? selector : selector.substring(0, paren);
        String descriptor = paren < 0 ? null : selector.substring(paren);
        List<Method> found = new ArrayList<>();
        for (Method method : owner.getDeclaredMethods()) {
            if (method.getName().equals(name) && (descriptor == null || descriptor.equals(descriptorOf(method)))) {
                found.add(method);
            }
        }
        return found;
    }

    private static boolean injectSignatureFits(Method handler, Method target) {
        Class<?>[] params = handler.getParameterTypes();
        if (params.length == 0) {
            return false;
        }
        Class<?> callback = params[params.length - 1];
        boolean returnsValue = target.getReturnType() != void.class;
        if (returnsValue ? callback != CallbackInfoReturnable.class : callback != CallbackInfo.class) {
            return false;
        }
        Class<?>[] targetParams = target.getParameterTypes();
        int count = params.length - 1;
        if (count == 0) {
            return true;
        }
        // Handlers may also capture locals after the target's own parameters.
        return count >= targetParams.length && Arrays.equals(Arrays.copyOf(params, targetParams.length), targetParams);
    }

    private static boolean invokeTargetExists(String target, ClassLoader loader) {
        if (!target.startsWith("L") || !target.contains(";")) {
            return false;
        }
        String owner = target.substring(1, target.indexOf(';')).replace('/', '.');
        String selector = target.substring(target.indexOf(';') + 1);
        try {
            Class<?> ownerClass = Class.forName(owner, false, loader);
            for (Class<?> c = ownerClass; c != null; c = c.getSuperclass()) {
                if (!matching(c, selector).isEmpty()) {
                    return true;
                }
            }
            return false;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static String descriptorOf(Method method) {
        StringBuilder builder = new StringBuilder("(");
        for (Class<?> param : method.getParameterTypes()) {
            builder.append(descriptorOf(param));
        }
        return builder.append(')').append(descriptorOf(method.getReturnType())).toString();
    }

    private static String descriptorOf(Class<?> type) {
        if (type.isArray()) {
            return type.getName().replace('.', '/');
        }
        if (type.isPrimitive()) {
            if (type == void.class) return "V";
            if (type == boolean.class) return "Z";
            if (type == byte.class) return "B";
            if (type == char.class) return "C";
            if (type == short.class) return "S";
            if (type == int.class) return "I";
            if (type == long.class) return "J";
            if (type == float.class) return "F";
            return "D";
        }
        return "L" + type.getName().replace('.', '/') + ";";
    }
}

package com.canoestudio.retrofuturecore.util;

import com.canoestudio.retrofuturecore.asm.Asm;
import net.minecraft.launchwrapper.IClassTransformer;
import net.minecraft.launchwrapper.Launch;
import org.apache.logging.log4j.Level;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public final class PatchCheck {

    private static final java.util.Set<String> DONE = java.util.Collections.newSetFromMap(
            new java.util.concurrent.ConcurrentHashMap<String, Boolean>());

    private PatchCheck() {
    }

    public static void check() {
        RetroFutureCheck.run("skipped patches", () -> {
            for (Map.Entry<String, String[]> e : Asm.skippedPatches().entrySet()) {
                if (DONE.contains(e.getKey())) {
                    continue;
                }
                DONE.add(e.getKey());
                String[] skip = e.getValue();
                String c = skip[0];
                List<String> changed = changedBefore(c);
                String who = changed != null && !changed.isEmpty()
                        ? "Changed first by: " + String.join("; ", changed)
                        : "Other mods changing classes before RetroFutureCore: " + orNone(transformersBeforeCore());
                RetroFutureCheck.log(Level.WARN, "patch:" + e.getKey(), "patch " + e.getKey() + " skipped on " + c + " ("
                        + skip[1] + ": " + skip[2] + "). That feature keeps 1.12.2's behavior. " + who
                        + ". Mixin configs aimed at it: " + orNone(mixinConfigsFor(c)) + ". Send this line to the backports.");
            }
        });
    }

    public static void verifyPatchedClasses(String modId, org.apache.logging.log4j.Logger log,
                                            java.util.function.Function<Boolean, List<String>> targets,
                                            List<String> optional, String note) {
        if (!Boolean.getBoolean(modId + ".loadPatched")) {
            return;
        }
        boolean client = net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient();
        ClassLoader loader = PatchCheck.class.getClassLoader();
        int failed = 0;
        int loaded = 0;
        List<String> all = new ArrayList<String>(targets.apply(client));
        for (String target : optional) {
            // Ask for the bytes without loading: an absent mod is not a failure.
            if (loader.getResource(target.replace('.', '/') + ".class") != null) {
                all.add(target);
            }
        }
        for (String target : all) {
            try {
                Class.forName(target, true, loader);
                loaded++;
            } catch (Throwable t) {
                failed++;
                log.error("PATCHCHECK FAIL {}: {}", target, t.toString().split("\n")[0], t);
            }
        }
        if (failed == 0) {
            log.info("PATCHCHECK ok {} patched classes loaded and verified ({}{}).", loaded, client ? "client" : "server", note);
        }
    }

    public static void verifyPatchedClasses(String modId, org.apache.logging.log4j.Logger log,
                                            java.util.function.Function<Boolean, List<String>> targets) {
        verifyPatchedClasses(modId, log, targets, java.util.Collections.<String>emptyList(), "");
    }

    private static String orNone(List<String> list) {
        return list.isEmpty() ? "none" : String.join("; ", list);
    }

    static List<String> changedBefore(String className) {
        if (Launch.classLoader == null) {
            return null;
        }
        String internal = className.replace('.', '/');
        String untransformed;
        try {
            untransformed = net.minecraftforge.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper.INSTANCE
                    .unmap(internal).replace('/', '.');
        } catch (Throwable t) {
            untransformed = className;
        }
        byte[] bytes;
        try {
            bytes = Launch.classLoader.getClassBytes(untransformed);
        } catch (Throwable t) {
            return null;
        }
        if (bytes == null) {
            return null;
        }
        List<String> out = new ArrayList<String>();
        for (IClassTransformer t : Launch.classLoader.getTransformers()) {
            String name = transformerName(t);
            if (name.startsWith("com.canoestudio.retrofuturecore.asm.")) {
                break;
            }
            if (name.contains("spongepowered") || name.contains("mixin")) {
                continue;
            }
            try {
                byte[] next = t.transform(untransformed, className, bytes);
                if (next != null && next != bytes && !java.util.Arrays.equals(next, bytes) && !ModOwner.isPlatform(name)) {
                    out.add(ModOwner.ofClassName(name) + " (" + name + ")");
                }
                if (next != null) {
                    bytes = next;
                }
            } catch (Throwable ex) {
                // that transformer keeps its secrets: it is left out of the list, the rest still run
                RetroFutureCheck.failedOnce("patch:transform:" + name, "could not run " + name + " again on " + className
                        + " to see whether it changes it; it is left out of the skipped-patch report.", ex);
            }
        }
        return out;
    }

    static List<String> transformersBeforeCore() {
        Map<String, List<String>> byMod = new java.util.LinkedHashMap<String, List<String>>();
        if (Launch.classLoader == null) {
            return new ArrayList<String>();
        }
        for (IClassTransformer t : Launch.classLoader.getTransformers()) {
            String name = transformerName(t);
            if (name.startsWith("com.canoestudio.retrofuturecore.asm.")) {
                break;
            }
            if (ModOwner.isPlatform(name)) {
                continue;
            }
            byMod.computeIfAbsent(ModOwner.ofClassName(name), k -> new ArrayList<String>()).add(name);
        }
        List<String> out = new ArrayList<String>();
        for (Map.Entry<String, List<String>> e : byMod.entrySet()) {
            List<String> names = e.getValue();
            out.add(e.getKey() + " (" + (names.size() == 1 ? names.get(0) : names.size() + " transformers") + ")");
        }
        return out;
    }

    private static String transformerName(IClassTransformer t) {
        String name = t.getClass().getName();
        try {
            Method parent = findMethod(t.getClass(), "getParentClass");
            if (parent != null) {
                parent.setAccessible(true);
                return String.valueOf(parent.invoke(t));
            }
        } catch (Throwable ex) {
            // a wrapper that would not name its class: report the wrapper's own name
            RetroFutureCheck.failedOnce("patch:wrapper:" + name, "could not read which transformer " + name
                    + " wraps; the skipped-patch report names the wrapper instead.", ex);
        }
        return name.startsWith("$wrapper.") ? name.substring("$wrapper.".length()) : name;
    }

    private static Method findMethod(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Method m : k.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterTypes().length == 0) {
                    return m;
                }
            }
        }
        return null;
    }

    static List<String> mixinConfigsFor(String className) {
        List<String> out = new ArrayList<String>();
        try {
            Class<?> mixins;
            try {
                mixins = Class.forName("org.spongepowered.asm.mixin.Mixins", false, Launch.classLoader);
            } catch (ClassNotFoundException e) {
                return out; // no Mixin
            }
            Collection<?> configs = (Collection<?>) mixins.getMethod("getConfigs").invoke(null);
            for (Object config : configs) {
                Object info = config.getClass().getMethod("getConfig").invoke(config);
                Collection<?> targets = (Collection<?>) findMethod(info.getClass(), "getTargets").invoke(info);
                if (targets != null && (targets.contains(className) || targets.contains(className.replace('.', '/')))) {
                    String name = String.valueOf(config.getClass().getMethod("getName").invoke(config));
                    out.add(name + " (" + ModOwner.ofResource(name) + ")");
                }
            }
        } catch (Throwable ex) {
            // another version of Mixin's API: the configs found so far are reported
            RetroFutureCheck.failedOnce("patch:mixinConfigs", "could not list Mixin's configs for the skipped-patch"
                    + " report; mixin configs aimed at a skipped patch's class may be missing from it.", ex);
        }
        return out;
    }
}

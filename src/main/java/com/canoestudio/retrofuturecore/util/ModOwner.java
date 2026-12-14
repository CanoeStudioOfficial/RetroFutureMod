package com.canoestudio.retrofuturecore.util;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import javax.annotation.Nullable;
import java.io.File;
import java.net.URL;
import java.net.URLDecoder;
import java.security.CodeSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class ModOwner {

    private static final String[] PLATFORM = {
            "java.", "javax.", "sun.", "jdk.", "com.sun.", "net.minecraft.", "net.minecraftforge.", "cpw.mods.",
            "com.google.", "org.apache.", "io.netty.", "it.unimi.", "org.lwjgl.", "paulscode.", "com.mojang.",
            "org.objectweb.", "org.spongepowered.", "zone.rong.mixinbooter.", "LZMA.", "scala.", "kotlin.",
            "com.typesafe.", "oshi.", "com.ibm.", "org.slf4j.", "gnu.trove.", "joptsimple.", "org.jline.",
            "top.outlands.", "com.cleanroommc.boot.", "$wrapper.", "jdk.internal.", "org.openjdk.",
    };

    private static final String[] PLATFORM_MODS = {"minecraft", "mcp", "FML", "forge", "mixinbooter", "cleanroom"};

    private static Map<File, ModContainer> bySource;
    private static int modCount = -1;

    private ModOwner() {
    }

    public static boolean isPlatform(String className) {
        for (String p : PLATFORM) {
            if (className.startsWith(p)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPlatformMod(@Nullable ModContainer mod) {
        if (mod == null) {
            return false;
        }
        for (String id : PLATFORM_MODS) {
            if (id.equalsIgnoreCase(mod.getModId())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFamily(@Nullable ModContainer mod) {
        if (mod == null) {
            return false;
        }
        Object instance;
        try {
            instance = mod.getMod();
        } catch (RuntimeException e) {
            instance = null;
        }
        return instance != null && instance.getClass().getName().startsWith("com.canoestudio.")
                || "retrofuturecore".equals(mod.getModId()) || com.canoestudio.retrofuturecore.settings.Family.get(mod.getModId()) != null
                || "dtbackport".equals(mod.getModId());
    }

    public static String describe(ModContainer mod) {
        File f = mod.getSource();
        return "mod " + mod.getModId() + ", " + mod.getName() + " " + mod.getVersion() + (f == null ? "" : ", " + f.getName());
    }

    public static String ofMod(String modid) {
        ModContainer mod = Loader.instance().getIndexedModList().get(modid);
        return mod == null ? "mod " + modid : describe(mod);
    }

    public static String ofClass(Class<?> c) {
        File source = sourceOf(c);
        return source == null ? ofClassName(c.getName()) : ofFile(source, c.getName());
    }

    public static String ofClassName(String className) {
        File source = sourceOfResource(className.replace('.', '/') + ".class");
        return source == null ? "unknown jar" : ofFile(source, className);
    }

    public static String ofResource(String path) {
        File source = sourceOfResource(path);
        return source == null ? "unknown jar" : ofFile(source, null);
    }

    @Nullable
    public static ModContainer containerOfClassName(String className) {
        File source = sourceOfResource(className.replace('.', '/') + ".class");
        return source == null ? null : container(source, className);
    }

    private static String ofFile(File source, @Nullable String className) {
        ModContainer mod = container(source, className);
        return mod == null ? source.getName() : describe(mod);
    }

    @Nullable
    private static synchronized ModContainer container(File source, @Nullable String className) {
        List<ModContainer> mods = Loader.instance().getModList();
        if (mods == null) {
            return null;
        }
        if (bySource == null || modCount != mods.size()) {
            bySource = new HashMap<File, ModContainer>();
            modCount = mods.size();
        }
        File key = canonical(source);
        String pkg = className == null || className.lastIndexOf('.') < 0 ? null : className.substring(0, className.lastIndexOf('.'));
        ModContainer first = null;
        for (ModContainer mod : mods) {
            File f = mod.getSource();
            if (f == null || !canonical(f).equals(key)) {
                continue;
            }
            if (pkg != null) {
                try {
                    if (mod.getOwnedPackages().contains(pkg)) {
                        return mod;
                    }
                } catch (RuntimeException ignored) {
                    // not every container lists its packages
                }
            }
            if (first == null) {
                first = mod;
            }
        }
        return first;
    }

    private static File canonical(File f) {
        try {
            return f.getCanonicalFile();
        } catch (java.io.IOException e) {
            return f.getAbsoluteFile();
        }
    }

    @Nullable
    private static File sourceOf(Class<?> c) {
        try {
            CodeSource cs = c.getProtectionDomain().getCodeSource();
            URL url = cs == null ? null : cs.getLocation();
            return url == null ? null : fileOf(url, null);
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    private static File sourceOfResource(String path) {
        try {
            ClassLoader loader = net.minecraft.launchwrapper.Launch.classLoader;
            if (loader == null) {
                loader = ModOwner.class.getClassLoader();
            }
            URL url = loader.getResource(path);
            return url == null ? null : fileOf(url, path);
        } catch (Throwable e) {
            return null;
        }
    }

    @Nullable
    private static File fileOf(URL url, @Nullable String resource) throws Exception {
        String path = url.toString();
        if (path.startsWith("jar:")) {
            path = path.substring(4);
            int bang = path.indexOf("!/");
            if (bang >= 0) {
                path = path.substring(0, bang);
            }
        } else if (resource != null && path.endsWith(resource)) {
            path = path.substring(0, path.length() - resource.length());
        }
        if (!path.startsWith("file:")) {
            return null;
        }
        return new File(URLDecoder.decode(new URL(path).getPath(), "UTF-8"));
    }
}

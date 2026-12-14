package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.Launch;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class LightTakeover {

    private static final Logger LOGGER = LogManager.getLogger("RetroFutureCore");

    public static final List<String> OFF = new ArrayList<String>();

    private LightTakeover() {
    }

    static void early() {
        try {
            if (!engineOn()) {
                return;
            }
            // Whether or not those mods are installed: the jars of the mods folder join the class path one by one, in
            // no set order, so a jar after this one is not there yet. A config nobody adds is never read.
            for (String config : new String[] {"mixins.alfheim.json", "mixins.phosphor.json"}) {
                if (off(config)) {
                    OFF.add(config);
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("Light engine: could not switch off other light engines' mixins; they light the world.", t);
        }
    }

    public static boolean alfheim() {
        return OFF.contains("mixins.alfheim.json") && Launch.classLoader != null
                && Launch.classLoader.getResource("dev/redstudio/alfheim/asm/AlfheimPlugin.class") != null;
    }

    private static boolean engineOn() throws java.io.IOException {
        File home = Launch.minecraftHome != null ? Launch.minecraftHome : new File(".");
        File cfg = new File(new File(home, "config"), "retrofuturecore.cfg");
        if (!cfg.isFile()) {
            return true;
        }
        boolean inLighting = false;
        for (String line : Files.readAllLines(cfg.toPath(), StandardCharsets.UTF_8)) {
            String t = line.trim();
            if (t.startsWith("lighting {")) {
                inLighting = true;
            } else if (inLighting && t.equals("}")) {
                inLighting = false;
            } else if (inLighting && t.startsWith("B:engine=")) {
                return t.substring("B:engine=".length()).trim().equalsIgnoreCase("true");
            }
        }
        return true;
    }

    private static boolean off(String config) throws ReflectiveOperationException {
        Class<?> c;
        try {
            c = Class.forName("org.spongepowered.asm.mixin.transformer.Config", true, Launch.classLoader);
        } catch (ClassNotFoundException e) {
            // No mixin at all (plain Forge): no other light engine can be there either.
            return false;
        }
        try {
            // MixinBooter (Forge): a blacklisted config is never created.
            Method blacklist = c.getMethod("blacklist", String.class);
            blacklist.invoke(null, config);
            LOGGER.debug("Light engine: {} switched off (MixinBooter).", config);
            return true;
        } catch (NoSuchMethodException ignored) {
            // Not MixinBooter's mixin.
        }
        Class<?> modifier;
        try {
            modifier = Class.forName("org.spongepowered.asm.mixin.extensibility.IMixinConfigModifier", true, Launch.classLoader);
        } catch (ClassNotFoundException e) {
            LOGGER.debug("Light engine: this mixin version cannot switch off {}.", config);
            return false;
        }
        // Cleanroom: a modifier that keeps the config from being added, with no mixins in it if it is.
        InvocationHandler drop = (proxy, method, args) -> {
            switch (method.getName()) {
                case "shouldAddMixinConfig":
                    return false;
                case "modifyMixinClasses":
                case "modifyMixinClassesClient":
                case "modifyMixinClassesServer":
                    return Collections.emptyList();
                case "modifyEnvironment":
                    return args[0];
                case "hashCode":
                    return System.identityHashCode(proxy);
                case "equals":
                    return proxy == args[0];
                case "toString":
                    return "RetroFutureCore light engine: drop " + config;
                default:
                    return null;
            }
        };
        Object m = Proxy.newProxyInstance(Launch.classLoader, new Class<?>[] {modifier}, drop);
        c.getMethod("registerConfigModifier", modifier, String[].class).invoke(null, m, new String[] {config});
        LOGGER.debug("Light engine: {} switched off (Cleanroom).", config);
        return true;
    }
}

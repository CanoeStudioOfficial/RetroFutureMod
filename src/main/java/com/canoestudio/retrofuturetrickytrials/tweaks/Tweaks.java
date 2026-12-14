package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class Tweaks {

    private Tweaks() {
    }

    public static boolean on(boolean setting) {
        return ModConfig.tweaks.enabled && setting;
    }

    public static boolean server(World world) {
        return world != null && !world.isRemote;
    }

    static Field field(Class<?> owner, String mcp, String srg) {
        try {
            return ReflectionHelper.findField(owner, mcp, srg);
        } catch (RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.error("Tweaks: field {}.{} not found", owner.getName(), mcp, e);
            return null;
        }
    }

    static Method method(Class<?> owner, String mcp, String srg, Class<?>... params) {
        try {
            Method m = ReflectionHelper.findMethod(owner, mcp, srg, params);
            m.setAccessible(true);
            return m;
        } catch (RuntimeException e) {
            RetroFutureTrickyTrials.LOGGER.error("Tweaks: method {}.{} not found", owner.getName(), mcp, e);
            return null;
        }
    }

    static Object get(Field f, Object owner) {
        try {
            return f == null ? null : f.get(owner);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    static void set(Field f, Object owner, Object value) {
        if (f == null) {
            return;
        }
        try {
            f.set(owner, value);
        } catch (IllegalAccessException e) {
            RetroFutureTrickyTrials.LOGGER.error("Tweaks: could not set {}", f.getName(), e);
        }
    }

    static Object call(Method m, Object owner, Object... args) {
        try {
            return m == null ? null : m.invoke(owner, args);
        } catch (Exception e) {
            RetroFutureTrickyTrials.LOGGER.error("Tweaks: call to {} failed", m.getName(), e);
            return null;
        }
    }

    private static final Field EXPLODER = field(net.minecraft.world.Explosion.class, "exploder", "field_77283_e");

    public static Entity exploder(net.minecraft.world.Explosion explosion) {
        Object e = get(EXPLODER, explosion);
        return e instanceof Entity ? (Entity) e : null;
    }

    static final Field IN_PORTAL = field(Entity.class, "inPortal", "field_71087_bX");
}

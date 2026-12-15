package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.HeightLayout;
import com.canoestudio.retrofuturelushcave.height.Heights;
import com.canoestudio.retrofuturelushcave.height.asm.RetroFutureLushCavePlugin;
import net.minecraft.world.World;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;

public final class PulsarHooks {

    private static final String CONTEXT = "com.sumirelabs.pulsar.util.WorldHeightContext";
    private static final ConcurrentHashMap<Long, Object> CONTEXTS = new ConcurrentHashMap<Long, Object>();
    private static volatile Method mapped;
    private static volatile boolean failed;

    private PulsarHooks() {
    }

    public static Object heightContext(Object pulsars, World world) {
        if (failed || !Heights.isExtended(world)) {
            return pulsars;
        }
        final int min = Heights.minSection(world);
        final int max = Heights.maxSection(world) - 1;
        long key = ((long) min << 32) | (max & 0xFFFFFFFFL);
        Object context = CONTEXTS.get(key);
        if (context != null) {
            return context;
        }
        try {
            Method m = mapped;
            if (m == null) {
                Class<?> c = pulsars != null ? pulsars.getClass()
                        : Class.forName(CONTEXT, true, PulsarHooks.class.getClassLoader());
                m = c.getMethod("mapped", int.class, int.class, int[].class);
                mapped = m;
            }
            int[] slots = new int[max - min + 1];
            for (int i = 0; i < slots.length; i++) {
                slots[i] = HeightLayout.sectionSlot(min + i);
            }
            context = m.invoke(null, min, max, slots);
            Object raced = CONTEXTS.putIfAbsent(key, context);
            if (raced == null) {
                RetroFutureLushCavePlugin.LOG.info("Extended height: Pulsar lights sections {}..{} (y {} to {}).", min, max,
                        min << 4, (max << 4) + 15);
            }
            return raced != null ? raced : context;
        } catch (Throwable t) {
            failed = true;
            RetroFutureLushCavePlugin.LOG.error("Extended height: could not give Pulsar the world's height; Pulsar keeps its own"
                    + " (sections below y 0 are not lit by it).", t);
            return pulsars;
        }
    }
}

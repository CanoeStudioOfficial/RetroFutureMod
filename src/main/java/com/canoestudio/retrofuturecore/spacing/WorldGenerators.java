package com.canoestudio.retrofuturecore.spacing;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.GameRegistry;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class WorldGenerators {

    @FunctionalInterface
    public interface Gate {
        void generate(IWorldGenerator generator, IWorldGenerator registered, Random random, int chunkX, int chunkZ,
                      World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider);
    }

    public static final class Gated implements IWorldGenerator {
        private final IWorldGenerator generator;
        private final IWorldGenerator registered;
        private final Gate gate;

        Gated(IWorldGenerator generator, IWorldGenerator registered, Gate gate) {
            this.generator = generator;
            this.registered = registered;
            this.gate = gate;
        }

        public IWorldGenerator generator() {
            return this.generator;
        }

        @Override
        public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator,
                             IChunkProvider chunkProvider) {
            this.gate.generate(this.generator, this.registered, random, chunkX, chunkZ, world, chunkGenerator,
                    chunkProvider);
        }

        @Override
        public String toString() {
            return "Gated[" + this.generator.getClass().getName() + "]";
        }
    }

    private static final Map<String, Gate> GATES = new LinkedHashMap<String, Gate>();
    private static boolean failed;

    private WorldGenerators() {
    }

    public static synchronized void gate(String generatorClass, Gate gate) {
        GATES.put(generatorClass, gate);
        if (wrapped) {
            apply();
        }
    }

    public static IWorldGenerator unwrap(IWorldGenerator generator) {
        IWorldGenerator g = generator;
        for (int depth = 0; depth < 8; depth++) {
            IWorldGenerator inner = g instanceof Gated ? ((Gated) g).generator : foreignInner(g);
            if (inner == null || inner == g) {
                return g;
            }
            g = inner;
        }
        return g;
    }

    private static final Map<Class<?>, java.lang.reflect.Method> WRAPPED_GETTERS =
            new java.util.concurrent.ConcurrentHashMap<Class<?>, java.lang.reflect.Method>();
    private static final java.lang.reflect.Method NONE;

    static {
        try {
            NONE = Object.class.getMethod("toString");
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    @Nullable
    private static IWorldGenerator foreignInner(IWorldGenerator g) {
        java.lang.reflect.Method m = WRAPPED_GETTERS.get(g.getClass());
        if (m == null) {
            m = NONE;
            try {
                java.lang.reflect.Method found = g.getClass().getMethod("getWrappedGenerator");
                if (IWorldGenerator.class.isAssignableFrom(found.getReturnType())) {
                    found.setAccessible(true);
                    m = found;
                }
            } catch (NoSuchMethodException | SecurityException ignored) {
                // Not a wrapper.
            }
            WRAPPED_GETTERS.put(g.getClass(), m);
        }
        if (m == NONE) {
            return null;
        }
        try {
            return (IWorldGenerator) m.invoke(g);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    @Nullable
    public static IWorldGenerator find(String className) {
        List<IWorldGenerator> sorted = sorted();
        if (sorted != null) {
            for (IWorldGenerator g : sorted) {
                if (unwrap(g).getClass().getName().equals(className)) {
                    return unwrap(g);
                }
            }
        }
        return null;
    }

    public static List<String> classNames() {
        List<String> out = new ArrayList<String>();
        List<IWorldGenerator> sorted = sorted();
        if (sorted != null) {
            for (IWorldGenerator g : sorted) {
                out.add(unwrap(g).getClass().getName());
            }
        }
        return out;
    }

    private static boolean wrapped;

    public static synchronized void apply() {
        wrapped = true;
        if (failed || GATES.isEmpty()) {
            return;
        }
        try {
            Set<IWorldGenerator> set = field("worldGenerators");
            Map<IWorldGenerator, Integer> index = field("worldGeneratorIndex");
            Map<IWorldGenerator, IWorldGenerator> swaps = new IdentityHashMap<IWorldGenerator, IWorldGenerator>();
            for (IWorldGenerator g : set) {
                IWorldGenerator own = unwrap(g);
                Gate gate = GATES.get(own.getClass().getName());
                if (gate == null || g instanceof Gated && ((Gated) g).gate == gate) {
                    continue;
                }
                IWorldGenerator registered = g instanceof Gated ? ((Gated) g).registered : g;
                swaps.put(g, new Gated(own, registered, gate));
            }
            if (swaps.isEmpty()) {
                return;
            }
            for (Map.Entry<IWorldGenerator, IWorldGenerator> e : swaps.entrySet()) {
                Integer weight = index.remove(e.getKey());
                set.remove(e.getKey());
                set.add(e.getValue());
                index.put(e.getValue(), weight == null ? 0 : weight);
                RetroFutureCore.LOGGER.info("Structure spacing: {} now runs through its structure sets' gate.",
                        unwrap(e.getKey()).getClass().getName());
            }
            // Forge sorts again on the next chunk.
            Field sorted = GameRegistry.class.getDeclaredField("sortedGeneratorList");
            sorted.setAccessible(true);
            sorted.set(null, null);
        } catch (Throwable t) {
            failed = true;
            RetroFutureCore.LOGGER.error("Structure spacing is off: Forge's world generator list could not be changed.", t);
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static List<IWorldGenerator> sorted() {
        try {
            Field f = GameRegistry.class.getDeclaredField("sortedGeneratorList");
            f.setAccessible(true);
            List<IWorldGenerator> list = (List<IWorldGenerator>) f.get(null);
            if (list == null) {
                java.lang.reflect.Method m = GameRegistry.class.getDeclaredMethod("computeSortedGeneratorList");
                m.setAccessible(true);
                m.invoke(null);
                list = (List<IWorldGenerator>) f.get(null);
            }
            return list;
        } catch (Throwable t) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(String name) throws ReflectiveOperationException {
        Field f = GameRegistry.class.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(null);
    }
}

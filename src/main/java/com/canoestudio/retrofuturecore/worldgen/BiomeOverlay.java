package com.canoestudio.retrofuturecore.worldgen;

import javax.annotation.Nullable;

import net.minecraft.world.biome.Biome;

public final class BiomeOverlay {
    public interface Source {
        @Nullable
        Biome at(long seed, int x, int z);
    }

    private static volatile Source[] sources = new Source[0];

    private BiomeOverlay() {
    }

    public static synchronized void register(Source source) {
        Source[] s = java.util.Arrays.copyOf(sources, sources.length + 1);
        s[s.length - 1] = source;
        sources = s;
    }

    public static boolean any() {
        return sources.length > 0;
    }

    @Nullable
    public static Biome at(long seed, int x, int z) {
        for (Source s : sources) {
            Biome b = s.at(seed, x, z);
            if (b != null) {
                return b;
            }
        }
        return null;
    }
}

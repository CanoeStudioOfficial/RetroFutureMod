package com.canoestudio.retrofuturelushcave.terrain;

import com.canoestudio.retrofuturelushcave.terrain.core.BiomeSource;
import com.canoestudio.retrofuturelushcave.terrain.core.BiomeZoom;

import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;

public final class ClientBiomes {

    private static int dimension = Integer.MIN_VALUE;
    private static long zoomSeed;
    private static final Map<Long, byte[]> CHUNKS = new HashMap<>();
    private static BiomeZoom zoom;

    private static long lastKey = Long.MIN_VALUE;
    private static byte[] last;

    private static final BiomeZoom.Quarts QUARTS = (qx, qy, qz) -> {
        int cx = qx >> 2;
        int cz = qz >> 2;
        long k = key(cx, cz);
        byte[] q;
        if (k == lastKey) {
            q = last;
        } else {
            q = CHUNKS.get(k);
            lastKey = k;
            last = q;
        }
        if (q == null) {
            // 1.18's client: a chunk it has not got is an EmptyLevelChunk (plains), no music biome.
            return -1;
        }
        // LevelChunk.getNoiseBiome: the quart's y clamped into the chunk's sections.
        int y = qy < BiomeSource.MIN_QUART_Y ? 0 : qy >= BiomeSource.MIN_QUART_Y + BiomeSource.QUARTS_Y
                ? BiomeSource.QUARTS_Y - 1 : qy - BiomeSource.MIN_QUART_Y;
        return q[((qx & 3) * 4 + (qz & 3)) * BiomeSource.QUARTS_Y + y];
    };

    private ClientBiomes() {
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 | (cz & 0xFFFFFFFFL);
    }

    static void put(int dim, long seed, int cx, int cz, byte[] quarts) {
        if (dim != dimension || seed != zoomSeed || zoom == null) {
            forget();
            dimension = dim;
            zoomSeed = seed;
            zoom = BiomeZoom.ofZoomSeed(seed, QUARTS);
        }
        CHUNKS.put(key(cx, cz), quarts);
        lastKey = Long.MIN_VALUE;
    }

    static void remove(int cx, int cz) {
        CHUNKS.remove(key(cx, cz));
        lastKey = Long.MIN_VALUE;
    }

    static void forget() {
        CHUNKS.clear();
        dimension = Integer.MIN_VALUE;
        zoom = null;
        lastKey = Long.MIN_VALUE;
        last = null;
    }

    public static boolean active(World world) {
        return zoom != null && world.provider.getDimension() == dimension;
    }

    public static boolean has(int cx, int cz) {
        return CHUNKS.containsKey(key(cx, cz));
    }

    public static int size() {
        return CHUNKS.size();
    }

    public static int biome(World world, int x, int y, int z) {
        if (!active(world)) {
            return -1;
        }
        return zoom.biome(x, y, z);
    }
}

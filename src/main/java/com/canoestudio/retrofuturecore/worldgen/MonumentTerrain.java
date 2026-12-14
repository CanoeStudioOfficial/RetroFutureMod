package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.terrain.RtgTerrain;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.IChunkGenerator;

import java.util.Map;
import java.util.WeakHashMap;

public final class MonumentTerrain {

    public static final int DEEP = 15;

    private static final Map<World, RtgTerrain> RTG = new WeakHashMap<World, RtgTerrain>();
    private static final Map<World, Boolean> OTHER = new WeakHashMap<World, Boolean>();

    private MonumentTerrain() {
    }

    public static synchronized boolean deepEnough(World world, int chunkX, int chunkZ) {
        RtgTerrain rtg = rtg(world);
        if (rtg == null) {
            return true;
        }
        int x = chunkX * 16 + 9;
        int z = chunkZ * 16 + 9;
        int surface = world.getSeaLevel() - 1;
        return covered(rtg, x, z, 16, surface - DEEP) && covered(rtg, x, z, 29, surface - 1);
    }

    private static boolean covered(RtgTerrain rtg, int x, int z, int radius, int highest) {
        int minX = (x - radius) >> 2, maxX = (x + radius) >> 2;
        int minZ = (z - radius) >> 2, maxZ = (z + radius) >> 2;
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                if (rtg.floor(cx * 4 + 2, cz * 4 + 2) - 1 > highest) {
                    return false;
                }
            }
        }
        return true;
    }

    private static RtgTerrain rtg(World world) {
        RtgTerrain terrain = RTG.get(world);
        if (terrain != null || OTHER.containsKey(world)) {
            return terrain;
        }
        IChunkGenerator generator = world instanceof WorldServer ? ((WorldServer) world).getChunkProvider().chunkGenerator : null;
        terrain = RtgTerrain.handles(generator) ? RtgTerrain.of(world, generator) : null;
        if (terrain != null) {
            RTG.put(world, terrain);
        } else {
            OTHER.put(world, Boolean.TRUE);
        }
        return terrain;
    }
}

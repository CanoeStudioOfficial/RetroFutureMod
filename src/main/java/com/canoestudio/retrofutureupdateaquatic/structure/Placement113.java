package com.canoestudio.retrofutureupdateaquatic.structure;

import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.worldgen.StructurePlacements;
import com.canoestudio.retrofuturecore.worldgen.StructurePlacements.BiomePoint;

public final class Placement113 {

    private Placement113() {
    }

    public static void register() {
        StructurePlacements.version("1.13")
                .biomePoint(BiomePoint.BLOCK_9_9)
                .grid(Structures.VILLAGE, 32, 8, 10387312)
                .grid(StructurePlacements.DESERT_PYRAMID, 32, 8, 14357617)
                .grid(StructurePlacements.IGLOO, 32, 8, 14357618)
                .grid(StructurePlacements.JUNGLE_PYRAMID, 32, 8, 14357619)
                .grid(StructurePlacements.SWAMP_HUT, 32, 8, 14357620)
                .grid(StructurePlacements.OCEAN_MONUMENT, 32, 5, 10387313, true)
                .grid(StructurePlacements.MANSION, 80, 20, 10387319, true)
                .grid(Structures.SHIPWRECK, 16, 8, 165745295)
                .grid(Structures.OCEAN_RUIN, 16, 8, 14357621)
                .strongholdBiome("minecraft:mushroom_island_shore", true);
    }
}

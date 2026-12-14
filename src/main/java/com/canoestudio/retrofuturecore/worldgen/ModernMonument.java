package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;

import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.StructureOceanMonument;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

public final class ModernMonument extends StructureOceanMonument {

    private final ScatteredPlacement grid;
    private final List<Biome> center = new ArrayList<Biome>(StructureOceanMonument.SPAWN_BIOMES);
    private final List<Biome> water = new ArrayList<Biome>();

    public ModernMonument() {
        this.grid = StructurePlacements.placement(StructurePlacements.OCEAN_MONUMENT, new ScatteredPlacement(32, 5, 10387313, true));
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (StructurePlacements.isExtraBiome(StructurePlacements.OCEAN_MONUMENT, biome) && !this.center.contains(biome)) {
                this.center.add(biome);
            }
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER)) {
                this.water.add(biome);
            }
        }
    }

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        if (!this.grid.isCandidate(this.world.getSeed(), chunkX, chunkZ)) {
            return false;
        }
        return this.world.getBiomeProvider().areBiomesViable(chunkX * 16 + 9, chunkZ * 16 + 9, 16, this.center)
                && this.world.getBiomeProvider().areBiomesViable(chunkX * 16 + 9, chunkZ * 16 + 9, 29, this.water)
                && MonumentTerrain.deepEnough(this.world, chunkX, chunkZ);
    }
}

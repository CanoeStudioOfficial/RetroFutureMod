package com.canoestudio.retrofuturethewildupdate.swamp;

import net.minecraft.init.Biomes;
import net.minecraft.world.biome.Biome;

public final class SwampHooks {

    private SwampHooks() {
    }

    public static int shoreBiome(int id) {
        BiomeMangroveSwamp ours = SwampContent.biome();
        if (ours != null && id >= 0 && Biome.getBiome(id) == ours) {
            return Biome.getIdForBiome(Biomes.SWAMPLAND);
        }
        return id;
    }
}

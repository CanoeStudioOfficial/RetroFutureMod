package com.canoestudio.retrofuturethewildupdate.deepdark;

import net.minecraft.world.biome.Biome;

public class BiomeDeepDark extends Biome {

    public BiomeDeepDark() {
        super(new BiomeProperties("Deep Dark").setTemperature(0.8F).setRainfall(0.4F));
        this.spawnableCreatureList.clear();
        this.spawnableMonsterList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
    }
}

package com.canoestudio.retrofuturenetherupdate.biome;

import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.monster.EntityGhast;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeHell;

import java.util.Random;

public class NetherBiome extends BiomeHell {

    final NetherBiomes.Kind kind;

    NetherBiome(NetherBiomes.Kind kind, String name) {
        super(new BiomeProperties(name).setTemperature(2.0F).setRainfall(0.0F).setRainDisabled());
        this.kind = kind;
        this.spawnableMonsterList.clear();
        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        this.spawnableCaveCreatureList.clear();
        switch (kind) {
            case SOUL_SAND_VALLEY:
                this.spawnableMonsterList.add(new SpawnListEntry(EntitySkeleton.class, 20, 5, 5));
                this.spawnableMonsterList.add(new SpawnListEntry(EntityGhast.class, 50, 4, 4));
                this.spawnableMonsterList.add(new SpawnListEntry(EntityEnderman.class, 1, 4, 4));
                break;
            case BASALT_DELTAS:
                this.spawnableMonsterList.add(new SpawnListEntry(EntityGhast.class, 40, 1, 1));
                this.spawnableMonsterList.add(new SpawnListEntry(EntityMagmaCube.class, 100, 2, 5));
                break;
            case CRIMSON_FOREST:
                this.spawnableMonsterList.add(new SpawnListEntry(EntityPigZombie.class, 1, 2, 4));
                break;
            case WARPED_FOREST:
                this.spawnableMonsterList.add(new SpawnListEntry(EntityEnderman.class, 1, 4, 4));
                break;
            default:
                break;
        }
    }

    public NetherBiomes.Kind kind() {
        return this.kind;
    }

    @Override
    public void decorate(World world, Random rand, BlockPos pos) {
        NetherDecorator.decorate(this.kind, world, rand, pos.getX() >> 4, pos.getZ() >> 4);
    }
}

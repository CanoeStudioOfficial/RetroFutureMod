// Copied from Village & Pillage Backport by tools/bamboo/copy_from_owner.py (family Rule 1).
// Do not edit: rerun the tool instead.
package com.canoestudio.retrofuturetrailsandtales.bamboo.plant;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;

import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

final class JungleBamboo {

    private static final int ATTEMPTS = 16;

    private JungleBamboo() {
    }

    @SubscribeEvent
    public static void onDecorate(DecorateBiomeEvent.Pre event) {
        if (!ModConfig.bamboo.jungleBamboo || BambooPlant.futureMcBamboo()) {
            return;
        }
        World world = event.getWorld();
        BlockPos corner = event.getChunkPos().getBlock(0, 0, 0);
        Biome biome = world.getBiome(corner.add(16, 0, 16));
        if (biome != Biomes.JUNGLE && biome != Biomes.JUNGLE_HILLS) {
            return;
        }

        int areaX = corner.getX() + 8;
        int areaZ = corner.getZ() + 8;
        Random random = new Random(world.getSeed() ^ (corner.getX() * 341873128712L + corner.getZ() * 132897987541L)
                ^ 0x62616D626FL);
        for (int i = 0; i < ATTEMPTS; i++) {
            int x = areaX + random.nextInt(16);
            int z = areaZ + random.nextInt(16);
            int top = world.getHeight(x, z);
            if (top <= 0) {
                continue;
            }
            int y = random.nextInt(top * 2);
            BambooFeature.place(world, random, new BlockPos(x, y, z), 0.0F, areaX, areaZ);
        }
    }
}

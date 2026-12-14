package com.canoestudio.retrofuturevillageandpillage.bamboo;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Biomes;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerVoronoiZoom;
import net.minecraft.world.gen.layer.GenLayerZoom;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.event.terraingen.WorldTypeEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

final class BambooJungleLayers {

    private static final long SEED = 114_168L;

    private static final int ZOOMS = 6;

    private BambooJungleLayers() {
    }

    static double weight() {
        return RetroFutureVillageAndPillage.BIOME_WEIGHTS.get("bamboo_jungle");
    }

    static boolean weighted(boolean rolled, int rarity, double weight, int draw) {
        return BiomeWeights.hit(rolled, rarity, weight, draw / (double) (1 << 24));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        Biome bamboo = BambooContent.bambooJungle;
        Biome bambooHills = BambooContent.bambooJungleHills;
        GenLayer[] layers = event.getNewBiomeGens();
        if (bamboo == null || bambooHills == null || layers == null || layers.length < 2) {
            return;
        }
        WorldType type = event.getWorldType();
        if ((type == WorldType.DEFAULT || type == WorldType.LARGE_BIOMES || type == WorldType.AMPLIFIED)
                && unchanged(event)) {
            event.setNewBiomeGens(Layers114.build(event.getSeed(), type, bamboo, bambooHills,
                    ModConfig.bamboo.bambooJungleRarity));
            RetroFutureVillageAndPillage.LOGGER.debug("Biome map built with 1.14's layers ({})", type.getName());
            return;
        }

        int zooms = ZOOMS + (event.getWorldType() == WorldType.LARGE_BIOMES ? 2 : 0);
        GenLayer mask = GenLayerZoom.magnify(SEED + 1, new Regions(SEED, ModConfig.bamboo.bambooJungleRarity), zooms);
        Swap biomes = new Swap(SEED + 2, layers[0], mask, bamboo, bambooHills);
        biomes.initWorldGenSeed(event.getSeed());

        GenLayer[] replaced = layers.clone();
        replaced[0] = biomes;
        if (layers[1].getClass() == GenLayerVoronoiZoom.class) {
            // What vanilla builds, now over the filtered map, so both always agree.
            replaced[1] = new GenLayerVoronoiZoom(10L, biomes);
        } else {
            // Somebody else's block-scale layer: filter it the same way, two zooms finer.
            GenLayer fineMask = GenLayerZoom.magnify(SEED + 1, new Regions(SEED, ModConfig.bamboo.bambooJungleRarity),
                    zooms + 2);
            replaced[1] = new Swap(SEED + 3, layers[1], fineMask, bamboo, bambooHills);
        }
        replaced[1].initWorldGenSeed(event.getSeed());
        if (replaced.length > 2 && layers[2] == layers[0]) {
            replaced[2] = biomes;
        }
        event.setNewBiomeGens(replaced);
        RetroFutureVillageAndPillage.LOGGER.debug("Bamboo jungles added to the biome map ({})", event.getWorldType().getName());
    }

    private static boolean unchanged(WorldTypeEvent.InitBiomeGens event) {
        GenLayer[] original = event.getOriginalBiomeGens();
        GenLayer[] current = event.getNewBiomeGens();
        if (original == null || original.length != current.length) {
            return false;
        }
        for (int i = 0; i < original.length; i++) {
            if (original[i] != current[i]) {
                return false;
            }
        }
        return original[0] instanceof net.minecraft.world.gen.layer.GenLayerRiverMix;
    }

    private static final class Regions extends GenLayer {

        private final int rarity;
        private final double weight;

        Regions(long seed, int rarity) {
            super(seed);
            this.rarity = Math.max(1, rarity);
            this.weight = weight();
        }

        @Override
        public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight) {
            int[] out = IntCache.getIntCache(areaWidth * areaHeight);
            for (int z = 0; z < areaHeight; z++) {
                for (int x = 0; x < areaWidth; x++) {
                    initChunkSeed(areaX + x, areaY + z);
                    boolean rolled = nextInt(rarity) == 0;
                    if (this.weight != 1.0D) {
                        rolled = weighted(rolled, rarity, this.weight, nextInt(1 << 24));
                    }
                    out[x + z * areaWidth] = rolled ? 1 : 0;
                }
            }
            return out;
        }
    }

    private static final class Swap extends GenLayer {

        private final GenLayer mask;
        private final int jungle;
        private final int jungleHills;
        private final int bamboo;
        private final int bambooHills;

        Swap(long seed, GenLayer parent, GenLayer mask, Biome bamboo, Biome bambooHills) {
            super(seed);
            this.parent = parent;
            this.mask = mask;
            this.jungle = Biome.getIdForBiome(Biomes.JUNGLE);
            this.jungleHills = Biome.getIdForBiome(Biomes.JUNGLE_HILLS);
            this.bamboo = Biome.getIdForBiome(bamboo);
            this.bambooHills = Biome.getIdForBiome(bambooHills);
        }

        @Override
        public void initWorldGenSeed(long seed) {
            super.initWorldGenSeed(seed);
            mask.initWorldGenSeed(seed);
        }

        @Override
        public int[] getInts(int areaX, int areaY, int areaWidth, int areaHeight) {
            int[] base = parent.getInts(areaX, areaY, areaWidth, areaHeight);
            int[] marked = mask.getInts(areaX, areaY, areaWidth, areaHeight);
            int[] out = IntCache.getIntCache(areaWidth * areaHeight);
            // IntCache arrays can be longer than asked for, and each layer's by a different amount: only the area.
            for (int i = 0; i < areaWidth * areaHeight; i++) {
                int id = base[i];
                if (marked[i] != 0) {
                    if (id == jungle) {
                        id = bamboo;
                    } else if (id == jungleHills) {
                        id = bambooHills;
                    }
                }
                out[i] = id;
            }
            return out;
        }
    }
}

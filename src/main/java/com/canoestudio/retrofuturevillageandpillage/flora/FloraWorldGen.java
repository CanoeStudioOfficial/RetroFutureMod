package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.Block;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class FloraWorldGen implements IWorldGenerator {

    private static final int TRIES = 64;
    private static final int SPREAD = 8;

    private static final int PLAINS_PATCHES = 4;
    private static final int FOREST_PATCHES = 2;
    private static final int FLOWER_FOREST_PATCHES = 100;
    private static final float PLAINS_SHARE = 1.0F / 6.0F;
    private static final float FOREST_SHARE = 1.0F / 6.0F;
    private static final float FLOWER_FOREST_SHARE = 1.0F / 11.0F;

    private static final float CORNFLOWER_PLAINS = PLAINS_PATCHES * PLAINS_SHARE;
    private static final float LILY_FOREST = FOREST_PATCHES * FOREST_SHARE;
    private static final float FLOWER_FOREST = FLOWER_FOREST_PATCHES * FLOWER_FOREST_SHARE;

    private static final Map<Biome, float[]> CHANCES = new HashMap<Biome, float[]>();

    private static boolean registered;
    private static boolean flowersAdded;

    private FloraWorldGen() {
    }

    static void register() {
        if (!registered && FloraContent.enabled() && ModConfig.flora.generateFlowers) {
            registered = true;
            GameRegistry.registerWorldGenerator(new FloraWorldGen(), 10);
        }
    }

    static boolean active() {
        return FloraContent.enabled() && ModConfig.flora.generateFlowers && !FloraFutureMc.oursHidden();
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator,
                         IChunkProvider provider) {
        if (!world.provider.isSurfaceWorld() || FloraContent.cornflower == null || !active()) {
            return;
        }
        // Superflat decorates only with its preset's "decoration", as 1.12.2's flat generator.
        if (!com.canoestudio.retrofuturecore.worldgen.FlatWorlds.decoration(world)) {
            return;
        }
        // A world generator that places 1.18's features (Caves & Cliffs Backport's) places both flowers itself.
        if (com.canoestudio.retrofuturecore.worldgen.FeatureSource.places(world, "1.14")) {
            return;
        }

        int centerX = chunkX * 16 + 8;
        int centerZ = chunkZ * 16 + 8;
        Biome biome = world.getBiome(new BlockPos(centerX + 8, 0, centerZ + 8));
        float[] chances = chances(biome);

        patches(world, random, centerX, centerZ, FloraContent.cornflower, chances[0]);
        patches(world, random, centerX, centerZ, FloraContent.lilyOfTheValley, chances[1]);
    }

    private static void patches(World world, Random random, int centerX, int centerZ, Block flower, float expected) {
        int count = (int) expected;
        if (random.nextFloat() < expected - count) {
            count++;
        }
        for (int i = 0; i < count; i++) {
            patch(world, random, centerX, centerZ, flower);
        }
    }

    private static void patch(World world, Random random, int centerX, int centerZ, Block flower) {
        int x = centerX + random.nextInt(16);
        int z = centerZ + random.nextInt(16);
        int top = world.getHeight(new BlockPos(x, 0, z)).getY() + 32;
        if (top <= 0) {
            return;
        }
        BlockPos start = new BlockPos(x, random.nextInt(top), z);

        for (int i = 0; i < TRIES; i++) {
            BlockPos pos = start.add(random.nextInt(SPREAD) - random.nextInt(SPREAD),
                    random.nextInt(4) - random.nextInt(4), random.nextInt(SPREAD) - random.nextInt(SPREAD));
            if (world.isAirBlock(pos) && pos.getY() < 255
                    && ((BlockFloraFlower) flower).canBlockStay(world, pos, flower.getDefaultState())) {
                world.setBlockState(pos, flower.getDefaultState(), 2);
            }
        }
    }

    private static float[] chances(Biome biome) {
        float[] chances = CHANCES.get(biome);
        if (chances == null) {
            chances = classify(biome);
            CHANCES.put(biome, chances);
        }
        return chances;
    }

    private static final List<Biome> CORNFLOWER_BIOMES = Arrays.asList(Biomes.PLAINS, Biomes.MUTATED_PLAINS);
    private static final List<Biome> LILY_BIOMES = Arrays.asList(Biomes.FOREST, Biomes.FOREST_HILLS,
            Biomes.BIRCH_FOREST, Biomes.BIRCH_FOREST_HILLS, Biomes.MUTATED_BIRCH_FOREST,
            Biomes.MUTATED_BIRCH_FOREST_HILLS, Biomes.ROOFED_FOREST, Biomes.MUTATED_ROOFED_FOREST);

    private static float[] classify(Biome biome) {
        if (biome == Biomes.MUTATED_FOREST) {
            return new float[]{FLOWER_FOREST, FLOWER_FOREST};
        }
        if (CORNFLOWER_BIOMES.contains(biome)) {
            return new float[]{CORNFLOWER_PLAINS, 0.0F};
        }
        if (LILY_BIOMES.contains(biome)) {
            return new float[]{0.0F, LILY_FOREST};
        }
        if (biome.getRegistryName() == null || "minecraft".equals(biome.getRegistryName().getNamespace())) {
            return new float[]{0.0F, 0.0F};
        }
        return new float[]{moddedPlains(biome) ? CORNFLOWER_PLAINS : 0.0F, moddedForest(biome) ? LILY_FOREST : 0.0F};
    }

    private static boolean moddedPlains(Biome biome) {
        return BiomeDictionary.hasType(biome, BiomeDictionary.Type.PLAINS)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.SAVANNA)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.DEAD);
    }

    private static boolean moddedForest(Biome biome) {
        return BiomeDictionary.hasType(biome, BiomeDictionary.Type.FOREST)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.CONIFEROUS)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.JUNGLE)
                && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.DEAD);
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        if (flowersAdded || event.getWorld().isRemote || !active() || FloraContent.cornflower == null) {
            return;
        }
        flowersAdded = true;

        Set<Biome> cornflower = new HashSet<Biome>(CORNFLOWER_BIOMES);
        cornflower.add(Biomes.MUTATED_FOREST);
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (biome.getRegistryName() != null && !"minecraft".equals(biome.getRegistryName().getNamespace())
                    && moddedPlains(biome)) {
                cornflower.add(biome);
            }
        }

        for (Biome biome : cornflower) {
            // The oxeye daisy's weight in 1.12.2's plains; flower forests list each flower at 10.
            biome.addFlower(FloraContent.cornflower.getDefaultState(), biome == Biomes.MUTATED_FOREST ? 10 : 20);
        }
        Biomes.MUTATED_FOREST.addFlower(FloraContent.lilyOfTheValley.getDefaultState(), 10);

        RetroFutureVillageAndPillage.LOGGER.info("Bone meal can now grow cornflowers in {} biomes and lilies of the valley in flower forests.",
                cornflower.size());
    }
}

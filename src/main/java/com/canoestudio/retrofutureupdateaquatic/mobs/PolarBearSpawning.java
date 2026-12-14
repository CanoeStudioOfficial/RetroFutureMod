package com.canoestudio.retrofutureupdateaquatic.mobs;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.OceanKind;

import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntitySpawnPlacementRegistry;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.monster.EntityPolarBear;
import net.minecraft.init.Blocks;
import net.minecraft.util.WeightedRandom;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.terraingen.PopulateChunkEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class PolarBearSpawning {

    public static final int WEIGHT = 1, MIN_GROUP = 1, MAX_GROUP = 2;

    private static EntityLiving.SpawnPlacementType placement;

    private PolarBearSpawning() {
    }

    private static boolean on() {
        return MobsContent.enabled() && ModConfig.mobs.polarBearsOnIce;
    }

    static void register() {
        if (placement == null) {
            placement = EnumHelper.addSpawnPlacementType("RETROFUTUREUPDATEAQUATIC_ON_GROUND_OR_ICE",
                    PolarBearSpawning::canStandAt);
        }
        EntitySpawnPlacementRegistry.setPlacementType(EntityPolarBear.class, placement);
        if (!ModConfig.mobs.polarBearsOnIce) {
            return;
        }
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (OceanKind.of(biome, 0L, 0, 0) != OceanKind.FROZEN) {
                continue;
            }
            List<Biome.SpawnListEntry> creatures = biome.getSpawnableList(EnumCreatureType.CREATURE);
            boolean listed = false;
            for (Biome.SpawnListEntry entry : creatures) {
                listed |= entry.entityClass == EntityPolarBear.class;
            }
            if (!listed) {
                creatures.add(new Biome.SpawnListEntry(EntityPolarBear.class, WEIGHT, MIN_GROUP, MAX_GROUP));
            }
        }
    }

    static boolean canStandAt(IBlockAccess access, BlockPos pos) {
        World world = (World) access;
        if (WorldEntitySpawner.canCreatureTypeSpawnBody(EntityLiving.SpawnPlacementType.ON_GROUND, world, pos)) {
            return true;
        }
        return on() && onIce(world, pos);
    }

    static boolean onIce(World world, BlockPos pos) {
        return world.getBlockState(pos.down()).getBlock() == Blocks.ICE
                && WorldEntitySpawner.isValidEmptySpawnBlock(world.getBlockState(pos))
                && WorldEntitySpawner.isValidEmptySpawnBlock(world.getBlockState(pos.up()));
    }

    static boolean inFrozenOcean(World world, BlockPos pos) {
        return OceanKind.at(world, pos) == OceanKind.FROZEN;
    }

    @SubscribeEvent
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!(event.getEntityLiving() instanceof EntityPolarBear) || event.isSpawner() || event.getWorld().isRemote || !on()) {
            return;
        }
        World world = event.getWorld();
        BlockPos pos = new BlockPos(event.getX(), event.getY(), event.getZ());
        if (!inFrozenOcean(world, pos)) {
            return;
        }
        EntityLiving bear = (EntityLiving) event.getEntityLiving();
        boolean allowed = world.getBlockState(pos.down()).getBlock() == Blocks.ICE && world.getLight(pos) > 8
                && bear.isNotColliding();
        event.setResult(allowed ? Event.Result.ALLOW : Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onPopulated(PopulateChunkEvent.Post event) {
        World world = event.getWorld();
        if (world.isRemote || !on() || FlatWorlds.isFlat(world)) {
            // A superflat world spawns no animals as it generates, with or without decoration.
            return;
        }
        int x = event.getChunkX() * 16 + 8;
        int z = event.getChunkZ() * 16 + 8;
        // Vanilla populates the chunk from its corner and picks the biome half a chunk further in.
        Biome biome = world.getBiome(new BlockPos(x + 8, 0, z + 8));
        if (OceanKind.of(biome, world.getSeed(), x + 8, z + 8) == OceanKind.FROZEN) {
            spawnOnIce(world, biome, x, z, 16, 16, event.getRand());
        }
    }

    public static int spawnOnIce(World world, Biome biome, int centerX, int centerZ, int sizeX, int sizeZ, Random random) {
        List<Biome.SpawnListEntry> list = biome.getSpawnableList(EnumCreatureType.CREATURE);
        if (list.isEmpty()) {
            return 0;
        }
        int spawned = 0;
        while (random.nextFloat() < biome.getSpawningChance()) {
            Biome.SpawnListEntry entry = WeightedRandom.getRandomItem(world.rand, list);
            if (entry.entityClass != EntityPolarBear.class) {
                continue;
            }
            int count = entry.minGroupCount + random.nextInt(1 + entry.maxGroupCount - entry.minGroupCount);
            IEntityLivingData data = null;
            int x = centerX + random.nextInt(sizeX);
            int z = centerZ + random.nextInt(sizeZ);
            int startX = x;
            int startZ = z;
            for (int i = 0; i < count; ++i) {
                boolean done = false;
                for (int tries = 0; !done && tries < 4; ++tries) {
                    BlockPos pos = world.getTopSolidOrLiquidBlock(new BlockPos(x, 0, z));
                    if (world.getWorldBorder().contains(pos) && onIce(world, pos)) {
                        EntityPolarBear bear = new EntityPolarBear(world);
                        bear.setLocationAndAngles((double) ((float) x + 0.5F), (double) pos.getY(), (double) ((float) z + 0.5F),
                                random.nextFloat() * 360.0F, 0.0F);
                        Event.Result result = ForgeEventFactory.canEntitySpawn(bear, world, x + 0.5F, (float) pos.getY(), z + 0.5F, false);
                        if (result != Event.Result.DENY) {
                            world.spawnEntity(bear);
                            data = bear.onInitialSpawn(world.getDifficultyForLocation(new BlockPos(bear)), data);
                            spawned++;
                            done = true;
                        }
                    }
                    x += random.nextInt(5) - random.nextInt(5);
                    for (z += random.nextInt(5) - random.nextInt(5);
                         x < centerX || x >= centerX + sizeX || z < centerZ || z >= centerZ + sizeX;
                         z = startZ + random.nextInt(5) - random.nextInt(5)) {
                        x = startX + random.nextInt(5) - random.nextInt(5);
                    }
                }
            }
        }
        return spawned;
    }

    public static List<Biome.SpawnListEntry> entries(Biome biome) {
        List<Biome.SpawnListEntry> out = new ArrayList<Biome.SpawnListEntry>();
        for (Biome.SpawnListEntry entry : biome.getSpawnableList(EnumCreatureType.CREATURE)) {
            if (entry.entityClass == EntityPolarBear.class) {
                out.add(entry);
            }
        }
        return out;
    }
}

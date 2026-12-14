package com.canoestudio.retrofutureupdateaquatic.trident;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.ModernWorlds;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.init.Biomes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class DrownedSpawning {

    public static final int OCEAN_WEIGHT = 5;
    public static final int RIVER_WEIGHT = 100;
    public static final int FROZEN_RIVER_WEIGHT = 1;

    private DrownedSpawning() {
    }

    public static void addSpawns() {
        if (!TridentContent.enabled() || !ModConfig.trident.drownedSpawn) {
            return;
        }
        List<Biome> oceans = new ArrayList<Biome>();
        List<Biome> rivers = new ArrayList<Biome>();
        List<Biome> frozenRivers = new ArrayList<Biome>();
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN)) {
                oceans.add(biome);
            } else if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER)) {
                (isFrozenRiver(biome) ? frozenRivers : rivers).add(biome);
            }
        }
        EntityRegistry.addSpawn(EntityDrowned.class, OCEAN_WEIGHT, 1, 1, EnumCreatureType.MONSTER, oceans.toArray(new Biome[0]));
        EntityRegistry.addSpawn(EntityDrowned.class, RIVER_WEIGHT, 1, 1, EnumCreatureType.MONSTER, rivers.toArray(new Biome[0]));
        EntityRegistry.addSpawn(EntityDrowned.class, FROZEN_RIVER_WEIGHT, 1, 1, EnumCreatureType.MONSTER, frozenRivers.toArray(new Biome[0]));
        RetroFutureUpdateAquatic.LOGGER.info("Drowned spawn in {} oceans, {} rivers and {} frozen rivers.",
                oceans.size(), rivers.size(), frozenRivers.size());
    }

    static boolean isFrozenRiver(Biome biome) {
        return biome == Biomes.FROZEN_RIVER || BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY);
    }

    static boolean isRiver(Biome biome) {
        return biome == Biomes.RIVER || biome == Biomes.FROZEN_RIVER || BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER);
    }

    public static boolean waterRule(World world, BlockPos pos, Biome biome, Random random) {
        return waterRule(world, pos, isRiver(biome), random);
    }

    public static boolean waterRule(World world, BlockPos pos, boolean river, Random random) {
        if (!Waterlogging.hasWater(world, pos)) {
            return false;
        }
        if (river) {
            return random.nextInt(15) == 0;
        }
        return random.nextInt(40) == 0 && pos.getY() < world.getSeaLevel() - 5;
    }

    @SubscribeEvent
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        EntityLiving entity = event.getEntityLiving() instanceof EntityLiving ? (EntityLiving) event.getEntityLiving() : null;
        if (!(entity instanceof EntityDrowned) || event.isSpawner() || event.getResult() != Event.Result.DEFAULT) {
            return;
        }
        BlockPos pos = new BlockPos(event.getX(), event.getY(), event.getZ());
        // In Caves & Cliffs' 1.18 worlds, 1.18's biome at the spot in three dimensions (its river and frozen river).
        String modern = ModernWorlds.biomeAt(event.getWorld(), pos);
        boolean river = modern != null ? modern.equals("river") || modern.equals("frozen_river")
                : isRiver(event.getWorld().getBiome(pos));
        if (!waterRule(event.getWorld(), pos, river, event.getWorld().rand)) {
            event.setResult(Event.Result.DENY);
        }
    }
}

package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Iterator;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class SquidSpawning {

    private static boolean applied;

    private SquidSpawning() {
    }

    public static boolean squidBiome(Biome biome) {
        return BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN) || BiomeDictionary.hasType(biome, BiomeDictionary.Type.RIVER);
    }

    public static void loadComplete() {
        if (!ModConfig.mechanics.squidBiomes) {
            return;
        }
        applied = true;
        int removed = 0;
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (squidBiome(biome)) {
                continue;
            }
            for (Iterator<Biome.SpawnListEntry> it = biome.getSpawnableList(EnumCreatureType.WATER_CREATURE).iterator(); it.hasNext(); ) {
                if (it.next().entityClass == EntitySquid.class) {
                    it.remove();
                    removed++;
                }
            }
        }
        RetroFutureUpdateAquatic.LOGGER.info("Squid spawn only in oceans and rivers: removed {} squid spawn entries", removed);
    }

    @SubscribeEvent
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (applied && !event.isSpawner() && event.getEntity().getClass() == EntitySquid.class
                && !squidBiome(event.getWorld().getBiome(event.getEntity().getPosition()))) {
            event.setResult(Event.Result.DENY);
        }
    }
}

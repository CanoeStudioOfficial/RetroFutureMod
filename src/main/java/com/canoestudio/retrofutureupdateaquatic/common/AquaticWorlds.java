package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds;
import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.dolphin.EntityDolphin;
import com.canoestudio.retrofutureupdateaquatic.fish.EntityAbstractFish;
import com.canoestudio.retrofutureupdateaquatic.trident.EntityDrowned;
import com.canoestudio.retrofutureupdateaquatic.turtle.EntityTurtle;

import net.minecraft.world.DimensionType;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Which worlds get this mod's plants, reefs and mobs by themselves: vanilla's dimensions and those a data pack makes.
 *
 * <p>They were chosen by biome type alone (ocean, river, beach), so another mod's dimension with such biomes got
 * them too: kelp and cod in Prehistoric Nature's seas. In current Java a mod's biome has only what its mod lists.
 * {@code oceans.moddedDimensions} brings them back. What a player builds, a spawner, an egg or a command makes works anywhere.
 */
@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class AquaticWorlds {

    private AquaticWorlds() {
    }

    /** @return true if this mod's plants generate and its mobs spawn in this world */
    public static boolean at(World world) {
        if (ModConfig.oceans.moddedDimensions) {
            return true;
        }
        int id = world.provider.getDimension();
        if (id >= -1 && id <= 1) {
            return true;
        }
        DimensionType type = world.provider.getDimensionType();
        return type == DimensionType.OVERWORLD || type == DimensionType.NETHER || type == DimensionType.THE_END || PackWorlds.makes(world);
    }

    private static boolean ours(Class<?> mob) {
        return EntityAbstractFish.class.isAssignableFrom(mob) || EntityDolphin.class.isAssignableFrom(mob)
                || EntityDrowned.class.isAssignableFrom(mob) || EntityTurtle.class.isAssignableFrom(mob);
    }

    /** The natural spawner's list, so its tries go to the dimension's own mobs. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void potentialSpawns(WorldEvent.PotentialSpawns event) {
        List<Biome.SpawnListEntry> list = event.getList();
        if (list == null || list.isEmpty() || at(event.getWorld())) {
            return;
        }
        List<Biome.SpawnListEntry> out = null;
        for (Biome.SpawnListEntry entry : list) {
            if (ours(entry.entityClass)) {
                if (out == null) {
                    out = new ArrayList<Biome.SpawnListEntry>();
                }
                out.add(entry);
            }
        }
        if (out != null) {
            list.removeAll(out);
        }
    }

    /** The animals of a new chunk come straight from the biome's list. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (!event.isSpawner() && ours(event.getEntityLiving().getClass()) && !at(event.getWorld())) {
            event.setResult(Event.Result.DENY);
        }
    }
}

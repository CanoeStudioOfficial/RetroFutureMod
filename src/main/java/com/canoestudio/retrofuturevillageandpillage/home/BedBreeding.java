package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.job.WorkstationIndex;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Set;

public final class BedBreeding {

    private static final int BED_RANGE = 48;

    @SubscribeEvent
    public void onBirth(BabyEntitySpawnEvent event) {
        if (!ModConfig.homes.enabled || !ModConfig.homes.bedsForBreeding) {
            return;
        }

        if (!(event.getParentA() instanceof EntityVillager) || event.getParentA().world.isRemote) {
            return;
        }

        // Measured from the parent, which is where the child is about to be put.
        if (!hasFreeBed((EntityVillager) event.getParentA())) {
            event.setCanceled(true);
        }
    }

    public static boolean hasFreeBed(EntityVillager villager) {
        World world = villager.world;
        BlockPos origin = new BlockPos(villager);
        Set<BlockPos> taken = HomeSite.claimsNear(villager, BED_RANGE);

        int minChunkX = (origin.getX() - BED_RANGE) >> 4;
        int maxChunkX = (origin.getX() + BED_RANGE) >> 4;
        int minChunkZ = (origin.getZ() - BED_RANGE) >> 4;
        int maxChunkZ = (origin.getZ() + BED_RANGE) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                for (BlockPos bed : WorkstationIndex.bedsIn(world, chunkX, chunkZ)) {
                    if (origin.distanceSq(bed) > (double) BED_RANGE * BED_RANGE) {
                        continue;
                    }

                    if (!taken.contains(bed) && !bed.equals(HomeSite.get(villager))
                            && com.canoestudio.retrofuturevillageandpillage.job.PoiTickets.isFreeFor(
                                    com.canoestudio.retrofuturevillageandpillage.job.PoiTickets.Kind.HOME, world, bed, villager)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }
}

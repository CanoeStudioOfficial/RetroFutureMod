package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.job.ClaimReach;
import com.canoestudio.retrofuturevillageandpillage.job.JobSite;
import com.canoestudio.retrofuturevillageandpillage.job.PoiTickets;
import com.canoestudio.retrofuturevillageandpillage.job.WorkPathing;
import com.canoestudio.retrofuturevillageandpillage.job.WorkstationIndex;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class HomeClaims {

    private static final int CLAIM_INTERVAL = 100;

    private static final int MAX_PATH_CHECKS = 6;

    private static final double EXPIRE_RANGE = 5.0D;

    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();

        if (villager.world.isRemote || !ModConfig.homes.enabled) {
            return;
        }

        // Children included. 1.14's baby schedule is IDLE, PLAY, IDLE, PLAY, REST at 12000 - the
        // same bedtime the adults keep - and a baby acquires a home the same way, so it needs a bed
        // of its own to go to.
        if (villager.getCustomer() != null) {
            return;
        }

        // Offset by entity id so a village does not run every villager's search on one tick.
        if ((villager.ticksExisted + villager.getEntityId()) % CLAIM_INTERVAL != 0) {
            return;
        }

        // 1.14's StayNearPointTask for the home, as for the job site: a minute of being unable to
        // walk to its bed and a villager gives the bed up and looks for another. Without it a bed
        // walled off after it was claimed stayed the villager's for good, and it never slept again.
        BlockPos bed = HomeSite.validated(villager);
        if (bed != null && !HomeSite.isSleeping(villager)
                && ClaimReach.givenUp(villager, ClaimReach.Claim.HOME)) {
            HomeSite.clear(villager);
            ClaimReach.reached(villager, ClaimReach.Claim.HOME);
            VillageDebug.say(villager, "bed: gave up on a bed it could not reach");
            bed = null;
        }

        // 1.14's ExpirePOITask for the home: a villager that comes within five blocks of its bed and
        // finds somebody else lying in it - a player, or another villager - lets the bed go and finds
        // another. That is how a player takes a villager's bed in 1.14: by sleeping in it first.
        if (bed != null && !HomeSite.isSleeping(villager)
                && villager.getDistanceSqToCenter(bed) <= EXPIRE_RANGE * EXPIRE_RANGE
                && HomeSite.isOccupiedByOther(villager, bed)) {
            HomeSite.clear(villager);
            VillageDebug.say(villager, "bed: someone else is sleeping in it, so it found another");
            bed = null;
        }

        if (bed == null) {
            claimNearby(villager);
        }
    }

    @Nullable
    public static BlockPos claimNearby(EntityVillager villager) {
        BlockPos best = freeBedFor(villager, false);

        if (best != null && !HomeSite.set(villager, best)) {
            best = null;
        }

        if (best != null) {
            ClaimReach.reached(villager, ClaimReach.Claim.HOME);
            VillageDebug.say(villager, "bed: claimed one at "
                    + best.getX() + ", " + best.getY() + ", " + best.getZ());
        }

        return best;
    }

    @Nullable
    public static BlockPos freeBedFor(EntityVillager villager, boolean needHeadroom) {
        World world = villager.world;
        int radius = ModConfig.homes.searchRadius;
        final BlockPos origin = new BlockPos(villager);

        Set<BlockPos> taken = HomeSite.claimsNear(villager, radius);
        BlockPos own = HomeSite.get(villager);
        List<BlockPos> candidates = new ArrayList<BlockPos>();

        int minChunkX = (origin.getX() - radius) >> 4;
        int maxChunkX = (origin.getX() + radius) >> 4;
        int minChunkZ = (origin.getZ() - radius) >> 4;
        int maxChunkZ = (origin.getZ() + radius) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                for (BlockPos pos : WorkstationIndex.bedsIn(world, chunkX, chunkZ)) {
                    // A sphere, as 1.14 searches for a home - not a cube, whose corners reach
                    // three quarters as far again as its sides.
                    if (origin.distanceSq(pos) > (double) radius * radius) {
                        continue;
                    }

                    // Held by a villager out of sight - asleep across the village, past the radius,
                    // or in a chunk that is not loaded - is still held: see PoiTickets. Its own bed
                    // is not free either, which matters to a parent finding a bed for a baby.
                    if (!taken.contains(pos) && !pos.equals(own)
                            && PoiTickets.isFreeFor(PoiTickets.Kind.HOME, world, pos, villager)
                            && (!needHeadroom || hasHeadroom(world, pos))) {
                        candidates.add(pos);
                    }
                }
            }
        }

        BlockPos best = chooseReachable(villager, origin, candidates);

        if (best == null && VillageDebug.on() && !candidates.isEmpty()) {
            VillageDebug.repeat(villager, "bed-unreachable", "bed: " + candidates.size()
                    + " free nearby but none it can walk to");
        }

        return best;
    }

    @Nullable
    private static BlockPos chooseReachable(EntityVillager villager, final BlockPos origin,
                                            List<BlockPos> candidates) {
        if (candidates.isEmpty()) {
            return null;
        }

        Collections.sort(candidates, new Comparator<BlockPos>() {
            @Override
            public int compare(BlockPos a, BlockPos b) {
                return Double.compare(origin.distanceSq(a), origin.distanceSq(b));
            }
        });

        double pathRange = WorkPathing.effectiveRange(villager);
        int asked = 0;

        for (BlockPos pos : candidates) {
            // Sorted by distance, so the first one out of the navigator's reach means the rest are.
            if (origin.distanceSq(pos) > pathRange * pathRange || asked >= MAX_PATH_CHECKS) {
                break;
            }

            asked++;

            if (canReach(villager, pos)) {
                return pos;
            }
        }

        return null;
    }

    private static boolean hasHeadroom(World world, BlockPos bed) {
        return !world.getBlockState(bed.up()).getMaterial().blocksMovement()
                && !world.getBlockState(bed.up(2)).getMaterial().blocksMovement();
    }

    private static boolean canReach(EntityVillager villager, BlockPos pos) {
        if (JobSite.isTouching(villager, pos)) {
            return true;
        }

        Path path = WorkPathing.pathTo(villager, pos);
        if (path == null) {
            return false;
        }

        PathPoint end = path.getFinalPathPoint();
        if (end == null) {
            return false;
        }

        return Math.abs(end.x - pos.getX()) <= 1
                && Math.abs(end.y - pos.getY()) <= 1
                && Math.abs(end.z - pos.getZ()) <= 1;
    }
}

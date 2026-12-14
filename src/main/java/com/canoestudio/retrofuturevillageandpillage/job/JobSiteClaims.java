package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public final class JobSiteClaims {

    private static final double FULL_CLAIM_RANGE = 2.0D;

    private static final byte ANGRY_PARTICLES = 13;
    private static final byte HAPPY_PARTICLES = 14;

    private static final int CLAIM_INTERVAL = 60;

    private static final int MAX_PATH_CHECKS = 8;


    @SubscribeEvent
    public void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntity() instanceof EntityVillager)) {
            return;
        }

        EntityVillager villager = (EntityVillager) event.getEntity();

        if (villager.world.isRemote || !ModConfig.jobs.enabled) {
            return;
        }

        // Claiming only happens awake, as in the game.
        if (villager.isChild() || villager.getCustomer() != null
                || com.canoestudio.retrofuturevillageandpillage.home.HomeSite.isSleeping(villager)) {
            return;
        }

        // Offset by the entity id so a village does not run every villager's search on one tick.
        if ((villager.ticksExisted + villager.getEntityId()) % CLAIM_INTERVAL != 0) {
            return;
        }

        update(villager);
    }

    public static void update(EntityVillager villager) {
        BlockPos site = JobSite.validated(villager);

        if (site != null) {
            if (JobSite.isAtSite(villager)) {
                ClaimReach.reached(villager, ClaimReach.Claim.JOB);
            } else if (ClaimReach.givenUp(villager, ClaimReach.Claim.JOB)
                    || (Employment.isUnemployed(villager) && JobSite.provisionalLapsed(villager))) {
                // 1.14's StayNearPointTask: a minute of being unable to walk to its workstation and
                // a villager lets it go, whether it has been there before or never once made it.
                // Holding a claim is what stops a villager searching, so a claim it can no longer
                // get to would otherwise freeze it for good.
                //
                // Recorded as failed on the way out, or the next search would pick the very same
                // block again for the very same reason - it is still the nearest - and the villager
                // would spend the rest of its life alternating between claiming and giving up.
                UnreachableSites.remember(villager, site, villager.world.getTotalWorldTime());
                JobSite.clear(villager);
                ClaimReach.reached(villager, ClaimReach.Claim.JOB);

                // The game's angry particles for a workstation the villager could not get to.
                villager.world.setEntityState(villager, ANGRY_PARTICLES);
                com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.say(villager,
                        "work: gave up on a workstation it could not reach");
                site = null;
            }
        }

        if (site == null) {
            claimNearby(villager);
        }

        takeJob(villager);
    }

    private static final double NEWS_RADIUS = 16.0D;

    private static final int MAX_WOKEN = 8;

    private static final List<Placement> PENDING = new ArrayList<Placement>();

    private static final class Placement {

        final World world;
        final BlockPos pos;

        Placement(World world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
        }
    }

    public static void onWorkstationPlaced(World world, BlockPos pos) {
        if (!ModConfig.jobs.enabled) {
            return;
        }

        // Answered next tick rather than now. A block event is announced mid-placement, with the
        // block itself down but the rest of it - the tile entity, the neighbour updates, the state
        // the block settles into - still to come. A villager asking whether it can reach a
        // workstation in that window can get an answer that stops being true a moment later, and
        // failures are remembered. Waiting one tick costs nothing anyone can perceive and means the
        // question is only ever asked about a finished world.
        PENDING.add(new Placement(world, pos));
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || PENDING.isEmpty()) {
            return;
        }

        List<Placement> due = new ArrayList<Placement>(PENDING);
        PENDING.clear();

        for (Placement placement : due) {
            offerTo(placement.world, placement.pos);
        }
    }

    private static void offerTo(World world, BlockPos pos) {
        // The grudge is about a block that is gone; this is a new one.
        UnreachableSites.forget(pos);

        if (!JobSiteRegistry.isWorkstation(world.getBlockState(pos).getBlock())) {
            // Placed and gone again inside the tick.
            return;
        }

        List<EntityVillager> nearby = villagersNear(world, pos);
        int woken = 0;

        for (EntityVillager villager : nearby) {
            if (woken >= MAX_WOKEN) {
                return;
            }

            if (villager.isChild() || villager.getCustomer() != null || JobSite.get(villager) != null) {
                continue;
            }

            woken++;
            update(villager);

            // Sorted by distance, so the first one to take it is the nearest that could - which is
            // the one that should have it. Nobody further out needs to search on this tick.
            if (pos.equals(JobSite.get(villager))) {
                return;
            }
        }
    }

    public static void onWorkstationBroken(World world, BlockPos pos) {
        if (!ModConfig.jobs.enabled) {
            return;
        }

        JobSiteTickets.releaseBlock(world, pos);

        for (EntityVillager villager : villagersNear(world, pos)) {
            if (!pos.equals(JobSite.get(villager))) {
                continue;
            }

            JobSite.clear(villager);

            if (Employment.shouldLoseJob(villager)) {
                Employment.unassign(villager);
            }
        }
    }

    private static List<EntityVillager> villagersNear(World world, final BlockPos pos) {
        List<EntityVillager> found = world.getEntitiesWithinAABB(
                EntityVillager.class, new AxisAlignedBB(pos).grow(NEWS_RADIUS));

        Collections.sort(found, new Comparator<EntityVillager>() {
            @Override
            public int compare(EntityVillager a, EntityVillager b) {
                return Double.compare(a.getDistanceSq(pos), b.getDistanceSq(pos));
            }
        });

        return found;
    }

    public static void noteUnreachable(EntityVillager villager, BlockPos site) {
        if (site != null) {
            UnreachableSites.remember(villager, site, villager.world.getTotalWorldTime());
        }
    }

    public static void onArrival(EntityVillager villager) {
        ClaimReach.reached(villager, ClaimReach.Claim.JOB);
        takeJob(villager);

        // 1.14 stamps LAST_WORKED_AT_POI from the task that uses the workstation, and golem
        // spawning reads it: a villager that has not been to work in a day and a half does not
        // count towards one. See GolemSpawner.
        com.canoestudio.retrofuturevillageandpillage.home.GolemSpawner.markWorked(villager);

        // Do the work now, while the villager is actually standing here. The goal that walked it
        // over finishes on arrival and hands it back to the other goals, so waiting for the next
        // scheduled evaluation means it has usually been led away before one comes round.
        com.canoestudio.retrofuturevillageandpillage.restock.RestockHandler.workNow(villager);
    }

    public static void takeJob(EntityVillager villager) {
        if (!Employment.isUnemployed(villager)) {
            return;
        }

        BlockPos site = JobSite.validated(villager);
        if (site == null || villager.getDistanceSqToCenter(site) > FULL_CLAIM_RANGE * FULL_CLAIM_RANGE) {
            return;
        }

        String career = JobSiteRegistry.careerForBlock(
                villager.world.getBlockState(site).getBlock());

        if (career != null && Employment.assign(villager, career)) {
            villager.world.setEntityState(villager, HAPPY_PARTICLES);
        }
    }

    @Nullable
    static BlockPos claimNearby(EntityVillager villager) {
        // Employed villagers want their own workstation; unemployed ones will take any job going.
        boolean unemployed = Employment.isUnemployed(villager);

        if (unemployed) {
            if (!ModConfig.jobs.professionsFromWorkstations) {
                return null;
            }
        } else if (!JobSiteRegistry.hasSite(villager)) {
            // A career with no workstation registered has nowhere to go, and nothing is gated on it.
            return null;
        }

        Set<Block> wanted = unemployed ? null : JobSiteRegistry.sitesFor(villager);

        World world = villager.world;
        int radius = ModConfig.jobs.searchRadius;
        BlockPos origin = new BlockPos(villager);

        // Every claim that could collide with one made here, fetched once - see JobSite.claimsNear.
        // Radius, not twice it: this is an entity search over every chunk the box touches, and at
        // twice the radius that is four times the chunks for villagers that are almost never holding
        // a claim this far inside our reach anyway.
        Set<BlockPos> taken = JobSite.claimsNear(villager, radius);

        List<BlockPos> candidates = new ArrayList<BlockPos>();
        long now = world.getTotalWorldTime();

        int minChunkX = (origin.getX() - radius) >> 4;
        int maxChunkX = (origin.getX() + radius) >> 4;
        int minChunkZ = (origin.getZ() - radius) >> 4;
        int maxChunkZ = (origin.getZ() + radius) >> 4;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {

                for (BlockPos pos : WorkstationIndex.workstationsIn(world, chunkX, chunkZ)) {
                    // The index knows the whole column, so the reach is applied here, and it is
                    // 1.14's: a sphere, the same distance in every direction. A shallow box missed
                    // a workstation two floors up or in a basement that 1.14 would have found.
                    if (origin.distanceSq(pos) > (double) radius * radius) {
                        continue;
                    }

                    if (!unemployed && !wanted.contains(world.getBlockState(pos).getBlock())) {
                        continue;
                    }

                    // Held by a villager out of sight - asleep across the village, past the radius,
                    // or in a chunk that is not loaded - is still held: see JobSiteTickets.
                    if (taken.contains(pos) || !JobSiteTickets.isFreeFor(world, pos, villager)
                            || UnreachableSites.recentlyFailed(villager, pos, now)) {
                        continue;
                    }

                    candidates.add(pos);
                }
            }
        }

        BlockPos best = chooseReachable(villager, origin, candidates, now);

        if (best != null && !JobSite.set(villager, best)) {
            best = null;
        }

        if (best != null) {
            if (unemployed) {
                JobSite.markProvisional(villager);
            }
            ClaimReach.reached(villager, ClaimReach.Claim.JOB);
            com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.say(villager,
                    "work: claimed " + villager.world.getBlockState(best).getBlock().getLocalizedName()
                            + " at " + best.getX() + ", " + best.getY() + ", " + best.getZ());
        } else if (com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.on()) {
            report(villager, unemployed, wanted, candidates.size());
        }

        return best;
    }

    private static void report(EntityVillager villager, boolean unemployed, Set<Block> wanted,
                               int candidates) {
        if (candidates == 0) {
            com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.repeat(villager, "work-none",
                    unemployed
                            ? "work: no free workstation within " + ModConfig.jobs.searchRadius + " blocks"
                            : "work: no free " + (wanted == null || wanted.isEmpty()
                                    ? "workstation" : wanted.iterator().next().getLocalizedName())
                                    + " within " + ModConfig.jobs.searchRadius + " blocks"
                                    + " (it is already employed, so only its own kind counts)");
            return;
        }

        com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.repeat(villager, "work-unreachable",
                "work: " + candidates + " free nearby but none it can walk to and touch");
    }

    @Nullable
    private static BlockPos chooseReachable(EntityVillager villager, final BlockPos origin,
                                            List<BlockPos> candidates, long now) {
        if (candidates.isEmpty()) {
            return null;
        }

        Collections.sort(candidates, new Comparator<BlockPos>() {
            @Override
            public int compare(BlockPos a, BlockPos b) {
                return Double.compare(origin.distanceSq(a), origin.distanceSq(b));
            }
        });

        // The reach a path will actually be searched with - which is the borrowed one, not what the
        // villager's attribute reads right now. Reading the attribute here was worth a bug: the
        // extension is only applied around the path call itself, so this saw the base sixteen blocks
        // and waved through every candidate further off than that without ever checking it.
        double pathRange = WorkPathing.effectiveRange(villager);
        int asked = 0;

        for (BlockPos pos : candidates) {
            // Sorted by distance, so the first one out of the navigator's reach means every one
            // after it is too. Nothing beyond here can be answered, and an unanswered question is
            // not a yes.
            if (origin.distanceSq(pos) > pathRange * pathRange) {
                break;
            }

            if (asked >= MAX_PATH_CHECKS) {
                break;
            }
            asked++;

            if (canReach(villager, pos)) {
                return pos;
            }

            UnreachableSites.remember(villager, pos, now);
        }

        return null;
    }

    private static boolean canReach(EntityVillager villager, BlockPos pos) {
        // Already there. Asking the navigator to prove a villager can walk to something it is
        // standing against is not just wasted work, it is a question that can answer no: a path to a
        // solid block is redirected upward to the first space above it, which for a workstation that
        // is not a full cube is somewhere the villager cannot stand at all. That no is then recorded
        // as a failure and the block ignored for the next minute - which is how a lectern replaced
        // under a villager's nose could end up being the one block it refused to take.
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

        // A path that cannot get there comes back stopping at the closest point it could reach, so
        // where it ends is the question, not whether one was produced at all.
        //
        // And it has to end against the block, not merely near it. Measuring that as a distance was
        // the mistake: a workstation on the far side of a wall is two blocks from where the path
        // gives up, which any working distance loose enough to let a villager stand diagonally at
        // its own workstation will happily accept. Adjacency does not have that problem - a block
        // touches its neighbour or it does not, and one block of wall is exactly what separates the
        // two cases.
        if (Math.abs(end.x - pos.getX()) > 1
                || Math.abs(end.y - pos.getY()) > 1
                || Math.abs(end.z - pos.getZ()) > 1) {
            return false;
        }

        // A path ending in a block that shares a face with the workstation has arrived, and no
        // further test can improve on that: two blocks touching have nothing between them.
        //
        // This is not a shortcut, it is a correction. The sight line below traces to the middle of
        // the workstation, and from a cramped spot - a villager pen, a hut, a glass box with the
        // workstations inside it - that ray leaves the path's block, clips the corner of a wall or
        // the workstation's own shape, and reports a wall where there is none. The villager then
        // blacklists a workstation it is standing next to, and sixty seconds later finds nothing to
        // claim at all, which is exactly the alternation of "some free but unreachable" and "none
        // free" a full pen produces.
        //
        // 1.14 has no sight line here at all - GatherPOITask asks the navigator for a path and takes
        // it if it reaches. The ray is kept only for the case it was added for, a path stopping on
        // the far side of one block of wall, which is never face-adjacent.
        if (sharesFace(end, pos)) {
            return true;
        }

        return JobSite.canTouch(villager.world,
                new Vec3d(end.x + 0.5D, end.y + villager.getEyeHeight(), end.z + 0.5D), pos);
    }

    private static boolean sharesFace(PathPoint end, BlockPos pos) {
        return Math.abs(end.x - pos.getX())
                + Math.abs(end.y - pos.getY())
                + Math.abs(end.z - pos.getZ()) == 1;
    }
}

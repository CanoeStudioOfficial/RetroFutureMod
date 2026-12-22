package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A villager's claim on a workstation.
 *
 * <h2>Where claims are kept</h2>
 * Each villager records its own claim in the data this mod already keeps on it, and
 * {@link JobSiteTickets} - 1.14's job-site tickets - decides who is allowed one: a workstation has
 * at most one holder per dimension, saved with the world.
 *
 * <p>Claims used to be kept on the villagers alone, with a block counted as taken if a villager near
 * the one searching had recorded it. That missed every owner that was asleep or wandering beyond the
 * search radius, or sitting in a chunk that was not loaded, and nothing ever noticed two villagers on
 * one block afterwards - which is how villagers came to share workstations.
 */
public final class JobSite {

    private static final String ROOT = "retrofuturevillageandpillage";
    private static final String SITE_X = "JobSiteX";
    private static final String SITE_Y = "JobSiteY";
    private static final String SITE_Z = "JobSiteZ";

    /**
     * The dimension the claim was made in. Written by every claim made through the register, so a
     * claim without it comes from a save made before the register existed - see {@link #validated}.
     */
    private static final String SITE_DIM = "JobSiteDim";

    /**
     * Set on a villager that gave up an old save's shared workstation: it keeps its profession until
     * it claims another, however long that takes, rather than paying for a conflict it never caused.
     */
    private static final String KEEP_JOB = "KeepsJobFromSharedSite";

    /** When the claim was staked, and whether the villager ever actually got there. */

    private static final int TAG_ANY_NUMBER = 99;
    private static final int TAG_COMPOUND = 10;

    private JobSite() {
    }

    private static NBTTagCompound root(EntityVillager villager) {
        return VillagerTradeData.root(villager);
    }

    /** When an unemployed villager staked its claim, for the minute it has to get there. */
    private static final String PROVISIONAL_SINCE = "JobClaimedAt";

    /** 1.14's {@code GoToPotentialJobSite}: a minute to reach a workstation before the claim lapses. */
    private static final long PROVISIONAL_TICKS = 1200L;

    /**
     * @return true once an unemployed villager has held its claim for a minute without taking the job
     *
     * <p>The wiki's rule: a villager that spots a job site claims it provisionally, and releases it "if
     * the villager cannot reach the block within 60 seconds", however the walk is going. The path-based
     * give-up clock in {@link ClaimReach} stops whenever a path is found that reaches the block, so a
     * villager wedged on a step a few blocks from its blast furnace, with a perfect path in hand, held
     * the claim for days and never looked anywhere else. A claim with no time on it - made before this
     * was recorded - starts its minute now.
     */
    public static boolean provisionalLapsed(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        long now = villager.world.getTotalWorldTime();
        if (!tag.hasKey(PROVISIONAL_SINCE, TAG_ANY_NUMBER) || tag.getLong(PROVISIONAL_SINCE) > now) {
            tag.setLong(PROVISIONAL_SINCE, now);
            return false;
        }
        return now - tag.getLong(PROVISIONAL_SINCE) > PROVISIONAL_TICKS;
    }

    /** Starts the minute an unemployed villager has to reach the workstation it just claimed. */
    static void markProvisional(EntityVillager villager) {
        root(villager).setLong(PROVISIONAL_SINCE, villager.world.getTotalWorldTime());
    }

    /** @return the villager's claimed workstation, or null if it has none. */
    @Nullable
    public static BlockPos get(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(SITE_X, TAG_ANY_NUMBER)) {
            return null;
        }
        return new BlockPos(tag.getInteger(SITE_X), tag.getInteger(SITE_Y), tag.getInteger(SITE_Z));
    }

    /**
     * Claims the workstation, if nobody else holds it.
     *
     * @return true if the villager now holds it
     */
    public static boolean set(EntityVillager villager, BlockPos pos) {
        BlockPos old = get(villager);
        if (!JobSiteTickets.take(villager.world, pos, villager)) {
            return false;
        }
        if (old != null && !old.equals(pos)) {
            JobSiteTickets.release(villager.world, old, villager);
        }
        NBTTagCompound tag = root(villager);
        tag.setInteger(SITE_X, pos.getX());
        tag.setInteger(SITE_Y, pos.getY());
        tag.setInteger(SITE_Z, pos.getZ());
        tag.setInteger(SITE_DIM, villager.world.provider.getDimension());
        tag.removeTag(KEEP_JOB);
        return true;
    }

    public static void clear(EntityVillager villager) {
        BlockPos old = get(villager);
        if (old != null) {
            JobSiteTickets.release(villager.world, old, villager);
        }
        forget(villager);
    }

    /** Drops the claim from the villager alone, leaving every register as it is. */
    private static void forget(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        tag.removeTag(PROVISIONAL_SINCE);
        tag.removeTag(SITE_X);
        tag.removeTag(SITE_Y);
        tag.removeTag(SITE_Z);
        tag.removeTag(SITE_DIM);
    }

    /**
     * @return true if the villager gave up an old save's shared workstation and has not claimed
     * another since; it does not lose its profession meanwhile.
     */
    static boolean keepsJobFromSharedSite(EntityVillager villager) {
        return root(villager).getBoolean(KEEP_JOB);
    }

    /**
     * @return the villager's claim if it is still valid, clearing and returning null if not.
     *
     * <p>A claim goes stale when the block is broken or replaced, which is entirely normal - players
     * rearrange villages. Checking on use rather than watching for block changes means no block
     * event handling and no chance of missing one.
     *
     * <p>Only checked in loaded chunks. An unloaded claim is left alone rather than being treated as
     * broken, or a villager would abandon its workstation every time the player walked away.
     */
    @Nullable
    public static BlockPos validated(EntityVillager villager) {
        BlockPos pos = get(villager);
        if (pos == null) {
            return null;
        }

        // A claim made in another dimension - a villager that arrived some way the travel event did
        // not see - is not on any block here. Dropped without asking this dimension's register, which
        // knows nothing of it; the old dimension's ticket goes when its holder is found missing.
        NBTTagCompound tag = root(villager);
        int dimension = villager.world.provider.getDimension();
        if (tag.hasKey(SITE_DIM, TAG_ANY_NUMBER) && tag.getInteger(SITE_DIM) != dimension) {
            forget(villager);
            return null;
        }

        // One holder per workstation. A claim the register gives to somebody else is not this
        // villager's and goes. Normally that is the same rule as a broken workstation: a villager
        // never traded with loses the job too, one that has been keeps it and looks for another.
        //
        // A claim with no dimension on it is from a save made before the register existed, where
        // several villagers may share one block. The first of them asked gets the ticket - the others
        // may well be unloaded, so nothing better can be decided - and losing it that way costs the
        // others nothing but the block: they keep their profession until they claim another.
        boolean legacy = !tag.hasKey(SITE_DIM, TAG_ANY_NUMBER);
        if (!JobSiteTickets.take(villager.world, pos, villager)) {
            clear(villager);
            if (legacy) {
                tag.setBoolean(KEEP_JOB, true);
            } else if (Employment.shouldLoseJob(villager)) {
                Employment.unassign(villager);
            }
            com.canoestudio.retrofuturevillageandpillage.home.VillageDebug.say(villager,
                    "work: gave up a workstation another villager holds");
            return null;
        }
        if (legacy) {
            tag.setInteger(SITE_DIM, dimension);
        }

        if (!villager.world.isBlockLoaded(pos)) {
            return pos;
        }

        // An unemployed villager's claim is on whatever workstation it is heading for, which is not
        // yet "its" block - it has no career to match against until it arrives and takes the job.
        boolean stillValid = Employment.isUnemployed(villager)
                ? JobSiteRegistry.isWorkstation(villager.world.getBlockState(pos).getBlock())
                : JobSiteRegistry.isSiteFor(villager, villager.world, pos);

        if (!stillValid) {
            clear(villager);
            return null;
        }

        return pos;
    }

    /** @return true if the villager is close enough to its workstation to be working at it. */
    public static boolean isAtSite(EntityVillager villager) {
        BlockPos pos = validated(villager);
        if (pos == null) {
            return false;
        }

        return isTouching(villager, pos);
    }

    /**
     * @return true if the villager is close enough to the block, with nothing in between
     *
     * <p>A villager standing in a block that shares a face with this one is touching it by
     * definition - two blocks that touch have nothing between them to check - so that case is
     * answered outright. It matters because the sight line is traced to the middle of the block,
     * and from directly alongside, a workstation that is not a full cube can put its own edge or a
     * neighbouring block across that line. Getting a false no there is what makes a villager stand
     * beside its workstation doing nothing.
     */
    public static boolean isTouching(EntityVillager villager, BlockPos pos) {
        if (sharesFace(new BlockPos(villager), pos)) {
            return true;
        }

        double reach = ModConfig.jobs.workingDistance;
        return centreDistanceSq(villager, pos) <= reach * reach
                && canTouch(villager.world, eyesOf(villager), pos);
    }

    /** @return true if the two blocks are face to face, which no wall can fit between. */
    private static boolean sharesFace(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX())
                + Math.abs(a.getY() - b.getY())
                + Math.abs(a.getZ() - b.getZ()) == 1;
    }

    /**
     * @return the squared distance from the villager to the middle of the block
     *
     * <h2>Why not {@code Entity.getDistanceSq(BlockPos)}</h2>
     * That measures to the block's <em>corner</em>, not its middle, so the same villager standing
     * the same one block away scores differently depending on which side it is standing on: half a
     * block on the low side, one and a half on the high side. At a generous working distance the
     * difference is lost in the slack. Tightened down to "touching" it is the whole budget, and the
     * result is a villager that can work at a block from the west but not from the east - which is
     * what made turning the distance down look like it did nothing.
     *
     * <p>Measured from the villager's feet, matching how the pathfinder thinks about which block an
     * entity is standing in, so a workstation at the same level scores half a block up rather than
     * an eye height down.
     */
    private static double centreDistanceSq(EntityVillager villager, BlockPos pos) {
        double dx = pos.getX() + 0.5D - villager.posX;
        double dy = pos.getY() + 0.5D - villager.posY;
        double dz = pos.getZ() + 0.5D - villager.posZ;

        return dx * dx + dy * dy + dz * dz;
    }

    /** @return where a villager is looking from, for the sight line below. */
    private static Vec3d eyesOf(EntityVillager villager) {
        return new Vec3d(villager.posX, villager.posY + villager.getEyeHeight(), villager.posZ);
    }

    /**
     * @return true if nothing solid stands between that point and the workstation
     *
     * <h2>Why distance alone is not enough</h2>
     * The working distance is wider than a wall is thick, so a villager standing on the far side of
     * one is within reach of a workstation it cannot touch. Put a lectern in a glass box and every
     * villager outside the box counts as standing at it - they can see it, they are two blocks from
     * it, and the only one who can actually use it is the one shut in with it.
     *
     * <p>So the question asked is whether anything is in the way. A sight line from the villager to
     * the middle of the block is traced, and anything solid it meets first - glass, a wall, a door -
     * means no. Air and blocks without a solid shape are ignored, so a fence or a carpet underfoot
     * does not count against it.
     */
    public static boolean canTouch(World world, Vec3d from, BlockPos pos) {
        Vec3d target = new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        RayTraceResult hit = world.rayTraceBlocks(from, target, false, true, false);

        return hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || pos.equals(hit.getBlockPos());
    }

    /**
     * @return every workstation claimed by another villager near this one
     *
     * <p>Gathered once before a search rather than asked per candidate. The question is the same
     * either way, but asking it per candidate means an entity lookup for every workstation the
     * search walks past, and the search grew large enough for that to matter.
     *
     * <p>The reach is generous on purpose: a villager standing outside the searched area can still
     * hold a claim inside it, and handing the same workstation to two villagers is worse than
     * looking at a few extra of them.
     */
    public static Set<BlockPos> claimsNear(EntityVillager villager, double radius) {
        AxisAlignedBB box = villager.getEntityBoundingBox().grow(radius);
        Set<BlockPos> taken = new HashSet<BlockPos>();

        for (EntityVillager other : villager.world.getEntitiesWithinAABB(EntityVillager.class, box)) {
            if (other == villager || other.isDead) {
                continue;
            }

            BlockPos claim = get(other);
            if (claim != null) {
                taken.add(claim);
            }
        }

        return taken;
    }

    /**
     * @return true if another villager has already claimed this block.
     *
     * <p>Searched over the villagers around the block rather than the whole world, because a claim
     * can only conflict with a villager close enough to use it.
     */
    public static boolean isClaimedByOther(EntityVillager villager, BlockPos pos) {
        double radius = ModConfig.jobs.searchRadius;
        AxisAlignedBB box = new AxisAlignedBB(pos).grow(radius);

        List<EntityVillager> nearby = villager.world.getEntitiesWithinAABB(EntityVillager.class, box);
        for (EntityVillager other : nearby) {
            if (other == villager || other.isDead) {
                continue;
            }

            if (pos.equals(get(other))) {
                return true;
            }
        }

        return !JobSiteTickets.isFreeFor(villager.world, pos, villager);
    }
}

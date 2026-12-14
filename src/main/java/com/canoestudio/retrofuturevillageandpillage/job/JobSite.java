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

public final class JobSite {

    private static final String ROOT = "retrofuturevillageandpillage";
    private static final String SITE_X = "JobSiteX";
    private static final String SITE_Y = "JobSiteY";
    private static final String SITE_Z = "JobSiteZ";

    private static final String SITE_DIM = "JobSiteDim";

    private static final String KEEP_JOB = "KeepsJobFromSharedSite";

    private static final int TAG_ANY_NUMBER = 99;
    private static final int TAG_COMPOUND = 10;

    private JobSite() {
    }

    private static NBTTagCompound root(EntityVillager villager) {
        return VillagerTradeData.root(villager);
    }

    private static final String PROVISIONAL_SINCE = "JobClaimedAt";

    private static final long PROVISIONAL_TICKS = 1200L;

    public static boolean provisionalLapsed(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        long now = villager.world.getTotalWorldTime();
        if (!tag.hasKey(PROVISIONAL_SINCE, TAG_ANY_NUMBER) || tag.getLong(PROVISIONAL_SINCE) > now) {
            tag.setLong(PROVISIONAL_SINCE, now);
            return false;
        }
        return now - tag.getLong(PROVISIONAL_SINCE) > PROVISIONAL_TICKS;
    }

    static void markProvisional(EntityVillager villager) {
        root(villager).setLong(PROVISIONAL_SINCE, villager.world.getTotalWorldTime());
    }

    @Nullable
    public static BlockPos get(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(SITE_X, TAG_ANY_NUMBER)) {
            return null;
        }
        return new BlockPos(tag.getInteger(SITE_X), tag.getInteger(SITE_Y), tag.getInteger(SITE_Z));
    }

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

    private static void forget(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        tag.removeTag(PROVISIONAL_SINCE);
        tag.removeTag(SITE_X);
        tag.removeTag(SITE_Y);
        tag.removeTag(SITE_Z);
        tag.removeTag(SITE_DIM);
    }

    static boolean keepsJobFromSharedSite(EntityVillager villager) {
        return root(villager).getBoolean(KEEP_JOB);
    }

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

    public static boolean isAtSite(EntityVillager villager) {
        BlockPos pos = validated(villager);
        if (pos == null) {
            return false;
        }

        return isTouching(villager, pos);
    }

    public static boolean isTouching(EntityVillager villager, BlockPos pos) {
        if (sharesFace(new BlockPos(villager), pos)) {
            return true;
        }

        double reach = ModConfig.jobs.workingDistance;
        return centreDistanceSq(villager, pos) <= reach * reach
                && canTouch(villager.world, eyesOf(villager), pos);
    }

    private static boolean sharesFace(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX())
                + Math.abs(a.getY() - b.getY())
                + Math.abs(a.getZ() - b.getZ()) == 1;
    }

    private static double centreDistanceSq(EntityVillager villager, BlockPos pos) {
        double dx = pos.getX() + 0.5D - villager.posX;
        double dy = pos.getY() + 0.5D - villager.posY;
        double dz = pos.getZ() + 0.5D - villager.posZ;

        return dx * dx + dy * dy + dz * dz;
    }

    private static Vec3d eyesOf(EntityVillager villager) {
        return new Vec3d(villager.posX, villager.posY + villager.getEyeHeight(), villager.posZ);
    }

    public static boolean canTouch(World world, Vec3d from, BlockPos pos) {
        Vec3d target = new Vec3d(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D);
        RayTraceResult hit = world.rayTraceBlocks(from, target, false, true, false);

        return hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || pos.equals(hit.getBlockPos());
    }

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

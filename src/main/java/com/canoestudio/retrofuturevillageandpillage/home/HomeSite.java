package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.job.PoiTickets;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;
import com.canoestudio.retrofuturevillageandpillage.job.JobSite;

import net.minecraft.block.BlockBed;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;

import javax.annotation.Nullable;

import java.util.HashSet;
import java.util.Set;

public final class HomeSite {

    private static final String BED_X = "HomeX";
    private static final String BED_Y = "HomeY";
    private static final String BED_Z = "HomeZ";

    private static final String BED_DIM = "HomeDim";

    private static final String SLEEPING = "Sleeping";
    private static final String LAST_SLEPT = "LastSlept";

    private static final String AWAKE_UNTIL = "AwakeUntil";

    private static final int TAG_ANY_NUMBER = 99;

    private HomeSite() {
    }

    private static NBTTagCompound root(EntityVillager villager) {
        return VillagerTradeData.root(villager);
    }

    @Nullable
    public static BlockPos get(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(BED_X, TAG_ANY_NUMBER)) {
            return null;
        }
        return new BlockPos(tag.getInteger(BED_X), tag.getInteger(BED_Y), tag.getInteger(BED_Z));
    }

    public static boolean set(EntityVillager villager, BlockPos pos) {
        BlockPos old = get(villager);
        if (!PoiTickets.take(PoiTickets.Kind.HOME, villager.world, pos, villager)) {
            return false;
        }
        if (old != null && !old.equals(pos)) {
            PoiTickets.release(PoiTickets.Kind.HOME, villager.world, old, villager);
        }
        NBTTagCompound tag = root(villager);
        tag.setInteger(BED_X, pos.getX());
        tag.setInteger(BED_Y, pos.getY());
        tag.setInteger(BED_Z, pos.getZ());
        tag.setInteger(BED_DIM, villager.world.provider.getDimension());
        return true;
    }

    public static void clear(EntityVillager villager) {
        BlockPos old = get(villager);
        if (old != null) {
            PoiTickets.release(PoiTickets.Kind.HOME, villager.world, old, villager);
        }
        NBTTagCompound tag = root(villager);
        tag.removeTag(BED_X);
        tag.removeTag(BED_Y);
        tag.removeTag(BED_Z);
        tag.removeTag(BED_DIM);
        tag.removeTag(SLEEPING);
    }

    @Nullable
    public static BlockPos validated(EntityVillager villager) {
        BlockPos pos = get(villager);
        if (pos == null) {
            return null;
        }

        // A bed claimed in another dimension - a villager that arrived some way the travel event did
        // not see - is not here. Dropped without asking this dimension's register.
        NBTTagCompound tag = root(villager);
        int dimension = villager.world.provider.getDimension();
        if (tag.hasKey(BED_DIM, TAG_ANY_NUMBER) && tag.getInteger(BED_DIM) != dimension) {
            if (isSleeping(villager)) {
                setSleeping(villager, false);
                villager.setNoGravity(false);
            }
            tag.removeTag(BED_X);
            tag.removeTag(BED_Y);
            tag.removeTag(BED_Z);
            tag.removeTag(BED_DIM);
            tag.removeTag(SLEEPING);
            return null;
        }

        // One villager per bed. A claim the register gives to somebody else is not this villager's,
        // and it looks for a free bed instead. A claim with no dimension on it is from a save made
        // before the register, where two villagers may share a bed: the first asked gets the ticket,
        // since the other may be unloaded, and the other simply finds another bed.
        boolean legacy = !tag.hasKey(BED_DIM, TAG_ANY_NUMBER);
        if (!PoiTickets.take(PoiTickets.Kind.HOME, villager.world, pos, villager)) {
            evict(villager, pos);
            VillageDebug.say(villager, "bed: gave up a bed another villager holds");
            return null;
        }
        if (legacy) {
            tag.setInteger(BED_DIM, dimension);
        }

        if (!villager.world.isBlockLoaded(pos)) {
            return pos;
        }

        if (!isBed(villager.world.getBlockState(pos))) {
            evict(villager, pos);
            return null;
        }

        return pos;
    }

    private static void evict(EntityVillager villager, BlockPos bed) {
        boolean wasSleeping = isSleeping(villager);

        if (wasSleeping) {
            setSleeping(villager, false);
            villager.setNoGravity(false);
        }

        clear(villager);

        if (wasSleeping && !villager.world.isRemote) {
            SleepSync.broadcastAwake(villager, bed);
            VillageDebug.say(villager, "sleep: bed was broken");
        }
    }

    public static boolean isBed(IBlockState state) {
        return state.getBlock() instanceof BlockBed
                && state.getValue(BlockBed.PART) == BlockBed.EnumPartType.HEAD;
    }

    public static EnumFacing facingOf(IBlockState state) {
        return state.getBlock() instanceof BlockBed
                ? state.getValue(BlockBed.FACING)
                : EnumFacing.NORTH;
    }

    public static boolean isSleeping(EntityVillager villager) {
        return root(villager).getBoolean(SLEEPING);
    }

    public static void setSleeping(EntityVillager villager, boolean sleeping) {
        NBTTagCompound tag = root(villager);
        tag.setBoolean(SLEEPING, sleeping);

        if (!sleeping) {
            tag.setLong(LAST_SLEPT, villager.world.getTotalWorldTime());
        }
    }

    public static boolean sleptWithin(EntityVillager villager, long ticks) {
        if (isSleeping(villager)) {
            return true;
        }

        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(LAST_SLEPT, TAG_ANY_NUMBER)) {
            return false;
        }

        return villager.world.getTotalWorldTime() - tag.getLong(LAST_SLEPT) < ticks;
    }

    public static void disturb(EntityVillager villager, int ticks) {
        if (!isSleeping(villager)) {
            return;
        }

        setSleeping(villager, false);
        villager.setNoGravity(false);

        root(villager).setLong(AWAKE_UNTIL, villager.world.getTotalWorldTime() + ticks);

        SleepSync.broadcast(villager);
    }

    public static boolean isDisturbed(EntityVillager villager) {
        NBTTagCompound tag = root(villager);
        if (!tag.hasKey(AWAKE_UNTIL, TAG_ANY_NUMBER)) {
            return false;
        }

        return villager.world.getTotalWorldTime() < tag.getLong(AWAKE_UNTIL);
    }

    @Nullable
    public static EntityVillager sleeperIn(net.minecraft.world.World world, BlockPos bed) {
        AxisAlignedBB box = new AxisAlignedBB(bed).grow(2.0D);

        for (EntityVillager villager
                : world.getEntitiesWithinAABB(EntityVillager.class, box)) {
            if (isSleeping(villager) && bed.equals(get(villager))) {
                return villager;
            }
        }

        return null;
    }

    public static boolean isOccupiedByOther(EntityVillager villager, BlockPos bed) {
        IBlockState state = villager.world.getBlockState(bed);
        if (state.getBlock() instanceof BlockBed && state.getValue(BlockBed.OCCUPIED)) {
            return true;
        }

        EntityVillager sleeper = sleeperIn(villager.world, bed);
        return sleeper != null && sleeper != villager;
    }

    public static boolean isAtBed(EntityVillager villager) {
        BlockPos pos = validated(villager);
        return pos != null && JobSite.isTouching(villager, pos);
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
        double radius = ModConfig.homes.searchRadius;
        AxisAlignedBB box = new AxisAlignedBB(pos).grow(radius);

        for (EntityVillager other : villager.world.getEntitiesWithinAABB(EntityVillager.class, box)) {
            if (other != villager && !other.isDead && pos.equals(get(other))) {
                return true;
            }
        }

        return !PoiTickets.isFreeFor(PoiTickets.Kind.HOME, villager.world, pos, villager);
    }
}

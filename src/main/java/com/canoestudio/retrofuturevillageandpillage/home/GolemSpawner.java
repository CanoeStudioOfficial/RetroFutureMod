package com.canoestudio.retrofuturevillageandpillage.home;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.data.VillagerTradeData;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

public final class GolemSpawner {

    private static final long SLEPT_WITHIN = 24000L;
    private static final long GOLEM_SEEN_WITHIN = 600L;
    private static final double NEIGHBOUR_RANGE = 10.0D;
    private static final int COUNT_LIMIT = 5;

    public static final int PANIC_REQUIREMENT = 3;
    public static final int GOSSIP_REQUIREMENT = 5;

    private static final String GOLEM_SEEN = "GolemLastSeen";
    private static final String LAST_WORKED = "LastWorkedAtSite";

    private static final int TAG_ANY_NUMBER = 99;

    private GolemSpawner() {
    }

    public static void tryToSpawn(EntityVillager villager, int required) {
        if (!ModConfig.homes.enabled || !ModConfig.homes.golemSpawning) {
            return;
        }

        long now = villager.world.getTotalWorldTime();

        if (!isEligible(villager, now)) {
            if (VillageDebug.on()) {
                VillageDebug.say(villager, "golem: not eligible - " + reasonNotEligible(villager, now));
            }
            return;
        }

        AxisAlignedBB box = villager.getEntityBoundingBox().grow(NEIGHBOUR_RANGE);
        List<EntityVillager> nearby =
                villager.world.getEntitiesWithinAABB(EntityVillager.class, box);

        int eligible = 0;
        for (EntityVillager other : nearby) {
            if (isEligible(other, now) && ++eligible >= COUNT_LIMIT) {
                break;
            }
        }

        if (eligible < required) {
            VillageDebug.say(villager, "golem: " + eligible + "/" + required
                    + " eligible villagers nearby - no spawn");
            return;
        }

        EntityIronGolem golem = spawn(villager);

        if (golem == null) {
            VillageDebug.say(villager, "golem: " + eligible + "/" + required
                    + " eligible, but nowhere to put one");
            return;
        }

        VillageDebug.say(villager, "golem: spawned at "
                + golem.getPosition().getX() + ", " + golem.getPosition().getY()
                + ", " + golem.getPosition().getZ());

        {
            // Everyone nearby, not only the ones that counted - 1.14 marks the whole crowd.
            for (EntityVillager other : nearby) {
                markGolemSeen(other, now);
            }
        }
    }

    private static String reasonNotEligible(EntityVillager villager, long now) {
        if (villager.isChild()) {
            return "still a child";
        }
        if (!HomeSite.sleptWithin(villager, SLEPT_WITHIN)) {
            return HomeSite.get(villager) == null
                    ? "has no bed, so has never slept"
                    : "has not slept in the last " + SLEPT_WITHIN + " ticks";
        }
        if (hasSeenGolemRecently(villager, now)) {
            return "saw a golem in the last " + GOLEM_SEEN_WITHIN + " ticks";
        }
        return "unknown";
    }

    public static boolean isEligible(EntityVillager villager, long now) {
        if (villager.isChild()) {
            return false;
        }

        if (!HomeSite.sleptWithin(villager, SLEPT_WITHIN)) {
            return false;
        }

        return !hasSeenGolemRecently(villager, now);
    }

    public static void markWorked(EntityVillager villager) {
        VillagerTradeData.root(villager)
                .setLong(LAST_WORKED, villager.world.getTotalWorldTime());
    }

    public static boolean workedWithin(EntityVillager villager, long ticks) {
        NBTTagCompound tag = VillagerTradeData.root(villager);
        if (!tag.hasKey(LAST_WORKED, TAG_ANY_NUMBER)) {
            return false;
        }

        return villager.world.getTotalWorldTime() - tag.getLong(LAST_WORKED) < ticks;
    }

    private static boolean hasSeenGolemRecently(EntityVillager villager, long now) {
        NBTTagCompound tag = VillagerTradeData.root(villager);
        if (!tag.hasKey(GOLEM_SEEN, TAG_ANY_NUMBER)) {
            return false;
        }

        return now - tag.getLong(GOLEM_SEEN) <= GOLEM_SEEN_WITHIN;
    }

    public static void markGolemSeen(EntityVillager villager, long now) {
        VillagerTradeData.root(villager).setLong(GOLEM_SEEN, now);
    }

    private static EntityIronGolem spawn(EntityVillager villager) {
        World world = villager.world;
        BlockPos origin = new BlockPos(villager);

        for (int attempt = 0; attempt < 10; attempt++) {
            int dx = world.rand.nextInt(16) - 8;
            int dz = world.rand.nextInt(16) - 8;
            int dy = 6;
            boolean grounded = false;

            for (int step = 0; step >= -12; step--) {
                BlockPos probe = origin.add(dx, dy + step, dz);

                boolean open = world.isAirBlock(probe)
                        || world.getBlockState(probe).getMaterial().isLiquid();

                if (open && world.getBlockState(probe.down()).getMaterial().isOpaque()) {
                    dy += step;
                    grounded = true;
                    break;
                }
            }

            // No ground in this column: the game gives up on it rather than trying the top.
            if (!grounded) {
                continue;
            }

            BlockPos at = origin.add(dx, dy, dz);
            EntityIronGolem golem = new EntityIronGolem(world);

            golem.setPlayerCreated(false);
            golem.setLocationAndAngles(at.getX() + 0.5D, at.getY(), at.getZ() + 0.5D, 0.0F, 0.0F);

            if (golem.getCanSpawnHere() && fits(world, golem, at)) {
                world.spawnEntity(golem);
                return golem;
            }

            golem.setDead();
        }

        return null;
    }

    private static boolean fits(World world, EntityIronGolem golem, BlockPos at) {
        for (int up = 0; up < 3; up++) {
            BlockPos pos = at.up(up);
            IBlockState state = world.getBlockState(pos);

            if (up > 0 && state.getMaterial().isLiquid()) {
                return false;
            }
            if (state.canProvidePower() || state.getBlock() instanceof BlockRailBase) {
                return false;
            }
            if (state.getCollisionBoundingBox(world, pos) != Block.NULL_AABB) {
                return false;
            }
        }

        return world.getCollisionBoxes(golem, golem.getEntityBoundingBox()).isEmpty()
                && world.checkNoEntityCollision(golem.getEntityBoundingBox(), golem);
    }
}

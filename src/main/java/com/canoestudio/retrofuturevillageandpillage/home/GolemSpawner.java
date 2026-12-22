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

/**
 * The game's iron golem spawning.
 *
 * <h2>The rules</h2>
 * A villager counts towards a golem only if all of this holds:
 *
 * <ul>
 *   <li>it is grown</li>
 *   <li>it has slept within the last 24000 ticks</li>
 *   <li>it has not been near a golem in the last 600 ticks</li>
 * </ul>
 *
 * <p>A job does not come into it. 1.14 also asked for a profession and a recent shift at work; the
 * game since asks only for sleep, and nitwits and unemployed villagers count like anyone else.
 *
 * <p>When one of them tries, it counts the eligible villagers within ten blocks - 1.14 stops
 * counting at five - and spawns a golem if there are enough. A panicking villager needs three; two
 * villagers gossiping need five. On success <em>every</em> villager nearby is marked as having seen
 * a golem, not merely the ones that counted, which is the thirty-second cooldown that stops a
 * frightened village producing a wall of them.
 *
 * <p>The sleeping condition is the whole reason iron golem farms are built the way they are, and
 * it is why this had to wait for beds: a villager that cannot reach a bed never qualifies, however
 * frightened it is.
 */
public final class GolemSpawner {

    /** The game's constants, named. */
    private static final long SLEPT_WITHIN = 24000L;
    private static final long GOLEM_SEEN_WITHIN = 600L;
    private static final double NEIGHBOUR_RANGE = 10.0D;
    private static final int COUNT_LIMIT = 5;

    /** How many villagers a frightened one needs beside it, and how many gossiping ones need. */
    public static final int PANIC_REQUIREMENT = 3;
    public static final int GOSSIP_REQUIREMENT = 5;

    private static final String GOLEM_SEEN = "GolemLastSeen";
    private static final String LAST_WORKED = "LastWorkedAtSite";

    private static final int TAG_ANY_NUMBER = 99;

    private GolemSpawner() {
    }

    /**
     * Tries to bring an iron golem into the world on this villager's behalf.
     *
     * @param required how many eligible villagers must be nearby, including this one
     */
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

    /**
     * @return which of 1.14's four conditions this villager is failing
     *
     * <p>Only ever built for a debug line. The conditions are cheap to test but invisible from
     * outside, and "not eligible" on its own tells a tester nothing they can act on.
     */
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

    /**
     * The game's test for a villager that counts towards a golem: grown, slept in the last twenty
     * minutes, and not near a golem recently. That is all - a job, or having been to work, does not
     * come into it, so nitwits and unemployed villagers count as much as anyone. (1.14 asked for a
     * profession and a recent shift at work as well; the game no longer does.)
     */
    public static boolean isEligible(EntityVillager villager, long now) {
        if (villager.isChild()) {
            return false;
        }

        if (!HomeSite.sleptWithin(villager, SLEPT_WITHIN)) {
            return false;
        }

        return !hasSeenGolemRecently(villager, now);
    }

    /**
     * Records that this villager was at its job site.
     *
     * <p>1.14 stamps {@code LAST_WORKED_AT_POI} from the task that has a villager use its
     * workstation, which is the same moment this mod restocks from.
     */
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

    /**
     * Looks for somewhere to put a golem, and puts one there.
     *
     * <p>1.14's search exactly: ten attempts, each at a random offset within eight blocks, scanning
     * down from six above the villager to twelve below for a space with solid ground under it. A
     * candidate is only used if the golem both fits and is allowed to spawn there, so a golem never
     * appears inside a wall or on top of a player.
     */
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

    /**
     * The game's golem obstruction test, in place of 1.12.2's {@code isNotColliding}.
     *
     * <p>1.12.2 refuses a mob with any liquid in its box. The game lets a golem stand in water - only
     * the two blocks above its feet must be dry - which is what the water streams on iron farm floors
     * rely on. None of the three blocks may be solid, a power source or a rail, and nothing may be in
     * the way.
     */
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

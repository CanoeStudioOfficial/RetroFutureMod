package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.pathfinding.Path;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import javax.annotation.Nullable;

import java.util.UUID;

public final class WorkPathing {

    private static final UUID REACH = UUID.fromString("7b1d5a4e-9c2f-4a30-8d61-2f9b0c7e4a11");

    private WorkPathing() {
    }

    public enum Walk {
        REACHES,
        PARTIAL,
        WAITING,
        NONE;

        public boolean moving() {
            return this != NONE;
        }

        public boolean answered() {
            return this != WAITING;
        }
    }

    private static final double MARGIN = 8.0D;

    @Nullable
    public static Path pathTo(EntityVillager villager, BlockPos pos) {
        if (!ModConfig.jobs.extendPathfindingRange) {
            // Exactly as vanilla 1.12 pathfinds, as the config switch promises.
            return villager.getNavigator().getPathToPos(pos);
        }

        return LongPathFinder.find(villager, pos, (float) effectiveRange(villager));
    }

    public static boolean arrives(@Nullable Path path, BlockPos pos) {
        net.minecraft.pathfinding.PathPoint end = path == null ? null : path.getFinalPathPoint();

        return end != null && Math.abs(end.x - pos.getX()) <= 1
                && Math.abs(end.y - pos.getY()) <= 1 && Math.abs(end.z - pos.getZ()) <= 1;
    }

    public static Walk walk(EntityVillager villager, BlockPos pos, double speed) {
        // A path is only searched from the ground (PathNavigateGround's rule, and 1.14's). Asked in
        // the air, the old answer was "no way at all", which sent a villager hopping up a step towards
        // its workstation off to do something else for ten seconds and started its can't-reach clock.
        // 1.14 simply asks again on a later tick.
        if (!villager.onGround && !villager.isRiding() && !villager.isInWater() && !villager.isInLava()) {
            return Walk.WAITING;
        }

        Path path = pathTo(villager, pos);

        if (path != null && follow(villager, path, speed)) {
            if (arrives(path, pos)) {
                return Walk.REACHES;
            }

            // A path that ends where the villager already stands goes nowhere; treat it as none.
            net.minecraft.pathfinding.PathPoint end = path.getFinalPathPoint();
            if (end != null && end.distanceToSquared(new net.minecraft.pathfinding.PathPoint(
                    MathHelper.floor(villager.posX), MathHelper.floor(villager.posY),
                    MathHelper.floor(villager.posZ))) > 1.0F) {
                return Walk.PARTIAL;
            }

            villager.getNavigator().clearPath();
        }

        Vec3d towards = RandomPositionGenerator.findRandomTargetBlockTowards(villager, 10, 7,
                new Vec3d(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D));

        if (towards != null && villager.getNavigator().tryMoveToXYZ(towards.x, towards.y, towards.z, speed)) {
            return Walk.PARTIAL;
        }

        return Walk.NONE;
    }

    public static boolean walkTo(EntityVillager villager, BlockPos pos, double speed) {
        Path path = pathTo(villager, pos);

        if (!arrives(path, pos)) {
            return false;
        }

        return follow(villager, path, speed);
    }

    public static boolean follow(EntityVillager villager, Path path, double speed) {
        if (!villager.getNavigator().setPath(path, speed)) {
            return false;
        }
        try {
            TARGET_POS.set(villager.getNavigator(), null);
        } catch (Exception ignored) {
            // A navigator some other mod replaced: nothing to forget.
        }
        return true;
    }

    private static final java.lang.reflect.Field TARGET_POS = net.minecraftforge.fml.common.ObfuscationReflectionHelper
            .findField(net.minecraft.pathfinding.PathNavigate.class, "field_188564_r");

    public static void removeStale(EntityVillager villager) {
        IAttributeInstance range = villager.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);

        if (range != null && range.getModifier(REACH) != null) {
            range.removeModifier(REACH);
        }
    }

    public static double effectiveRange(EntityVillager villager) {
        IAttributeInstance range = villager.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE);
        double base = range == null ? 16.0D : range.getAttributeValue();

        if (!ModConfig.jobs.extendPathfindingRange) {
            return base;
        }

        return Math.max(base, Math.max(ModConfig.jobs.searchRadius, ModConfig.homes.searchRadius) + MARGIN);
    }
}

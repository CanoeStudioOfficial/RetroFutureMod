package com.canoestudio.retrofuturevillageandpillage.job;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.UUID;

public final class JobSiteTickets {

    private JobSiteTickets() {
    }

    @Nullable
    public static UUID holder(World world, BlockPos pos) {
        return PoiTickets.holder(PoiTickets.Kind.JOB, world, pos);
    }

    public static boolean isFreeFor(World world, BlockPos pos, EntityVillager villager) {
        return PoiTickets.isFreeFor(PoiTickets.Kind.JOB, world, pos, villager);
    }

    public static boolean take(World world, BlockPos pos, EntityVillager villager) {
        return PoiTickets.take(PoiTickets.Kind.JOB, world, pos, villager);
    }

    public static void release(World world, BlockPos pos, EntityVillager villager) {
        PoiTickets.release(PoiTickets.Kind.JOB, world, pos, villager);
    }

    public static void releaseBlock(World world, BlockPos pos) {
        PoiTickets.releaseBlock(PoiTickets.Kind.JOB, world, pos);
    }

    public static void reloadForTest(World world) {
        PoiTickets.reloadForTest(world);
    }

    public static void forgetForTest(World world) {
        PoiTickets.forgetForTest(world);
    }
}

package com.canoestudio.retrofuturegamedrops.sulfurcaves;

import com.canoestudio.retrofuturecore.worldgen.DeferredPlacement;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.Random;

final class Deferred {

    static final ResourceLocation SPIKE = new ResourceLocation(RetroFutureGameDrops.MOD_ID, "sulfur_spike");
    static final ResourceLocation TUFF = new ResourceLocation(RetroFutureGameDrops.MOD_ID, "sulfur_spring_tuff");

    static final int SPIKE_REACH = 3;
    static final int SPIKE_HEIGHT = 15;

    private Deferred() {
    }

    static void register() {
        DeferredPlacement.register(SPIKE, Deferred::placeSpike);
        DeferredPlacement.register(TUFF, Deferred::placeTuff);
    }

    static void spike(World world, BlockPos p, long seed) {
        NBTTagCompound data = pos(p);
        data.setLong("Seed", seed);
        DeferredPlacement.queue(world, SPIKE, p.add(-SPIKE_REACH, -SPIKE_HEIGHT, -SPIKE_REACH),
                p.add(SPIKE_REACH, SPIKE_HEIGHT, SPIKE_REACH), data);
    }

    static void tuff(World world, BlockPos p) {
        DeferredPlacement.queue(world, TUFF, p.down(4), p, pos(p));
    }

    private static NBTTagCompound pos(BlockPos p) {
        NBTTagCompound data = new NBTTagCompound();
        data.setInteger("X", p.getX());
        data.setInteger("Y", p.getY());
        data.setInteger("Z", p.getZ());
        return data;
    }

    private static BlockPos pos(NBTTagCompound data) {
        return new BlockPos(data.getInteger("X"), data.getInteger("Y"), data.getInteger("Z"));
    }

    private static boolean live(World world) {
        return SulfurCaves.generates(world) && SulfurCavesContent.blocksPresent();
    }

    static void placeSpike(WorldServer world, BlockPos min, BlockPos max, NBTTagCompound data) {
        if (!live(world)) {
            return;
        }
        Features f = new Features(world, min.getX(), min.getZ(), max.getX() + 1, max.getZ() + 1, new Random(data.getLong("Seed")));
        BlockPos p = pos(data);
        if (!f.inSulfurCaves(p)) {
            return;
        }
        f.single(p, f.rand.nextInt(2) == 0);
        f.settleSpikes();
    }

    static void placeTuff(WorldServer world, BlockPos min, BlockPos max, NBTTagCompound data) {
        if (!live(world)) {
            return;
        }
        Features f = new Features(world, min.getX(), min.getZ(), max.getX() + 1, max.getZ() + 1, new Random(0L));
        BlockPos p = f.scan(pos(data), EnumFacing.DOWN, 4, Features.Scan.ANY, Features.Scan.GROUND);
        if (p != null && f.ground(p)) {
            f.set(p, SulfurCavesContent.tuff());
        }
    }
}

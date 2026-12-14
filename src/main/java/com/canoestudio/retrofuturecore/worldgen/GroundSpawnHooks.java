package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.biome.Biome;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class GroundSpawnHooks {

    private GroundSpawnHooks() {
    }

    public static boolean feet(boolean valid, World world, BlockPos pos) {
        return valid && !Waterlogging.hasWater(world, pos);
    }

    public static boolean head(boolean valid, World world, BlockPos pos) {
        return valid && !Waterlogging.hasWater(world, pos.up());
    }

    private static final Map<Class<?>, float[]> SIZES = new ConcurrentHashMap<Class<?>, float[]>();
    private static final float[] UNKNOWN = new float[0];

    public static boolean worldGenSpot(EntityLiving.SpawnPlacementType type, World world, BlockPos pos, Biome.SpawnListEntry entry) {
        if (!WorldEntitySpawner.canCreatureTypeSpawnAtLocation(type, world, pos)) {
            return false;
        }
        float[] size = entry == null ? UNKNOWN : size(entry, world);
        return size == UNKNOWN || !collides(world, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, size[0], size[1]);
    }

    private static float[] size(Biome.SpawnListEntry entry, World world) {
        float[] size = SIZES.get(entry.entityClass);
        if (size == null) {
            try {
                EntityLiving mob = entry.newInstance(world);
                size = mob == null ? UNKNOWN : new float[] {mob.width, mob.height};
            } catch (Exception e) {
                size = UNKNOWN; // performWorldGenSpawning reports the same failure itself
            }
            SIZES.put(entry.entityClass, size);
        }
        return size;
    }

    static boolean collides(World world, double x, double y, double z, float width, float height) {
        double half = width / 2.0D;
        AxisAlignedBB box = new AxisAlignedBB(x - half, y, z - half, x + half, y + height, z + half);
        List<AxisAlignedBB> hits = new ArrayList<AxisAlignedBB>(2);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int maxX = MathHelper.ceil(box.maxX);
        int maxY = MathHelper.ceil(box.maxY);
        int maxZ = MathHelper.ceil(box.maxZ);
        // One block lower than the box too: fences and walls reach up into it.
        for (int bx = MathHelper.floor(box.minX); bx < maxX; bx++) {
            for (int bz = MathHelper.floor(box.minZ); bz < maxZ; bz++) {
                for (int by = MathHelper.floor(box.minY) - 1; by < maxY; by++) {
                    pos.setPos(bx, by, bz);
                    if (!world.isBlockLoaded(pos, false)) {
                        continue;
                    }
                    IBlockState state = world.getBlockState(pos);
                    state.addCollisionBoxToList(world, pos, box, hits, null, false);
                    if (!hits.isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}

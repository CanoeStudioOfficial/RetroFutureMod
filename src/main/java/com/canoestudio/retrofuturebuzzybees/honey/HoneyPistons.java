package com.canoestudio.retrofuturebuzzybees.honey;

import net.minecraft.entity.Entity;
import net.minecraft.entity.MoverType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityPiston;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class HoneyPistons {

    private static final Map<World, List<TileEntityPiston>> MOVING = Collections.synchronizedMap(new WeakHashMap<World, List<TileEntityPiston>>());

    private static final java.lang.reflect.Field PROGRESS =
            net.minecraftforge.fml.relauncher.ReflectionHelper.findField(TileEntityPiston.class, "progress", "field_145873_m");

    private HoneyPistons() {
    }

    static float progress(TileEntityPiston piston) {
        try {
            return PROGRESS.getFloat(piston);
        } catch (IllegalAccessException e) {
            return 1.0F;
        }
    }

    public static void before(World world) {
        if (HoneyContent.honeyBlock == null) {
            return;
        }
        List<TileEntityPiston> found = null;
        List<TileEntity> tiles = world.loadedTileEntityList;
        for (int i = 0; i < tiles.size(); i++) {
            TileEntity tile = tiles.get(i);
            if (!(tile instanceof TileEntityPiston)) {
                continue;
            }
            TileEntityPiston piston = (TileEntityPiston) tile;
            if (piston.getPistonState().getBlock() != HoneyContent.honeyBlock || progress(piston) >= 1.0F) {
                continue;
            }
            if (found == null) {
                found = new ArrayList<TileEntityPiston>();
            }
            found.add(piston);
            carry(world, piston);
        }
        if (found == null) {
            MOVING.remove(world);
        } else {
            MOVING.put(world, found);
        }
    }

    public static void after(World world) {
        List<TileEntityPiston> pistons = MOVING.remove(world);
        if (pistons == null) {
            return;
        }
        for (TileEntityPiston piston : pistons) {
            EnumFacing dir = direction(piston);
            AxisAlignedBB around = box(piston, progress(piston)).grow(1.0D);
            for (Entity entity : world.getEntitiesWithinAABBExcludingEntity(null, around)) {
                switch (dir.getAxis()) {
                    case X:
                        if (entity.motionX == dir.getXOffset()) {
                            entity.motionX = 0.0D;
                        }
                        break;
                    case Y:
                        if (entity.motionY == dir.getYOffset()) {
                            entity.motionY = 0.0D;
                        }
                        break;
                    default:
                        if (entity.motionZ == dir.getZOffset()) {
                            entity.motionZ = 0.0D;
                        }
                }
            }
        }
    }

    private static void carry(World world, TileEntityPiston piston) {
        EnumFacing dir = direction(piston);
        if (!dir.getAxis().isHorizontal()) {
            return;
        }
        float progress = progress(piston);
        double step = Math.min(progress + 0.5F, 1.0F) - progress;
        if (step <= 0.0D) {
            return;
        }
        // Above the honey's 15/16 top, up to half a block over the block above it (1.15's box).
        net.minecraft.util.math.Vec3d at = offset(piston, progress);
        AxisAlignedBB top = new AxisAlignedBB(0.0D, 15.0D / 16, 0.0D, 1.0D, 1.5000000999999998D, 1.0D)
                .offset(at.x, at.y, at.z);
        for (Entity entity : world.getEntitiesWithinAABBExcludingEntity(null, top)) {
            if (entity.onGround && entity.posX >= top.minX && entity.posX <= top.maxX
                    && entity.posZ >= top.minZ && entity.posZ <= top.maxZ
                    && entity.getPushReaction() == net.minecraft.block.material.EnumPushReaction.NORMAL) {
                entity.move(MoverType.PISTON, step * dir.getXOffset(), 0.0D, step * dir.getZOffset());
            }
        }
    }

    static EnumFacing direction(TileEntityPiston piston) {
        return piston.isExtending() ? piston.getFacing() : piston.getFacing().getOpposite();
    }

    private static net.minecraft.util.math.Vec3d offset(TileEntityPiston piston, float progress) {
        double along = piston.isExtending() ? progress - 1.0F : 1.0F - progress;
        EnumFacing facing = piston.getFacing();
        BlockPos pos = piston.getPos();
        return new net.minecraft.util.math.Vec3d(pos.getX() + along * facing.getXOffset(),
                pos.getY() + along * facing.getYOffset(), pos.getZ() + along * facing.getZOffset());
    }

    private static AxisAlignedBB box(TileEntityPiston piston, float progress) {
        net.minecraft.util.math.Vec3d at = offset(piston, progress);
        return new AxisAlignedBB(0, 0, 0, 1, 1, 1).offset(at.x, at.y, at.z);
    }
}

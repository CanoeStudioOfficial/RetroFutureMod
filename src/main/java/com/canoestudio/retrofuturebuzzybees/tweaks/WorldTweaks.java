package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.ModConfig;
import com.canoestudio.retrofuturebuzzybees.honey.BlockHoney;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.init.Blocks;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import javax.annotation.Nullable;

public final class WorldTweaks {

    private WorldTweaks() {
    }

    // -------------------------------------------------------------------------------------- P7 portals

    public static int portalSearchTop(World world) {
        int actual = world.getActualHeight();
        if (!Tweaks.on() || !ModConfig.tweaks.portalLinkHeight) {
            return actual;
        }
        return Math.max(actual, world.getHeight());
    }

    // ------------------------------------------------------------------------------------------ P8 lava

    static final PathNodeType HONEY = PathNodeType.DANGER_OTHER;

    @Nullable
    public static PathNodeType neighbors(IBlockAccess world, int x, int y, int z, PathNodeType type, @Nullable EntityLiving entity) {
        if (type == PathNodeType.WALKABLE && y >= 1 && world.getBlockState(new BlockPos(x, y - 1, z)).getBlock() instanceof BlockHoney) {
            return HONEY;
        }
        if (!Tweaks.on() || !ModConfig.tweaks.lavaPathing) {
            return null;
        }
        if (type != PathNodeType.WALKABLE) {
            return type;
        }
        BlockPos.PooledMutableBlockPos at = BlockPos.PooledMutableBlockPos.retain();
        try {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dz == 0) {
                            continue;
                        }
                        IBlockState state = world.getBlockState(at.setPos(x + dx, y + dy, z + dz));
                        Block block = state.getBlock();
                        PathNodeType own = block.getAiPathNodeType(state, world, at, entity);
                        if (block == Blocks.CACTUS || own == PathNodeType.DAMAGE_CACTUS) {
                            type = PathNodeType.DANGER_CACTUS;
                        } else if (block == Blocks.FIRE || state.getMaterial() == Material.LAVA || own == PathNodeType.DAMAGE_FIRE) {
                            type = PathNodeType.DANGER_FIRE;
                        } else if (own == PathNodeType.DAMAGE_OTHER) {
                            type = PathNodeType.DANGER_OTHER;
                        }
                    }
                }
            }
        } finally {
            at.release();
        }
        return type;
    }

    // -------------------------------------------------------------------------------------- P9 farmland

    public static boolean killsFarmland(IBlockState above) {
        if (!above.getMaterial().isSolid()) {
            return false;
        }
        return !(Tweaks.on() && ModConfig.tweaks.farmlandPistons && above.getBlock() instanceof BlockPistonMoving);
    }
}

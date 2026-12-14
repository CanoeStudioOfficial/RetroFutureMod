package com.canoestudio.retrofuturelushcave.axolotl;

import com.canoestudio.retrofuturelushcave.common.CaveRegions;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public interface AxolotlHabitat {

    boolean canSpawnAt(World world, BlockPos pos);

    final class LushCaves implements AxolotlHabitat {
        @Override
        public boolean canSpawnAt(World world, BlockPos pos) {
            return CaveRegions.lush(world, pos.getX(), pos.getY(), pos.getZ()) && CaveRegions.underground(world, pos);
        }
    }

    final class DarkUndergroundWater implements AxolotlHabitat {
        @Override
        public boolean canSpawnAt(World world, BlockPos pos) {
            return pos.getY() < world.getTopSolidOrLiquidBlock(pos).getY() && world.getLightFromNeighbors(pos) == 0;
        }
    }
}

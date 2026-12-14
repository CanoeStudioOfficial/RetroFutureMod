package com.canoestudio.retrofuturelushcave.lush;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import com.canoestudio.retrofuturelushcave.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

public final class Soil {

    private Soil() {
    }

    public static boolean dirt(IBlockState s) {
        Block b = s.getBlock();
        return b == Blocks.DIRT || b == Blocks.GRASS || b == Blocks.MYCELIUM || b == LushContent.rootedDirt || b == LushContent.moss;
    }

    public static boolean azalea(IBlockState s) {
        return dirt(s) || s.getBlock() == Blocks.FARMLAND || s.getBlock() == Blocks.CLAY;
    }

    public static boolean bigDripleaf(IBlockState s) {
        return azalea(s);
    }

    public static boolean smallDripleaf(IBlockState s) {
        return s.getBlock() == Blocks.CLAY || s.getBlock() == LushContent.moss;
    }

    public static boolean smallDripleaf(IBlockAccess world, BlockPos pos) {
        IBlockState below = world.getBlockState(pos.down());
        return smallDripleaf(below) || (dirt(below) || below.getBlock() == Blocks.FARMLAND)
                && com.canoestudio.retrofuturecore.waterlog.Waterlogging.isAvailable()
                && com.canoestudio.retrofuturecore.waterlog.Waterlogging.hasWaterSource(world, pos);
    }

    public static boolean baseStone(IBlockState s) {
        Block b = s.getBlock();
        if (b == Blocks.STONE) {
            return true;
        }
        look();
        return b != Blocks.AIR && (b == deepslate || b == tuff);
    }

    public static boolean mossReplaceable(IBlockState s) {
        return baseStone(s) || dirt(s);
    }

    public static boolean lushReplaceable(IBlockState s) {
        Block b = s.getBlock();
        return mossReplaceable(s) || b == Blocks.CLAY || b == Blocks.GRAVEL || b == Blocks.SAND;
    }

    private static Block deepslate, tuff;
    private static boolean looked;

    private static void look() {
        if (!looked) {
            looked = true;
            deepslate = Owners.ourBlock("deepslate");
            tuff = Owners.ourBlock("tuff");
        }
    }
}

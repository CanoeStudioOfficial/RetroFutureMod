package com.canoestudio.retrofuturethewildupdate.sculk.gen;

import com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkShrieker;
import com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkVein;
import com.canoestudio.retrofuturethewildupdate.sculk.SculkBehaviour;
import com.canoestudio.retrofuturethewildupdate.sculk.SculkContent;
import com.canoestudio.retrofuturethewildupdate.sculk.SculkSpreader;

import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

public final class SculkPatch {

    public static final SculkPatch DEEP_DARK = new SculkPatch(10, 32, 64, 0, 1, 0, 0, 0.5F);
    public static final SculkPatch ANCIENT_CITY = new SculkPatch(10, 32, 64, 0, 1, 1, 3, 0.5F);

    private final int chargeCount;
    private final int amountPerCharge;
    private final int spreadAttempts;
    private final int growthRounds;
    private final int spreadRounds;
    private final int extraRareGrowthsMin;
    private final int extraRareGrowthsMax;
    private final float catalystChance;

    public SculkPatch(int chargeCount, int amountPerCharge, int spreadAttempts, int growthRounds, int spreadRounds,
                      int extraRareGrowthsMin, int extraRareGrowthsMax, float catalystChance) {
        this.chargeCount = chargeCount;
        this.amountPerCharge = amountPerCharge;
        this.spreadAttempts = spreadAttempts;
        this.growthRounds = growthRounds;
        this.spreadRounds = spreadRounds;
        this.extraRareGrowthsMin = extraRareGrowthsMin;
        this.extraRareGrowthsMax = extraRareGrowthsMax;
        this.catalystChance = catalystChance;
    }

    public boolean place(World world, Random random, BlockPos origin) {
        if (!SculkContent.enabled() || SculkContent.sculkBlock() == null || !canSpreadFrom(world, origin)) {
            return false;
        }
        SculkSpreader spreader = SculkSpreader.createWorldGenSpreader();
        int rounds = this.spreadRounds + this.growthRounds;
        for (int round = 0; round < rounds; round++) {
            for (int i = 0; i < this.chargeCount; i++) {
                spreader.addCursors(origin, this.amountPerCharge);
            }
            boolean spreadVeins = round < this.spreadRounds;
            for (int i = 0; i < this.spreadAttempts; i++) {
                spreader.updateCursors(world, origin, random, spreadVeins);
            }
            spreader.clear();
        }
        BlockPos below = origin.down();
        if (random.nextFloat() <= this.catalystChance && fullBlock(world, below)) {
            world.setBlockState(origin, SculkContent.catalystBlock().getDefaultState(), 3);
        }
        int growths = this.extraRareGrowthsMin + random.nextInt(this.extraRareGrowthsMax - this.extraRareGrowthsMin + 1);
        for (int i = 0; i < growths; i++) {
            BlockPos p = origin.add(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            BlockPos down = p.down();
            if (world.isAirBlock(p) && world.getBlockState(down).getBlockFaceShape(world, down, EnumFacing.UP) == BlockFaceShape.SOLID) {
                world.setBlockState(p, SculkContent.shriekerBlock().getDefaultState().withProperty(BlockSculkShrieker.CAN_SUMMON, true), 3);
            }
        }
        return true;
    }

    private static boolean canSpreadFrom(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof SculkBehaviour) {
            return true;
        }
        // Air or a water source (1.19; water only with Fluidlogged API, which lets the veins keep it).
        if (!world.isAirBlock(pos) && !BlockSculkVein.waterSource(world, pos)) {
            return false;
        }
        for (EnumFacing f : EnumFacing.VALUES) {
            if (fullBlock(world, pos.offset(f))) {
                return true;
            }
        }
        return false;
    }

    private static boolean fullBlock(World world, BlockPos pos) {
        IBlockState s = world.getBlockState(pos);
        return s.isFullCube() && s.getCollisionBoundingBox(world, pos) != null;
    }
}

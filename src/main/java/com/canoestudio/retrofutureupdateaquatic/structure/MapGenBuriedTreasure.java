package com.canoestudio.retrofutureupdateaquatic.structure;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureStart;

import javax.annotation.Nullable;
import java.util.Random;

public class MapGenBuriedTreasure extends ScatteredStructure {

    static final float FREQUENCY = 0.01F;
    private static final int REDUCER_SALT = 10387320;

    public MapGenBuriedTreasure() {
        super(StructureContent.BURIED_TREASURE_SAVE, new ScatteredPlacement(1, 0, 0));
    }

    public static boolean frequencyRoll(long seed, int chunkX, int chunkZ) {
        Random random = new Random(chunkX * 341873128712L + chunkZ * 132897987541L + seed + REDUCER_SALT);
        return random.nextFloat() < FREQUENCY;
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        return frequencyRoll(world.getSeed(), chunkX, chunkZ) && StructureBiomes.isBeach(world, chunkX, chunkZ);
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new Start(chunkX, chunkZ);
    }

    @Nullable
    @Override
    public BlockPos nearest(World world, BlockPos from, int radiusChunks) {
        BlockPos found = super.nearest(world, from, radiusChunks);
        if (found == null) {
            return null;
        }
        return new BlockPos((found.getX() & ~15) + 9, found.getY(), (found.getZ() & ~15) + 9);
    }

    public static class Start extends StructureStart {

        public Start() {
        }

        Start(int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.components.add(new BuriedTreasurePiece(new BlockPos((chunkX << 4) + 9, 90, (chunkZ << 4) + 9)));
            updateBoundingBox();
        }
    }
}

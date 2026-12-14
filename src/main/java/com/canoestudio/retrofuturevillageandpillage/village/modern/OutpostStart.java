package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturecore.terrain.TerrainHeights;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureStart;

import javax.annotation.Nullable;
import java.util.Random;

public class OutpostStart extends StructureStart {

    private static final int DEPTH = 7;

    private static final int MARGIN = 12;

    public OutpostStart() {
    }

    public OutpostStart(Random random, int chunkX, int chunkZ, @Nullable TerrainHeights heights) {
        this(random, chunkX, chunkZ, heights, false);
    }

    public OutpostStart(Random random, int chunkX, int chunkZ, @Nullable TerrainHeights heights, boolean modern) {
        super(chunkX, chunkZ);
        if (heights != null) {
            new ModernVillageStart.Assembler(heights, random, this.components, DEPTH, modern)
                    .assemble("pillager_outpost/base_plates", new BlockPos(chunkX * 16, 0, chunkZ * 16));
        }
        this.updateBoundingBox();
        if (!this.components.isEmpty()) {
            this.boundingBox.minX -= MARGIN;
            this.boundingBox.minY -= MARGIN;
            this.boundingBox.minZ -= MARGIN;
            this.boundingBox.maxX += MARGIN;
            this.boundingBox.maxY += MARGIN;
            this.boundingBox.maxZ += MARGIN;
        }
    }

    @Override
    public void generateStructure(net.minecraft.world.World world, Random random,
                                  net.minecraft.world.gen.structure.StructureBoundingBox box) {
        ModernVillagePiece.placing(ModernVillagePiece.rigidBoxes(this.components), () -> super.generateStructure(world, random, box));
    }

    @Override
    public boolean isSizeableStructure() {
        return !this.components.isEmpty();
    }
}

package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.structure.Jigsaw;
import com.canoestudio.retrofuturecore.structure.NetherStructureSlots;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.StructureRandoms;
import com.canoestudio.retrofuturecore.structure.VanillaPlacements;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureStart;

public final class BastionStructure extends ScatteredStructure {

    public static final ResourceLocation START_POOL = new ResourceLocation("minecraft", "bastion/starts");
    public static final int START_Y = 33;
    public static final int DEPTH = 6;

    public BastionStructure() {
        super("NUB_Bastion", VanillaPlacements.V1_16_5.BASTION_REMNANT);
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        return NetherStructureSlots.startAt(world, chunkX, chunkZ) == NetherStructureSlots.Slot.BASTION;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new Start(this.world, chunkX, chunkZ);
    }

    public static final class Start extends StructureStart {
        public Start() {
        }

        Start(World world, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.components.addAll(layout(world, world.getSeed(), chunkX, chunkZ));
            updateBoundingBox();
        }
    }

    public static java.util.List<com.canoestudio.retrofuturecore.structure.JigsawPiece> layout(World world, long seed, int chunkX, int chunkZ) {
        return Jigsaw.of(START_POOL).maxDepth(DEPTH).pieces(BastionPiece::new)
                .assemble(world, new BlockPos(chunkX << 4, START_Y, chunkZ << 4), StructureRandoms.start(seed, chunkX, chunkZ));
    }
}

package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.structure.Jigsaw;
import com.canoestudio.retrofuturecore.structure.JigsawElement;
import com.canoestudio.retrofuturecore.structure.JigsawPiece;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernJigsaw;
import com.canoestudio.retrofuturecore.structure.NetherStructureSlots;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.StartRule;
import com.canoestudio.retrofuturecore.structure.StartRules;
import com.canoestudio.retrofuturecore.structure.StructureRandoms;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.structure.VanillaPlacements;
import com.canoestudio.retrofuturecore.worldgen.pack.host.PackWorlds;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * 1.16's bastion remnant ({@code BastionFeature}): a jigsaw structure from Mojang's {@code bastion/starts} pool, depth
 * 6, its start at y 33 on the chunk's corner, in the chunks 1.16.5's shared bastion and fortress grid gives bastions.
 */
public final class BastionStructure extends ScatteredStructure {

    public static final ResourceLocation START_POOL = new ResourceLocation("minecraft", "bastion/starts");
    /** {@code BastionFeature}'s start height and depth. */
    public static final int START_Y = 33;
    public static final int DEPTH = 6;
    /** Today's {@code max_distance_from_center}. */
    private static final int REACH = 80;

    public BastionStructure() {
        super("NUB_Bastion", VanillaPlacements.V1_16_5.BASTION_REMNANT);
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        // Where packs make the world, their sets and biomes decide, as in 26.4.
        StartRule rule = StartRules.of(world, Structures.BASTION_REMNANT);
        if (rule != null) {
            return rule.startAt(chunkX, chunkZ) != null;
        }
        return NetherStructureSlots.startAt(world, chunkX, chunkZ) == NetherStructureSlots.Slot.BASTION;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new Start(this.world, chunkX, chunkZ);
    }

    public static final class Start extends StructureStart {
        /** For loading. */
        public Start() {
        }

        Start(World world, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.components.addAll(layout(world, world.getSeed(), chunkX, chunkZ));
            updateBoundingBox();
        }
    }

    /**
     * The pieces 1.16.5 lays out for a bastion starting in this chunk of a world with this seed, 26.4 in a world data
     * packs make. Loads nothing.
     */
    public static List<JigsawPiece> layout(World world, long seed, int chunkX, int chunkZ) {
        if (PackWorlds.makes(world)) {
            return today(world, seed, chunkX, chunkZ);
        }
        return Jigsaw.of(START_POOL).maxDepth(DEPTH).pieces(BastionPiece::new)
                .assemble(world, new BlockPos(chunkX << 4, START_Y, chunkZ << 4), StructureRandoms.start(seed, chunkX, chunkZ));
    }

    /** 26.4's: the same start, its shuffles one draw shorter than 1.16.5's. */
    private static List<JigsawPiece> today(World world, long seed, int chunkX, int chunkZ) {
        List<JigsawPiece> out = new ArrayList<JigsawPiece>();
        JigsawPools.Pool pool = JigsawPools.pool(START_POOL);
        if (pool == null || pool.size() == 0) {
            return out;
        }
        Random random = StructureRandoms.start(seed, chunkX, chunkZ);
        Rotation rotation = Rotation.values()[random.nextInt(4)];
        JigsawElement element = pool.random(random);
        if (element.isEmpty()) {
            return out;
        }
        BlockPos corner = new BlockPos(chunkX << 4, START_Y, chunkZ << 4);
        BastionPiece start = new BastionPiece(element, corner, element.groundLevelDelta(), rotation, element.box(corner, rotation));
        start.offset(0, START_Y - start.getBoundingBox().minY - start.groundLevelDelta(), 0);
        StructureBoundingBox b = start.getBoundingBox();
        int x = (b.maxX + b.minX) / 2;
        int z = (b.maxZ + b.minZ) / 2;
        out.addAll(ModernJigsaw.<BastionPiece>of(BastionPiece::new).maxDepth(DEPTH).priorities(true).namelessFeatures(true)
                .assemble(start, new StructureBoundingBox(x - REACH, Math.max(0, START_Y - REACH), z - REACH, x + REACH, START_Y + REACH, z + REACH), random));
        return out;
    }
}

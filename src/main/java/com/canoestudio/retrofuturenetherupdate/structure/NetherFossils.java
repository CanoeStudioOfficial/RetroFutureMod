package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.StructureRandoms;
import com.canoestudio.retrofuturecore.structure.TemplatePiece;
import com.canoestudio.retrofuturecore.structure.TemplatePlacement;
import com.canoestudio.retrofuturecore.structure.VanillaPlacements;
import com.canoestudio.retrofuturecore.terrain.NetherHeights;
import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;

import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureStart;

import javax.annotation.Nullable;
import java.util.Random;

public final class NetherFossils extends ScatteredStructure {

    static final int SEA_LEVEL = 32;
    static final int GEN_DEPTH = 128;

    public NetherFossils() {
        super("NUB_NetherFossil", VanillaPlacements.V1_16_5.NETHER_FOSSIL);
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        return StructureContent.noiseKind(world, chunkX, chunkZ) == NetherBiomes.Kind.SOUL_SAND_VALLEY;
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
            Layout l = layout(world.getSeed(), chunkX, chunkZ, NetherHeights.baseForWorld(world));
            if (l != null) {
                this.components.add(new Piece(l));
            }
            updateBoundingBox();
        }
    }

    public static final class Layout {
        public BlockPos position;
        public Rotation rotation;
        public int template;
        public int x;
        public int z;
        public int startY;
    }

    @Nullable
    public static Layout layout(long seed, int chunkX, int chunkZ, @Nullable NetherHeights base) {
        Random random = StructureRandoms.start(seed, chunkX, chunkZ);
        Layout l = new Layout();
        int i = (chunkX << 4) + random.nextInt(16);
        int j = (chunkZ << 4) + random.nextInt(16);
        int k = SEA_LEVEL;
        int y = k + random.nextInt(GEN_DEPTH - 2 - k);
        l.x = i;
        l.z = j;
        l.startY = y;
        if (base == null) {
            return null;
        }
        for (; y > k; --y) {
            // The block is air and the one under it soul sand or a sturdy top face: in the bare noise, netherrack.
            if (base.isAir(i, y, j) && base.isSolid(i, y - 1, j)) {
                break;
            }
        }
        if (y <= k) {
            return null;
        }
        l.rotation = Rotation.values()[random.nextInt(Rotation.values().length)];
        l.template = random.nextInt(14) + 1;
        l.position = new BlockPos(i, y, j);
        return l;
    }

    @Nullable
    public static Layout layoutAtFloor(long seed, int chunkX, int chunkZ, int floorY) {
        Random random = StructureRandoms.start(seed, chunkX, chunkZ);
        Layout l = new Layout();
        l.x = (chunkX << 4) + random.nextInt(16);
        l.z = (chunkZ << 4) + random.nextInt(16);
        l.startY = SEA_LEVEL + random.nextInt(GEN_DEPTH - 2 - SEA_LEVEL);
        if (floorY <= SEA_LEVEL || floorY > l.startY) {
            return null;
        }
        l.rotation = Rotation.values()[random.nextInt(Rotation.values().length)];
        l.template = random.nextInt(14) + 1;
        l.position = new BlockPos(l.x, floorY, l.z);
        return l;
    }

    public static class Piece extends TemplatePiece {
        public Piece() {
        }

        Piece(Layout l) {
            super(JigsawPools.templateId(new ResourceLocation("minecraft", "nether_fossils/fossil_" + l.template)), l.position,
                    l.rotation, Mirror.NONE, BlockPos.ORIGIN, new Random(l.position.toLong()));
        }

        public ResourceLocation templateName() {
            return this.template;
        }

        public BlockPos position() {
            return this.origin;
        }

        public Rotation rotation() {
            return this.rotation;
        }

        @Override
        protected TemplatePlacement placement() {
            return super.placement().ignoreAir(true);
        }
    }
}

package com.canoestudio.retrofuturetrailsandtales.structure;

import com.canoestudio.retrofuturecore.structure.JigsawElement;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernJigsaw;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;
import java.util.function.IntBinaryOperator;

public final class TrailLayout {

    private TrailLayout() {
    }

    public static final class Stub {
        public final BlockPos position;
        final TrailRuinsPiece start;

        Stub(BlockPos position, TrailRuinsPiece start) {
            this.position = position;
            this.start = start;
        }
    }

    @Nullable
    public static Stub stub(int chunkX, int chunkZ, Random random, IntBinaryOperator surface) {
        TrailRuins s = TrailRuins.get();
        // start_height: absolute, no draw.
        BlockPos origin = new BlockPos(chunkX << 4, s.startHeight, chunkZ << 4);
        Rotation rotation = Rotation.values()[random.nextInt(4)];
        JigsawPools.Pool pool = JigsawPools.pool(s.startPool);
        if (pool == null || pool.size() == 0) {
            RetroFutureTrailsAndTales.LOGGER.warn("The trail ruins start pool {} is missing.", s.startPool);
            return null;
        }
        JigsawElement element = pool.random(random);
        if (element.isEmpty()) {
            return null;
        }
        TrailRuinsPiece first = new TrailRuinsPiece(element, origin, element.groundLevelDelta(), rotation, element.box(origin, rotation));
        StructureBoundingBox box = first.getBoundingBox();
        int midX = (box.maxX + box.minX) / 2;
        int midZ = (box.maxZ + box.minZ) / 2;
        int y = s.projectToSurface ? origin.getY() + surface.applyAsInt(midX, midZ) : origin.getY();
        int floor = box.minY + first.groundLevelDelta();
        first.offset(0, y - floor, 0);
        return new Stub(new BlockPos(midX, y, midZ), first);
    }

    public static List<TrailRuinsPiece> assemble(Stub stub, Random random, IntBinaryOperator surface) {
        TrailRuins s = TrailRuins.get();
        BlockPos c = stub.position;
        int d = s.maxDistance;
        // AABB(x - d .. x + d + 1): blocks x - d to x + d.
        return ModernJigsaw.of(TrailRuinsPiece::new).maxDepth(s.maxDepth).surface(surface)
                .assemble(stub.start, new StructureBoundingBox(c.getX() - d, c.getY() - d, c.getZ() - d, c.getX() + d, c.getY() + d, c.getZ() + d), random);
    }
}

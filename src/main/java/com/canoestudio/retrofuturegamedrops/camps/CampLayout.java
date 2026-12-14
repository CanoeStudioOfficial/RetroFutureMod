package com.canoestudio.retrofuturegamedrops.camps;

import com.canoestudio.retrofuturecore.structure.JigsawElement;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernJigsaw;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;
import java.util.function.IntBinaryOperator;

public final class CampLayout {

    private CampLayout() {
    }

    public static final class Stub {
        public final BlockPos position;
        final CampPiece start;

        Stub(BlockPos position, CampPiece start) {
            this.position = position;
            this.start = start;
        }
    }

    @Nullable
    public static Stub stub(CampSettings.Variant v, int chunkX, int chunkZ, Random random, IntBinaryOperator surface,
                            @Nullable java.util.function.BiPredicate<Integer, Integer> column) {
        BlockPos origin = new BlockPos(chunkX << 4, v.startHeight, chunkZ << 4);
        Rotation rotation = Rotation.values()[random.nextInt(4)];
        JigsawPools.Pool pool = JigsawPools.pool(v.startPool);
        if (pool == null || pool.size() == 0) {
            RetroFutureGameDrops.LOGGER.warn("The abandoned camp start pool {} is missing.", v.startPool);
            return null;
        }
        JigsawElement element = pool.random(random);
        if (element.isEmpty()) {
            return null;
        }
        CampPiece first = new CampPiece(element, origin, element.groundLevelDelta(), rotation, element.box(origin, rotation));
        StructureBoundingBox box = first.getBoundingBox();
        int midX = (box.maxX + box.minX) / 2;
        int midZ = (box.maxZ + box.minZ) / 2;
        if (v.projectToSurface && column != null && !column.test(midX, midZ)) {
            return null;
        }
        int y = v.projectToSurface ? origin.getY() + surface.applyAsInt(midX, midZ) : origin.getY();
        int floor = box.minY + first.groundLevelDelta();
        first.offset(0, y - floor, 0);
        return new Stub(new BlockPos(midX, y, midZ), first);
    }

    public static List<CampPiece> assemble(CampSettings.Variant v, Stub stub, Random random, int minY, int maxY) {
        BlockPos c = stub.position;
        int h = v.maxDistance;
        int low = Math.max(c.getY() - h, minY);
        int high = Math.min(c.getY() + h + 1, maxY + 1) - 1;
        return ModernJigsaw.of(CampPiece::new).maxDepth(v.maxDepth).expansionHack(v.expansionHack).priorities(true)
                .namelessFeatures(true)
                .assemble(stub.start, new StructureBoundingBox(c.getX() - h, low, c.getZ() - h, c.getX() + h, high, c.getZ() + h), random);
    }
}

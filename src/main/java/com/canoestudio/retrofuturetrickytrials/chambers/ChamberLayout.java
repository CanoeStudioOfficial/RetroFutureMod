package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.structure.JigsawElement;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernJigsaw;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.StructureBoundingBox;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class ChamberLayout {

    public static final int MIN_Y = -64;
    public static final int MAX_Y = 319;

    private ChamberLayout() {
    }

    public static final class Stub {
        public final BlockPos position;
        public final int startY;
        final ChamberPiece start;
        final Map<String, String> aliases;

        Stub(BlockPos position, int startY, ChamberPiece start, Map<String, String> aliases) {
            this.position = position;
            this.startY = startY;
            this.start = start;
            this.aliases = aliases;
        }
    }

    @Nullable
    public static Stub stub(long seed, int chunkX, int chunkZ, Random random) {
        ChamberSettings s = ChamberSettings.get();
        int y = random.nextInt(s.startMaxY - s.startMinY + 1) + s.startMinY;
        BlockPos origin = new BlockPos(chunkX << 4, y, chunkZ << 4);
        Map<String, String> aliases = s.aliases.resolve(seed, origin);

        Rotation rotation = Rotation.values()[random.nextInt(4)];
        JigsawPools.Pool pool = JigsawPools.pool(new ResourceLocation(lookup(aliases, s.startPool.toString())));
        if (pool == null || pool.size() == 0) {
            RetroFutureTrickyTrials.LOGGER.warn("The trial chambers start pool {} is missing.", s.startPool);
            return null;
        }
        JigsawElement element = pool.elements().get(random.nextInt(pool.size()));
        if (element.isEmpty()) {
            return null;
        }
        ChamberPiece first = new ChamberPiece(element, origin, element.groundLevelDelta(), rotation, element.box(origin, rotation));
        StructureBoundingBox box = first.getBoundingBox();
        int midX = (box.maxX + box.minX) / 2;
        int midZ = (box.maxZ + box.minZ) / 2;
        int floor = box.minY + first.groundLevelDelta();
        first.offset(0, y - floor, 0);
        StructureBoundingBox moved = first.getBoundingBox();
        if ((s.paddingBottom != 0 || s.paddingTop != 0)
                && (moved.minY < MIN_Y + s.paddingBottom || moved.maxY > MAX_Y - s.paddingTop)) {
            return null;
        }
        return new Stub(new BlockPos(midX, y, midZ), y, first, aliases);
    }

    static String lookup(Map<String, String> aliases, String pool) {
        String full = ChamberSettings.full(pool);
        String to = aliases.get(full);
        return to == null ? full : to;
    }

    public static List<ChamberPiece> assemble(long seed, int chunkX, int chunkZ, Random random) {
        List<ChamberPiece> pieces = new ArrayList<ChamberPiece>();
        Stub stub = stub(seed, chunkX, chunkZ, random);
        if (stub == null) {
            return pieces;
        }
        return assemble(stub, random);
    }

    public static List<ChamberPiece> assemble(Stub stub, Random random) {
        ChamberSettings s = ChamberSettings.get();
        BlockPos c = stub.position;
        int h = s.maxDistanceHorizontal;
        int v = s.maxDistanceVertical;
        int low = Math.max(c.getY() - v, MIN_Y + s.paddingBottom);
        // AABB max (exclusive) min(y + v + 1, maxY + 1 - top): the last block inside is one less.
        int high = Math.min(c.getY() + v + 1, MAX_Y + 1 - s.paddingTop) - 1;
        return ModernJigsaw.of(ChamberPiece::new).maxDepth(s.maxDepth).priorities(true).aliases(stub.aliases)
                .assemble(stub.start, new StructureBoundingBox(c.getX() - h, low, c.getZ() - h, c.getX() + h, high, c.getZ() + h), random);
    }
}

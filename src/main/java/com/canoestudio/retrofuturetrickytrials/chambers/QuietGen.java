package com.canoestudio.retrofuturetrickytrials.chambers;

import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;

import java.util.ArrayList;

/**
 * Block changes as today's world generation makes them: {@code WorldGenRegion.setBlock} never updates neighbors, so
 * a ladder, a door or a redstone wire placed before its support stays where it is. Forge's block snapshot capture does
 * the same in 1.12.2 ({@code World.setBlockState} skips {@code markAndNotifyBlock}); the snapshots taken are dropped
 * afterwards rather than restored. Nested inside someone else's capture, it leaves their snapshots alone.
 *
 * <p>The snapshots go to a list of their own ({@link Dropped}) while the body runs. Forge takes a set that changes
 * nothing back out with {@code ArrayList.remove(Object)}, which searches from the front with
 * {@code BlockSnapshot.equals}: a chamber chunk sets tens of thousands of blocks, so every unchanged one walked the
 * whole list (1.7% of the server thread while flying into new chunks, 2026-12-01 Spark profile).
 */
final class QuietGen {

    private QuietGen() {
    }

    static void run(World world, Runnable body) {
        boolean was = world.captureBlockSnapshots;
        ArrayList<BlockSnapshot> outer = world.capturedBlockSnapshots;
        world.captureBlockSnapshots = true;
        world.capturedBlockSnapshots = new Dropped();
        try {
            body.run();
        } finally {
            world.captureBlockSnapshots = was;
            world.capturedBlockSnapshots = outer;
        }
    }

    /** Snapshots that are thrown away: the one Forge just added is the one it takes back out, from the end. */
    private static final class Dropped extends ArrayList<BlockSnapshot> {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean remove(Object o) {
            int last = size() - 1;
            if (last >= 0 && get(last) == o) {
                remove(last);
                return true;
            }
            return super.remove(o);
        }
    }
}

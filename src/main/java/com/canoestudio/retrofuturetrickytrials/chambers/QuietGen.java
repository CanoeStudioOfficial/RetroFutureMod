package com.canoestudio.retrofuturetrickytrials.chambers;

import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;

import java.util.ArrayList;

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

package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.HeightLayout;
import com.canoestudio.retrofuturelushcave.height.HeightWorld;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;

public final class RecurrentComplexHooks {

    private static final boolean WORLD_PATCHED = HeightWorld.class.isAssignableFrom(World.class);

    private RecurrentComplexHooks() {
    }

    public static StructureBoundingBox chunkBox(StructureBoundingBox box) {
        if (WORLD_PATCHED && box.minY > HeightLayout.EXTENDED_MIN_Y) {
            box.minY = HeightLayout.EXTENDED_MIN_Y;
        }
        return box;
    }

    public static boolean placed(int y) {
        return y >= 0 || (y != -1 && y != Integer.MIN_VALUE);
    }
}

package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.HeightLayout;
import com.canoestudio.retrofuturelushcave.height.Heights;

import net.minecraft.world.World;

public final class ShaderModHooks {

    private ShaderModHooks() {
    }

    public static int sectionCount(World world) {
        return Heights.maxSection(world) - Heights.minSection(world);
    }

    public static int storageIndex(World world, int sectionY) {
        if (sectionY < Heights.minSection(world) || sectionY >= Heights.maxSection(world)) {
            return -1;
        }
        return HeightLayout.sectionSlot(sectionY);
    }

    public static int slotSectionY(int slot) {
        return HeightLayout.slotBase(slot) >> 4;
    }

    public static int frustumIndex(World world, int slot) {
        return slotSectionY(slot) - Heights.minSection(world);
    }
}

package com.canoestudio.retrofuturelushcave.height.compat;

import com.canoestudio.retrofuturelushcave.height.Heights;

import net.minecraft.world.World;

import java.util.Random;

public final class ParasitesHooks {

    private ParasitesHooks() {
    }

    public static int spawnY(Random random, int bound, World world) {
        return Heights.spawnY(random, bound, world);
    }

    public static int floor(int y, World world) {
        return y + Heights.minY(world);
    }
}

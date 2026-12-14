package com.canoestudio.retrofuturetrickytrials.effects.client;

import net.minecraft.client.particle.ParticleBreaking;
import net.minecraft.item.Item;
import net.minecraft.world.World;

final class ParticleItemCrumb extends ParticleBreaking {

    ParticleItemCrumb(World world, double x, double y, double z, Item item) {
        super(world, x, y, z, item);
    }
}

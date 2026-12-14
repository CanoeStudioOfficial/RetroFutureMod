package com.canoestudio.retrofutureupdateaquatic.dolphin.client;

import net.minecraft.client.particle.ParticleSuspendedTown;
import net.minecraft.world.World;

final class ParticleDolphin extends ParticleSuspendedTown {

    ParticleDolphin(World world, double x, double y, double z) {
        super(world, x, y, z, 0.0D, 0.0D, 0.0D);
        this.setRBGColorF(0.3F, 0.5F, 1.0F);
        this.setAlphaF(1.0F - world.rand.nextFloat() * 0.7F);
        this.particleMaxAge = this.particleMaxAge / 2;
    }
}

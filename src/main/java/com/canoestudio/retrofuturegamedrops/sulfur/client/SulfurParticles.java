package com.canoestudio.retrofuturegamedrops.sulfur.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SulfurParticles {

    private SulfurParticles() {
    }

    public static void bubble(World world, double x, double y, double z) {
        add(new Particles.Bubble(world, x, y, z));
    }

    public static void gasCloud(World world, BlockPos source) {
        add(new Particles.GasCloud(world, source));
    }

    public static void geyser(World world, double x, double y, double z, int waterBlocks) {
        add(new Particles.Eruption(world, x, y, z, waterBlocks));
    }

    static void add(net.minecraft.client.particle.Particle particle) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.effectRenderer != null && mc.getRenderViewEntity() != null) {
            mc.effectRenderer.addEffect(particle);
        }
    }
}

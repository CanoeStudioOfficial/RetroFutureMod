package com.canoestudio.retrofuturevillageandpillage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

/**
 * 1.14's {@code ComposterBlock.handleFill} particles: ten glints over the compost each time an item goes in, whether
 * or not the level rose. 1.14's {@code composter} particle is the happy villager's sparkle, white and gone in 3 to 7
 * ticks, so this is 1.12.2's happy villager particle with that lifetime.
 *
 * <p>Takes only common types, so the block can call it on the client without a dedicated server loading this class.
 */
@SideOnly(Side.CLIENT)
public final class ComposterParticles {

    private ComposterParticles() {
    }

    /** @param surface the compost's height in the block, 0 to 1 */
    public static void fill(World world, BlockPos pos, double surface) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.particleSetting == 2) {
            return;
        }
        Random rand = world.rand;
        double h = surface + 0.03125D;
        for (int i = 0; i < 10; i++) {
            double dx = rand.nextGaussian() * 0.02D;
            double dy = rand.nextGaussian() * 0.02D;
            double dz = rand.nextGaussian() * 0.02D;
            Particle particle = mc.effectRenderer.spawnEffectParticle(EnumParticleTypes.VILLAGER_HAPPY.getParticleID(),
                    pos.getX() + 0.13125D + 0.7375D * rand.nextFloat(),
                    pos.getY() + h + rand.nextFloat() * (1.0D - h),
                    pos.getZ() + 0.13125D + 0.7375D * rand.nextFloat(), dx, dy, dz);
            if (particle != null) {
                particle.setRBGColorF(1.0F, 1.0F, 1.0F);
                particle.setMaxAge(3 + rand.nextInt(5));
            }
        }
    }
}

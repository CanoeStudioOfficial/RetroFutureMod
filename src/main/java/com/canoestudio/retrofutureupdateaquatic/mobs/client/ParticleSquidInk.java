package com.canoestudio.retrofutureupdateaquatic.mobs.client;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.particle.Particle;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ParticleSquidInk extends Particle {

    private static final float SCALE = 0.5F;

    public ParticleSquidInk(World world, double x, double y, double z, double motionX, double motionY, double motionZ) {
        super(world, x, y, z);
        this.particleScale = SCALE * 10.0F;
        this.setRBGColorF(0.0F, 0.0F, 0.0F);
        this.particleAlpha = 1.0F;
        this.particleMaxAge = (int) ((double) (SCALE * 12.0F) / (Math.random() * (double) 0.8F + (double) 0.2F));
        this.canCollide = false;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        this.selectSprite();
    }

    private void selectSprite() {
        this.setParticleTextureIndex(7 - this.particleAge * 7 / Math.max(1, this.particleMaxAge));
    }

    @Override
    public void onUpdate() {
        this.prevPosX = this.posX;
        this.prevPosY = this.posY;
        this.prevPosZ = this.posZ;
        if (this.particleAge++ >= this.particleMaxAge) {
            this.setExpired();
            return;
        }
        this.selectSprite();
        if (this.particleAge > this.particleMaxAge / 2) {
            this.setAlphaF(1.0F - ((float) this.particleAge - (float) (this.particleMaxAge / 2)) / (float) this.particleMaxAge);
        }
        this.move(this.motionX, this.motionY, this.motionZ);
        BlockPos pos = new BlockPos(this.posX, this.posY, this.posZ);
        IBlockState state = this.world.getBlockState(pos);
        if (state.getBlock().isAir(state, this.world, pos)) {
            this.motionY -= (double) 0.008F;
        }
        this.motionX *= (double) 0.92F;
        this.motionY *= (double) 0.92F;
        this.motionZ *= (double) 0.92F;
        if (this.onGround) {
            this.motionX *= (double) 0.7F;
            this.motionZ *= (double) 0.7F;
        }
    }

    @Override
    public int getBrightnessForRender(float partialTick) {
        return 15728880;
    }
}

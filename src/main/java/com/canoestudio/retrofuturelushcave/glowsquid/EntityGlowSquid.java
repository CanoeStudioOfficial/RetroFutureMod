package com.canoestudio.retrofuturelushcave.glowsquid;

import com.canoestudio.retrofuturelushcave.network.NetworkHandler;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class EntityGlowSquid extends EntitySquid {

    private static final DataParameter<Integer> DARK_TICKS = EntityDataManager.createKey(EntityGlowSquid.class, DataSerializers.VARINT);

    public static final int DARK_TIME = 100;

    public EntityGlowSquid(World world) {
        super(world);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(DARK_TICKS, 0);
    }

    public int getDarkTicks() {
        return this.dataManager.get(DARK_TICKS);
    }

    public void setDarkTicks(int ticks) {
        this.dataManager.set(DARK_TICKS, ticks);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return GlowSquidContent.squidAmbient;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return GlowSquidContent.squidHurt;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GlowSquidContent.squidDeath;
    }

    @Override
    protected ResourceLocation getLootTable() {
        return GlowSquidContent.LOOT;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        int dark = this.getDarkTicks();
        if (dark > 0) {
            this.setDarkTicks(dark - 1);
        }
        if (this.world.isRemote) {
            // Named only here and reached only on a client, so a server never loads the class.
            com.canoestudio.retrofuturelushcave.glowsquid.client.GlowSquidClient.glowParticle(this.world,
                    this.posX + this.width * (2.0 * this.rand.nextDouble() - 1.0) * 0.6,
                    this.posY + this.height * this.rand.nextDouble(),
                    this.posZ + this.width * (2.0 * this.rand.nextDouble() - 1.0) * 0.6);
        }
    }

    @Override
    public boolean attackEntityFrom(DamageSource source, float amount) {
        boolean hurt = super.attackEntityFrom(source, amount);
        if (hurt && !this.world.isRemote && this.getRevengeTarget() != null) {
            this.squirt();
            this.setDarkTicks(DARK_TIME);
        }
        return hurt;
    }

    private void squirt() {
        this.playSound(GlowSquidContent.squidSquirt, this.getSoundVolume(), this.getSoundPitch());
        NetworkHandler.channel.sendToAllTracking(
                new PacketGlowInk(this.posX, this.posY, this.posZ, this.prevSquidPitch, this.prevRenderYawOffset), this);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setInteger("DarkTicksRemaining", this.getDarkTicks());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setDarkTicks(compound.getInteger("DarkTicksRemaining"));
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (forSpawnCount && this.isNoDespawnRequired()) {
            return false;
        }
        return type == GlowSquidContent.spawnGroup();
    }

    @Override
    public boolean getCanSpawnHere() {
        return canSpawnAt(this.world, new BlockPos(this));
    }

    static boolean canSpawnAt(World world, BlockPos pos) {
        return pos.getY() <= world.getSeaLevel() - 33
                && world.getBlockState(pos).getMaterial() == Material.WATER
                && world.getLightFor(EnumSkyBlock.SKY, pos) == 0
                && world.getLightFor(EnumSkyBlock.BLOCK, pos) == 0;
    }

    @SideOnly(Side.CLIENT)
    @Override
    public int getBrightnessForRender() {
        int sky = super.getBrightnessForRender() & 0xFFFF0000;
        int block = (int) MathHelper.clampedLerp(0.0, 15.0, 1.0 - this.getDarkTicks() / 10.0);
        return sky | block << 4;
    }
}

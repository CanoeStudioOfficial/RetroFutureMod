package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.raid.Raids;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ITickable;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;

import javax.annotation.Nullable;
import java.util.List;

public class TileEntityBell extends TileEntity implements ITickable {

    public static final int SWING_TICKS = 50;

    public static final int EVENT_RING = 1;

    private static final double RAIDER_HEARING = 32.0D;

    private static final double RAIDER_REVEAL = 48.0D;

    private static final int LISTEN_AT = 5;
    private static final int REVEAL_AFTER = 40;

    private static final int GLOW_TICKS = 60;

    private boolean ringing;
    private int ringTicks;
    private EnumFacing struckFrom = EnumFacing.NORTH;

    @Nullable
    private List<EntityLivingBase> raidersAtRing;
    private long raidersFoundAt = Long.MIN_VALUE;

    private boolean resonating;
    private int resonateTicks;

    public boolean isRinging() {
        return this.ringing;
    }

    public int ringTicks() {
        return this.ringTicks;
    }

    public EnumFacing struckFrom() {
        return this.struckFrom;
    }

    @Override
    public boolean receiveClientEvent(int id, int param) {
        if (id != EVENT_RING) {
            return super.receiveClientEvent(id, param);
        }

        findRaiders();
        this.resonateTicks = 0;
        this.struckFrom = EnumFacing.byIndex(param);
        this.ringTicks = 0;
        this.ringing = true;
        return true;
    }

    private void findRaiders() {
        if (this.world == null || !ModConfig.raids.bellRevealsRaiders) {
            this.raidersAtRing = null;
            return;
        }

        long now = this.world.getTotalWorldTime();
        if (this.raidersAtRing == null || now > this.raidersFoundAt + 60L) {
            this.raidersFoundAt = now;
            this.raidersAtRing = this.world.getEntitiesWithinAABB(EntityLivingBase.class,
                    new AxisAlignedBB(this.pos).grow(RAIDER_REVEAL), Raids::isRaider);
        }
    }

    public boolean hasRaidersNearby() {
        return anyWithin(RAIDER_HEARING);
    }

    private boolean anyWithin(double range) {
        if (this.raidersAtRing == null) {
            return false;
        }
        for (EntityLivingBase raider : this.raidersAtRing) {
            if (raider.isEntityAlive() && raider.getDistanceSqToCenter(this.pos) <= range * range) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void update() {
        if (this.ringing) {
            this.ringTicks++;
        }

        // 1.14's order: the raider check looks at the swing before it can have ended, so a bell is
        // only ever listening for the first quarter-second after a strike.
        if (this.ringing && this.ringTicks >= LISTEN_AT && this.resonateTicks == 0 && hasRaidersNearby()) {
            this.resonating = true;
            if (!this.world.isRemote) {
                this.world.playSound(null, this.pos, ModSounds.bellResonate, SoundCategory.BLOCKS, 1.0F, 1.0F);
            }
        }

        if (this.ringTicks >= SWING_TICKS) {
            this.ringing = false;
            this.ringTicks = 0;
        }

        if (this.resonating) {
            if (this.resonateTicks < REVEAL_AFTER) {
                this.resonateTicks++;
            } else {
                reveal();
                this.resonating = false;
            }
        }
    }

    private void reveal() {
        if (this.raidersAtRing == null) {
            return;
        }

        if (!this.world.isRemote) {
            for (EntityLivingBase raider : this.raidersAtRing) {
                if (raider.isEntityAlive() && raider.getDistanceSqToCenter(this.pos) <= RAIDER_REVEAL * RAIDER_REVEAL) {
                    raider.addPotionEffect(new PotionEffect(MobEffects.GLOWING, GLOW_TICKS));
                }
            }
            return;
        }

        // 1.14's colour walk and particle count: fewer particles per raider the more there are.
        int colour = 16700985;
        int count = this.raidersAtRing.size();
        int perRaider = MathHelper.clamp((count - 21) / -2, 3, 15);

        for (EntityLivingBase raider : this.raidersAtRing) {
            if (!raider.isEntityAlive() || raider.getDistanceSqToCenter(this.pos) > RAIDER_REVEAL * RAIDER_REVEAL) {
                continue;
            }

            double dx = raider.posX - this.pos.getX();
            double dz = raider.posZ - this.pos.getZ();
            float distance = MathHelper.sqrt(dx * dx + dz * dz);
            if (distance <= 0.0F) {
                continue;
            }

            double x = this.pos.getX() + 0.5D + dx / distance;
            double z = this.pos.getZ() + 0.5D + dz / distance;

            for (int i = 0; i < perRaider; i++) {
                colour += 5;
                this.world.spawnParticle(EnumParticleTypes.SPELL_MOB, x, this.pos.getY() + 0.5D, z,
                        (colour >> 16 & 255) / 255.0D, (colour >> 8 & 255) / 255.0D, (colour & 255) / 255.0D);
            }
        }
    }

    @Override
    public boolean shouldRefresh(net.minecraft.world.World world, net.minecraft.util.math.BlockPos pos,
                                 net.minecraft.block.state.IBlockState oldState,
                                 net.minecraft.block.state.IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public net.minecraft.util.math.AxisAlignedBB getRenderBoundingBox() {
        return new net.minecraft.util.math.AxisAlignedBB(this.pos).grow(1.0D);
    }
}

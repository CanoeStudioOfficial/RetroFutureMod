package com.canoestudio.retrofuturevillageandpillage.crossbow;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EntitySelectors;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Piercing {

    public interface Arrow {
        Piercing piercing();

        void hit(RayTraceResult result);
    }

    private final EntityArrow arrow;
    private int level;
    private final Set<Integer> pierced = new HashSet<Integer>();
    private int ticksInAir;

    Piercing(EntityArrow arrow) {
        this.arrow = arrow;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int level() {
        return this.level;
    }

    void tick(boolean inGround) {
        this.ticksInAir = inGround ? 0 : this.ticksInAir + 1;
    }

    void onHit(RayTraceResult result) {
        Entity target = result.entityHit;
        if (this.level <= 0 || target == null) {
            ((Arrow) this.arrow).hit(result);
            return;
        }
        if (!this.pierced.add(target.getEntityId())) {
            return;
        }
        double mx = this.arrow.motionX;
        double my = this.arrow.motionY;
        double mz = this.arrow.motionZ;
        // 1.14's LivingEntity.isDamageSourceBlocked: a piercing arrow is never stopped by a shield.
        ShieldPass pass = ShieldPass.lower(target);
        try {
            ((Arrow) this.arrow).hit(result);
        } finally {
            pass.restore();
        }
        // It struck home and stopped: send it on, unless that was the last target it could pass.
        if (this.arrow.isDead && this.pierced.size() <= this.level) {
            this.arrow.isDead = false;
            this.arrow.motionX = mx;
            this.arrow.motionY = my;
            this.arrow.motionZ = mz;
            hitNextOnPath();
        }
    }

    private void hitNextOnPath() {
        Vec3d start = new Vec3d(this.arrow.posX, this.arrow.posY, this.arrow.posZ);
        Vec3d end = start.add(this.arrow.motionX, this.arrow.motionY, this.arrow.motionZ);
        RayTraceResult block = this.arrow.world.rayTraceBlocks(start, end, false, true, false);
        if (block != null) {
            end = block.hitVec;
        }
        Entity next = findEntityOnPath(start, end);
        if (next == null) {
            return;
        }
        if (next instanceof EntityPlayer && this.arrow.shootingEntity instanceof EntityPlayer
                && !((EntityPlayer) this.arrow.shootingEntity).canAttackPlayer((EntityPlayer) next)) {
            return;
        }
        RayTraceResult hit = new RayTraceResult(next);
        if (!ForgeEventFactory.onProjectileImpact(this.arrow, hit)) {
            onHit(hit);
        }
    }

    @Nullable
    Entity findEntityOnPath(Vec3d start, Vec3d end) {
        Entity nearest = null;
        double best = 0.0D;
        AxisAlignedBB sweep = this.arrow.getEntityBoundingBox()
                .expand(this.arrow.motionX, this.arrow.motionY, this.arrow.motionZ).grow(1.0D);
        List<Entity> candidates = this.arrow.world.getEntitiesInAABBexcluding(this.arrow, sweep,
                e -> EntitySelectors.NOT_SPECTATING.apply(e) && e.isEntityAlive() && e.canBeCollidedWith());
        for (Entity candidate : candidates) {
            if (this.pierced.contains(candidate.getEntityId())
                    || (candidate == this.arrow.shootingEntity && this.ticksInAir < 5)) {
                continue;
            }
            RayTraceResult hit = candidate.getEntityBoundingBox().grow(0.30000001192092896D).calculateIntercept(start, end);
            if (hit != null) {
                double distance = start.squareDistanceTo(hit.hitVec);
                if (nearest == null || distance < best) {
                    nearest = candidate;
                    best = distance;
                }
            }
        }
        return nearest;
    }

    void write(NBTTagCompound compound) {
        compound.setByte("PierceLevel", (byte) this.level);
    }

    void read(NBTTagCompound compound) {
        this.level = compound.getByte("PierceLevel");
    }
}

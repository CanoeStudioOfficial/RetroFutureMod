package com.canoestudio.retrofuturevillageandpillage.crossbow;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntitySpectralArrow;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.IThrowableEntity;

import javax.annotation.Nullable;

/** A spectral arrow from a crossbow: vanilla's, able to pierce. See {@link Piercing}. */
public class EntityCrossbowSpectralArrow extends EntitySpectralArrow implements Piercing.Arrow, IThrowableEntity {

    private final Piercing piercing = new Piercing(this);

    public EntityCrossbowSpectralArrow(World world) {
        super(world);
    }

    public EntityCrossbowSpectralArrow(World world, EntityLivingBase shooter) {
        super(world, shooter);
    }

    /**
     * Forge's spawn packet only tells the client who shot a mod's arrow through these two. Without them
     * the client's arrow hits the shooter it starts inside of, and drops at their feet until the
     * server's next position update.
     */
    @Override
    public Entity getThrower() {
        return this.shootingEntity;
    }

    @Override
    public void setThrower(Entity entity) {
        this.shootingEntity = entity;
    }

    @Override
    public Piercing piercing() {
        return this.piercing;
    }

    @Override
    public void onUpdate() {
        this.piercing.tick(this.inGround);
        super.onUpdate();
    }

    @Override
    protected void onHit(RayTraceResult result) {
        this.piercing.onHit(result);
    }

    @Override
    public void hit(RayTraceResult result) {
        super.onHit(result);
    }

    @Nullable
    @Override
    protected Entity findEntityOnPath(Vec3d start, Vec3d end) {
        return this.piercing.level() > 0 ? this.piercing.findEntityOnPath(start, end) : super.findEntityOnPath(start, end);
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        this.piercing.write(compound);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.piercing.read(compound);
    }
}

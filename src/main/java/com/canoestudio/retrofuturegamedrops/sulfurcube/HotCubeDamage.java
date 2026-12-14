package com.canoestudio.retrofuturegamedrops.sulfurcube;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;

public final class HotCubeDamage {

    private HotCubeDamage() {
    }

    static final class FromCube extends EntityDamageSource {
        FromCube(Entity cube) {
            super(SulfurCubes.HOT_DAMAGE, cube);
            this.setFireDamage();
        }

        @Override
        @Nullable
        public Entity getTrueSource() {
            return null;
        }

        @Override
        @Nullable
        public Entity getImmediateSource() {
            return null;
        }

        @Override
        @Nullable
        public Vec3d getDamageLocation() {
            return null;
        }

        public Entity cube() {
            return this.damageSourceEntity;
        }
    }

    public static DamageSource source(Entity cube, Entity target) {
        return target instanceof EntityPlayer ? new FromCube(cube) : new DamageSource(SulfurCubes.HOT_DAMAGE).setFireDamage();
    }

    public static boolean immune(Entity target) {
        return target.isImmuneToFire()
                || target instanceof EntityLivingBase && EnchantmentHelper.hasFrostWalkerEnchantment((EntityLivingBase) target);
    }

    public static boolean hurt(Entity cube, Entity target) {
        if (immune(target)) {
            return false;
        }
        boolean hurt = target.attackEntityFrom(source(cube, target), 1.0F);
        if (hurt && target instanceof EntityCreature) {
            panic((EntityCreature) target);
        }
        return hurt;
    }

    public static boolean panic(EntityCreature mob) {
        EntityAIPanic goal = panicGoal(mob);
        if (goal == null || mob.isAIDisabled()) {
            return false;
        }
        Vec3d to = RandomPositionGenerator.findRandomTarget(mob, 5, 4);
        if (to == null) {
            return false;
        }
        double speed = ReflectionHelper.<Double, EntityAIPanic>getPrivateValue(EntityAIPanic.class, goal, "speed", "field_75265_b");
        return mob.getNavigator().tryMoveToXYZ(to.x, to.y, to.z, speed);
    }

    @Nullable
    public static EntityAIPanic panicGoal(EntityLiving mob) {
        for (EntityAITasks.EntityAITaskEntry entry : mob.tasks.taskEntries) {
            EntityAIBase action = entry.action;
            if (action instanceof EntityAIPanic) {
                return (EntityAIPanic) action;
            }
        }
        return null;
    }
}

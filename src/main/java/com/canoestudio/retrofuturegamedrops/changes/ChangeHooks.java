package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.Random;

public final class ChangeHooks {

    static final double OLD_BED_BOUNCE = 0.6600000262260437D;
    static final double BED_BOUNCE = 0.75F;

    private static final Random RANDOM = new Random();
    private static Field idleTime;

    private ChangeHooks() {
    }

    // P1 -------------------------------------------------------------------------------------------

    public static double bedBounce() {
        return Changes.on(ModConfig.changes.bedBounce) ? BED_BOUNCE : OLD_BED_BOUNCE;
    }

    // P2 -------------------------------------------------------------------------------------------

    public static boolean endermanTakesProjectile(EntityEnderman enderman, DamageSource source) {
        return Changes.on(ModConfig.changes.endermenRiding) && enderman.isRiding()
                && source instanceof EntityDamageSourceIndirect;
    }

    // P3 -------------------------------------------------------------------------------------------

    public static boolean persistentDespawn(EntityLiving mob) {
        boolean custom = !mob.isNoDespawnRequired() && customPersistence(mob);
        if (!mob.isNoDespawnRequired() && !custom) {
            return false;
        }
        if (!Changes.on(ModConfig.changes.persistentMobsIdle)) {
            if (custom) {
                // 1.12.2's own persistent branch, for a mob 26.x keeps without the flag.
                setIdleTime(mob, 0);
                return true;
            }
            return false;
        }
        EntityPlayer player = mob.world.getClosestPlayerToEntity(mob, -1.0D);
        if (player != null && player.getDistanceSq(mob) < 32.0D * 32.0D) {
            setIdleTime(mob, 0);
        }
        return true;
    }

    public static boolean customPersistence(EntityLiving mob) {
        return Changes.on(ModConfig.changes.leashedMobsStay) && (mob.getLeashed() || mob.isRiding());
    }

    static void setIdleTime(EntityLivingBase mob, int value) {
        try {
            if (idleTime == null) {
                idleTime = ReflectionHelper.findField(EntityLivingBase.class, "idleTime", "field_70708_bq");
            }
            idleTime.setInt(mob, value);
        } catch (Exception e) {
            if (!idleTimeFailed) {
                idleTimeFailed = true;
                com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops.LOGGER.warn("Despawn changes: could not set a mob's"
                        + " idle time; mobs near players keep 1.12.2's despawn timer (logged once).", e);
            }
        }
    }

    private static boolean idleTimeFailed;

    // P4 -------------------------------------------------------------------------------------------

    public static void witchShoot(EntityThrowable potion, double x, double y, double z, float velocity, float inaccuracy) {
        if (Changes.on(ModConfig.changes.witchCloseThrows) && Math.sqrt(x * x + z * z) <= 2.0D) {
            velocity = 0.45F;
        }
        potion.shoot(x, y, z, velocity, inaccuracy);
    }

    // P5 -------------------------------------------------------------------------------------------

    public static void sunDamage(ItemStack helmet, int damage) {
        int amount = damage - helmet.getItemDamage();
        if (amount <= 0 || !Changes.on(ModConfig.changes.sunDamageEnchantments)) {
            helmet.setItemDamage(damage);
            return;
        }
        helmet.attemptDamageItem(amount, RANDOM, null);
    }
}

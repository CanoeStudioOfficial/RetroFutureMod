package com.canoestudio.retrofuturetrailsandtales.misc;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.CombatEntry;
import net.minecraft.util.CombatTracker;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.border.WorldBorder;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class DeathMessages {

    public static final DamageSource GENERIC_KILL = new DamageSource("genericKill").setDamageBypassesArmor().setDamageAllowedInCreativeMode();
    public static final DamageSource OUTSIDE_BORDER = new DamageSource("outsideBorder").setDamageBypassesArmor();

    private static Field entriesField;
    private static Field sourceField;
    private static boolean broken;

    private DeathMessages() {
    }

    public static boolean enabled() {
        return ModConfig.misc.enabled && ModConfig.misc.deathMessages;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void attack(LivingAttackEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (broken || entity.world.isRemote || !enabled()) {
            return;
        }
        DamageSource replacement = replacement(entity, event.getSource(), event.getAmount());
        if (replacement != null) {
            arm(entity, event.getSource(), replacement);
        }
    }

    public static DamageSource replacement(EntityLivingBase entity, DamageSource source, float amount) {
        if (source == DamageSource.OUT_OF_WORLD && amount == Float.MAX_VALUE) {
            return GENERIC_KILL;
        }
        if (source == DamageSource.IN_WALL && entity instanceof EntityPlayer && amount == borderDamage(entity)) {
            return OUTSIDE_BORDER;
        }
        return null;
    }

    static float borderDamage(EntityLivingBase entity) {
        WorldBorder border = entity.world.getWorldBorder();
        if (entity.isEntityInsideOpaqueBlock() || border.contains(entity.getEntityBoundingBox())) {
            return -1;
        }
        double distance = border.getClosestDistance(entity) + border.getDamageBuffer();
        double perBlock = border.getDamageAmount();
        if (distance >= 0.0D || perBlock <= 0.0D) {
            return -1;
        }
        return (float) Math.max(1, MathHelper.floor(-distance * perBlock));
    }

    private static void arm(EntityLivingBase entity, DamageSource from, DamageSource to) {
        try {
            if (entriesField == null) {
                entriesField = ObfuscationReflectionHelper.findField(CombatTracker.class, "field_94556_a");
                sourceField = ObfuscationReflectionHelper.findField(CombatEntry.class, "field_94569_a");
            }
            CombatTracker tracker = entity.getCombatTracker();
            @SuppressWarnings("unchecked")
            List<CombatEntry> list = (List<CombatEntry>) entriesField.get(tracker);
            Entries entries;
            if (list instanceof Entries) {
                entries = (Entries) list;
            } else {
                entries = new Entries(list);
                entriesField.set(tracker, entries);
            }
            entries.from = from;
            entries.to = to;
            entries.entity = entity;
            entries.tick = entity.world.getTotalWorldTime();
        } catch (Exception e) {
            broken = true;
            RetroFutureTrailsAndTales.LOGGER.error("1.20 death messages are off: the combat tracker could not be reached.", e);
        }
    }

    static final class Entries extends ArrayList<CombatEntry> {
        private static final long serialVersionUID = 1L;

        DamageSource from;
        DamageSource to;
        EntityLivingBase entity;
        long tick;

        Entries(Collection<CombatEntry> existing) {
            super(existing);
        }

        @Override
        public boolean add(CombatEntry entry) {
            if (this.to != null && entry.getDamageSrc() == this.from && this.entity.world.getTotalWorldTime() == this.tick) {
                try {
                    sourceField.set(entry, this.to);
                } catch (IllegalAccessException e) {
                    broken = true;
                    RetroFutureTrailsAndTales.LOGGER.error("1.20 death messages are off: a combat entry could not be changed.", e);
                }
                this.to = null;
                this.from = null;
                this.entity = null;
            }
            return super.add(entry);
        }
    }
}

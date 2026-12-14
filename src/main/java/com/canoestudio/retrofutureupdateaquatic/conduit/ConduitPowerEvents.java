package com.canoestudio.retrofutureupdateaquatic.conduit;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class ConduitPowerEvents {

    static final int REFILL = 4;

    private ConduitPowerEvents() {
    }

    @SubscribeEvent
    public static void breathe(LivingEvent.LivingUpdateEvent event) {
        if (!ConduitContent.enabled()) {
            return;
        }
        EntityLivingBase entity = event.getEntityLiving();
        if (!entity.isPotionActive(ConduitContent.CONDUIT_POWER) || !entity.isEntityAlive()
                || !entity.isInsideOfMaterial(Material.WATER)) {
            return;
        }
        int air = entity.getAir();
        int max = 300;
        int next = Math.min(max, air + REFILL);
        // The same test 1.12.2's EntityLivingBase.onEntityUpdate makes before taking one away.
        boolean vanillaTakesOne = !entity.canBreatheUnderwater() && !entity.isPotionActive(MobEffects.WATER_BREATHING)
                && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.disableDamage);
        if (vanillaTakesOne && next < max) {
            next++;
        }
        if (next != air) {
            entity.setAir(next);
        }
    }

    @SubscribeEvent
    public static void dig(PlayerEvent.BreakSpeed event) {
        if (!ConduitContent.enabled()) {
            return;
        }
        PotionEffect conduit = event.getEntityPlayer().getActivePotionEffect(ConduitContent.CONDUIT_POWER);
        if (conduit == null) {
            return;
        }
        PotionEffect haste = event.getEntityPlayer().getActivePotionEffect(MobEffects.HASTE);
        int hasteLevel = haste == null ? -1 : haste.getAmplifier();
        if (conduit.getAmplifier() > hasteLevel) {
            // Vanilla has already applied Haste (if any); swap it for the stronger level.
            float without = event.getNewSpeed() / (1.0F + (hasteLevel + 1) * 0.2F);
            event.setNewSpeed(without * (1.0F + (conduit.getAmplifier() + 1) * 0.2F));
        }
    }
}

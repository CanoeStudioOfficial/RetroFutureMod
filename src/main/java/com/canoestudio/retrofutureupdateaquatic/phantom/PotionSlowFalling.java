package com.canoestudio.retrofutureupdateaquatic.phantom;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public class PotionSlowFalling extends Potion {

    public static final int COLOR = 0xFFEFD1;

    static final double GRAVITY = 0.08D;
    static final double DRAG = 0.9800000190734863D;
    static final double SLOW_GRAVITY = 0.01D;

    public PotionSlowFalling() {
        super(false, COLOR);
        this.setPotionName("effect." + RetroFutureUpdateAquatic.MOD_ID + ".slow_falling");
        this.setBeneficial();
    }

    // No icon index on vanilla's sheet (so hasStatusIcon is false); the icon is drawn from its own texture.

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, net.minecraft.client.gui.Gui gui, int x, int y, float z) {
        com.canoestudio.retrofutureupdateaquatic.phantom.client.PhantomClient.drawEffectIcon(x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, net.minecraft.client.gui.Gui gui, int x, int y, float z, float alpha) {
        com.canoestudio.retrofutureupdateaquatic.phantom.client.PhantomClient.drawEffectIcon(x + 3, y + 3, alpha);
    }

    static boolean has(EntityLivingBase entity) {
        Potion potion = PhantomContent.slowFalling();
        return potion != null && entity.isPotionActive(potion);
    }

    private static boolean usesAirGravity(EntityLivingBase entity) {
        if (entity.hasNoGravity() || entity.isInWater() || entity.isInLava() || entity.isPotionActive(MobEffects.LEVITATION)) {
            return false;
        }
        return !(entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying);
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!has(entity)) {
            return;
        }
        entity.fallDistance = 0.0F;
        if (!(entity.isServerWorld() || entity.canPassengerSteer()) || !usesAirGravity(entity)) {
            return;
        }
        if (entity.isElytraFlying()) {
            if (entity.motionY <= 0.0D) {
                entity.motionY += (GRAVITY - SLOW_GRAVITY) - 0.0525D * elytraLift(entity);
            }
        } else if (entity.motionY <= -GRAVITY * DRAG + 1.0E-7D) {
            entity.motionY += (GRAVITY - SLOW_GRAVITY) * DRAG;
        }
    }

    static double elytraLift(EntityLivingBase entity) {
        Vec3d look = entity.getLookVec();
        float cos = MathHelper.cos(entity.rotationPitch * 0.017453292F);
        return (float) ((double) cos * (double) cos * Math.min(1.0D, look.length() / 0.4D));
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (has(event.getEntityLiving())) {
            event.setDistance(0.0F);
        }
    }
}

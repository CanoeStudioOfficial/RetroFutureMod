package com.canoestudio.retrofutureupdateaquatic.dolphin;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Method;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class DolphinsGrace {

    public static final float SLOWDOWN = 0.96F;

    private static Method waterSlowDown;
    private static boolean lookedUp;

    private DolphinsGrace() {
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (DolphinContent.dolphinsGrace() == null || !entity.isInWater()) {
            return;
        }
        // Exactly when travel moves the entity (a NoAI mob never travels), but a player only on its own
        // client: the server's copy of a player is moved by the client's packets.
        boolean simulatedHere = (entity.isServerWorld() || entity.canPassengerSteer())
                && !(entity instanceof EntityPlayer && !entity.world.isRemote);
        if (!simulatedHere || !entity.isPotionActive(DolphinContent.dolphinsGrace())) {
            return;
        }
        if (entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.isFlying) {
            return;
        }
        float vanilla = vanillaSlowdown(entity);
        if (vanilla <= 0.0F || vanilla >= SLOWDOWN) {
            return;
        }
        double scale = SLOWDOWN / vanilla;
        entity.motionX *= scale;
        entity.motionZ *= scale;
    }

    public static float vanillaSlowdown(EntityLivingBase entity) {
        float f1 = waterSlowDown(entity);
        float f3 = (float) EnchantmentHelper.getDepthStriderModifier(entity);
        if (f3 > 3.0F) {
            f3 = 3.0F;
        }
        if (!entity.onGround) {
            f3 *= 0.5F;
        }
        if (f3 > 0.0F) {
            f1 += (0.54600006F - f1) * f3 / 3.0F;
        }
        return f1;
    }

    private static float waterSlowDown(EntityLivingBase entity) {
        if (!lookedUp) {
            lookedUp = true;
            try {
                waterSlowDown = ObfuscationReflectionHelper.findMethod(EntityLivingBase.class, "func_189749_co", float.class);
            } catch (RuntimeException e) {
                RetroFutureUpdateAquatic.LOGGER.warn("Dolphin's Grace: no water slowdown getter; assuming vanilla's 0.8.", e);
            }
        }
        if (waterSlowDown != null) {
            try {
                return (Float) waterSlowDown.invoke(entity);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // fall through
            }
        }
        return 0.8F;
    }
}

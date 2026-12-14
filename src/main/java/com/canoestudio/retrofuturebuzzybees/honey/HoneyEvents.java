package com.canoestudio.retrofuturebuzzybees.honey;

import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.PlaySoundAtEntityEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = RetroFutureBuzzyBees.MOD_ID)
public final class HoneyEvents {

    private HoneyEvents() {
    }

    static boolean onHoney(EntityLivingBase entity, boolean bareToo) {
        if (HoneyContent.honeyBlock == null) {
            return false;
        }
        World world = entity.world;
        BlockPos at = new BlockPos(entity.posX, entity.posY, entity.posZ);
        if (world.getBlockState(at).getBlock() == HoneyContent.honeyBlock) {
            // Standing on bare honey: the feet are inside its 15/16-high box.
            return bareToo;
        }
        // Anything else has a factor of 1, so the block half a block down counts: honey under a carpet or slab.
        BlockPos under = new BlockPos(entity.posX, entity.posY - 0.5000001D, entity.posZ);
        return world.getBlockState(under).getBlock() == HoneyContent.honeyBlock;
    }

    @SubscribeEvent
    public static void jump(LivingEvent.LivingJumpEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!onHoney(entity, true)) {
            return;
        }
        double boost = entity.isPotionActive(MobEffects.JUMP_BOOST)
                ? 0.1D * (entity.getActivePotionEffect(MobEffects.JUMP_BOOST).getAmplifier() + 1) : 0.0D;
        double base = entity.motionY - boost;
        entity.motionY = base * BlockHoney.JUMP_FACTOR + boost;
    }

    @SubscribeEvent
    public static void walk(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.onGround && onHoney(entity, false)) {
            entity.motionX *= BlockHoney.SPEED_FACTOR;
            entity.motionZ *= BlockHoney.SPEED_FACTOR;
        }
    }

    @SubscribeEvent
    public static void drinkSound(PlaySoundAtEntityEvent event) {
        if (event.getSound() == SoundEvents.ENTITY_GENERIC_DRINK && event.getEntity() instanceof EntityPlayer
                && HoneyContent.honeyBottle != null) {
            EntityPlayer player = (EntityPlayer) event.getEntity();
            if (player.isHandActive() && player.getActiveItemStack().getItem() == HoneyContent.honeyBottle) {
                event.setSound(HoneyContent.HONEY_DRINK);
            }
        }
    }

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.world.isRemote) {
            return;
        }
        if (event.phase == TickEvent.Phase.START) {
            HoneyPistons.before(event.world);
        } else {
            HoneyPistons.after(event.world);
        }
    }
}

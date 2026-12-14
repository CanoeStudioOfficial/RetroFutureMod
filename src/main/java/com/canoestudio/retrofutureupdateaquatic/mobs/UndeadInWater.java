package com.canoestudio.retrofutureupdateaquatic.mobs;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.AbstractSkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntitySkeletonHorse;
import net.minecraft.entity.passive.EntityZombieHorse;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathNavigateGround;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class UndeadInWater {

    private static final Method SHOULD_BURN_IN_DAY =
            ReflectionHelper.findMethod(EntityZombie.class, "shouldBurnInDay", "func_190730_o");

    private static final int FULL_AIR = 300;

    private UndeadInWater() {
    }

    public static boolean sinks(Entity entity) {
        return entity instanceof EntityZombie || entity instanceof AbstractSkeleton
                || entity instanceof EntitySkeletonHorse || entity instanceof EntityZombieHorse;
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        Entity entity = event.getEntity();
        if (entity.world.isRemote || !MobsContent.enabled() || !ModConfig.mobs.undeadSink || !sinks(entity)) {
            return;
        }
        stopSwimming((EntityLiving) entity);
    }

    public static int stopSwimming(EntityLiving mob) {
        List<EntityAIBase> swims = new ArrayList<EntityAIBase>();
        for (EntityAITasks.EntityAITaskEntry entry : mob.tasks.taskEntries) {
            if (entry.action instanceof EntityAISwimming) {
                swims.add(entry.action);
            }
        }
        for (EntityAIBase swim : swims) {
            // removeTask also stops it and takes it out of the running set if it was running.
            mob.tasks.removeTask(swim);
        }
        if (!swims.isEmpty() && mob.getNavigator() instanceof PathNavigateGround) {
            ((PathNavigateGround) mob.getNavigator()).setCanSwim(false);
        }
        return swims.size();
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (entity.world.isRemote || !MobsContent.enabled()) {
            return;
        }
        if (ModConfig.mobs.undeadSink && entity.getCreatureAttribute() == EnumCreatureAttribute.UNDEAD
                && entity.getAir() < FULL_AIR && entity.isInsideOfMaterial(Material.WATER)) {
            entity.setAir(FULL_AIR);
        }
        if (ModConfig.mobs.babyZombiesBurn && entity instanceof EntityZombie && entity.isChild()) {
            burnInDaylight((EntityZombie) entity);
        }
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getSource() == DamageSource.DROWN && MobsContent.enabled() && ModConfig.mobs.undeadSink
                && event.getEntityLiving().getCreatureAttribute() == EnumCreatureAttribute.UNDEAD) {
            event.setCanceled(true);
        }
    }

    static void burnInDaylight(EntityZombie zombie) {
        if (!zombie.world.isDaytime() || !shouldBurnInDay(zombie)) {
            return;
        }
        float brightness = zombie.getBrightness();
        if (brightness > 0.5F && zombie.getRNG().nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                && zombie.world.canSeeSky(new BlockPos(zombie.posX, zombie.posY + (double) zombie.getEyeHeight(), zombie.posZ))) {
            ItemStack helmet = zombie.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
            if (helmet.isEmpty()) {
                zombie.setFire(8);
                return;
            }
            if (helmet.isItemStackDamageable()) {
                helmet.setItemDamage(helmet.getItemDamage() + zombie.getRNG().nextInt(2));
                if (helmet.getItemDamage() >= helmet.getMaxDamage()) {
                    zombie.renderBrokenItemStack(helmet);
                    zombie.setItemStackToSlot(EntityEquipmentSlot.HEAD, ItemStack.EMPTY);
                }
            }
        }
    }

    static boolean shouldBurnInDay(EntityZombie zombie) {
        try {
            return (Boolean) SHOULD_BURN_IN_DAY.invoke(zombie);
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }
}

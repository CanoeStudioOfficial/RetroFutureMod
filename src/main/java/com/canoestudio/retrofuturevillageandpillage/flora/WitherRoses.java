package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityWither;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class WitherRoses {

    private WitherRoses() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        EntityLivingBase victim = event.getEntityLiving();
        World world = victim.world;
        if (world.isRemote || !FloraContent.enabled() || !ModConfig.flora.witherKillsPlantRoses
                || FloraContent.witherRose == null) {
            return;
        }

        Entity killer = event.getSource().getTrueSource();
        if (!(killer instanceof EntityWither)) {
            killer = victim.getAttackingEntity();
        }
        if (!(killer instanceof EntityWither)) {
            return;
        }

        BlockPos pos = new BlockPos(victim.posX, victim.posY, victim.posZ);
        if (ForgeEventFactory.getMobGriefingEvent(world, killer)
                && world.isAirBlock(pos) && FloraContent.witherRose.canPlaceBlockAt(world, pos)) {
            world.setBlockState(pos, FloraContent.witherRose.getDefaultState(), 3);
            return;
        }

        EntityItem item = new EntityItem(world, victim.posX, victim.posY, victim.posZ,
                new ItemStack(FloraContent.witherRose));
        world.spawnEntity(item);
    }
}

package com.canoestudio.retrofutureupdateaquatic.bubble;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BubbleEvents {

    static final int AIR_REFILL = 4;

    private BubbleEvents() {
    }

    @SubscribeEvent
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        World world = event.getWorld();
        if (world.isRemote || BubbleContent.column() == null) {
            return;
        }
        IBlockState state = event.getState();
        BlockPos pos = event.getPos();
        if (BubbleColumns.isBase(state.getBlock())) {
            BubbleColumns.scheduleBase(world, pos);
        } else if (BubbleColumns.isVanillaSource(state) && BubbleColumns.isBase(world.getBlockState(pos.down()).getBlock())) {
            BubbleColumns.scheduleBase(world, pos.down());
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || BubbleContent.column() == null) {
            return;
        }
        BubbleColumns.runDue(event.world, event.world.getTotalWorldTime());
        BoatRocking.tickServer(event.world);
    }

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        BlockBubbleColumn column = BubbleContent.column();
        EntityLivingBase entity = event.getEntityLiving();
        if (column == null || !entity.isEntityAlive()) {
            return;
        }
        BlockPos eyes = new BlockPos(entity.posX, entity.posY + entity.getEyeHeight(), entity.posZ);
        if (entity.world.getBlockState(eyes).getBlock() != column || !entity.isInsideOfMaterial(Material.WATER)) {
            return;
        }
        int max = 300;
        int air = entity.getAir();
        boolean loses = !entity.canBreatheUnderwater() && !entity.isPotionActive(MobEffects.WATER_BREATHING)
                && !(entity instanceof EntityPlayer && ((EntityPlayer) entity).capabilities.disableDamage);
        int next = air < max ? Math.min(max, air + AIR_REFILL) : air;
        if (loses) {
            next = Math.min(max, next + 1);
        }
        if (next != air) {
            entity.setAir(next);
        }
    }
}

package com.canoestudio.retrofutureupdateaquatic.trident;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.network.NetworkHandler;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class Riptide {

    public static final int SPIN_TICKS = 20;

    private static final Map<Entity, Integer> SPIN = Collections.synchronizedMap(new WeakHashMap<Entity, Integer>());
    private static final Map<Entity, AxisAlignedBB> LAST_BOX = Collections.synchronizedMap(new WeakHashMap<Entity, AxisAlignedBB>());

    private Riptide() {
    }

    public static void start(EntityLivingBase entity, int ticks) {
        SPIN.put(entity, ticks);
        LAST_BOX.put(entity, entity.getEntityBoundingBox());
        if (!entity.world.isRemote) {
            send(entity, ticks);
        }
    }

    public static void stop(Entity entity) {
        if (SPIN.remove(entity) != null && !entity.world.isRemote) {
            send(entity, 0);
        }
        LAST_BOX.remove(entity);
    }

    public static boolean isSpinning(Entity entity) {
        return SPIN.containsKey(entity);
    }

    public static int ticksLeft(Entity entity) {
        Integer left = SPIN.get(entity);
        return left == null ? 0 : left;
    }

    public static void clientSet(Entity entity, int ticks) {
        if (ticks > 0) {
            SPIN.put(entity, ticks);
        } else {
            SPIN.remove(entity);
        }
    }

    public static void clientTick() {
        synchronized (SPIN) {
            for (Map.Entry<Entity, Integer> e : SPIN.entrySet()) {
                if (e.getKey().world.isRemote) {
                    e.setValue(e.getValue() - 1);
                }
            }
            SPIN.values().removeIf(left -> left <= 0);
        }
    }

    private static void send(Entity entity, int ticks) {
        PacketSpin packet = new PacketSpin(entity.getEntityId(), ticks);
        NetworkHandler.channel.sendToAllTracking(packet, entity);
        if (entity instanceof EntityPlayerMP && TridentContent.connected((EntityPlayerMP) entity)) {
            NetworkHandler.channel.sendTo(packet, (EntityPlayerMP) entity);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.player.world.isRemote && isSpinning(event.player)) {
            tick(event.player);
        }
    }

    public static void tick(EntityPlayer player) {
        int left = ticksLeft(player) - 1;
        AxisAlignedBB now = player.getEntityBoundingBox();
        AxisAlignedBB before = LAST_BOX.get(player);
        AxisAlignedBB path = before == null ? now : before.union(now);
        LAST_BOX.put(player, now);
        List<Entity> touched = player.world.getEntitiesWithinAABBExcludingEntity(player, path);
        boolean hit = false;
        for (Entity entity : touched) {
            if (entity instanceof EntityLivingBase && entity.isEntityAlive()) {
                player.attackTargetEntityWithCurrentItem(entity);
                player.motionX *= -0.2D;
                player.motionY *= -0.2D;
                player.motionZ *= -0.2D;
                player.velocityChanged = true;
                hit = true;
                break;
            }
        }
        if (hit || player.collidedHorizontally || left <= 0) {
            stop(player);
        } else {
            SPIN.put(player, left);
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (isSpinning(target) && event.getEntityPlayer() instanceof EntityPlayerMP
                && TridentContent.connected((EntityPlayerMP) event.getEntityPlayer())) {
            NetworkHandler.channel.sendTo(new PacketSpin(target.getEntityId(), ticksLeft(target)), (EntityPlayerMP) event.getEntityPlayer());
        }
    }
}

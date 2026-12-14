package com.canoestudio.retrofuturelushcave.blocks;

import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturelushcave.common.Advancements;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Map;
import java.util.WeakHashMap;

public final class WorldFall {

    public static final String ADVANCEMENT = "adventure/fall_from_world_height";

    private final Map<EntityPlayer, Double> starts = new WeakHashMap<EntityPlayer, Double>();

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof EntityPlayerMP) {
            update((EntityPlayerMP) event.player);
        }
    }

    public void update(EntityPlayerMP player) {
        Double start = this.starts.get(player);
        if (player.fallDistance > 0.0F) {
            if (start == null) {
                this.starts.put(player, player.posY);
            }
        } else if (start != null) {
            this.starts.remove(player);
            if (player.getHealth() > 0.0F && qualifies(player.world, start, player.posY)) {
                Advancements.grant(player, ADVANCEMENT);
            }
        }
    }

    public static boolean qualifies(World world, double startY, double endY) {
        int min = WorldHeights.minY(world);
        int max = WorldHeights.maxYExclusive(world);
        return startY >= max - 1 && endY <= min + 5 && startY - endY >= (max - min) - 5;
    }
}

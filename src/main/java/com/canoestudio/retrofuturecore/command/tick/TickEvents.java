package com.canoestudio.retrofuturecore.command.tick;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class TickEvents {

    public static void serverStarting(FMLServerStartingEvent event) {
        TickCommand command = new TickCommand();
        Ticks.setServer(new ServerTickRateManager(event.getServer(), command));
        TickHooks.resetLoop();
        event.registerServerCommand(command);
    }

    public static void serverStopped() {
        Ticks.setServer(null);
        TickHooks.resetLoop();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        ServerTickRateManager manager = Ticks.server();
        if (event.phase == TickEvent.Phase.START && manager != null) {
            manager.tick();
        }
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        join(event.player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        join(event.player);
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        join(event.player);
    }

    private static void join(net.minecraft.entity.player.EntityPlayer player) {
        ServerTickRateManager manager = Ticks.server();
        if (manager != null && player instanceof EntityPlayerMP) {
            manager.updateJoiningPlayer((EntityPlayerMP) player);
        }
    }
}

package com.canoestudio.retrofuturecore.light.client;

import com.canoestudio.retrofuturecore.light.LightEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class LightEngineClient {

    static final long FRAME_NANOS = 4_000_000L;

    private LightEngineClient() {
    }

    public static void init() {
        if (LightEngine.active()) {
            MinecraftForge.EVENT_BUS.register(new LightEngineClient());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void worldLoad(WorldEvent.Load event) {
        if (event.getWorld() instanceof WorldClient && Minecraft.getMinecraft().world == null) {
            LightEngine.clientWorld(event.getWorld());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void worldUnload(WorldEvent.Unload event) {
        if (event.getWorld() == Minecraft.getMinecraft().world) {
            LightEngine.clientWorld(null);
        }
    }

    @SubscribeEvent
    public void frame(TickEvent.RenderTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            this.work();
        }
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            WorldClient world = Minecraft.getMinecraft().world;
            if (world != this.seen) {
                this.seen = world;
                LightEngine.clientWorld(world);
            }
        } else {
            this.work();
        }
    }

    private WorldClient seen;

    private void work() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.isGamePaused()) {
            return;
        }
        LightEngine.clientFrame(FRAME_NANOS);
    }
}

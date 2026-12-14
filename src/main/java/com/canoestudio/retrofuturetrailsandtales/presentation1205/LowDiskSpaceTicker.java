package com.canoestudio.retrofuturetrailsandtales.presentation1205;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.io.File;

public final class LowDiskSpaceTicker {

    public static final int AUTOSAVE_INTERVAL = 6000;

    public interface Listener {
        void lowDiskSpace();
    }

    @Nullable
    private static volatile Listener listener;
    private int ticksUntilAutosave = AUTOSAVE_INTERVAL;
    private volatile boolean afterSaveAll;

    public static volatile int checks;

    public static void setListener(@Nullable Listener l) {
        listener = l;
    }

    @Nullable
    public static File worldFolder() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null || server.isDedicatedServer()) {
            return null;
        }
        WorldServer overworld = server.getWorld(0);
        return overworld == null ? null : overworld.getSaveHandler().getWorldDirectory();
    }

    public static void check() {
        if (!Presentation1205.lowDiskSpace()) {
            return;
        }
        File folder = worldFolder();
        if (folder == null) {
            return;
        }
        checks++;
        Listener l = listener;
        if (l != null && DiskSpace.isLow(folder)) {
            l.lowDiskSpace();
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (!event.getWorld().isRemote && event.getWorld().provider.getDimension() == 0) {
            this.ticksUntilAutosave = AUTOSAVE_INTERVAL;
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            if (this.afterSaveAll) {
                this.afterSaveAll = false;
                check();
            }
            advance(1);
        }
    }

    public void advance(int ticks) {
        this.ticksUntilAutosave -= ticks;
        if (this.ticksUntilAutosave <= 0) {
            this.ticksUntilAutosave = AUTOSAVE_INTERVAL;
            check();
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onCommand(CommandEvent event) {
        if (!"save-all".equals(event.getCommand().getName())) {
            return;
        }
        MinecraftServer server = event.getSender().getServer();
        if (server != null && !server.isDedicatedServer()) {
            this.afterSaveAll = true;
        }
    }
}

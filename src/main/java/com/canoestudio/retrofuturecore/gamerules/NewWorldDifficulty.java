package com.canoestudio.retrofuturecore.gamerules;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;

public final class NewWorldDifficulty {

    @Nullable
    private static volatile String folder;
    @Nullable
    private static volatile EnumDifficulty pending;
    @Nullable
    public static volatile EnumDifficulty lastApplied;

    public static void expect(String folder, EnumDifficulty difficulty) {
        NewWorldDifficulty.folder = folder;
        NewWorldDifficulty.pending = difficulty;
    }

    public static void clear() {
        folder = null;
        pending = null;
    }

    @Nullable
    public static EnumDifficulty pending() {
        return pending;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        EnumDifficulty d = pending;
        String expected = folder;
        if (event.phase != TickEvent.Phase.START || d == null || expected == null) {
            return;
        }
        clear();
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        WorldServer overworld = server == null ? null : server.getWorld(0);
        if (overworld == null || !expected.equals(server.getFolderName()) || overworld.getTotalWorldTime() != 0L) {
            return;
        }
        server.setDifficultyForAllWorlds(d);
        lastApplied = overworld.getDifficulty();
        RetroFutureCore.LOGGER.info("Create World: the new world {} took difficulty {}", expected, lastApplied);
    }
}

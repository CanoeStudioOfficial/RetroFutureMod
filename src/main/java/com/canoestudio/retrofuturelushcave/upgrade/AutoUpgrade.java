package com.canoestudio.retrofuturelushcave.upgrade;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.height.HeightHooks;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.WorldType;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class AutoUpgrade {

    @Nullable
    private static volatile String notice;

    private AutoUpgrade() {
    }

    public enum Result {
        UPGRADING,
        OFF,
        NEW_WORLD,
        ALREADY,
        TYPE,
        REFUSED,
        FAILED
    }

    public static Result run(File dir, WorldInfo info) {
        Result r = decide(dir, info, true);
        if (r != Result.UPGRADING) {
            return r;
        }
        if (LoadChanges.backupFailed(dir)) {
            RetroFutureLushCave.LOGGER.error("Auto upgrade (height.upgradeOldWorlds): skipped, the world's backup "
                    + "could not be made. Nothing was changed; the world keeps y 0-255.");
            return Result.FAILED;
        }
        WorldType type = info.getTerrainType();
        File level = new File(dir, "level.dat");
        File backup = new File(dir, UpgradeCommand.BACKUP);
        try {
            if (!level.isFile()) {
                throw new IOException("no level.dat");
            }
            Files.copy(level.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            RetroFutureLushCave.LOGGER.error("Auto upgrade (height.upgradeOldWorlds): skipped, could not back up {} "
                    + "({}). Nothing was changed; the world keeps y 0-255.", level.getAbsolutePath(), e.toString());
            return Result.FAILED;
        }
        if (!WorldUpgrade.markPending(dir)) {
            RetroFutureLushCave.LOGGER.error("Auto upgrade (height.upgradeOldWorlds): skipped, could not write the "
                    + "upgrade state in {}. Nothing was changed; the world keeps y 0-255.", new File(dir, "data"));
            return Result.FAILED;
        }
        String path = backup.getAbsolutePath();
        RetroFutureLushCave.LOGGER.info("Auto upgrade (height.upgradeOldWorlds): upgrading this {} world to y -64..319 "
                + "as it opens, as 1.18 did. level.dat was backed up as {}. Set height.upgradeOldWorlds=false before "
                + "opening a world to keep it at y 0-255.", type.getName(), path);
        notice = path;
        return Result.UPGRADING;
    }

    public static Result check(File dir, WorldInfo info) {
        return decide(dir, info, false);
    }

    private static Result decide(File dir, WorldInfo info, boolean log) {
        if (!ModConfig.height.upgradeOldWorlds) {
            return Result.OFF;
        }
        if (!HeightHooks.hasRegions(dir)) {
            return Result.NEW_WORLD;
        }
        if (WorldUpgrade.read(new File(new File(dir, "data"), WorldUpgrade.FILE)) != null) {
            if (log) {
                RetroFutureLushCave.LOGGER.info("Auto upgrade (height.upgradeOldWorlds): skipped, this world has an "
                        + "upgrade already.");
            }
            return Result.ALREADY;
        }
        NBTTagCompound saved = WorldUpgrade.read(new File(new File(dir, "data"), HeightHooks.DATA_FILE));
        if (saved != null && saved.getInteger("MinY") != 0) {
            if (log) {
                RetroFutureLushCave.LOGGER.info("Auto upgrade (height.upgradeOldWorlds): skipped, this world runs from "
                        + "y -64 to 319 already.");
            }
            return Result.ALREADY;
        }
        WorldType type = info.getTerrainType();
        if (type != WorldType.DEFAULT && !WorldUpgrade.hybridType(type)) {
            if (log) {
                RetroFutureLushCave.LOGGER.info("Auto upgrade (height.upgradeOldWorlds): skipped, the world type is {}. "
                        + "Only Default worlds and the types in height.otherWorldTypes are upgraded; the world keeps y 0-255.",
                        type.getName());
            }
            return Result.TYPE;
        }
        String why = WorldUpgrade.refusal();
        if (why != null) {
            if (log) {
                RetroFutureLushCave.LOGGER.warn("Auto upgrade (height.upgradeOldWorlds): skipped, {}. The world keeps "
                        + "y 0-255.", why);
            }
            return Result.REFUSED;
        }
        return Result.UPGRADING;
    }

    public static void heightOff(@Nullable File dir) {
        if (dir == null || !ModConfig.height.upgradeOldWorlds || !HeightHooks.hasRegions(dir)
                || WorldUpgrade.read(new File(new File(dir, "data"), WorldUpgrade.FILE)) != null) {
            return;
        }
        RetroFutureLushCave.LOGGER.warn("Auto upgrade (height.upgradeOldWorlds): skipped, {}. The world keeps y 0-255.",
                WorldUpgrade.refusal());
    }

    @SubscribeEvent
    public static void loggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        String path = notice;
        if (path == null || !(event.player instanceof EntityPlayerMP)) {
            return;
        }
        MinecraftServer server = event.player.getServer();
        if (server == null || !server.isSinglePlayer()) {
            notice = null;
            return;
        }
        notice = null;
        TextComponentString line = new TextComponentString("Caves & Cliffs Backport upgraded this world to y -64 to 319 "
                + "as it opened, as 1.18 did (setting height.upgradeOldWorlds). Explored chunks keep everything from y 0 "
                + "up and get deepslate and caves below as they load. level.dat was backed up as " + path + ".");
        line.getStyle().setColor(TextFormatting.GOLD);
        event.player.sendMessage(line);
    }

    @Nullable
    public static String pendingNotice() {
        return notice;
    }
}

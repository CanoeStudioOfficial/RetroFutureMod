package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandGameMode;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.GameType;

public final class HostGameModeCommand extends CommandGameMode {

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        super.execute(server, sender, args);
        if (!Changes.on(ModConfig.changes.hostGameModeDefault)) {
            return;
        }
        GameType mode = getGameModeFromCommand(sender, args[0]);
        EntityPlayer target = args.length >= 2 ? getPlayer(server, sender, args[1]) : getCommandSenderAsPlayer(sender);
        if (isHost(server, target)) {
            // 26.2's MinecraftServer.setDefaultGameType: the world's own game mode (1.12.2's /defaultgamemode call).
            server.setGameType(mode);
        }
    }

    public static boolean isHost(MinecraftServer server, EntityPlayer player) {
        return server.isSinglePlayer() && server.getServerOwner() != null
                && server.getServerOwner().equalsIgnoreCase(player.getName());
    }
}

package com.canoestudio.retrofuturecore.tag;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandReload;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

public final class ReloadCommand extends CommandReload {

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        super.execute(server, sender, args);
        Tags.reload();
    }
}

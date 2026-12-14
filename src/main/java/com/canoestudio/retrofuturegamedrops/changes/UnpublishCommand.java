package com.canoestudio.retrofuturegamedrops.changes;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

import java.util.function.Predicate;

public final class UnpublishCommand extends CommandBase {

    public static volatile Predicate<MinecraftServer> unpublisher;

    @Override
    public String getName() {
        return "unpublish";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 4;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.retrofuturegamedrops.unpublish.usage";
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        Predicate<MinecraftServer> closer = unpublisher;
        if (server.isDedicatedServer() || closer == null || !closer.test(server)) {
            throw new CommandException("commands.unpublish.notPublished");
        }
        notifyCommandListener(sender, this, "commands.unpublish.success");
    }
}

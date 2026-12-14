package com.canoestudio.retrofuturecore.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Team;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class TeamMsgCommand extends CommandBase {

    @Override
    public String getName() {
        return "teammsg";
    }

    @Override
    public List<String> getAliases() {
        return Collections.singletonList("tm");
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.retrofuturecore.teammsg.usage";
    }

    public static ITextComponent teamName(ScorePlayerTeam team) {
        ITextComponent bracketed = new TextComponentString("[" + team.getDisplayName() + "]");
        bracketed.getStyle().setColor(team.getColor())
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentTranslation("chat.type.team.hover")))
                .setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/teammsg "));
        return bracketed;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 0) {
            throw new WrongUsageException(getUsage(sender));
        }
        Entity entity = sender.getCommandSenderEntity();
        if (entity == null) {
            throw new CommandException("permissions.requires.entity");
        }
        Team team = entity.getTeam();
        if (!(team instanceof ScorePlayerTeam)) {
            throw new CommandException("commands.teammsg.failed.noteam");
        }
        List<EntityPlayerMP> receivers = new ArrayList<EntityPlayerMP>();
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            if (player == entity || player.getTeam() == team) {
                receivers.add(player);
            }
        }
        // 26.3's result: the players told.
        sender.setCommandStat(net.minecraft.command.CommandResultStats.Type.QUERY_RESULT, receivers.size());
        if (receivers.isEmpty()) {
            return;
        }
        ITextComponent message = getChatComponentFromNthArg(sender, args, 0, sender.canUseCommand(2, "teammsg"));
        ITextComponent name = teamName((ScorePlayerTeam) team);
        for (EntityPlayerMP player : receivers) {
            player.sendMessage(new TextComponentTranslation(player == entity ? "chat.type.team.sent" : "chat.type.team.text",
                    name, sender.getDisplayName(), message));
        }
    }
}

package com.canoestudio.retrofuturecore.command;

import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandShowSeed;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.world.World;

public final class SeedCommand extends CommandShowSeed {

    public static final String COPY = "/retrofuturecore:copy ";

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (!Presentation.isAtLeast("1.15")) {
            super.execute(server, sender, args);
            return;
        }
        World world = sender.getEntityWorld() != null ? sender.getEntityWorld() : server.getWorld(0);
        String seed = String.valueOf(world.getSeed());
        sender.sendMessage(new TextComponentTranslation("commands.seed.success", copyable(seed)));
    }

    public static ITextComponent copyable(String text) {
        ITextComponent inner = new TextComponentString(text);
        inner.getStyle()
                .setColor(TextFormatting.GREEN)
                .setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, COPY + text))
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentTranslation("chat.copy.click")))
                .setInsertion(text);
        return new TextComponentString("[").appendSibling(inner).appendText("]");
    }
}

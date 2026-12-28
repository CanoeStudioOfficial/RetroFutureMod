package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

/**
 * {@code /dumploot [table id]}: LootTableTweaker's loot table data export, ported for both modern JSON tables and
 * 1.12.2 tables. Logs every table as a markdown table of {@code Pool Name | Entry Name | Item ID | Weight} to the
 * server log and writes the same lines to {@code <game>/retrofuturecore/dumps/dumploot.txt} (or
 * {@code dumploot-<table>.txt} for one table). Permission level 2.
 *
 * @since 2.0.0
 */
public final class DumpLootCommand extends CommandBase {

    @Override
    public String getName() {
        return "dumploot";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.retrofuturecore.dumploot.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length > 1) {
            throw new WrongUsageException(getUsage(sender));
        }
        String filter = args.length == 1 ? args[0] : null;
        sender.sendMessage(new TextComponentTranslation("commands.retrofuturecore.dumploot.start"));
        LootTableDump.Result result = LootTableDump.dump(server, filter);
        for (String line : result.lines) {
            RetroFutureCore.LOGGER.info(line);
        }
        if (filter != null && result.tables == 0) {
            sender.sendMessage(new TextComponentTranslation("commands.retrofuturecore.dumploot.none", filter));
        }
        try {
            File file = LootTableDump.write(filter, result.lines);
            sender.sendMessage(new TextComponentTranslation("commands.retrofuturecore.dumploot.end", result.tables, file.getPath()));
        } catch (IOException | RuntimeException e) {
            RetroFutureCore.LOGGER.error("Could not write the loot table dump.", e);
            throw new CommandException("commands.retrofuturecore.dumploot.failed", e.toString());
        }
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, LootTableDump.tableIds(server));
        }
        return Collections.emptyList();
    }
}

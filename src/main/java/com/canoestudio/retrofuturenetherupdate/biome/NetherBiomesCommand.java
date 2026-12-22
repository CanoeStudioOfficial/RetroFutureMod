package com.canoestudio.retrofuturenetherupdate.biome;

import com.canoestudio.retrofuturenetherupdate.ModConfig;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * {@code /netherbiomes [both|ours|theirs]}: shows or changes this world's mode ({@link NetherMode}) when another mod has
 * replaced the nether. A change is saved in the world and used from its next start: the nether loaded now keeps its
 * generator until then. Ops only (level 2, as {@code /gamerule}).
 */
public final class NetherBiomesCommand extends CommandBase {

    @Override
    public String getName() {
        return "netherbiomes";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.netherbiomes.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        World overworld = server.getWorld(0);
        if (args.length == 0) {
            ModConfig.OtherMods saved = NetherMode.saved(overworld);
            ModConfig.OtherMods mode = saved == null ? NetherMode.current() : saved;
            sender.sendMessage(new TextComponentTranslation(NetherMode.otherNether() ? "commands.netherbiomes.show"
                    : "commands.netherbiomes.show.vanilla", NetherMode.id(mode)));
            if (saved != null && saved != NetherMode.current()) {
                sender.sendMessage(new TextComponentTranslation("commands.netherbiomes.pending", NetherMode.id(NetherMode.current())));
            }
            return;
        }
        ModConfig.OtherMods mode = args.length == 1 ? NetherMode.parse(args[0]) : null;
        if (mode == null) {
            throw new WrongUsageException("commands.netherbiomes.usage");
        }
        NetherMode.save(overworld, mode);
        notifyCommandListener(sender, this, mode == NetherMode.current() ? "commands.netherbiomes.set.now"
                : "commands.netherbiomes.set", NetherMode.id(mode));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length != 1) {
            return Collections.emptyList();
        }
        List<String> ids = new ArrayList<String>();
        for (ModConfig.OtherMods m : ModConfig.OtherMods.values()) {
            ids.add(NetherMode.id(m));
        }
        return getListOfStringsMatchingLastWord(args, ids);
    }
}

package com.canoestudio.retrofuturecore.locate;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.CommandBlockBaseLogic;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.util.text.event.ClickEvent;
import net.minecraft.util.text.event.HoverEvent;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class LocateCommand extends CommandBase {

    static final String STRUCTURE = "structure";
    static final String BIOME = "biome";
    static final String POI = "poi";
    static final String POI_REGISTRY = "minecraft:point_of_interest_type";
    static final String BIOME_REGISTRY = "minecraft:worldgen/biome";

    @Override
    public String getName() {
        return "locate";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "commands.retrofuturecore.locate.usage";
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        World world = sender.getEntityWorld();
        if (!(world instanceof WorldServer)) {
            throw new CommandException("commands.locate.structure.not_found", args.length > 1 ? args[1] : "");
        }
        WorldServer level = (WorldServer) world;
        BlockPos from = sender.getPosition();

        if (args.length == 2 && STRUCTURE.equalsIgnoreCase(args[0])) {
            String key = args[1];
            if (!StructureLocate.isIdLike(key) || !StructureLocate.known(key)) {
                throw new CommandException("commands.locate.structure.invalid", key);
            }
            String printable = StructureLocate.normalize(key);
            StructureLocate.Found found = search(level, from, printable, printable);
            String name = printable.startsWith("#") && !found.id.equals(printable) ? printable + " (" + found.id + ")" : printable;
            reply(server, sender, from, found.pos, name);
            return;
        }
        if (args.length == 2 && BIOME.equalsIgnoreCase(args[0])) {
            locateBiome(server, sender, level, from, args[1]);
            return;
        }
        if (args.length == 2 && POI.equalsIgnoreCase(args[0])) {
            locatePoi(server, sender, level, args[1]);
            return;
        }
        throw new WrongUsageException(getUsage(sender));
    }

    private static void locateBiome(MinecraftServer server, ICommandSender sender, WorldServer world, BlockPos from, String key)
            throws CommandException {
        boolean tag = key.startsWith("#");
        if (!StructureLocate.isIdLike(key) || !BiomeLocate.known(key)) {
            String bare = tag ? key.substring(1) : key;
            throw new CommandException(tag ? "argument.resource_tag.not_found" : "argument.resource.not_found",
                    StructureLocate.isIdLike(key) ? StructureLocate.normalize(bare) : bare, BIOME_REGISTRY);
        }
        String printable = StructureLocate.normalize(key);
        long start = System.nanoTime();
        BiomeLocate.Found found = BiomeLocate.nearest(world, from, printable);
        if (found == null) {
            throw new CommandException("commands.locate.biome.not_found", printable);
        }
        String name = tag ? printable + " (" + found.id + ")" : printable;
        log(name, start);
        reply(server, sender, from, found.pos, name, true, "commands.locate.biome.success");
    }

    private static void locatePoi(MinecraftServer server, ICommandSender sender, WorldServer world, String key)
            throws CommandException {
        boolean tag = key.startsWith("#");
        if (!StructureLocate.isIdLike(key) || !PoiLocate.known(key)) {
            String bare = tag ? key.substring(1) : key;
            throw new CommandException(tag ? "argument.resource_tag.not_found" : "argument.resource.not_found",
                    StructureLocate.isIdLike(key) ? StructureLocate.normalize(bare) : bare, POI_REGISTRY);
        }
        String printable = StructureLocate.normalize(key);
        BlockPos from = new BlockPos(sender.getPositionVector());
        long start = System.nanoTime();
        PoiLocate.Found found = PoiLocate.nearest(world, from, printable);
        if (found == null) {
            throw new CommandException("commands.locate.poi.not_found", printable);
        }
        String name = tag ? printable + " (" + found.id + ")" : printable;
        log(name, start);
        reply(server, sender, from, found.pos, name, false, "commands.locate.poi.success");
    }

    private static StructureLocate.Found search(WorldServer world, BlockPos from, String key, String printable)
            throws CommandException {
        long start = System.nanoTime();
        StructureLocate.Found found;
        try {
            found = StructureLocate.nearest(world, from, key);
        } catch (StructureLocate.Unavailable why) {
            ITextComponent reason = why.reason();
            reason.getStyle().setColor(TextFormatting.RED);
            throw new CommandException("%s", reason);
        }
        if (found == null) {
            throw new CommandException("commands.locate.structure.not_found", printable);
        }
        log(printable, start);
        return found;
    }

    private static void log(String name, long start) {
        RetroFutureCore.LOGGER.info("Locating element {} took {} ms", name, (System.nanoTime() - start) / 1000000L);
    }

    private static void reply(MinecraftServer server, ICommandSender sender, BlockPos from, BlockPos found, String name) {
        reply(server, sender, from, found, name, false, "commands.locate.structure.success");
    }

    private static void reply(MinecraftServer server, ICommandSender sender, BlockPos from, BlockPos found, String name,
                              boolean includeY, String successKey) {
        double dx = found.getX() - from.getX();
        double dy = found.getY() - from.getY();
        double dz = found.getZ() - from.getZ();
        int distance = includeY ? MathHelper.floor(MathHelper.sqrt((float) (dx * dx + dy * dy + dz * dz)))
                : MathHelper.floor(MathHelper.sqrt((float) (dx * dx + dz * dz)));
        String y = includeY ? String.valueOf(found.getY()) : "~";
        ITextComponent coordinates = new TextComponentString("[")
                .appendSibling(new TextComponentTranslation("chat.coordinates", found.getX(), y, found.getZ()))
                .appendText("]");
        coordinates.getStyle()
                .setColor(TextFormatting.GREEN)
                .setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + found.getX() + " " + y + " " + found.getZ()))
                .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TextComponentTranslation("chat.coordinates.tooltip")));
        sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, distance);
        if (acceptsSuccess(server, sender)) {
            sender.sendMessage(new TextComponentTranslation(successKey, name, coordinates, distance));
        }
    }

    private static boolean acceptsSuccess(MinecraftServer server, ICommandSender sender) {
        if (sender instanceof MinecraftServer) {
            return true;
        }
        if (sender instanceof CommandBlockBaseLogic) {
            return ((CommandBlockBaseLogic) sender).shouldTrackOutput();
        }
        World world = server.getWorld(0);
        return world == null || world.getGameRules().getBoolean("sendCommandFeedback");
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                          @Nullable BlockPos targetPos) {
        if (args.length == 1) {
            List<String> options = new ArrayList<String>();
            options.add(STRUCTURE);
            options.add(BIOME);
            options.add(POI);
            return getListOfStringsMatchingLastWord(args, options);
        }
        if (args.length == 2 && STRUCTURE.equalsIgnoreCase(args[0])) {
            return completeIds(args[1]);
        }
        if (args.length == 2 && BIOME.equalsIgnoreCase(args[0])) {
            return completeIds(args[1], BiomeLocate.ids(), BiomeLocate.tags());
        }
        if (args.length == 2 && POI.equalsIgnoreCase(args[0])) {
            return completeIds(args[1], PoiLocate.ids(), PoiLocate.tags());
        }
        return Collections.emptyList();
    }

    static List<String> completeIds(String typed) {
        return completeIds(typed, StructureLocate.ids(), StructureLocate.tags());
    }

    static List<String> completeIds(String typed, List<String> ids, List<String> tags) {
        String lower = typed.toLowerCase(Locale.ROOT);
        boolean tag = lower.startsWith("#");
        String body = tag ? lower.substring(1) : lower;
        boolean full = body.indexOf(':') >= 0;
        List<String> options = tag ? tags : ids;
        if (body.isEmpty()) {
            return options;
        }
        List<String> start = new ArrayList<String>();
        List<String> word = new ArrayList<String>();
        List<String> namespace = new ArrayList<String>();
        for (String option : options) {
            String id = tag ? option.substring(1) : option;
            int colon = id.indexOf(':');
            String target = full ? id : "minecraft".equals(id.substring(0, colon)) ? id.substring(colon + 1) : null;
            if (target != null && target.startsWith(body)) {
                start.add(option);
            } else if (target != null && matchesSubStr(body, target)) {
                word.add(option);
            } else if (!full && id.substring(0, colon).startsWith(body)) {
                namespace.add(option);
            }
        }
        if (!start.isEmpty()) {
            return start;
        }
        if (!word.isEmpty()) {
            String common = org.apache.commons.lang3.StringUtils.getCommonPrefix(word.toArray(new String[0]));
            String commonId = tag ? common.substring(Math.min(1, common.length())) : common;
            String commonTarget = full ? commonId : commonId.substring(commonId.indexOf(':') + 1);
            return word.size() == 1 || matchesSubStr(body, commonTarget) ? word : new ArrayList<String>();
        }
        return namespace;
    }

    static boolean matchesSubStr(String input, String s) {
        for (int i = 0; !s.startsWith(input, i); i++) {
            i = s.indexOf('_', i);
            if (i < 0) {
                return false;
            }
        }
        return true;
    }
}

package com.canoestudio.retrofuturecore.command;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandSetSpawnpoint;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.command.server.CommandSetDefaultSpawnpoint;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.SPacketSpawnPosition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Collections;
import java.util.List;

public final class SpawnCommands {

    private SpawnCommands() {
    }

    static String dimension(World world) {
        int id = world.provider.getDimension();
        String name = world.provider.getDimensionType().getName();
        return id >= -1 && id <= 1 ? "minecraft:" + name : name;
    }

    static void angle(ICommandSender sender, String yaw, String pitch) throws CommandException {
        net.minecraft.entity.Entity self = sender.getCommandSenderEntity();
        parseDouble(self != null ? self.rotationYaw : 0.0, yaw);
        parseDouble(self != null ? self.rotationPitch : 0.0, pitch);
    }

    private static void parseDouble(double base, String word) throws CommandException {
        net.minecraft.command.CommandBase.parseDouble(base, word, false);
    }

    public static final class WorldSpawn extends CommandSetDefaultSpawnpoint {
        @Override
        public String getUsage(ICommandSender sender) {
            return "commands.retrofuturecore.setworldspawn.usage";
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length != 0 && args.length != 3 && args.length != 5) {
                throw new WrongUsageException(getUsage(sender));
            }
            World world = sender.getEntityWorld();
            BlockPos pos = args.length == 0 ? sender.getPosition() : parseBlockPos(sender, args, 0, true);
            if (args.length == 5) {
                angle(sender, args[3], args[4]);
            }
            world.setSpawnPoint(pos);
            server.getPlayerList().sendPacketToAllPlayers(new SPacketSpawnPosition(pos));
            Responses.say(sender, this, true, "commands.setworldspawn.success.new", pos.getX(), pos.getY(), pos.getZ(), 0.0F, 0.0F, dimension(world));
            Responses.result(sender, 1);
        }
    }

    public static final class PlayerSpawn extends CommandSetSpawnpoint {
        @Override
        public String getUsage(ICommandSender sender) {
            return "commands.retrofuturecore.spawnpoint.usage";
        }

        private static boolean modern(String[] args) {
            return args.length == 0 || args.length == 4 || args.length == 6;
        }

        @Override
        public boolean isUsernameIndex(String[] args, int index) {
            return !modern(args) && super.isUsernameIndex(args, index);
        }

        @Override
        public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
            if (args.length == 1) {
                super.execute(server, sender, args);
                return;
            }
            if (!modern(args)) {
                throw new WrongUsageException(getUsage(sender));
            }
            List<EntityPlayerMP> players = args.length == 0 ? Collections.singletonList(Args.self(sender)) : Args.players(server, sender, args[0]);
            BlockPos pos = args.length == 0 ? sender.getPosition() : parseBlockPos(sender, args, 1, true);
            if (args.length == 6) {
                angle(sender, args[4], args[5]);
            }
            World world = sender.getEntityWorld();
            int dim = world.provider.getDimension();
            Responses<EntityPlayerMP> tracker = new Responses<EntityPlayerMP>();
            for (EntityPlayerMP player : players) {
                player.setSpawnChunk(pos, true, dim);
                tracker.track(player);
            }
            String where = dimension(world);
            tracker.send(sender, this, null, true, "commands.spawnpoint.success.single.new", "commands.spawnpoint.success.multiple.new",
                    who -> new Object[] {pos.getX(), pos.getY(), pos.getZ(), 0.0F, 0.0F, where, who});
        }
    }
}

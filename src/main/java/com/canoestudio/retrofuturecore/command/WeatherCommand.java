package com.canoestudio.retrofuturecore.command;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandWeather;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldInfo;

public final class WeatherCommand extends CommandWeather {

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 1 || args.length > 2) {
            throw new WrongUsageException("commands.weather.usage");
        }
        String type = args[0].toLowerCase(java.util.Locale.ROOT); // 1.12.2 took any case
        if (!"clear".equals(type) && !"rain".equals(type) && !"thunder".equals(type)) {
            throw new WrongUsageException("commands.weather.usage");
        }
        int typed = -1;
        if (args.length == 2) {
            String word = args[1];
            boolean unit = !word.isEmpty() && Character.isLetter(word.charAt(word.length() - 1));
            typed = unit ? Args.time(word, 1) : parseInt(word, 1, 1000000) * 20;
        }
        World world = server.worlds[0];
        WorldInfo info = world.getWorldInfo();
        java.util.Random random = world.rand;
        if ("clear".equals(type)) {
            set(info, typed != -1 ? typed : uniform(random, 12000, 180000), 0, false, false);
        } else if ("rain".equals(type)) {
            set(info, 0, typed != -1 ? typed : uniform(random, 12000, 24000), true, false);
        } else {
            set(info, 0, typed != -1 ? typed : uniform(random, 3600, 15600), true, true);
        }
        Responses.say(sender, this, true, "commands.weather.set." + type);
        Responses.result(sender, typed);
    }

    private static void set(WorldInfo info, int clearTime, int rainTime, boolean raining, boolean thundering) {
        info.setCleanWeatherTime(clearTime);
        info.setRainTime(rainTime);
        info.setThunderTime(rainTime);
        info.setRaining(raining);
        info.setThundering(thundering);
    }

    private static int uniform(java.util.Random random, int min, int max) {
        return min + random.nextInt(max - min + 1);
    }
}

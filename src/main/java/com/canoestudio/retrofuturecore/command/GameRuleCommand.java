package com.canoestudio.retrofuturecore.command;

import com.canoestudio.retrofuturecore.gamerules.GameRuleNames;
import com.canoestudio.retrofuturecore.gamerules.GameRuleTable;

import net.minecraft.command.CommandException;
import net.minecraft.command.CommandGameRule;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.GameRules;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;

public final class GameRuleCommand extends CommandGameRule {

    private static volatile BooleanSupplier messages = () -> false;

    public static void modernMessages(BooleanSupplier on) {
        messages = on;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        GameRules rules = server.getWorld(0).getGameRules();
        if (args.length == 0) {
            sender.sendMessage(new TextComponentString(joinNiceStringFromCollection(GameRuleNames.shownNames(rules, false))));
            return;
        }
        boolean modern = messages.getAsBoolean();
        String typed = args[0];
        String shown = GameRuleNames.shownName(typed);
        if (args.length == 1) {
            if (!rules.hasRule(typed)) {
                throw new CommandException("commands.gamerule.norule", typed);
            }
            String value = rules.getString(typed);
            if (modern) {
                sender.sendMessage(new TextComponentTranslation("commands.gamerule.query", shown, value));
            } else {
                sender.sendMessage(new TextComponentString(shown).appendText(" = ").appendText(value));
            }
            sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, result(rules, typed, modern));
            return;
        }
        String value = buildString(args, 1);
        if (rules.areSameType(typed, GameRules.ValueType.BOOLEAN_VALUE) && !"true".equals(value) && !"false".equals(value)) {
            throw new CommandException("commands.generic.boolean.invalid", value);
        }
        if (GameRuleNames.showCurrent() && rules.areSameType(typed, GameRules.ValueType.NUMERICAL_VALUE)) {
            int[] bounds = bounds(typed);
            parseInt(value, bounds[0], bounds[1]);
        }
        if (modern && rules.hasRule(typed) && rules.getString(typed).equals(value)) {
            throw new CommandException("commands.gamerule.not_set", shown, value);
        }
        rules.setOrCreateGameRule(typed, value);
        notifyChange(rules, typed, server);
        sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, result(rules, typed, modern));
        notifyCommandListener(sender, this, modern ? "commands.gamerule.set" : "commands.gamerule.success", shown, value);
    }

    public static void notifyChange(GameRules rules, String typed, MinecraftServer server) {
        String stored = GameRuleNames.storedName(typed);
        notifyGameRuleChange(rules, stored, server);
        if (GameRuleNames.DO_FIRE_TICK.equals(stored) && !GameRuleNames.DO_FIRE_TICK.equals(typed) && rules.hasRule(GameRuleNames.FIRE_AWAY)) {
            notifyGameRuleChange(rules, GameRuleNames.FIRE_AWAY, server);
        }
    }

    private static int result(GameRules rules, String typed, boolean modern) {
        if (modern && rules.areSameType(typed, GameRules.ValueType.BOOLEAN_VALUE)) {
            return rules.getBoolean(typed) ? 1 : 0;
        }
        return rules.getInt(typed);
    }

    private static int[] bounds(String typed) {
        if (GameRuleNames.FIRE.equals(GameRuleNames.shownNameAlways(typed))) {
            return new int[] {-1, Integer.MAX_VALUE};
        }
        GameRuleTable.Rule rule = GameRuleTable.known(GameRuleNames.storedName(typed));
        return rule == null || !rule.numeric ? new int[] {Integer.MIN_VALUE, Integer.MAX_VALUE} : new int[] {rule.min, rule.max};
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, @Nullable BlockPos targetPos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, GameRuleNames.shownNames(server.getWorld(0).getGameRules(), true));
        }
        if (args.length == 2) {
            return super.getTabCompletions(server, sender, args, targetPos);
        }
        return Collections.emptyList();
    }
}

package com.canoestudio.retrofuturecore.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.CommandResultStats;
import net.minecraft.command.ICommand;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.function.Function;

public final class Responses<T> {

    private int total;
    private int count;
    @Nullable private T only;
    private int nonZero;
    @Nullable private T onlyNonZero;

    public void track(T element, int value) {
        total += value;
        only = ++count == 1 ? element : null;
        if (value != 0) {
            onlyNonZero = ++nonZero == 1 ? element : null;
        }
    }

    public void track(T element, boolean value) {
        track(element, value ? 1 : 0);
    }

    public void track(T element) {
        track(element, 1);
    }

    public int total() {
        return total;
    }

    public int count(boolean any) {
        return any ? count : nonZero;
    }

    @Nullable
    public T single(boolean any) {
        return any ? only : onlyNonZero;
    }

    public int send(ICommandSender sender, ICommand command, @Nullable CommandException onZero, boolean broadcast,
                    String singleKey, String multipleKey, Function<Object, Object[]> args) throws CommandException {
        return send(sender, command, onZero, broadcast, false, singleKey, multipleKey, args);
    }

    public int send(ICommandSender sender, ICommand command, @Nullable CommandException onZero, boolean broadcast, boolean any,
                    String singleKey, String multipleKey, Function<Object, Object[]> args) throws CommandException {
        if (onZero != null && count(any) == 0) {
            throw onZero;
        }
        T one = single(any);
        if (one != null) {
            say(sender, command, broadcast, singleKey, args.apply(name(one)));
        } else {
            say(sender, command, broadcast, multipleKey, args.apply(count(any)));
        }
        result(sender, total);
        return total;
    }

    public static void say(ICommandSender sender, ICommand command, boolean broadcast, String key, Object... args) {
        if (broadcast) {
            CommandBase.notifyCommandListener(sender, command, key, args);
        } else {
            sender.sendMessage(new net.minecraft.util.text.TextComponentTranslation(key, args));
        }
    }

    public static void result(ICommandSender sender, int value) {
        sender.setCommandStat(CommandResultStats.Type.QUERY_RESULT, value);
    }

    public static ITextComponent name(Object element) {
        if (element instanceof Entity) {
            return ((Entity) element).getDisplayName();
        }
        if (element instanceof ITextComponent) {
            return (ITextComponent) element;
        }
        return new TextComponentString(String.valueOf(element));
    }

    public static ITextComponent list(Collection<?> items) {
        ITextComponent out = new TextComponentString("");
        boolean first = true;
        for (Object o : items) {
            if (!first) {
                out.appendText(", ");
            }
            out.appendSibling(name(o));
            first = false;
        }
        return out;
    }
}

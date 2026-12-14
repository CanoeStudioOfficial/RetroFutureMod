package com.canoestudio.retrofuturegamedrops.lookfeel;

import java.util.function.IntPredicate;

import javax.annotation.Nullable;

public final class WorldOptionsRules {

    public static final int PORT_MIN = 1024;
    public static final int PORT_MAX = 65535;

    private WorldOptionsRules() {
    }

    public static boolean gameModeActive(boolean hardcore, boolean allowCommands) {
        return !hardcore && allowCommands;
    }

    public static String gameModeTooltip(boolean hardcore, boolean allowCommands, String tooltip) {
        return hardcore ? "options.worldOptions.game_mode.disabled.tooltip"
                : allowCommands ? tooltip : "options.worldOptions.game_mode.disabled.operator.tooltip";
    }

    public static boolean gameRulesActive(boolean hardcore, boolean commands, boolean serverHasCore) {
        return !hardcore && commands && serverHasCore;
    }

    @javax.annotation.Nullable
    public static String gameRulesTooltip(boolean hardcore, boolean commands, boolean serverHasCore) {
        return hardcore ? "editGamerule.inGame.disabled.hardcore.tooltip"
                : commands && serverHasCore ? null : "editGamerule.inGame.disabled.tooltip";
    }

    public static boolean commandAccessActive(boolean lan, boolean allowCommands) {
        return lan && allowCommands;
    }

    public static boolean commandAccessValue(boolean lan, boolean allowCommands, boolean current) {
        return lan && allowCommands && current;
    }

    public static String commandAccessTooltip(boolean lan, boolean allowCommands) {
        return !lan ? "options.worldOptions.guest.command_access.disabled.scope.tooltip"
                : !allowCommands ? "options.worldOptions.guest.command_access.disabled.commands.tooltip"
                : "options.worldOptions.guest.command_access.tooltip";
    }

    public static boolean forceActive(boolean hardcore, boolean lan, boolean commandAccess) {
        return lan && !commandAccess && !hardcore;
    }

    public static boolean forceValue(boolean hardcore, boolean lan, boolean commandAccess, boolean current) {
        if (hardcore || !lan) {
            return true;
        }
        return !commandAccess && current;
    }

    public static String forceTooltip(boolean hardcore, boolean lan, boolean commandAccess, boolean value) {
        return hardcore ? "options.worldOptions.guest.force_game_mode.off.hardcore.tooltip"
                : !lan ? "options.worldOptions.guest.force_game_mode.off.scope.tooltip"
                : commandAccess ? "options.worldOptions.guest.force_game_mode.off.commands.tooltip"
                : value ? "options.worldOptions.guest.force_game_mode.on.tooltip"
                : "options.worldOptions.guest.force_game_mode.off.tooltip";
    }

    @Nullable
    public static String difficultyBlocked(boolean allowed, boolean locked, boolean hardcore) {
        return !allowed ? "options.worldOptions.difficulty.disabled.operator.tooltip"
                : locked ? "options.worldOptions.difficulty.disabled.locked.tooltip"
                : hardcore ? "options.worldOptions.difficulty.disabled.hardcore.tooltip" : null;
    }

    @Nullable
    public static String portError(String text, int initialPort, IntPredicate available) {
        String t = text.trim();
        if (t.isEmpty()) {
            return null;
        }
        int port;
        try {
            port = Integer.parseInt(t);
        } catch (NumberFormatException e) {
            return "lanServer.port.invalid";
        }
        if (port < PORT_MIN || port > PORT_MAX) {
            return "lanServer.port.invalid";
        }
        return port != initialPort && !available.test(port) ? "lanServer.port.unavailable" : null;
    }

    public static boolean active() {
        return com.canoestudio.retrofuturegamedrops.ModConfig.lookAndFeel.enabled
                && com.canoestudio.retrofuturegamedrops.ModConfig.lookAndFeel.worldOptions
                && com.canoestudio.retrofuturecore.presentation.Presentation.isAtLeast(
                        com.canoestudio.retrofuturecore.presentation.LookArea.MENUS, "26.3");
    }
}

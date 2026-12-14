package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.play.client.CPacketChatMessage;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;

import com.mojang.authlib.GameProfile;

import java.util.Map;
import java.util.WeakHashMap;

public final class SpamCounters {

    static final int DEFAULT_SECONDS = 10;

    static int chatThreshold = 20 * DEFAULT_SECONDS;
    static int commandThreshold = 20 * DEFAULT_SECONDS;

    private static final Map<NetHandlerPlayServer, int[]> COUNTS = new WeakHashMap<NetHandlerPlayServer, int[]>();

    private SpamCounters() {
    }

    static void serverStarting(MinecraftServer server) {
        if (server.isDedicatedServer()) {
            chatThreshold = 20 * ServerProperties.getInt(server, "chat-spam-threshold-seconds", DEFAULT_SECONDS);
            commandThreshold = 20 * ServerProperties.getInt(server, "command-spam-threshold-seconds", DEFAULT_SECONDS);
            if (Changes.on(ModConfig.changes.spamThresholds)) {
                // getIntProperty adds a missing key; write them both now, as 26.2's server.properties has them.
                ServerProperties.save(server);
            }
        } else {
            chatThreshold = 0;
            commandThreshold = 0;
        }
        synchronized (COUNTS) {
            COUNTS.clear();
        }
    }

    private static int[] counts(NetHandlerPlayServer handler, int now) {
        int[] c = COUNTS.get(handler);
        if (c == null) {
            c = new int[]{0, 0, now, 0};
            COUNTS.put(handler, c);
        }
        int elapsed = now - c[2];
        if (elapsed > 0) {
            // TickThrottler.tick: one off per tick, down to 0.
            c[0] = Math.max(0, c[0] - elapsed);
            c[1] = Math.max(0, c[1] - elapsed);
        }
        c[2] = now;
        return c;
    }

    public static boolean chatPacket(NetHandlerPlayServer handler, CPacketChatMessage packet) {
        MinecraftServer server = handler.player.server;
        if (server == null || !server.isCallingFromMinecraftThread() || !Changes.on(ModConfig.changes.spamThresholds)) {
            return false;
        }
        String message = org.apache.commons.lang3.StringUtils.normalizeSpace(packet.getMessage());
        synchronized (COUNTS) {
            counts(handler, server.getTickCounter())[3] = message.startsWith("/") ? 1 : 0;
        }
        return false;
    }

    public static int spamLimit(NetHandlerPlayServer handler) {
        if (!Changes.on(ModConfig.changes.spamThresholds)) {
            return 200;
        }
        MinecraftServer server = handler.player.server;
        boolean command;
        synchronized (COUNTS) {
            command = counts(handler, server.getTickCounter())[3] == 1;
        }
        if (count(handler, command, server.getTickCounter())) {
            handler.disconnect(new TextComponentTranslation("disconnect.spam"));
        }
        return Integer.MAX_VALUE;
    }

    public static boolean count(NetHandlerPlayServer handler, boolean command, int now) {
        int count;
        synchronized (COUNTS) {
            int[] c = counts(handler, now);
            int i = command ? 1 : 0;
            c[i] += 20;
            count = c[i];
        }
        int threshold = command ? commandThreshold : chatThreshold;
        return threshold > 0 && count >= threshold && !exempt(handler.player.server, handler.player.getGameProfile());
    }

    public static int[] thresholds() {
        return new int[]{chatThreshold, commandThreshold};
    }

    static boolean exempt(MinecraftServer server, GameProfile profile) {
        if (server.getPlayerList().getOppedPlayers().getEntry(profile) != null) {
            return true;
        }
        return server.isSinglePlayer() && server.getServerOwner() != null
                && server.getServerOwner().equalsIgnoreCase(profile.getName());
    }

    public static int[] countsNow(NetHandlerPlayServer handler, int now) {
        synchronized (COUNTS) {
            int[] c = counts(handler, now);
            return new int[]{c[0], c[1]};
        }
    }

}

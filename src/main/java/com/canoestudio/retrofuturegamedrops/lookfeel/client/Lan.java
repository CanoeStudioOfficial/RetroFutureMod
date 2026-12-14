package com.canoestudio.retrofuturegamedrops.lookfeel.client;

import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import io.netty.channel.ChannelFuture;
import io.netty.channel.local.LocalServerChannel;
import net.minecraft.client.multiplayer.ThreadLanServerPing;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetworkSystem;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.management.PlayerList;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class Lan {

    private Lan() {
    }

    static boolean publish(IntegratedServer server, int port) {
        try {
            server.getNetworkSystem().addEndpoint(null, port);
            ReflectionHelper.setPrivateValue(IntegratedServer.class, server, true, "isPublic", "field_71346_p");
            ThreadLanServerPing ping = new ThreadLanServerPing(server.getMOTD(), String.valueOf(port));
            ReflectionHelper.setPrivateValue(IntegratedServer.class, server, ping, "lanServerPing", "field_71345_q");
            ping.start();
            WorldOptionsScreen.publishedPort = port;
            RetroFutureGameDrops.LOGGER.info("Started on {}", port);
            return true;
        } catch (Exception e) {
            RetroFutureGameDrops.LOGGER.warn("World Options: could not open to LAN on port {}", port, e);
            return false;
        }
    }

    public static boolean unpublish(IntegratedServer server) {
        if (!server.getPublic()) {
            return false;
        }
        RetroFutureGameDrops.LOGGER.info("Unpublishing integrated server (was on port {})", port(server));
        // stopTcpServerListener: every endpoint but the local one the host plays through.
        NetworkSystem network = server.getNetworkSystem();
        List<ChannelFuture> endpoints = ReflectionHelper.getPrivateValue(NetworkSystem.class, network, "endpoints", "field_151274_e");
        synchronized (endpoints) {
            for (Iterator<ChannelFuture> it = endpoints.iterator(); it.hasNext(); ) {
                ChannelFuture future = it.next();
                if (!(future.channel() instanceof LocalServerChannel)) {
                    try {
                        future.channel().close().syncUninterruptibly();
                    } catch (RuntimeException e) {
                        RetroFutureGameDrops.LOGGER.warn("World Options: closing the LAN listener", e);
                    }
                    it.remove();
                }
            }
        }
        PlayerList players = server.getPlayerList();
        String host = server.getServerOwner();
        for (EntityPlayerMP player : new ArrayList<EntityPlayerMP>(players.getPlayers())) {
            if (host == null || !host.equalsIgnoreCase(player.getName())) {
                player.connection.disconnect(new TextComponentTranslation("multiplayer.disconnect.server_shutdown"));
            }
        }
        // teardownPublishedState: the announcer, the port, the scope.
        ThreadLanServerPing ping = ReflectionHelper.getPrivateValue(IntegratedServer.class, server, "lanServerPing", "field_71345_q");
        if (ping != null) {
            ping.interrupt();
        }
        ReflectionHelper.setPrivateValue(IntegratedServer.class, server, null, "lanServerPing", "field_71345_q");
        ReflectionHelper.setPrivateValue(IntegratedServer.class, server, false, "isPublic", "field_71346_p");
        WorldOptionsScreen.publishedPort = -1;
        // 1.12.2's guests' settings (commands for everyone, a forced mode) only meant something while open.
        players.setCommandsAllowedForAll(false);
        players.setGameType(null);
        for (EntityPlayerMP player : players.getPlayers()) {
            players.updatePermissionLevel(player);
        }
        return true;
    }

    public static int tcpListeners(IntegratedServer server) {
        List<ChannelFuture> endpoints = ReflectionHelper.getPrivateValue(NetworkSystem.class, server.getNetworkSystem(),
                "endpoints", "field_151274_e");
        int n = 0;
        synchronized (endpoints) {
            for (ChannelFuture future : endpoints) {
                if (!(future.channel() instanceof LocalServerChannel) && future.channel().isOpen()) {
                    n++;
                }
            }
        }
        return n;
    }

    public static boolean announcing(IntegratedServer server) {
        ThreadLanServerPing ping = ReflectionHelper.getPrivateValue(IntegratedServer.class, server, "lanServerPing", "field_71345_q");
        return ping != null && ping.isAlive() && !ping.isInterrupted();
    }

    static int port(IntegratedServer server) {
        if (!server.getPublic()) {
            return -1;
        }
        if (WorldOptionsScreen.publishedPort > 0) {
            return WorldOptionsScreen.publishedPort;
        }
        ThreadLanServerPing ping = ReflectionHelper.getPrivateValue(IntegratedServer.class, server, "lanServerPing", "field_71345_q");
        if (ping != null) {
            for (Field f : ThreadLanServerPing.class.getDeclaredFields()) {
                if (f.getType() == String.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    try {
                        f.setAccessible(true);
                        Object value = f.get(ping);
                        if (value instanceof String && ((String) value).matches("\\d{1,5}")) {
                            return Integer.parseInt((String) value);
                        }
                    } catch (ReflectiveOperationException | RuntimeException ignored) {
                        // not this field
                    }
                }
            }
        }
        return -1;
    }
}

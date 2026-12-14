package com.canoestudio.retrofuturelushcave.height;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.network.NetworkHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class HeightDimensionsPacket implements IMessage {

    private int[] dimensions = new int[0];

    public int[] dimensions() {
        return this.dimensions.clone();
    }

    public HeightDimensionsPacket() {
    }

    public HeightDimensionsPacket(int[] dimensions) {
        this.dimensions = dimensions;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readShort();
        int[] dims = new int[Math.max(0, Math.min(n, 1024))];
        for (int i = 0; i < dims.length; i++) {
            dims[i] = buf.readInt();
        }
        this.dimensions = dims;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeShort(this.dimensions.length);
        for (int d : this.dimensions) {
            buf.writeInt(d);
        }
    }

    public static final class Handler implements IMessageHandler<HeightDimensionsPacket, IMessage> {
        @Override
        public IMessage onMessage(final HeightDimensionsPacket m, MessageContext ctx) {
            final Set<Integer> dims = new HashSet<Integer>();
            for (int d : m.dimensions) {
                dims.add(d);
            }
            // On the client thread, in order with the join, respawn and chunk packets around it.
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                HeightDimensions.serverExtended = Collections.unmodifiableSet(dims);
                com.canoestudio.retrofuturelushcave.height.client.ClientHeight.extend();
            });
            return null;
        }
    }

    private static void send(EntityPlayerMP player, int[] dims) {
        // A player with no FML connection behind it (another mod's bot or fake player) gets nothing: FML would throw.
        if (player.connection == null || player.connection.netManager == null
                || net.minecraftforge.fml.common.network.handshake.NetworkDispatcher.get(player.connection.netManager) == null) {
            return;
        }
        NetworkHandler.channel.sendTo(new HeightDimensionsPacket(dims), player);
    }

    static void broadcast() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null || server.getPlayerList() == null || NetworkHandler.channel == null) {
            return;
        }
        int[] dims = HeightDimensions.extendedForClients();
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            send(player, dims);
        }
    }

    @Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onConnection(FMLNetworkEvent.ServerConnectionFromClientEvent event) {
            if (!(event.getHandler() instanceof NetHandlerPlayServer) || !HeightContent.allowed()) {
                return;
            }
            EntityPlayerMP player = ((NetHandlerPlayServer) event.getHandler()).player;
            int[] dims = HeightDimensions.extendedForClients();
            if (player != null && dims.length > 0) {
                send(player, dims);
            }
        }

        @SubscribeEvent
        public static void onJoin(EntityJoinWorldEvent event) {
            if (event.getEntity() instanceof EntityPlayerMP && !event.getWorld().isRemote
                    && event.getWorld().provider.getDimension() != 0 && Heights.isExtended(event.getWorld())) {
                EntityPlayerMP player = (EntityPlayerMP) event.getEntity();
                if (player.connection != null) {
                    send(player, HeightDimensions.extendedForClients());
                }
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onUnload(WorldEvent.Unload event) {
            if (event.getWorld().provider.getDimension() != 0) {
                HeightDimensions.unloaded(event.getWorld());
            }
        }

        @SubscribeEvent
        public static void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
            HeightDimensions.serverExtended = Collections.emptySet();
        }

        @SubscribeEvent
        public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            HeightDimensions.serverExtended = Collections.emptySet();
        }
    }
}

package com.canoestudio.retrofuturelushcave.height;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.network.NetworkHandler;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class HeightPacket implements IMessage {

    private int min;
    private int max;

    public HeightPacket() {
    }

    HeightPacket(int min, int max) {
        this.min = min;
        this.max = max;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.min = buf.readInt();
        this.max = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.min);
        buf.writeInt(this.max);
    }

    public static final class Handler implements IMessageHandler<HeightPacket, IMessage> {
        @Override
        public IMessage onMessage(final HeightPacket m, MessageContext ctx) {
            if (m.min != HeightLayout.EXTENDED_MIN_Y || m.max != HeightLayout.EXTENDED_MAX_Y) {
                return null;
            }
            // On the client thread, in order with the join, respawn and chunk packets around it.
            FMLCommonHandler.instance().getWorldThread(ctx.netHandler).addScheduledTask(() -> {
                HeightHooks.serverOverworldExtended = true;
                com.canoestudio.retrofuturelushcave.height.client.ClientHeight.extend();
            });
            return null;
        }
    }

    static boolean needed(World world) {
        return world != null && !world.isRemote && world.provider.getDimension() == 0 && Heights.isExtended(world)
                && world.getWorldInfo().getTerrainType() != HeightContent.worldType();
    }

    private static void send(EntityPlayerMP player, World overworld) {
        // A player with no FML connection behind it (another mod's bot or fake player) gets nothing: FML would throw.
        if (player.connection == null || player.connection.netManager == null
                || net.minecraftforge.fml.common.network.handshake.NetworkDispatcher.get(player.connection.netManager) == null) {
            return;
        }
        NetworkHandler.channel.sendTo(new HeightPacket(Heights.minY(overworld), Heights.maxY(overworld)), player);
    }

    @Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void onConnection(FMLNetworkEvent.ServerConnectionFromClientEvent event) {
            if (!(event.getHandler() instanceof NetHandlerPlayServer)) {
                return;
            }
            EntityPlayerMP player = ((NetHandlerPlayServer) event.getHandler()).player;
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            WorldServer overworld = server == null ? null : server.getWorld(0);
            if (player != null && needed(overworld)) {
                send(player, overworld);
            }
        }

        @SubscribeEvent
        public static void onJoin(EntityJoinWorldEvent event) {
            if (event.getEntity() instanceof EntityPlayerMP && needed(event.getWorld())) {
                EntityPlayerMP player = (EntityPlayerMP) event.getEntity();
                if (player.connection != null) {
                    send(player, event.getWorld());
                }
            }
        }

        @SubscribeEvent
        public static void onConnect(FMLNetworkEvent.ClientConnectedToServerEvent event) {
            HeightHooks.serverOverworldExtended = false;
        }

        @SubscribeEvent
        public static void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            HeightHooks.serverOverworldExtended = false;
        }
    }
}

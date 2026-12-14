package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.network.NetworkHandler;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

public final class CrouchSync {

    public static final int PACKET_ID = 20;

    private static volatile Boolean serverSays;
    private static volatile Boolean serverCrawls;

    private static boolean lastSent;
    private static boolean lastSentCrawl;

    private CrouchSync() {
    }

    static void init() {
        MinecraftForge.EVENT_BUS.register(new CrouchSync.Events());
    }

    public static void register() {
        NetworkHandler.channel().registerMessage(Handler.class, Packet.class, PACKET_ID, Side.CLIENT);
    }

    static boolean active() {
        if (FMLCommonHandler.instance().getEffectiveSide().isServer()) {
            return ModConfig.mechanics.shortCrouch;
        }
        Boolean says = serverSays;
        return says != null && says;
    }

    static boolean crawling() {
        if (FMLCommonHandler.instance().getEffectiveSide().isServer()) {
            return ModConfig.mechanics.crawling;
        }
        Boolean says = serverCrawls;
        return says != null && says;
    }

    private static Packet own() {
        return new Packet(ModConfig.mechanics.shortCrouch, ModConfig.mechanics.crawling);
    }

    public static final class Events {

        @SubscribeEvent
        public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP && NetworkHandler.channel() != null) {
                NetworkHandler.channel().sendTo(own(), (EntityPlayerMP) event.player);
            }
        }

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase != TickEvent.Phase.END) {
                return;
            }
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (server == null || server.getTickCounter() % 20 != 0) {
                return;
            }
            boolean now = ModConfig.mechanics.shortCrouch;
            boolean crawl = ModConfig.mechanics.crawling;
            if (now != lastSent || crawl != lastSentCrawl) {
                lastSent = now;
                lastSentCrawl = crawl;
                if (NetworkHandler.channel() != null) {
                    NetworkHandler.channel().sendToAll(own());
                }
            }
        }

        @SubscribeEvent
        public void onServerStarted(net.minecraftforge.event.world.WorldEvent.Load event) {
            if (!event.getWorld().isRemote) {
                lastSent = ModConfig.mechanics.shortCrouch;
                lastSentCrawl = ModConfig.mechanics.crawling;
            }
        }

        @SubscribeEvent
        public void onDisconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
            serverSays = null;
            serverCrawls = null;
        }
    }

    public static final class Packet implements IMessage {
        boolean on;
        boolean crawl;

        public Packet() {
        }

        public Packet(boolean on, boolean crawl) {
            this.on = on;
            this.crawl = crawl;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
            // A 2.8.1 server sends the short crouch only: no crawling from this mod there.
            this.crawl = buf.isReadable() && buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
            buf.writeBoolean(this.crawl);
        }

        public boolean shortCrouch() {
            return this.on;
        }

        public boolean crawling() {
            return this.crawl;
        }
    }

    public static final class Handler implements IMessageHandler<Packet, IMessage> {
        @Override
        public IMessage onMessage(Packet message, MessageContext ctx) {
            final boolean on = message.on;
            final boolean crawl = message.crawl;
            Minecraft.getMinecraft().addScheduledTask(() -> {
                serverSays = on;
                serverCrawls = crawl;
            });
            return null;
        }
    }
}

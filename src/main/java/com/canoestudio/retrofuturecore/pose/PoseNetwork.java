package com.canoestudio.retrofuturecore.pose;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.NetworkManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.common.network.handshake.NetworkDispatcher;
import net.minecraftforge.fml.common.versioning.DefaultArtifactVersion;

import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class PoseNetwork {

    public static final String CHANNEL = "retrofuturecore";

    private static SimpleNetworkWrapper channel;

    private PoseNetwork() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(PosePacket.Handler.class, PosePacket.class, 0, Side.CLIENT);
        channel.registerMessage(SwimSwitchPacket.Handler.class, SwimSwitchPacket.class, 1, Side.CLIENT);
        channel.registerMessage(CrawlKeyPacket.Handler.class, CrawlKeyPacket.class, 2, Side.SERVER);
    }

    static final String SWIM_SWITCH_SINCE = "1.6.1";

    static void sendSwimSwitch(EntityPlayerMP player) {
        if (channel == null || player instanceof FakePlayer || player.connection == null
                || player.connection.getNetworkManager() == null || player.connection.getNetworkManager().channel() == null) {
            return;
        }
        if (!clientReadsSwimSwitch(player)) {
            return;
        }
        Swimming.markCoreClient(player);
        if (clientReadsMoves(player)) {
            CoreMoves.markClient(player);
        }
        channel.sendTo(new SwimSwitchPacket(CoreConfig.movement.swimming, CoreConfig.movement.crawling,
                CoreConfig.movement.shortCrouch), player);
    }

    static boolean clientReadsSwimSwitch(EntityPlayerMP player) {
        NetworkManager manager = player.connection.getNetworkManager();
        if (manager.isLocalChannel()) {
            return true;
        }
        NetworkDispatcher dispatcher = NetworkDispatcher.get(manager);
        Map<String, String> mods = dispatcher == null ? null : dispatcher.getModList();
        return readsSwimSwitch(mods == null ? null : mods.get(RetroFutureCore.MOD_ID));
    }

    static boolean clientReadsMoves(EntityPlayerMP player) {
        NetworkManager manager = player.connection.getNetworkManager();
        if (manager.isLocalChannel()) {
            return true;
        }
        NetworkDispatcher dispatcher = NetworkDispatcher.get(manager);
        Map<String, String> mods = dispatcher == null ? null : dispatcher.getModList();
        return readsSince(mods == null ? null : mods.get(RetroFutureCore.MOD_ID), CoreMoves.SINCE);
    }

    static boolean readsSince(String version, String since) {
        if (version == null || version.isEmpty()) {
            return false;
        }
        if (!Character.isDigit(version.charAt(0))) {
            return true;
        }
        return new DefaultArtifactVersion(version).compareTo(new DefaultArtifactVersion(since)) >= 0;
    }

    public static boolean readsSwimSwitch(String version) {
        if (version == null || version.isEmpty()) {
            return false;
        }
        if (!Character.isDigit(version.charAt(0))) {
            return true;
        }
        return new DefaultArtifactVersion(version).compareTo(new DefaultArtifactVersion(SWIM_SWITCH_SINCE)) >= 0;
    }

    public static void sendCrawlKey(boolean down) {
        if (channel != null && CoreMoves.serverTakesCrawlKey()) {
            channel.sendToServer(new CrawlKeyPacket(down));
        }
    }

    static void sendToTrackers(EntityPlayer player, Pose pose) {
        if (channel != null) {
            channel.sendToAllTracking(new PosePacket(player.getEntityId(), pose), player);
        }
    }

    static void sendTo(EntityPlayerMP to, EntityPlayer whose, Pose pose) {
        if (channel != null) {
            channel.sendTo(new PosePacket(whose.getEntityId(), pose), to);
        }
    }

    public static final class SwimSwitchPacket implements IMessage {

        boolean on;
        boolean crawl;
        boolean crouch;
        boolean crawlKey = true;

        public SwimSwitchPacket() {
        }

        public SwimSwitchPacket(boolean on) {
            this(on, false, false);
        }

        public SwimSwitchPacket(boolean on, boolean crawl, boolean crouch) {
            this.on = on;
            this.crawl = crawl;
            this.crouch = crouch;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
            this.crawl = buf.isReadable() && buf.readBoolean();
            this.crouch = buf.isReadable() && buf.readBoolean();
            this.crawlKey = buf.isReadable() && buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
            buf.writeBoolean(this.crawl);
            buf.writeBoolean(this.crouch);
            buf.writeBoolean(this.crawlKey);
        }

        public boolean on() {
            return this.on;
        }

        public boolean crawl() {
            return this.crawl;
        }

        public boolean crouch() {
            return this.crouch;
        }

        public static final class Handler implements IMessageHandler<SwimSwitchPacket, IMessage> {
            @Override
            public IMessage onMessage(SwimSwitchPacket message, MessageContext ctx) {
                Swimming.receivedServerSwitch(message.on);
                CoreMoves.receivedServerSwitches(message.crawl, message.crouch);
                CoreMoves.receivedCrawlKey(message.crawlKey);
                return null;
            }
        }
    }

    public static final class CrawlKeyPacket implements IMessage {

        boolean down;

        public CrawlKeyPacket() {
        }

        public CrawlKeyPacket(boolean down) {
            this.down = down;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.down = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.down);
        }

        public static final class Handler implements IMessageHandler<CrawlKeyPacket, IMessage> {
            @Override
            public IMessage onMessage(CrawlKeyPacket message, MessageContext ctx) {
                EntityPlayerMP player = ctx.getServerHandler().player;
                boolean down = message.down;
                player.getServerWorld().addScheduledTask(() -> Poses.setCrawlKey(player, down));
                return null;
            }
        }
    }

    public static final class PosePacket implements IMessage {

        int entityId;
        Pose pose = Pose.STANDING;

        public PosePacket() {
        }

        public PosePacket(int entityId, Pose pose) {
            this.entityId = entityId;
            this.pose = pose;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.entityId = buf.readInt();
            this.pose = Pose.byId(buf.readByte());
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.entityId);
            buf.writeByte(this.pose.ordinal());
        }

        public int entityId() {
            return this.entityId;
        }

        public Pose pose() {
            return this.pose;
        }

        public static final class Handler implements IMessageHandler<PosePacket, IMessage> {
            @Override
            public IMessage onMessage(PosePacket message, MessageContext ctx) {
                com.canoestudio.retrofuturecore.pose.client.PoseClient.receive(message.entityId, message.pose.ordinal());
                return null;
            }
        }
    }
}

package com.canoestudio.retrofuturecore.presentation;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.function.LongConsumer;

public final class PingNetwork {

    public static final String CHANNEL = "retrofuturecore_ping";

    private static SimpleNetworkWrapper channel;
    public static volatile LongConsumer onPong;

    private PingNetwork() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(PingHandler.class, Ping.class, 0, Side.SERVER);
        channel.registerMessage(PongHandler.class, Pong.class, 1, Side.CLIENT);
    }

    public static void ping(long time) {
        if (channel != null) {
            channel.sendToServer(new Ping(time));
        }
    }

    public static final class Ping implements IMessage {
        long time;

        public Ping() {
        }

        Ping(long time) {
            this.time = time;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.time = buf.readLong();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeLong(this.time);
        }
    }

    public static final class Pong implements IMessage {
        long time;

        public Pong() {
        }

        Pong(long time) {
            this.time = time;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.time = buf.readLong();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeLong(this.time);
        }
    }

    public static final class PingHandler implements IMessageHandler<Ping, Pong> {
        @Override
        public Pong onMessage(Ping message, MessageContext ctx) {
            return new Pong(message.time);
        }
    }

    public static final class PongHandler implements IMessageHandler<Pong, IMessage> {
        @Override
        public IMessage onMessage(Pong message, MessageContext ctx) {
            LongConsumer handler = onPong;
            if (handler != null) {
                handler.accept(message.time);
            }
            return null;
        }
    }
}

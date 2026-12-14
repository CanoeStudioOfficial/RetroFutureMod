package com.canoestudio.retrofuturecore.mechanics;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class CancelUse {

    public static final String CHANNEL = "retrofuturecore_canceluse";

    private static SimpleNetworkWrapper channel;

    private CancelUse() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(Handler.class, Cancel.class, 0, Side.SERVER);
    }

    public static void send() {
        if (channel != null) {
            channel.sendToServer(new Cancel());
        }
    }

    public static final class Cancel implements IMessage {
        public Cancel() {
        }

        @Override
        public void fromBytes(ByteBuf buf) {
        }

        @Override
        public void toBytes(ByteBuf buf) {
        }
    }

    public static final class Handler implements IMessageHandler<Cancel, IMessage> {
        @Override
        public IMessage onMessage(Cancel message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.isHandActive()) {
                    player.resetActiveHand();
                }
            });
            return null;
        }
    }
}

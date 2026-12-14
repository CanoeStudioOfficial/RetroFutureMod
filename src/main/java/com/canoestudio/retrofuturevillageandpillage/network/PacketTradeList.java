package com.canoestudio.retrofuturevillageandpillage.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.PacketBuffer;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

public class PacketTradeList implements IMessage {

    private int windowId;
    private byte[] data = new byte[0];

    public PacketTradeList() {
    }

    public PacketTradeList(int windowId, MerchantRecipeList recipes) {
        this.windowId = windowId;
        PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
        recipes.writeToBuf(buf);
        this.data = new byte[buf.readableBytes()];
        buf.readBytes(this.data);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.windowId = buf.readInt();
        // Bounded: a trade list is a few kilobytes at most.
        int length = Math.max(0, Math.min(1 << 20, buf.readInt()));
        this.data = new byte[Math.min(length, buf.readableBytes())];
        buf.readBytes(this.data);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.windowId);
        buf.writeInt(this.data.length);
        buf.writeBytes(this.data);
    }

    public static class Handler implements IMessageHandler<PacketTradeList, IMessage> {

        @Override
        public IMessage onMessage(final PacketTradeList message, MessageContext ctx) {
            if (ctx.side != Side.CLIENT) {
                return null;
            }
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    com.canoestudio.retrofuturevillageandpillage.client.MerchantOverlay.acceptTradeList(message.windowId, message.data);
                }
            });
            return null;
        }
    }
}

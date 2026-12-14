package com.canoestudio.retrofutureupdateaquatic.trident;

import io.netty.buffer.ByteBuf;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketSpin implements IMessage {

    int entityId;
    int ticks;

    public PacketSpin() {
    }

    public PacketSpin(int entityId, int ticks) {
        this.entityId = entityId;
        this.ticks = ticks;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.ticks = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeByte(this.ticks);
    }

    public int entityId() {
        return this.entityId;
    }

    public int ticks() {
        return this.ticks;
    }

    public static final class Handler implements IMessageHandler<PacketSpin, IMessage> {
        @Override
        public IMessage onMessage(PacketSpin message, MessageContext ctx) {
            com.canoestudio.retrofutureupdateaquatic.trident.client.TridentClientPackets.spin(message.entityId, message.ticks);
            return null;
        }
    }
}

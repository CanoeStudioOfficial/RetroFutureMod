package com.canoestudio.retrofuturevillageandpillage.network;

import io.netty.buffer.ByteBuf;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketVillagerShake implements IMessage {

    private int entityId;

    public PacketVillagerShake() {
    }

    public PacketVillagerShake(int entityId) {
        this.entityId = entityId;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
    }

    public int getEntityId() {
        return this.entityId;
    }

    public static class Handler implements IMessageHandler<PacketVillagerShake, IMessage> {

        @Override
        public IMessage onMessage(final PacketVillagerShake message, MessageContext ctx) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    com.canoestudio.retrofuturevillageandpillage.client.HeadShake.accept(message);
                }
            });

            return null;
        }
    }
}

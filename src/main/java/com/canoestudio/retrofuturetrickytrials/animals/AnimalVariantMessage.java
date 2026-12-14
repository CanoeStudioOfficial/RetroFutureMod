package com.canoestudio.retrofuturetrickytrials.animals;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class AnimalVariantMessage implements IMessage {

    public static final int ID = 80;

    int entity;
    byte variant;

    public AnimalVariantMessage() {
    }

    AnimalVariantMessage(int entity, FarmVariant variant) {
        this.entity = entity;
        this.variant = (byte) variant.ordinal();
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entity = buf.readInt();
        this.variant = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entity);
        buf.writeByte(this.variant);
    }

    public static final class Handler implements IMessageHandler<AnimalVariantMessage, IMessage> {
        @Override
        public IMessage onMessage(AnimalVariantMessage m, MessageContext ctx) {
            com.canoestudio.retrofuturetrickytrials.animals.client.AnimalsClient.schedule(m.entity, m.variant);
            return null;
        }
    }
}

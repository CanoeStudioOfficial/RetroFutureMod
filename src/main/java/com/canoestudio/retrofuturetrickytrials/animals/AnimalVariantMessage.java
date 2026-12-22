package com.canoestudio.retrofuturetrickytrials.animals;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server to client, packet id 80 (the animals' block): a cow's, pig's or chicken's variant, sent when a player starts
 * tracking it and whenever it changes. The handler names no client type: it hands the numbers to
 * {@code animals.client.AnimalsClient}.
 */
public final class AnimalVariantMessage implements IMessage {

    public static final int ID = 80;

    int entity;
    /** The variant's id ({@code minecraft:cold}, or a data pack's), since 1.9.0: a pack's variant has no number. */
    String variant = "";

    public AnimalVariantMessage() {
    }

    AnimalVariantMessage(int entity, String variant) {
        this.entity = entity;
        this.variant = variant;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entity = buf.readInt();
        this.variant = net.minecraftforge.fml.common.network.ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entity);
        net.minecraftforge.fml.common.network.ByteBufUtils.writeUTF8String(buf, this.variant);
    }

    public static final class Handler implements IMessageHandler<AnimalVariantMessage, IMessage> {
        @Override
        public IMessage onMessage(AnimalVariantMessage m, MessageContext ctx) {
            com.canoestudio.retrofuturetrickytrials.animals.client.AnimalsClient.schedule(m.entity, m.variant);
            return null;
        }
    }
}

package com.canoestudio.retrofuturetrickytrials.spear;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class SpearHitMessage implements IMessage {

    int entityId;
    boolean wood;

    public SpearHitMessage() {
    }

    public SpearHitMessage(int entityId, boolean wood) {
        this.entityId = entityId;
        this.wood = wood;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.wood = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeBoolean(this.wood);
    }

    public static final class Handler implements IMessageHandler<SpearHitMessage, IMessage> {
        @Override
        public IMessage onMessage(final SpearHitMessage m, MessageContext ctx) {
            com.canoestudio.retrofuturetrickytrials.spear.client.SpearClient.kineticHit(m.entityId, m.wood);
            return null;
        }
    }
}

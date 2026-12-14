package com.canoestudio.retrofuturetrickytrials.effects;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class EffectParticlesMessage implements IMessage {

    int entityId;
    int state;

    public EffectParticlesMessage() {
    }

    EffectParticlesMessage(int entityId, int state) {
        this.entityId = entityId;
        this.state = state;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.state = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeInt(this.state);
    }

    public static final class Handler implements IMessageHandler<EffectParticlesMessage, IMessage> {
        @Override
        public IMessage onMessage(EffectParticlesMessage message, MessageContext ctx) {
            com.canoestudio.retrofuturetrickytrials.effects.client.EffectsClient.schedule(message.entityId, message.state);
            return null;
        }
    }
}

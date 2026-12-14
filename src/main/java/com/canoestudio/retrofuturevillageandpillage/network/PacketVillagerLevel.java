package com.canoestudio.retrofuturevillageandpillage.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

public class PacketVillagerLevel implements IMessage {

    private int entityId;
    private int level;

    private int careerId;

    private int type;

    public PacketVillagerLevel() {
    }

    public PacketVillagerLevel(int entityId, int level, int careerId, int type) {
        this.entityId = entityId;
        this.level = level;
        this.careerId = careerId;
        this.type = type;
    }

    public int getEntityId() {
        return entityId;
    }

    public int getLevel() {
        return level;
    }

    public int getCareerId() {
        return careerId;
    }

    public int getType() {
        return type;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.level = buf.readInt();
        this.careerId = buf.readInt();
        this.type = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeInt(this.level);
        buf.writeInt(this.careerId);
        buf.writeByte(this.type);
    }

    public static class Handler implements IMessageHandler<PacketVillagerLevel, IMessage> {

        @Override
        public IMessage onMessage(PacketVillagerLevel message, MessageContext ctx) {
            if (ctx.side != Side.CLIENT) {
                return null;
            }

            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    com.canoestudio.retrofuturevillageandpillage.client.VillagerLevelCache.accept(
                            message.getEntityId(), message.getLevel(), message.getCareerId(), message.getType());
                }
            });

            return null;
        }
    }
}

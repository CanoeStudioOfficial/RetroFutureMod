package com.canoestudio.retrofuturevillageandpillage.network;

import io.netty.buffer.ByteBuf;

import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketVillagerSleep implements IMessage {

    private int entityId;
    private boolean sleeping;
    private int bedX;
    private int bedY;
    private int bedZ;

    public PacketVillagerSleep() {
    }

    public PacketVillagerSleep(int entityId, boolean sleeping, int bedX, int bedY, int bedZ) {
        this.entityId = entityId;
        this.sleeping = sleeping;
        this.bedX = bedX;
        this.bedY = bedY;
        this.bedZ = bedZ;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entityId = buf.readInt();
        this.sleeping = buf.readBoolean();
        this.bedX = buf.readInt();
        this.bedY = buf.readInt();
        this.bedZ = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.entityId);
        buf.writeBoolean(this.sleeping);
        buf.writeInt(this.bedX);
        buf.writeInt(this.bedY);
        buf.writeInt(this.bedZ);
    }

    public int getEntityId() {
        return this.entityId;
    }

    public boolean isSleeping() {
        return this.sleeping;
    }

    public int getBedX() {
        return this.bedX;
    }

    public int getBedY() {
        return this.bedY;
    }

    public int getBedZ() {
        return this.bedZ;
    }

    public static class Handler implements IMessageHandler<PacketVillagerSleep, IMessage> {

        @Override
        public IMessage onMessage(final PacketVillagerSleep message, MessageContext ctx) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    com.canoestudio.retrofuturevillageandpillage.client.SleepCache.accept(message);
                }
            });

            return null;
        }
    }
}

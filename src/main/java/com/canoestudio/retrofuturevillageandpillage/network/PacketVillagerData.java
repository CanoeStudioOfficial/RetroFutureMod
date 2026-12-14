package com.canoestudio.retrofuturevillageandpillage.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;

public class PacketVillagerData implements IMessage {

    private int xp;

    private int level = 1;

    private int[] tradeXp = new int[0];

    private int[] tradeUses = new int[0];

    private int[] basePrices = new int[0];

    public PacketVillagerData() {
    }

    public PacketVillagerData(int xp, int level, int[] tradeXp, int[] tradeUses, int[] basePrices) {
        this.xp = xp;
        this.level = level;
        this.tradeXp = tradeXp;
        this.tradeUses = tradeUses;
        this.basePrices = basePrices;
    }

    public int getXp() {
        return xp;
    }

    public int getLevel() {
        return level;
    }

    public int[] getTradeXp() {
        return tradeXp;
    }

    public int[] getTradeUses() {
        return tradeUses;
    }

    public int[] getBasePrices() {
        return basePrices;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.xp = buf.readInt();
        this.level = buf.readInt();

        // Bounded so a malformed or hostile packet cannot make the client allocate an enormous
        // array. No villager has anywhere near this many trades.
        int count = Math.max(0, Math.min(256, buf.readInt()));
        this.tradeXp = new int[count];
        for (int i = 0; i < count; i++) {
            this.tradeXp[i] = buf.readInt();
        }

        int useCount = Math.max(0, Math.min(256, buf.readInt()));
        this.tradeUses = new int[useCount];
        for (int i = 0; i < useCount; i++) {
            this.tradeUses[i] = buf.readInt();
        }

        int baseCount = Math.max(0, Math.min(256, buf.readInt()));
        this.basePrices = new int[baseCount];
        for (int i = 0; i < baseCount; i++) {
            this.basePrices[i] = buf.readInt();
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(this.xp);
        buf.writeInt(this.level);
        buf.writeInt(this.tradeXp.length);
        for (int value : this.tradeXp) {
            buf.writeInt(value);
        }

        buf.writeInt(this.tradeUses.length);
        for (int value : this.tradeUses) {
            buf.writeInt(value);
        }

        buf.writeInt(this.basePrices.length);
        for (int value : this.basePrices) {
            buf.writeInt(value);
        }
    }

    public static class Handler implements IMessageHandler<PacketVillagerData, IMessage> {

        @Override
        public IMessage onMessage(PacketVillagerData message, MessageContext ctx) {
            if (ctx.side != Side.CLIENT) {
                return null;
            }

            // Network messages arrive on a netty thread. Touching client state from there races
            // with rendering, so hand the work back to the main thread.
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    com.canoestudio.retrofuturevillageandpillage.client.MerchantOverlay.acceptData(message.getXp(), message.getLevel(),
                            message.getTradeXp(), message.getTradeUses(), message.getBasePrices());
                }
            });

            return null;
        }
    }
}

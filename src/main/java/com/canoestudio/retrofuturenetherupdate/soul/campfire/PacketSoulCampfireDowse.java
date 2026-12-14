package com.canoestudio.retrofuturenetherupdate.soul.campfire;

import com.canoestudio.retrofuturenetherupdate.network.NetworkHandler;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public class PacketSoulCampfireDowse implements IMessage {

    private BlockPos pos = BlockPos.ORIGIN;
    private boolean signal;

    public PacketSoulCampfireDowse() {
    }

    public PacketSoulCampfireDowse(BlockPos pos, boolean signal) {
        this.pos = pos;
        this.signal = signal;
    }

    static void send(World world, BlockPos pos, boolean signal) {
        if (NetworkHandler.channel == null) {
            return;
        }
        NetworkHandler.channel.sendToAllAround(new PacketSoulCampfireDowse(pos, signal),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(),
                        pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 64.0D));
    }

    public BlockPos pos() {
        return this.pos;
    }

    public boolean signal() {
        return this.signal;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.pos = BlockPos.fromLong(buf.readLong());
        this.signal = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.pos.toLong());
        buf.writeBoolean(this.signal);
    }

    public static class Handler implements IMessageHandler<PacketSoulCampfireDowse, IMessage> {

        @Override
        public IMessage onMessage(final PacketSoulCampfireDowse message, MessageContext ctx) {
            net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    com.canoestudio.retrofuturenetherupdate.soul.campfire.client.SoulCampfireParticles.dowse(message);
                }
            });
            return null;
        }
    }
}

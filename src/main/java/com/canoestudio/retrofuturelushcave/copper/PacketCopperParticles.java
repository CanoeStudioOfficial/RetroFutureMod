package com.canoestudio.retrofuturelushcave.copper;

import com.canoestudio.retrofuturelushcave.network.NetworkHandler;

import io.netty.buffer.ByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class PacketCopperParticles implements IMessage {

    public static final int WAX_ON = 0, WAX_OFF = 1, SCRAPE = 2;

    public BlockPos pos;
    public int kind;

    public PacketCopperParticles() {
    }

    public PacketCopperParticles(BlockPos pos, int kind) {
        this.pos = pos;
        this.kind = kind;
    }

    public static void send(World world, BlockPos pos, int kind) {
        if (world.isRemote || NetworkHandler.channel == null) {
            return;
        }
        NetworkHandler.channel.sendToAllAround(new PacketCopperParticles(pos, kind),
                new NetworkRegistry.TargetPoint(world.provider.getDimension(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 64));
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.pos = BlockPos.fromLong(buf.readLong());
        this.kind = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.pos.toLong());
        buf.writeByte(this.kind);
    }

    public static final class Handler implements IMessageHandler<PacketCopperParticles, IMessage> {
        @Override
        public IMessage onMessage(PacketCopperParticles message, MessageContext ctx) {
            com.canoestudio.retrofuturelushcave.copper.client.CopperClient.particles(message.pos, message.kind);
            return null;
        }
    }
}

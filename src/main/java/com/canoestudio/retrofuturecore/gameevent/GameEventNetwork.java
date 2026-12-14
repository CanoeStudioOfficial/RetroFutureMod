package com.canoestudio.retrofuturecore.gameevent;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.function.Consumer;

public final class GameEventNetwork {

    public static final String CHANNEL = "retrofuturecore_ge";

    private static SimpleNetworkWrapper channel;

    private GameEventNetwork() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(VibrationPacket.Handler.class, VibrationPacket.class, 0, Side.CLIENT);
    }

    public static void sendVibration(WorldServer world, Vec3d from, PositionSource target, int ticks, double range) {
        if (channel != null) {
            channel.sendToAllAround(new VibrationPacket(from, target, ticks),
                    new NetworkRegistry.TargetPoint(world.provider.getDimension(), from.x, from.y, from.z, range));
        }
    }

    public static class VibrationPacket implements IMessage {

        public Vec3d from = Vec3d.ZERO;
        public NBTTagCompound target = new NBTTagCompound();
        public int ticks;

        public VibrationPacket() {
        }

        public VibrationPacket(Vec3d from, PositionSource target, int ticks) {
            this.from = from;
            target.write(this.target);
            this.ticks = ticks;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.from = new Vec3d(buf.readDouble(), buf.readDouble(), buf.readDouble());
            this.target = ByteBufUtils.readTag(buf);
            this.ticks = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeDouble(this.from.x);
            buf.writeDouble(this.from.y);
            buf.writeDouble(this.from.z);
            ByteBufUtils.writeTag(buf, this.target);
            buf.writeInt(this.ticks);
        }

        public static class Handler implements IMessageHandler<VibrationPacket, IMessage> {
            public static Consumer<VibrationPacket> client = packet -> {
            };

            @Override
            public IMessage onMessage(VibrationPacket message, MessageContext ctx) {
                client.accept(message);
                return null;
            }
        }
    }
}

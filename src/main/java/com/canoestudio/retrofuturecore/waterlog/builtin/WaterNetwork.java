package com.canoestudio.retrofuturecore.waterlog.builtin;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.List;
import java.util.function.Consumer;

public final class WaterNetwork {

    public static final String CHANNEL = "retrofuturecore_water";

    public static final String MODE_CHANNEL = "retrofuturecore_wmode";

    private static SimpleNetworkWrapper channel;
    private static SimpleNetworkWrapper mode;

    static volatile Consumer<IMessage> client;

    private WaterNetwork() {
    }

    public static void setClient(Consumer<IMessage> handler) {
        client = handler;
    }

    public static synchronized void init() {
        if (channel != null) {
            return;
        }
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(new Handler(), ChunkData.class, 0, Side.CLIENT);
        channel.registerMessage(new Handler(), Change.class, 1, Side.CLIENT);
        mode = NetworkRegistry.INSTANCE.newSimpleChannel(MODE_CHANNEL);
        mode.registerMessage(new ModeHandler(), Mode.class, 0, Side.CLIENT);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new Login());
    }

    public static final class Login {
        @SubscribeEvent
        public void login(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent event) {
            if (event.player instanceof EntityPlayerMP && !(event.player instanceof net.minecraftforge.common.util.FakePlayer)
                    && ((EntityPlayerMP) event.player).connection != null) {
                mode.sendTo(new Mode(BuiltinWater.active()), (EntityPlayerMP) event.player);
            }
        }
    }

    public static final class Mode implements IMessage {
        public boolean on;

        public Mode() {
        }

        Mode(boolean on) {
            this.on = on;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.on = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeBoolean(this.on);
        }
    }

    public static final class ModeHandler implements IMessageHandler<Mode, IMessage> {
        @Override
        public IMessage onMessage(Mode message, MessageContext ctx) {
            BuiltinWater.serverSaid(message.on);
            return null;
        }
    }

    public static void forgetServer() {
        BuiltinWater.serverSaid(null);
    }

    public static int changeSize() {
        io.netty.buffer.ByteBuf buf = io.netty.buffer.Unpooled.buffer();
        new Change(BlockPos.ORIGIN, true).toBytes(buf);
        return buf.readableBytes() + 1;
    }

    static void sendChange(World world, BlockPos pos, boolean water) {
        if (channel == null || !(world instanceof WorldServer)) {
            return;
        }
        PlayerChunkMapEntry entry = ((WorldServer) world).getPlayerChunkMap().getEntry(pos.getX() >> 4, pos.getZ() >> 4);
        if (entry == null || !entry.isSentToPlayers()) {
            return;
        }
        Change message = new Change(pos, water);
        for (EntityPlayerMP player : entry.getWatchingPlayers()) {
            channel.sendTo(message, player);
        }
    }

    static void sendChunk(EntityPlayerMP player, Chunk chunk, ChunkWater water) {
        if (channel != null) {
            channel.sendTo(new ChunkData(chunk.x, chunk.z, water.positions()), player);
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void watch(ChunkWatchEvent.Watch event) {
            Chunk chunk = event.getChunkInstance();
            if (chunk == null || !BuiltinWater.active()) {
                return;
            }
            ChunkWater water = WaterStore.of(chunk);
            if (water != null && water.size() > 0) {
                sendChunk(event.getPlayer(), chunk, water);
            }
        }
    }

    public static final class ChunkData implements IMessage {
        public int chunkX;
        public int chunkZ;
        public int[] positions = new int[0];

        public ChunkData() {
        }

        ChunkData(int chunkX, int chunkZ, List<BlockPos> water) {
            this.chunkX = chunkX;
            this.chunkZ = chunkZ;
            this.positions = new int[water.size()];
            for (int i = 0; i < this.positions.length; i++) {
                BlockPos p = water.get(i);
                this.positions[i] = (p.getY() - ChunkWater.MIN_Y) << 8 | (p.getZ() & 15) << 4 | (p.getX() & 15);
            }
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.chunkX = buf.readInt();
            this.chunkZ = buf.readInt();
            int n = buf.readInt();
            if (n < 0 || n > 16 * 16 * (ChunkWater.MAX_Y - ChunkWater.MIN_Y)) {
                n = 0;
            }
            this.positions = new int[n];
            for (int i = 0; i < n; i++) {
                this.positions[i] = buf.readInt();
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.chunkX);
            buf.writeInt(this.chunkZ);
            buf.writeInt(this.positions.length);
            for (int p : this.positions) {
                buf.writeInt(p);
            }
        }

        public void applyTo(ChunkWater water) {
            water.clear();
            for (int p : this.positions) {
                water.set(this.chunkX << 4 | (p & 15), (p >> 8) + ChunkWater.MIN_Y, this.chunkZ << 4 | (p >> 4 & 15), true);
            }
        }
    }

    public static final class Change implements IMessage {
        public long pos;
        public boolean water;

        public Change() {
        }

        Change(BlockPos pos, boolean water) {
            this.pos = pos.toLong();
            this.water = water;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.pos = buf.readLong();
            this.water = buf.readBoolean();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeLong(this.pos);
            buf.writeBoolean(this.water);
        }
    }

    public static final class Handler implements IMessageHandler<IMessage, IMessage> {
        @Override
        public IMessage onMessage(IMessage message, MessageContext ctx) {
            Consumer<IMessage> c = client;
            if (c != null) {
                c.accept(message);
            }
            return null;
        }
    }
}

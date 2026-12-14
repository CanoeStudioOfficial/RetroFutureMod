package com.canoestudio.retrofuturecore.light;

import io.netty.buffer.ByteBuf;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.event.world.ChunkWatchEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public final class LightUpdates {

    public static final String CHANNEL = "retrofuturecore_light";
    private static final int BIAS = 16;

    private static SimpleNetworkWrapper channel;

    private LightUpdates() {
    }

    public static void init() {
        channel = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        channel.registerMessage(LightPacket.Handler.class, LightPacket.class, 0, Side.CLIENT);
    }

    static long bit(int sectionY) {
        int b = sectionY + BIAS;
        return b < 0 || b > 63 ? 0L : 1L << b;
    }

    static boolean lit(ExtendedBlockStorage s) {
        for (byte b : s.getBlockLight().getData()) {
            if (b != 0) {
                return true;
            }
        }
        if (s.getSkyLight() != null) {
            for (byte b : s.getSkyLight().getData()) {
                if (b != (byte) 0xFF) {
                    return true;
                }
            }
        }
        return false;
    }

    static final class Listener implements IWorldEventListener {
        final WorldServer world;
        final Long2LongOpenHashMap changed = new Long2LongOpenHashMap();

        Listener(WorldServer world) {
            this.world = world;
        }

        @Override
        public void notifyLightSet(BlockPos pos) {
            long key = ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4);
            this.changed.put(key, this.changed.get(key) | bit(pos.getY() >> 4));
        }

        void flush() {
            // Core's light engine works its queue first, so this tick's light goes out with it.
            LightEngine.drain(this.world);
            if (this.changed.isEmpty()) {
                return;
            }
            for (Long2LongMap.Entry e : this.changed.long2LongEntrySet()) {
                long key = e.getLongKey();
                int x = (int) key;
                int z = (int) (key >> 32);
                PlayerChunkMapEntry entry = this.world.getPlayerChunkMap().getEntry(x, z);
                if (entry == null || !entry.isSentToPlayers() || entry.getChunk() == null || channel == null) {
                    continue;
                }
                LightPacket packet = LightPacket.of(entry.getChunk(), e.getLongValue());
                if (packet != null) {
                    entry.sendPacket(channel.getPacketFrom(packet));
                }
            }
            this.changed.clear();
        }

        @Override
        public void notifyBlockUpdate(World worldIn, BlockPos pos, net.minecraft.block.state.IBlockState oldState,
                net.minecraft.block.state.IBlockState newState, int flags) {
        }

        @Override
        public void markBlockRangeForRenderUpdate(int x1, int y1, int z1, int x2, int y2, int z2) {
        }

        @Override
        public void playSoundToAllNearExcept(@Nullable EntityPlayer player, SoundEvent soundIn, SoundCategory category,
                double x, double y, double z, float volume, float pitch) {
        }

        @Override
        public void playRecord(SoundEvent soundIn, BlockPos pos) {
        }

        @Override
        public void spawnParticle(int particleID, boolean ignoreRange, double xCoord, double yCoord, double zCoord,
                double xSpeed, double ySpeed, double zSpeed, int... parameters) {
        }

        @Override
        public void spawnParticle(int id, boolean ignoreRange, boolean minimiseParticleLevel, double x, double y, double z,
                double xSpeed, double ySpeed, double zSpeed, int... parameters) {
        }

        @Override
        public void onEntityAdded(Entity entityIn) {
        }

        @Override
        public void onEntityRemoved(Entity entityIn) {
        }

        @Override
        public void broadcastSound(int soundID, BlockPos pos, int data) {
        }

        @Override
        public void playEvent(EntityPlayer player, int type, BlockPos blockPosIn, int data) {
        }

        @Override
        public void sendBlockBreakProgress(int breakerId, BlockPos pos, int progress) {
        }
    }

    public static final class Events {
        private final List<Listener> listeners = new ArrayList<Listener>();

        @SubscribeEvent
        public void load(WorldEvent.Load event) {
            if (event.getWorld() instanceof WorldServer) {
                Listener l = new Listener((WorldServer) event.getWorld());
                event.getWorld().addEventListener(l);
                this.listeners.add(l);
            }
        }

        @SubscribeEvent
        public void unload(WorldEvent.Unload event) {
            this.listeners.removeIf(l -> l.world == event.getWorld());
        }

        @SubscribeEvent
        public void watch(ChunkWatchEvent.Watch event) {
            Chunk chunk = event.getChunkInstance();
            if (chunk == null || channel == null) {
                return;
            }
            long mask = 0L;
            for (ExtendedBlockStorage s : chunk.getBlockStorageArray()) {
                if (s != Chunk.NULL_BLOCK_STORAGE && s.isEmpty() && lit(s)) {
                    mask |= bit(s.getYLocation() >> 4);
                }
            }
            LightPacket packet = mask == 0L ? null : LightPacket.of(chunk, mask);
            if (packet != null) {
                channel.sendTo(packet, event.getPlayer());
            }
        }

        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)) {
                return;
            }
            for (Listener l : this.listeners) {
                if (l.world == event.world) {
                    l.flush();
                }
            }
        }
    }

    public static class LightPacket implements IMessage {
        public int x;
        public int z;
        public int[] sectionY = new int[0];
        public byte[][] sky = new byte[0][];
        public byte[][] block = new byte[0][];

        public LightPacket() {
        }

        @Nullable
        static LightPacket of(Chunk chunk, long mask) {
            List<ExtendedBlockStorage> found = new ArrayList<ExtendedBlockStorage>();
            for (ExtendedBlockStorage s : chunk.getBlockStorageArray()) {
                if (s != Chunk.NULL_BLOCK_STORAGE && (mask & bit(s.getYLocation() >> 4)) != 0) {
                    found.add(s);
                }
            }
            if (found.isEmpty()) {
                return null;
            }
            LightPacket p = new LightPacket();
            p.x = chunk.x;
            p.z = chunk.z;
            int n = found.size();
            p.sectionY = new int[n];
            p.sky = new byte[n][];
            p.block = new byte[n][];
            for (int i = 0; i < n; i++) {
                ExtendedBlockStorage s = found.get(i);
                p.sectionY[i] = s.getYLocation() >> 4;
                p.block[i] = s.getBlockLight().getData().clone();
                p.sky[i] = s.getSkyLight() == null ? null : s.getSkyLight().getData().clone();
            }
            return p;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            this.x = buf.readInt();
            this.z = buf.readInt();
            int n = buf.readUnsignedByte();
            this.sectionY = new int[n];
            this.sky = new byte[n][];
            this.block = new byte[n][];
            for (int i = 0; i < n; i++) {
                this.sectionY[i] = buf.readByte();
                this.block[i] = new byte[2048];
                buf.readBytes(this.block[i]);
                if (buf.readBoolean()) {
                    this.sky[i] = new byte[2048];
                    buf.readBytes(this.sky[i]);
                }
            }
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(this.x);
            buf.writeInt(this.z);
            buf.writeByte(this.sectionY.length);
            for (int i = 0; i < this.sectionY.length; i++) {
                buf.writeByte(this.sectionY[i]);
                buf.writeBytes(this.block[i]);
                buf.writeBoolean(this.sky[i] != null);
                if (this.sky[i] != null) {
                    buf.writeBytes(this.sky[i]);
                }
            }
        }

        public static class Handler implements IMessageHandler<LightPacket, IMessage> {
            public static Consumer<LightPacket> client = packet -> {
            };

            @Override
            public IMessage onMessage(LightPacket message, MessageContext ctx) {
                client.accept(message);
                return null;
            }
        }
    }
}

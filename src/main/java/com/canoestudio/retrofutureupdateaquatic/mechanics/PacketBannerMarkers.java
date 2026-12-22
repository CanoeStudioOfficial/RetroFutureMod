package com.canoestudio.retrofutureupdateaquatic.mechanics;

import io.netty.buffer.ByteBuf;
import net.minecraft.world.storage.MapData;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Server to client (packet id 90): every banner marker of one map, placed as 1.14.4's {@code MapData.updateDecorations}
 * places a decoration (half-pixel steps from the map's center, a banner's rotation of 180 degrees).
 */
public final class PacketBannerMarkers implements IMessage {

    /** One marker as the map draws it. */
    public static final class Shown {
        public final String id;
        public final byte x;
        public final byte y;
        public final byte rotation;
        public final int color;
        public final String name;

        public Shown(String id, byte x, byte y, byte rotation, int color, String name) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.rotation = rotation;
            this.color = color;
            this.name = name;
        }
    }

    public String mapName;
    public final List<Shown> markers = new ArrayList<>();

    public PacketBannerMarkers() {
    }

    public static PacketBannerMarkers of(MapData mapData, List<BannerMarkers.Marker> markers) {
        PacketBannerMarkers p = new PacketBannerMarkers();
        p.mapName = mapData.mapName;
        int scale = 1 << mapData.scale;
        for (BannerMarkers.Marker m : markers) {
            float f = (m.pos.getX() + 0.5F - mapData.xCenter) / scale;
            float f1 = (m.pos.getZ() + 0.5F - mapData.zCenter) / scale;
            if (f < -63.0F || f1 < -63.0F || f > 63.0F || f1 > 63.0F) {
                continue;
            }
            byte x = (byte) (int) (f * 2.0F + 0.5D);
            byte y = (byte) (int) (f1 * 2.0F + 0.5D);
            byte rotation = (byte) (int) ((180.0D + 8.0D) * 16.0D / 360.0D);
            p.markers.add(new Shown(m.id(), x, y, rotation, m.color.getMetadata(), m.name == null ? "" : m.name));
        }
        return p;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.mapName = ByteBufUtils.readUTF8String(buf);
        int n = buf.readShort();
        for (int i = 0; i < n; i++) {
            String id = ByteBufUtils.readUTF8String(buf);
            byte x = buf.readByte();
            byte y = buf.readByte();
            byte rotation = buf.readByte();
            int color = buf.readByte();
            this.markers.add(new Shown(id, x, y, rotation, color, ByteBufUtils.readUTF8String(buf)));
        }
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, this.mapName);
        buf.writeShort(this.markers.size());
        for (Shown m : this.markers) {
            ByteBufUtils.writeUTF8String(buf, m.id);
            buf.writeByte(m.x);
            buf.writeByte(m.y);
            buf.writeByte(m.rotation);
            buf.writeByte(m.color);
            ByteBufUtils.writeUTF8String(buf, m.name);
        }
    }

    public static final class Handler implements IMessageHandler<PacketBannerMarkers, IMessage> {
        @Override
        public IMessage onMessage(PacketBannerMarkers message, MessageContext ctx) {
            com.canoestudio.retrofutureupdateaquatic.mechanics.client.BannerMarkersClient.received(message);
            return null;
        }
    }
}

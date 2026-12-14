package com.canoestudio.retrofutureupdateaquatic.mechanics;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.network.NetworkHandler;

import net.minecraft.block.BlockBanner;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemBanner;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BannerMarkers {

    static final int REACH = 128;

    private BannerMarkers() {
    }

    public static final class Marker {
        public final BlockPos pos;
        public final EnumDyeColor color;
        @Nullable
        public final String name;

        public Marker(BlockPos pos, EnumDyeColor color, @Nullable String name) {
            this.pos = pos;
            this.color = color;
            this.name = name;
        }

        @Nullable
        public static Marker of(World world, BlockPos pos) {
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof TileEntityBanner)) {
                return null;
            }
            TileEntityBanner banner = (TileEntityBanner) tile;
            return new Marker(pos, ItemBanner.getBaseColor(banner.getItem()), banner.hasCustomName() ? banner.getName() : null);
        }

        public String id() {
            return "banner-" + this.pos.getX() + "," + this.pos.getY() + "," + this.pos.getZ();
        }

        NBTTagCompound write() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("X", this.pos.getX());
            tag.setInteger("Y", this.pos.getY());
            tag.setInteger("Z", this.pos.getZ());
            tag.setString("Color", this.color.getName());
            if (this.name != null) {
                tag.setString("Name", this.name);
            }
            return tag;
        }

        static Marker read(NBTTagCompound tag) {
            EnumDyeColor color = EnumDyeColor.WHITE;
            for (EnumDyeColor c : EnumDyeColor.values()) {
                if (c.getName().equals(tag.getString("Color"))) {
                    color = c;
                }
            }
            return new Marker(new BlockPos(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z")), color,
                    tag.hasKey("Name") ? tag.getString("Name") : null);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Marker)) {
                return false;
            }
            Marker m = (Marker) o;
            return this.pos.equals(m.pos) && this.color == m.color && Objects.equals(this.name, m.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.pos, this.color, this.name);
        }
    }

    public static final class Data extends WorldSavedData {
        public static final String NAME = "retrofutureupdateaquatic_banner_markers";

        final Map<String, LinkedHashMap<String, Marker>> maps = new LinkedHashMap<>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            this.maps.clear();
            for (String map : tag.getKeySet()) {
                NBTTagList list = tag.getTagList(map, Constants.NBT.TAG_COMPOUND);
                LinkedHashMap<String, Marker> markers = new LinkedHashMap<>();
                for (int i = 0; i < list.tagCount(); i++) {
                    Marker m = Marker.read(list.getCompoundTagAt(i));
                    markers.put(m.id(), m);
                }
                this.maps.put(map, markers);
            }
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            for (Map.Entry<String, LinkedHashMap<String, Marker>> e : this.maps.entrySet()) {
                if (e.getValue().isEmpty()) {
                    continue;
                }
                NBTTagList list = new NBTTagList();
                for (Marker m : e.getValue().values()) {
                    list.appendTag(m.write());
                }
                tag.setTag(e.getKey(), list);
            }
            return tag;
        }
    }

    public static Data data(World world) {
        Data data = (Data) world.getMapStorage().getOrLoadData(Data.class, Data.NAME);
        if (data == null) {
            data = new Data(Data.NAME);
            world.getMapStorage().setData(Data.NAME, data);
        }
        return data;
    }

    public static List<Marker> markers(World world, String mapName) {
        Map<String, Marker> markers = data(world).maps.get(mapName);
        return markers == null ? new ArrayList<>() : new ArrayList<>(markers.values());
    }

    public static boolean toggle(World world, ItemStack map, BlockPos pos) {
        MapData mapData = Items.FILLED_MAP.getMapData(map, world);
        if (mapData == null) {
            return false;
        }
        int scale = 1 << mapData.scale;
        float dx = (pos.getX() + 0.5F - mapData.xCenter) / scale;
        float dz = (pos.getZ() + 0.5F - mapData.zCenter) / scale;
        if (dx < -63.0F || dz < -63.0F || dx > 63.0F || dz > 63.0F) {
            return false;
        }
        Marker marker = Marker.of(world, pos);
        if (marker == null) {
            return false;
        }
        Data data = data(world);
        LinkedHashMap<String, Marker> markers = data.maps.computeIfAbsent(mapData.mapName, k -> new LinkedHashMap<>());
        if (marker.equals(markers.get(marker.id()))) {
            markers.remove(marker.id());
        } else {
            markers.put(marker.id(), marker);
        }
        data.markDirty();
        sync(world, mapData);
        return true;
    }

    public static void removeStale(World world, MapData mapData, double x, double z) {
        Data data = data(world);
        LinkedHashMap<String, Marker> markers = data.maps.get(mapData.mapName);
        if (markers == null || markers.isEmpty() || mapData.dimension != world.provider.getDimension()) {
            return;
        }
        boolean changed = false;
        for (Iterator<Marker> it = markers.values().iterator(); it.hasNext(); ) {
            Marker m = it.next();
            if (Math.abs(m.pos.getX() + 0.5D - x) > REACH || Math.abs(m.pos.getZ() + 0.5D - z) > REACH || !world.isBlockLoaded(m.pos)) {
                continue;
            }
            if (!m.equals(Marker.of(world, m.pos))) {
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            data.markDirty();
            sync(world, mapData);
        }
    }

    static void sync(World world, MapData mapData) {
        if (NetworkHandler.channel != null && world.getMinecraftServer() != null) {
            NetworkHandler.channel.sendToAll(PacketBannerMarkers.of(mapData, markers(world, mapData.mapName)));
        }
    }

    // ----------------------------------------------------------------------------------------------- events

    @SubscribeEvent
    public static void useMap(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        World world = event.getWorld();
        if (!ModConfig.mechanics.bannerMarkers || stack.getItem() != Items.FILLED_MAP
                || !(world.getBlockState(event.getPos()).getBlock() instanceof BlockBanner)) {
            return;
        }
        if (!world.isRemote) {
            toggle(world, stack, event.getPos());
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        EntityPlayer player = event.player;
        if (event.phase != TickEvent.Phase.END || player.world.isRemote || player.ticksExisted % 10 != 0
                || !ModConfig.mechanics.bannerMarkers) {
            return;
        }
        for (EnumHand hand : EnumHand.values()) {
            ItemStack stack = player.getHeldItem(hand);
            if (stack.getItem() == Items.FILLED_MAP) {
                MapData mapData = Items.FILLED_MAP.getMapData(stack, player.world);
                if (mapData != null) {
                    removeStale(player.world, mapData, player.posX, player.posZ);
                }
            }
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.player instanceof EntityPlayerMP) || NetworkHandler.channel == null) {
            return;
        }
        World world = event.player.world;
        for (Map.Entry<String, LinkedHashMap<String, Marker>> e : data(world).maps.entrySet()) {
            MapData mapData = (MapData) world.getMapStorage().getOrLoadData(MapData.class, e.getKey());
            if (mapData != null && !e.getValue().isEmpty()) {
                NetworkHandler.channel.sendTo(PacketBannerMarkers.of(mapData, new ArrayList<>(e.getValue().values())),
                        (EntityPlayerMP) event.player);
            }
        }
    }
}

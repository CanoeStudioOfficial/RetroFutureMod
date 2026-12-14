package com.canoestudio.retrofuturevillageandpillage.job;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldEventListener;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraft.block.state.IBlockState;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class PoiTickets extends WorldSavedData {

    public enum Kind {
        JOB("Tickets"),
        HOME("Homes");

        final String tag;

        Kind(String tag) {
            this.tag = tag;
        }
    }

    private static final String NAME = "retrofuturevillageandpillage_jobsites";

    private static final long ABSENT_LIMIT = 72000L;

    private static final int ABSENT_AREA = 32;

    private static final long ABSENT_STEP = 1200L;

    private final Map<Kind, Map<BlockPos, UUID>> holders = new EnumMap<Kind, Map<BlockPos, UUID>>(Kind.class);

    private final Map<UUID, Long> absentTicks = new HashMap<UUID, Long>();

    private final Map<UUID, Long> lastChecked = new HashMap<UUID, Long>();

    public PoiTickets(String name) {
        super(name);
        for (Kind kind : Kind.values()) {
            this.holders.put(kind, new HashMap<BlockPos, UUID>());
        }
    }

    public PoiTickets() {
        this(NAME);
    }

    @Nullable
    private static PoiTickets of(World world) {
        if (world == null || world.isRemote) {
            return null;
        }
        MapStorage storage = world.getPerWorldStorage();
        PoiTickets data = (PoiTickets) storage.getOrLoadData(PoiTickets.class, NAME);
        if (data == null) {
            data = new PoiTickets();
            storage.setData(NAME, data);
        }
        return data;
    }

    @Nullable
    public static UUID holder(Kind kind, World world, BlockPos pos) {
        PoiTickets data = of(world);
        return data == null ? null : data.holders.get(kind).get(pos);
    }

    public static boolean isFreeFor(Kind kind, World world, BlockPos pos, EntityVillager villager) {
        PoiTickets data = of(world);
        if (data == null) {
            return true;
        }
        UUID holder = data.holders.get(kind).get(pos);
        if (holder == null || holder.equals(villager.getUniqueID())) {
            return true;
        }
        if (data.isStale(kind, world, pos, holder)) {
            data.holders.get(kind).remove(pos);
            data.forgetIfHoldingNothing(holder);
            data.markDirty();
            return true;
        }
        return false;
    }

    public static boolean take(Kind kind, World world, BlockPos pos, EntityVillager villager) {
        PoiTickets data = of(world);
        if (data == null) {
            return true;
        }
        if (!isFreeFor(kind, world, pos, villager)) {
            return false;
        }
        BlockPos key = pos.toImmutable();
        if (!villager.getUniqueID().equals(data.holders.get(kind).get(key))) {
            data.holders.get(kind).put(key, villager.getUniqueID());
            data.markDirty();
        }
        data.seen(villager.getUniqueID());
        return true;
    }

    public static void release(Kind kind, World world, BlockPos pos, EntityVillager villager) {
        PoiTickets data = of(world);
        if (data != null && villager.getUniqueID().equals(data.holders.get(kind).get(pos))) {
            data.holders.get(kind).remove(pos);
            data.forgetIfHoldingNothing(villager.getUniqueID());
            data.markDirty();
        }
    }

    public static void releaseBlock(Kind kind, World world, BlockPos pos) {
        PoiTickets data = of(world);
        if (data != null) {
            UUID holder = data.holders.get(kind).remove(pos);
            if (holder != null) {
                data.forgetIfHoldingNothing(holder);
                data.markDirty();
            }
        }
    }

    static void releaseAll(World world, UUID owner) {
        PoiTickets data = of(world);
        if (data == null) {
            return;
        }
        boolean changed = false;
        for (Kind kind : Kind.values()) {
            for (Iterator<Map.Entry<BlockPos, UUID>> it = data.holders.get(kind).entrySet().iterator(); it.hasNext(); ) {
                if (it.next().getValue().equals(owner)) {
                    it.remove();
                    changed = true;
                }
            }
        }
        if (data.absentTicks.remove(owner) != null) {
            changed = true;
        }
        data.lastChecked.remove(owner);
        if (changed) {
            data.markDirty();
        }
    }

    @Nullable
    private static BlockPos claimOf(Kind kind, EntityVillager villager) {
        return kind == Kind.JOB ? JobSite.get(villager)
                : com.canoestudio.retrofuturevillageandpillage.home.HomeSite.get(villager);
    }

    private static boolean isRightBlock(Kind kind, World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return kind == Kind.JOB ? JobSiteRegistry.isWorkstation(state.getBlock())
                : com.canoestudio.retrofuturevillageandpillage.home.HomeSite.isBed(state);
    }

    private void seen(UUID holder) {
        this.lastChecked.remove(holder);
        if (this.absentTicks.remove(holder) != null) {
            markDirty();
        }
    }

    private void forgetIfHoldingNothing(UUID holder) {
        for (Map<BlockPos, UUID> map : this.holders.values()) {
            if (map.containsValue(holder)) {
                return;
            }
        }
        this.absentTicks.remove(holder);
        this.lastChecked.remove(holder);
    }

    private boolean isStale(Kind kind, World world, BlockPos pos, UUID holder) {
        Entity entity = world instanceof WorldServer ? ((WorldServer) world).getEntityFromUuid(holder) : null;
        if (entity != null) {
            seen(holder);
            if (!(entity instanceof EntityVillager) || entity.isDead) {
                return true;
            }
            return !pos.equals(claimOf(kind, (EntityVillager) entity));
        }
        if (!world.isAreaLoaded(pos, ABSENT_AREA, false)) {
            // Out of sight, as an unloaded owner is too: the clock does not run, and the next check
            // after the area loads again starts a fresh step rather than counting the gap.
            this.lastChecked.remove(holder);
            return false;
        }
        long now = world.getTotalWorldTime();
        Long last = this.lastChecked.put(holder, now);
        Long absent = this.absentTicks.get(holder);
        long total = absent == null ? 0L : absent;
        if (last != null && now > last) {
            total += Math.min(now - last, ABSENT_STEP);
            this.absentTicks.put(holder, total);
            markDirty();
        }
        return total > ABSENT_LIMIT;
    }

    private void sweep(World world) {
        boolean changed = false;
        for (Kind kind : Kind.values()) {
            for (Iterator<Map.Entry<BlockPos, UUID>> it = this.holders.get(kind).entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<BlockPos, UUID> e = it.next();
                BlockPos pos = e.getKey();
                if (!world.isBlockLoaded(pos, false)) {
                    continue;
                }
                if (!isRightBlock(kind, world, pos) || isStale(kind, world, pos, e.getValue())) {
                    it.remove();
                    changed = true;
                }
            }
        }
        for (Iterator<UUID> it = this.absentTicks.keySet().iterator(); it.hasNext(); ) {
            UUID holder = it.next();
            boolean holds = false;
            for (Map<BlockPos, UUID> map : this.holders.values()) {
                holds |= map.containsValue(holder);
            }
            if (!holds) {
                it.remove();
                this.lastChecked.remove(holder);
                changed = true;
            }
        }
        if (changed) {
            markDirty();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        for (Kind kind : Kind.values()) {
            Map<BlockPos, UUID> map = this.holders.get(kind);
            map.clear();
            NBTTagList list = nbt.getTagList(kind.tag, 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound t = list.getCompoundTagAt(i);
                map.put(new BlockPos(t.getInteger("X"), t.getInteger("Y"), t.getInteger("Z")),
                        new UUID(t.getLong("M"), t.getLong("L")));
            }
        }
        this.absentTicks.clear();
        this.lastChecked.clear();
        NBTTagList absent = nbt.getTagList("Absent", 10);
        for (int i = 0; i < absent.tagCount(); i++) {
            NBTTagCompound t = absent.getCompoundTagAt(i);
            this.absentTicks.put(new UUID(t.getLong("M"), t.getLong("L")), t.getLong("T"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        for (Kind kind : Kind.values()) {
            nbt.setTag(kind.tag, write(this.holders.get(kind)));
        }
        NBTTagList absent = new NBTTagList();
        for (Map.Entry<UUID, Long> e : this.absentTicks.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setLong("M", e.getKey().getMostSignificantBits());
            t.setLong("L", e.getKey().getLeastSignificantBits());
            t.setLong("T", e.getValue());
            absent.appendTag(t);
        }
        nbt.setTag("Absent", absent);
        return nbt;
    }

    private static NBTTagList write(Map<BlockPos, UUID> map) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<BlockPos, UUID> e : map.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("X", e.getKey().getX());
            t.setInteger("Y", e.getKey().getY());
            t.setInteger("Z", e.getKey().getZ());
            t.setLong("M", e.getValue().getMostSignificantBits());
            t.setLong("L", e.getValue().getLeastSignificantBits());
            list.appendTag(t);
        }
        return list;
    }

    // ---- self-test hooks ------------------------------------------------------------------------

    public static void reloadForTest(World world) {
        PoiTickets old = of(world);
        if (old == null) {
            return;
        }
        PoiTickets fresh = new PoiTickets();
        fresh.readFromNBT(old.writeToNBT(new NBTTagCompound()));
        world.getPerWorldStorage().setData(NAME, fresh);
    }

    public static Map<BlockPos, UUID> holdersForTest(Kind kind, World world) {
        PoiTickets data = of(world);
        return data == null ? new HashMap<BlockPos, UUID>() : new HashMap<BlockPos, UUID>(data.holders.get(kind));
    }

    public static void forgetForTest(World world) {
        PoiTickets data = of(world);
        if (data != null) {
            for (Kind kind : Kind.values()) {
                data.holders.get(kind).clear();
            }
            data.absentTicks.clear();
            data.lastChecked.clear();
            data.markDirty();
        }
    }

    // ---- villagers arriving and leaving ---------------------------------------------------------

    public static final class Events {

        @SubscribeEvent
        public void onWorldLoad(WorldEvent.Load event) {
            if (!event.getWorld().isRemote) {
                event.getWorld().addEventListener(new Listener(event.getWorld()));
            }
        }

        @SubscribeEvent
        public void onWorldSave(WorldEvent.Save event) {
            PoiTickets data = event.getWorld().isRemote ? null : of(event.getWorld());
            if (data != null) {
                data.sweep(event.getWorld());
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onTravel(EntityTravelToDimensionEvent event) {
            if (!(event.getEntity() instanceof EntityVillager) || event.getEntity().world.isRemote) {
                return;
            }
            EntityVillager villager = (EntityVillager) event.getEntity();
            if (com.canoestudio.retrofuturevillageandpillage.home.HomeSite.isSleeping(villager)) {
                com.canoestudio.retrofuturevillageandpillage.home.HomeSite.setSleeping(villager, false);
                villager.setNoGravity(false);
            }
            JobSite.clear(villager);
            com.canoestudio.retrofuturevillageandpillage.home.HomeSite.clear(villager);
        }
    }

    private static final class Listener implements IWorldEventListener {

        private final World world;

        Listener(World world) {
            this.world = world;
        }

        @Override
        public void onEntityAdded(Entity entity) {
            if (entity instanceof EntityVillager) {
                PoiTickets data = of(this.world);
                if (data != null) {
                    data.seen(entity.getUniqueID());
                }
            }
        }

        @Override
        public void onEntityRemoved(Entity entity) {
            if (entity instanceof EntityVillager && entity.isDead) {
                releaseAll(this.world, entity.getUniqueID());
            }
        }

        @Override
        public void notifyBlockUpdate(World worldIn, BlockPos pos, IBlockState oldState, IBlockState newState, int flags) {
        }

        @Override
        public void notifyLightSet(BlockPos pos) {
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
        public void spawnParticle(int id, boolean ignoreRange, boolean minimiseParticleLevel, double x, double y,
                                  double z, double xSpeed, double ySpeed, double zSpeed, int... parameters) {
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
}

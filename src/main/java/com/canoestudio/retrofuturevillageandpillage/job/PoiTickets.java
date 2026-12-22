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

/**
 * Who holds each workstation and each bed: 1.14's point-of-interest tickets, one per block.
 *
 * <h2>Why claims stopped being only on the villager</h2>
 * Claims used to live on the villagers alone, and a block counted as taken if a villager <em>near the
 * one searching</em> had recorded it. That only sees owners that are loaded and close: one asleep in a
 * bed across the village, wandered off past the search radius, or standing in a chunk that has not
 * loaded yet was invisible, its workstation or bed looked free, and a second villager took it. Nothing
 * ever noticed afterwards, so the two then shared it for good - for a bed, whoever got there first
 * slept and the other stood beside it, gave it up, and went looking for one at bedtime.
 *
 * <p>So each dimension keeps the 1.14 rule in one place: a job site (any workstation) and a home (a
 * bed, keyed on its head) each have at most one holder, by UUID, saved with the world. A villager may
 * only claim a block nobody holds, and a villager carrying a claim the register gives to someone else
 * loses it - which is how old saves that already have two villagers on one block sort themselves out:
 * the first of them to be asked keeps it, and the others look for another without losing anything
 * else for it.
 *
 * <p>The villager still records its own claim as before; this only decides who is allowed one.
 */
public final class PoiTickets extends WorldSavedData {

    /** The kinds of point of interest that take one villager each. */
    public enum Kind {
        /** A workstation: 1.14's job site. */
        JOB("Tickets"),
        /** A bed, by its head: 1.14's home. */
        HOME("Homes");

        final String tag;

        Kind(String tag) {
            this.tag = tag;
        }
    }

    /** The file name kept from when this held job sites only, so a world that has one keeps it. */
    private static final String NAME = "retrofuturevillageandpillage_jobsites";

    /**
     * How long a holder may be missing <em>while its block's surroundings are loaded</em> before the
     * block is freed: three game days.
     *
     * <h2>The rule</h2>
     * As in 1.14, a holder that is merely unloaded keeps its block, however long it stays unloaded -
     * time with the block's own area unloaded never counts. The clock only runs while the area around
     * the block ({@link #ABSENT_AREA} blocks) is loaded and the holder is not loaded anywhere in the
     * dimension, which is what a villager that no longer exists looks like: its village is right there
     * and it is not in it. Seeing the holder again, anywhere in the dimension, wipes the clock.
     *
     * <p>Deaths, profession changes, broken blocks and dimension changes free a block at once; this is
     * only for owners removed by something that never told anyone (a mod deleting entities, an edited
     * or trimmed save), which would otherwise hold their block forever. Three days of a loaded village
     * without its villager is far past anything a living one does.
     */
    private static final long ABSENT_LIMIT = 72000L;

    /** How far around the block must be loaded for an absent holder's clock to run. */
    private static final int ABSENT_AREA = 32;

    /**
     * The most one check adds to a holder's absence. Checks come at least every autosave (900 ticks);
     * a longer gap means nobody was looking - the area was very likely unloaded - so it is not counted.
     */
    private static final long ABSENT_STEP = 1200L;

    private final Map<Kind, Map<BlockPos, UUID>> holders = new EnumMap<Kind, Map<BlockPos, UUID>>(Kind.class);

    /** Loaded-area ticks each absent holder has been missing, by holder. Saved. */
    private final Map<UUID, Long> absentTicks = new HashMap<UUID, Long>();

    /** When each absent holder was last checked, or none if that check did not count. Not saved. */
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

    /** @return who holds this block, or null if nobody does. */
    @Nullable
    public static UUID holder(Kind kind, World world, BlockPos pos) {
        PoiTickets data = of(world);
        return data == null ? null : data.holders.get(kind).get(pos);
    }

    /**
     * @return true if this villager may hold the block: nobody does, it already does, or the holder on
     * record is gone.
     */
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

    /**
     * Takes the block for this villager if it may; @return true if it now holds it.
     *
     * <p>This is also how a claim from a save made before the register existed is settled: the first
     * villager carrying it to be asked gets the ticket. Whoever else carries it learns it lost only
     * from partial information - the others may have been unloaded - so callers treat that loss
     * gently; see {@link JobSite#validated} and {@code HomeSite.validated}.
     */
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

    /** Gives the block up, if this villager is the one holding it. */
    public static void release(Kind kind, World world, BlockPos pos, EntityVillager villager) {
        PoiTickets data = of(world);
        if (data != null && villager.getUniqueID().equals(data.holders.get(kind).get(pos))) {
            data.holders.get(kind).remove(pos);
            data.forgetIfHoldingNothing(villager.getUniqueID());
            data.markDirty();
        }
    }

    /** The block itself is gone. */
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

    /** Everything this villager holds, of every kind, for a villager leaving for good. */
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

    /** @return true if the block at a loaded position is still the kind this ticket is for. */
    private static boolean isRightBlock(Kind kind, World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return kind == Kind.JOB ? JobSiteRegistry.isWorkstation(state.getBlock())
                : com.canoestudio.retrofuturevillageandpillage.home.HomeSite.isBed(state);
    }

    /** The holder is loaded: its absence clock, if it had one, starts over. */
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

    /**
     * @return true if the holder on record no longer stands behind the ticket: loaded but dead, loaded
     * but claiming something else, or missing from a loaded village for {@link #ABSENT_LIMIT} ticks.
     * A holder that is only unloaded is never stale.
     */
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

    /**
     * Drops tickets nothing stands behind any more, on each world save: a loaded block that is no
     * longer a workstation or a bed (broken while this mod was not watching - another mod, a trimmed
     * or edited chunk), a loaded holder that is dead or claims something else, and a holder missing
     * from its loaded village for {@link #ABSENT_LIMIT} ticks. Unloaded blocks and unloaded holders
     * are left alone. Running this every save is also what keeps an absent holder's clock moving when
     * nobody happens to want its block.
     */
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

    /** Writes the register out and reads it back into a fresh one, as a save and load does. */
    public static void reloadForTest(World world) {
        PoiTickets old = of(world);
        if (old == null) {
            return;
        }
        PoiTickets fresh = new PoiTickets();
        fresh.readFromNBT(old.writeToNBT(new NBTTagCompound()));
        world.getPerWorldStorage().setData(NAME, fresh);
    }

    /** @return a copy of who holds what, straight from the register, for checking a save and load. */
    public static Map<BlockPos, UUID> holdersForTest(Kind kind, World world) {
        PoiTickets data = of(world);
        return data == null ? new HashMap<BlockPos, UUID>() : new HashMap<BlockPos, UUID>(data.holders.get(kind));
    }

    /** Empties the register, as a save from before it existed has none. */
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

    /** Watches villagers enter and leave each server world. */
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

        /**
         * A villager leaving for another dimension gives up its workstation and its bed here, in the
         * dimension it is leaving: the blocks are not where it is going. Its claims are cleared before
         * the copy that arrives on the other side is made, so that copy never looks its old positions
         * up in the new dimension's register. Not run if another mod cancels the trip.
         */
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

    /**
     * A villager removed dead - killed, turned into a zombie villager, gone to another
     * dimension - gives up its workstation and its bed. Unloading with its chunk is not leaving: it
     * keeps them, however long it stays unloaded.
     */
    private static final class Listener implements IWorldEventListener {

        private final World world;

        Listener(World world) {
            this.world = world;
        }

        /** A holder loaded anywhere in the dimension is not missing, wherever its blocks are. */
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

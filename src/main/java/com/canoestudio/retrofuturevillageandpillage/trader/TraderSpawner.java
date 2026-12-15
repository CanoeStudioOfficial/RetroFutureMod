package com.canoestudio.retrofuturevillageandpillage.trader;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Biomes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class TraderSpawner {

    public static final String GAME_RULE = "doTraderSpawning";

    private static final int STEP = 1200;

    private static final int HOME_DISTANCE = 16;

    private static final int LLAMA_RADIUS = 4;

    private static int stepTimer = STEP;

    private TraderSpawner() {
    }

    @SubscribeEvent
    public static void onWorldLoad(WorldEvent.Load event) {
        if (!TraderContent.enabled() || event.getWorld().isRemote) {
            return;
        }
        GameRules rules = event.getWorld().getGameRules();
        if (!rules.hasRule(GAME_RULE)) {
            rules.addGameRule(GAME_RULE, "true", GameRules.ValueType.BOOLEAN_VALUE);
        } else if (!rules.areSameType(GAME_RULE, GameRules.ValueType.BOOLEAN_VALUE)) {
            // A reopened world reads its rules back without types: make it a true/false rule again, keeping its value.
            rules.addGameRule(GAME_RULE, rules.getString(GAME_RULE), GameRules.ValueType.BOOLEAN_VALUE);
        }
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)
                || event.world.provider.getDimension() != 0) {
            return;
        }
        if (!TraderContent.enabled() || !ModConfig.trader.naturalSpawning) {
            return;
        }
        if (--stepTimer > 0) {
            return;
        }
        stepTimer = STEP;
        tick((WorldServer) event.world);
    }

    private static void tick(WorldServer world) {
        Data data = Data.get(world);
        data.delay -= STEP;
        data.markDirty();
        if (data.delay > 0) {
            return;
        }
        data.delay = ModConfig.trader.spawnDelay;

        GameRules rules = world.getGameRules();
        if (!rules.getBoolean("doMobSpawning") || (rules.hasRule(GAME_RULE) && !rules.getBoolean(GAME_RULE))) {
            return;
        }

        int chance = data.chance;
        data.chance = clampChance(data.chance + ModConfig.trader.spawnChanceStep);
        if (world.rand.nextInt(100) > chance) {
            return;
        }
        if (attempt(world)) {
            data.chance = clampChance(ModConfig.trader.minSpawnChance);
        }
    }

    private static int clampChance(int chance) {
        int min = ModConfig.trader.minSpawnChance;
        int max = Math.max(min, ModConfig.trader.maxSpawnChance);
        return Math.max(min, Math.min(max, chance));
    }

    private static boolean attempt(WorldServer world) {
        List<EntityPlayer> players = new ArrayList<EntityPlayer>();
        for (EntityPlayer player : world.playerEntities) {
            if (!player.isSpectator()) {
                players.add(player);
            }
        }
        if (players.isEmpty()) {
            return true;
        }
        if (world.rand.nextInt(10) != 0) {
            return false;
        }
        if (ModConfig.trader.oneAtATime && previousStillAround(world)) {
            return false;
        }
        EntityPlayer player = players.get(world.rand.nextInt(players.size()));
        return spawnNear(world, new BlockPos(player), true) != null;
    }

    public static boolean previousStillAround(WorldServer world) {
        Data data = Data.get(world);
        if (data.lastTrader == null) {
            return false;
        }
        net.minecraft.entity.Entity loaded = world.getEntityFromUuid(data.lastTrader);
        if (loaded != null) {
            return loaded.isEntityAlive();
        }
        int lifetime = ModConfig.trader.despawnTicks;
        return lifetime <= 0 || world.getTotalWorldTime() - data.spawnedAt < lifetime;
    }

    @Nullable
    public static EntityWanderingTrader spawnNear(WorldServer world, BlockPos around, boolean natural) {
        int radius = ModConfig.trader.spawnRadius;
        BlockPos bell = nearestBell(world, around, radius);
        BlockPos target = bell != null ? bell : around;

        BlockPos spot = findSpawnSpot(world, target, radius, world.rand);
        if (spot == null || world.getBiome(spot) == Biomes.VOID) {
            return null;
        }

        EntityWanderingTrader trader = new EntityWanderingTrader(world);
        trader.setLocationAndAngles(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D,
                world.rand.nextFloat() * 360.0F, 0.0F);
        trader.onInitialSpawn(world.getDifficultyForLocation(spot), null);
        trader.setDespawnDelay(ModConfig.trader.despawnTicks);
        trader.setWanderTarget(target);
        trader.setHomePosAndDistance(target, HOME_DISTANCE);
        world.spawnEntity(trader);

        for (int i = 0; i < ModConfig.trader.llamas; i++) {
            spawnLlama(world, trader);
        }

        if (natural) {
            Data data = Data.get(world);
            data.lastTrader = trader.getUniqueID();
            data.spawnedAt = world.getTotalWorldTime();
            data.markDirty();
        }
        RetroFutureVillageAndPillage.LOGGER.debug("A wandering trader arrived at {}, heading for {}{}.", spot, target,
                bell != null ? " (a bell)" : "");
        return trader;
    }

    private static void spawnLlama(WorldServer world, EntityWanderingTrader trader) {
        BlockPos spot = findSpawnSpot(world, new BlockPos(trader), LLAMA_RADIUS, world.rand);
        if (spot == null) {
            return;
        }
        EntityTraderLlama llama = new EntityTraderLlama(world);
        llama.setLocationAndAngles(spot.getX() + 0.5D, spot.getY(), spot.getZ() + 0.5D,
                world.rand.nextFloat() * 360.0F, 0.0F);
        llama.onInitialSpawn(world.getDifficultyForLocation(spot), null);
        // Spawned with the trader, never as a foal.
        llama.setGrowingAge(0);
        world.spawnEntity(llama);
        llama.setLeashHolder(trader, true);
    }

    @Nullable
    static BlockPos findSpawnSpot(World world, BlockPos around, int radius, Random random) {
        for (int i = 0; i < 10; i++) {
            int x = around.getX() + random.nextInt(radius * 2) - radius;
            int z = around.getZ() + random.nextInt(radius * 2) - radius;
            BlockPos column = new BlockPos(x, 0, z);
            if (!world.isBlockLoaded(column)) {
                continue;
            }
            BlockPos spot = new BlockPos(x, world.getHeight(x, z), z);
            if (WorldEntitySpawner.canCreatureTypeSpawnAtLocation(EntityLiving.SpawnPlacementType.ON_GROUND, world, spot)) {
                return spot;
            }
        }
        return null;
    }

    @Nullable
    static BlockPos nearestBell(World world, BlockPos around, int radius) {
        BlockPos best = null;
        double bestDistance = (double) radius * radius;
        for (TileEntity tile : new ArrayList<TileEntity>(world.loadedTileEntityList)) {
            BlockPos pos = tile.getPos();
            double distance = pos.distanceSq(around);
            if (distance > bestDistance || tile.isInvalid()) {
                continue;
            }
            ResourceLocation name = world.getBlockState(pos).getBlock().getRegistryName();
            if (name != null && "bell".equals(name.getPath())) {
                best = pos;
                bestDistance = distance;
            }
        }
        return best;
    }

    public static int[] status(WorldServer world) {
        Data data = Data.get(world);
        return new int[] {data.delay, data.chance};
    }

    public static void setDelay(WorldServer world, int ticks) {
        Data data = Data.get(world);
        data.delay = ticks;
        data.markDirty();
    }

    public static final class Data extends WorldSavedData {

        private static final String NAME = RetroFutureVillageAndPillage.MOD_ID + "_wandering_trader";

        int delay;
        int chance;
        @Nullable
        UUID lastTrader;
        long spawnedAt;

        public Data(String name) {
            super(name);
            this.delay = ModConfig.trader.spawnDelay;
            this.chance = ModConfig.trader.minSpawnChance;
        }

        static Data get(World world) {
            MapStorage storage = world.getMapStorage();
            Data data = (Data) storage.getOrLoadData(Data.class, NAME);
            if (data == null) {
                data = new Data(NAME);
                storage.setData(NAME, data);
            }
            return data;
        }

        @Override
        public void readFromNBT(NBTTagCompound nbt) {
            this.delay = nbt.getInteger("SpawnDelay");
            this.chance = nbt.getInteger("SpawnChance");
            if (nbt.hasUniqueId("Last")) {
                this.lastTrader = nbt.getUniqueId("Last");
            }
            this.spawnedAt = nbt.getLong("SpawnedAt");
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
            nbt.setInteger("SpawnDelay", this.delay);
            nbt.setInteger("SpawnChance", this.chance);
            if (this.lastTrader != null) {
                nbt.setUniqueId("Last", this.lastTrader);
            }
            nbt.setLong("SpawnedAt", this.spawnedAt);
            return nbt;
        }
    }
}

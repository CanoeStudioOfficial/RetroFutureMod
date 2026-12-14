package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.monster.IMob;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldEntitySpawner;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class PeacefulSpawning {

    private static final WorldEntitySpawner SPAWNER = new WorldEntitySpawner();
    public static boolean inPass;
    public static int spawned;
    public static int refused;

    public static final Set<ResourceLocation> ALLOWED_MONSTERS = Collections.unmodifiableSet(new HashSet<ResourceLocation>(
            Arrays.asList(new ResourceLocation("retrofuturenetherupdate", "piglin"), new ResourceLocation("shulker"))));

    private PeacefulSpawning() {
    }

    public static boolean refusedOnPeaceful(Class<? extends Entity> type, ResourceLocation id) {
        return type != null && IMob.class.isAssignableFrom(type) && (id == null || !ALLOWED_MONSTERS.contains(id));
    }

    public static boolean refusedOnPeaceful(Entity entity) {
        return refusedOnPeaceful(entity.getClass(), EntityList.getKey(entity));
    }

    public static boolean active(WorldServer world) {
        return Changes.on(ModConfig.changes.ocelotsPeaceful) && world.getDifficulty() == EnumDifficulty.PEACEFUL
                && world.getGameRules().getBoolean("doMobSpawning")
                && world.getWorldInfo().getTerrainType() != WorldType.DEBUG_ALL_BLOCK_STATES
                && world.getMinecraftServer() != null && world.getMinecraftServer().allowSpawnMonsters();
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.world instanceof WorldServer)) {
            return;
        }
        WorldServer world = (WorldServer) event.world;
        if (!active(world)) {
            return;
        }
        runPass(world);
    }

    public static int runPass(WorldServer world) {
        inPass = true;
        try {
            int n = SPAWNER.findChunksForSpawning(world, true, false, false);
            spawned += n;
            return n;
        } finally {
            inPass = false;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (inPass && !event.isSpawner() && refusedOnPeaceful(event.getEntityLiving())) {
            event.setResult(Event.Result.DENY);
            refused++;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCheckSpawnLast(LivingSpawnEvent.CheckSpawn event) {
        if (inPass && !event.isSpawner() && refusedOnPeaceful(event.getEntityLiving())) {
            event.setResult(Event.Result.DENY);
        }
    }
}

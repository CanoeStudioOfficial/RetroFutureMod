package com.canoestudio.retrofutureupdateaquatic.dolphin;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraft.entity.EntitySpawnPlacementRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class DolphinContent {

    public static final int DOLPHIN_ID = 15;

    public static final int EGG_PRIMARY = 2243405;
    public static final int EGG_SECONDARY = 16382457;

    public static final int GROUP_MIN = 1;
    public static final int GROUP_MAX = 2;

    public static final ResourceLocation LOOT_TABLE = Content.id("entities/dolphin");

    public static final SoundEvent AMBIENT = event("entity.dolphin.ambient");
    public static final SoundEvent AMBIENT_WATER = event("entity.dolphin.ambient_water");
    public static final SoundEvent ATTACK = event("entity.dolphin.attack");
    public static final SoundEvent DEATH = event("entity.dolphin.death");
    public static final SoundEvent EAT = event("entity.dolphin.eat");
    public static final SoundEvent HURT = event("entity.dolphin.hurt");
    public static final SoundEvent JUMP = event("entity.dolphin.jump");
    public static final SoundEvent PLAY = event("entity.dolphin.play");
    public static final SoundEvent SPLASH = event("entity.dolphin.splash");
    public static final SoundEvent SWIM = event("entity.dolphin.swim");

    private static final SoundEvent[] SOUNDS = {AMBIENT, AMBIENT_WATER, ATTACK, DEATH, EAT, HURT, JUMP, PLAY, SPLASH, SWIM};

    @Nullable
    private static PotionDolphinsGrace dolphinsGrace;

    private static final List<Biome> SPAWN_BIOMES = new ArrayList<Biome>();

    private DolphinContent() {
    }

    public static boolean enabled() {
        return ModConfig.dolphins.enabled;
    }

    @Nullable
    public static Potion dolphinsGrace() {
        return dolphinsGrace;
    }

    public static List<Biome> spawnBiomes() {
        return SPAWN_BIOMES;
    }

    private static SoundEvent event(String name) {
        SoundEvent event = new SoundEvent(Content.id(name));
        event.setRegistryName(Content.id(name));
        return event;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (enabled()) {
            event.getRegistry().registerAll(SOUNDS);
        }
    }

    @SubscribeEvent
    public static void registerPotions(RegistryEvent.Register<Potion> event) {
        if (!enabled()) {
            return;
        }
        dolphinsGrace = new PotionDolphinsGrace();
        dolphinsGrace.setRegistryName(com.canoestudio.retrofutureupdateaquatic.common.VanillaIds.id("dolphins_grace"));
        event.getRegistry().register(dolphinsGrace);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityDolphin.class)
                .id(Content.id("dolphin"), DOLPHIN_ID)
                // entity.<modid>.dolphin.name: matched to entity.minecraft.dolphin by the language tool.
                .name(RetroFutureUpdateAquatic.MOD_ID + ".dolphin")
                .tracker(80, 3, true)
                .egg(EGG_PRIMARY, EGG_SECONDARY)
                .build());
        EntitySpawnPlacementRegistry.setPlacementType(EntityDolphin.class, EntityLiving.SpawnPlacementType.IN_WATER);
        LootTableList.register(LOOT_TABLE);
    }

    public static void postInit() {
        int weight = ModConfig.dolphins.spawnWeight;
        if (!enabled() || weight <= 0) {
            return;
        }
        for (Biome biome : ForgeRegistries.BIOMES) {
            if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.OCEAN) && !BiomeDictionary.hasType(biome, BiomeDictionary.Type.SNOWY)) {
                EntityRegistry.addSpawn(EntityDolphin.class, weight, GROUP_MIN, GROUP_MAX, EnumCreatureType.WATER_CREATURE, biome);
                SPAWN_BIOMES.add(biome);
            }
        }
        RetroFutureUpdateAquatic.LOGGER.info("Dolphins spawn in {} ocean biomes.", SPAWN_BIOMES.size());
    }

    public static final int WATER_CREATURE_CAP = 5;

    private static final double CAP_RANGE = 128.0D;

    @SubscribeEvent
    public static void checkSpawn(net.minecraftforge.event.entity.living.LivingSpawnEvent.CheckSpawn event) {
        if (!(event.getEntityLiving() instanceof EntityDolphin) || event.isSpawner() || event.getWorld().isRemote) {
            return;
        }
        if (!underLocalCap(event.getWorld(), event.getX(), event.getZ())) {
            event.setResult(net.minecraftforge.fml.common.eventhandler.Event.Result.DENY);
        }
    }

    public static boolean underLocalCap(net.minecraft.world.World world, double x, double z) {
        for (net.minecraft.entity.player.EntityPlayer player : world.playerEntities) {
            if (player.isSpectator()) {
                continue;
            }
            double dx = player.posX - x;
            double dz = player.posZ - z;
            if (dx * dx + dz * dz > CAP_RANGE * CAP_RANGE) {
                continue;
            }
            if (cachedAround(world, player) < WATER_CREATURE_CAP) {
                return true;
            }
        }
        return false;
    }

    private static net.minecraft.world.World countedWorld;
    private static long countedTick = Long.MIN_VALUE;
    private static final java.util.Map<net.minecraft.entity.player.EntityPlayer, Integer> COUNTS =
            new java.util.IdentityHashMap<net.minecraft.entity.player.EntityPlayer, Integer>();

    private static int cachedAround(net.minecraft.world.World world, net.minecraft.entity.player.EntityPlayer player) {
        long tick = world.getTotalWorldTime();
        if (world != countedWorld || tick != countedTick) {
            COUNTS.clear();
            countedWorld = world;
            countedTick = tick;
        }
        Integer count = COUNTS.get(player);
        if (count == null) {
            count = waterCreaturesAround(world, player.posX, player.posZ);
            COUNTS.put(player, count);
        }
        return count;
    }

    @SubscribeEvent
    public static void entityJoined(net.minecraftforge.event.entity.EntityJoinWorldEvent event) {
        if (event.getWorld() == countedWorld && event.getEntity() instanceof EntityLiving) {
            COUNTS.clear();
        }
    }

    @SubscribeEvent
    public static void worldUnloaded(net.minecraftforge.event.world.WorldEvent.Unload event) {
        if (event.getWorld() == countedWorld) {
            COUNTS.clear();
            countedWorld = null;
        }
    }

    public static int waterCreaturesAround(net.minecraft.world.World world, double x, double z) {
        net.minecraft.util.math.AxisAlignedBB around = new net.minecraft.util.math.AxisAlignedBB(
                x - CAP_RANGE, 0.0D, z - CAP_RANGE, x + CAP_RANGE, world.getHeight(), z + CAP_RANGE);
        int count = 0;
        for (EntityLiving mob : world.getEntitiesWithinAABB(EntityLiving.class, around)) {
            if (mob.isCreatureType(EnumCreatureType.WATER_CREATURE, true) && ++count >= WATER_CREATURE_CAP) {
                break;
            }
        }
        return count;
    }
}

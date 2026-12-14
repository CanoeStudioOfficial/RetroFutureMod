package com.canoestudio.retrofuturecore.goat;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.supply.SuppliedBlocks;
import com.canoestudio.retrofuturecore.util.RetroFutureCheck;

import net.minecraft.advancements.Advancement;
import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.apache.logging.log4j.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class Goats {

    public static final String CAVES_AND_CLIFFS = "retrofuturelushcave";
    public static final String WILD_UPDATE = "retrofuturethewildupdate";

    public static final ResourceLocation GOAT = new ResourceLocation(RetroFutureCore.MOD_ID, "goat");
    public static final int ENTITY_ID = 3;
    public static final ResourceLocation CAVES_AND_CLIFFS_GOAT = new ResourceLocation(CAVES_AND_CLIFFS, "goat");
    public static final ResourceLocation WILD_UPDATE_GOAT = new ResourceLocation(WILD_UPDATE, "goat");

    public static final String BOAT_ADVANCEMENT = "husbandry/ride_a_boat_with_a_goat";

    public interface Settings {
        boolean enabled();

        int spawnWeight();

        String[] spawnBiomes();

        boolean ramming();
    }

    public interface HornSnapping {
        boolean snapsHorn(net.minecraft.block.state.IBlockState state);

        boolean hornsOn();

        void dropHorn(EntityGoat goat, boolean screaming);

        @Nullable
        SoundEvent hornBreak();
    }

    static final SoundEvent[] AMBIENT = new SoundEvent[2], DEATH = new SoundEvent[2], EAT = new SoundEvent[2],
            HURT = new SoundEvent[2], LONG_JUMP = new SoundEvent[2], MILK = new SoundEvent[2],
            PREPARE_RAM = new SoundEvent[2], RAM_IMPACT = new SoundEvent[2];
    static final SoundEvent STEP;

    public static final List<String> SOUND_PATHS;

    private static final List<SoundEvent> SOUNDS = new ArrayList<SoundEvent>();

    static {
        pair(AMBIENT, "ambient");
        pair(DEATH, "death");
        pair(EAT, "eat");
        pair(HURT, "hurt");
        pair(LONG_JUMP, "long_jump");
        pair(MILK, "milk");
        pair(PREPARE_RAM, "prepare_ram");
        pair(RAM_IMPACT, "ram_impact");
        STEP = sound("entity.goat.step");
        List<String> paths = new ArrayList<String>();
        for (SoundEvent s : SOUNDS) {
            paths.add(s.getRegistryName().getPath());
        }
        SOUND_PATHS = Collections.unmodifiableList(paths);
    }

    private static final Map<String, Settings> REQUESTS = new LinkedHashMap<String, Settings>();
    @Nullable
    private static volatile HornSnapping hornSnapping;
    @Nullable
    private static Boolean wanted;
    @Nullable
    private static String legacy;
    private static boolean registered;

    private Goats() {
    }

    private static SoundEvent sound(String path) {
        ResourceLocation id = new ResourceLocation(RetroFutureCore.MOD_ID, path);
        SoundEvent event = new SoundEvent(id);
        event.setRegistryName(id);
        SOUNDS.add(event);
        return event;
    }

    private static void pair(SoundEvent[] into, String name) {
        into[0] = sound("entity.goat." + name);
        into[1] = sound("entity.goat.screaming." + name);
    }

    // ------------------------------------------------------------------------------------------
    // The API
    // ------------------------------------------------------------------------------------------

    public static synchronized void request(String modId, Settings settings) {
        if (wanted != null) {
            RetroFutureCore.LOGGER.warn("Goats: {} asked for the goat after the registry events; ignored.", modId);
            return;
        }
        REQUESTS.put(modId, settings);
    }

    public static void setHornSnapping(@Nullable HornSnapping rule) {
        hornSnapping = rule;
    }

    @Nullable
    public static HornSnapping hornSnapping() {
        return hornSnapping;
    }

    public static boolean registered() {
        return registered;
    }

    public static synchronized List<String> requesters() {
        return new ArrayList<String>(REQUESTS.keySet());
    }

    @Nullable
    public static synchronized Settings settings() {
        Settings owner = REQUESTS.get(CAVES_AND_CLIFFS);
        if (owner != null) {
            return owner;
        }
        return REQUESTS.isEmpty() ? null : REQUESTS.values().iterator().next();
    }

    @Nullable
    public static synchronized String legacy() {
        decide();
        return legacy;
    }

    public static boolean ramming() {
        Settings s = settings();
        return s == null || s.ramming();
    }

    @Nullable
    public static SoundEvent soundEvent(String path) {
        for (SoundEvent s : SOUNDS) {
            if (s.getRegistryName().getPath().equals(path)) {
                return s;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------
    // Registration
    // ------------------------------------------------------------------------------------------

    private static synchronized boolean decide() {
        if (wanted == null) {
            Settings s = settings();
            // An older Caves & Cliffs registers its goat in any game; an older Wild Update only without Caves & Cliffs.
            if (Loader.isModLoaded(CAVES_AND_CLIFFS) && !REQUESTS.containsKey(CAVES_AND_CLIFFS)) {
                legacy = CAVES_AND_CLIFFS;
            } else if (Loader.isModLoaded(WILD_UPDATE) && !REQUESTS.containsKey(WILD_UPDATE) && !Loader.isModLoaded(CAVES_AND_CLIFFS)) {
                legacy = WILD_UPDATE;
            }
            wanted = s != null && s.enabled() && legacy == null;
            if (legacy != null) {
                RetroFutureCheck.log(Level.INFO, "goat-legacy", "an older " + legacy + " has its own goat, so RetroFutureCore "
                        + "registers none. Update it to 1.3.0 or newer for the shared goat.");
            }
        }
        return wanted;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (decide()) {
            event.getRegistry().registerAll(SOUNDS.toArray(new SoundEvent[0]));
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!decide()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityGoat.class)
                .id(GOAT, ENTITY_ID)
                .name(RetroFutureCore.MOD_ID + ".goat")
                .tracker(80, 3, true)
                .egg(0xA59B8E, 0x55493E)
                .build());
        registered = true;
        // Caves & Cliffs used to place this egg with placeSpawnEggs(its id). Core's goat is
        // retrofuturecore:goat, so Core must place it or the Spawn Eggs tab leaves it at the end
        // and the 1.21.5 look has no modern texture for it.
        CreativePlacement.placeSpawnEgg(GOAT);
        RetroFutureCore.LOGGER.info("Goats: registered {} for {}.", GOAT, requesters());
    }

    @SubscribeEvent
    public static void missingEntities(RegistryEvent.MissingMappings<EntityEntry> event) {
        for (RegistryEvent.MissingMappings.Mapping<EntityEntry> m : event.getAllMappings()) {
            ResourceLocation to = entityTarget(m.key);
            EntityEntry entry = to == null ? null : ForgeRegistries.ENTITIES.getValue(to);
            if (entry != null && to.equals(entry.getRegistryName())) {
                m.remap(entry);
                RetroFutureCore.LOGGER.info("Goats: {} is now {}.", m.key, to);
            }
        }
    }

    @SubscribeEvent
    public static void missingSounds(RegistryEvent.MissingMappings<SoundEvent> event) {
        for (RegistryEvent.MissingMappings.Mapping<SoundEvent> m : event.getAllMappings()) {
            if (!SOUND_PATHS.contains(m.key.getPath())) {
                continue;
            }
            ResourceLocation to = target(m.key.getNamespace(), m.key.getPath());
            SoundEvent sound = to == null ? null : ForgeRegistries.SOUND_EVENTS.getValue(to);
            if (sound != null && to.equals(sound.getRegistryName())) {
                m.remap(sound);
            }
        }
    }

    @Nullable
    static ResourceLocation entityTarget(ResourceLocation missing) {
        return "goat".equals(missing.getPath()) ? target(missing.getNamespace(), "goat") : null;
    }

    @Nullable
    private static ResourceLocation target(String namespace, String path) {
        if (CAVES_AND_CLIFFS.equals(namespace) || WILD_UPDATE.equals(namespace)) {
            return registered ? new ResourceLocation(RetroFutureCore.MOD_ID, path) : null;
        }
        if (RetroFutureCore.MOD_ID.equals(namespace)) {
            String older = legacy();
            return older == null ? null : new ResourceLocation(older, path);
        }
        return null;
    }

    public static void init() {
        Settings s = settings();
        if (!registered || s == null || s.spawnWeight() <= 0) {
            return;
        }
        List<Biome> biomes = new ArrayList<Biome>();
        for (String name : s.spawnBiomes()) {
            ResourceLocation id = new ResourceLocation(name.trim());
            Biome biome = ForgeRegistries.BIOMES.getValue(id);
            if (biome != null && id.equals(biome.getRegistryName())) {
                biomes.add(biome);
            } else {
                RetroFutureCore.LOGGER.warn("Goats: no biome named {}; skipped.", name);
            }
        }
        if (!biomes.isEmpty()) {
            // 1.18's group size (1-3). Its weight of 5 is out of a list of 9; here goats join the hills' sheep,
            // pigs, chickens, cows and llamas, so the weight is a setting.
            EntityRegistry.addSpawn(EntityGoat.class, s.spawnWeight(), 1, 3, EnumCreatureType.CREATURE, biomes.toArray(new Biome[0]));
        }
        RetroFutureCore.LOGGER.info("Goats spawn in {} biomes.", biomes.size());
    }

    // ------------------------------------------------------------------------------------------
    // For the goat
    // ------------------------------------------------------------------------------------------

    static void grantBoat(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP) || player instanceof FakePlayer) {
            return;
        }
        MinecraftServer server = player.getServer();
        if (server == null) {
            return;
        }
        for (String mod : requesters()) {
            Advancement adv = server.getAdvancementManager().getAdvancement(new ResourceLocation(mod, BOAT_ADVANCEMENT));
            if (adv != null) {
                ((EntityPlayerMP) player).getAdvancements().grantCriterion(adv, "code");
            }
        }
    }

    @Nullable
    static Block block(String namespace, String path) {
        ResourceLocation id = new ResourceLocation(namespace, path);
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        return block == null || block == Blocks.AIR || !id.equals(block.getRegistryName()) ? null : block;
    }

    static boolean isHoney(Block block) {
        return block != Blocks.AIR && (block == block("retrofuturebuzzybees", "honey_block") || block == SuppliedBlocks.block("honey_block"));
    }
}

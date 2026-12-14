package com.canoestudio.retrofuturethewildupdate.swamp;

import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import com.canoestudio.retrofuturethewildupdate.common.Content;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.EntityMagmaCube;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.event.terraingen.BiomeEvent;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Method;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureWildUpdate.MOD_ID)
public final class SwampContent {

    public static final String NAME = "mangrove_swamp";

    public static final int WEIGHT = 10;

    static final int BOP_SWAMP_WEIGHT = 5;

    public static final int FISH_WEIGHT = 25;
    public static final int FISH_GROUP = 8;

    private static BiomeMangroveSwamp biome;
    private static BiomeManager.BiomeEntry entry;
    private static boolean placed;
    private static boolean loadComplete;

    private SwampContent() {
    }

    public static boolean enabled() {
        return ModConfig.swamp.enabled;
    }

    @Nullable
    public static BiomeMangroveSwamp biome() {
        return biome;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        biome = new BiomeMangroveSwamp();
        biome.setRegistryName(Content.id(NAME));
        event.getRegistry().register(biome);
        BiomeDictionary.addTypes(biome, BiomeDictionary.Type.WET, BiomeDictionary.Type.SWAMP);
        rtgTerrain(biome, "SWAMP");
        applyPlacement();
    }

    static double weightFactor() {
        return RetroFutureWildUpdate.BIOME_WEIGHTS.get(NAME);
    }

    static int bandWeight() {
        return enabled() ? scaled(WEIGHT, weightFactor()) : 0;
    }

    static int scaled(int base, double factor) {
        if (factor <= 0.0D) {
            return 0;
        }
        return (int) Math.max(1L, Math.min(100000L, Math.round(base * factor)));
    }

    public static void applyPlacement() {
        if (biome == null) {
            return;
        }
        int weight = bandWeight();
        if (placed && (weight == 0 || entry.itemWeight != weight)) {
            BiomeManager.removeBiome(BiomeManager.BiomeType.DESERT, entry);
            placed = false;
        }
        if (weight > 0 && !placed) {
            entry = new BiomeManager.BiomeEntry(biome, weight);
            BiomeManager.addBiome(BiomeManager.BiomeType.DESERT, entry);
            placed = true;
        }
        if (loadComplete) {
            bopPlacement();
        }
    }

    public static void loadComplete() {
        loadComplete = true;
        applyPlacement();
    }

    // --- Biomes O' Plenty -----------------------------------------------------------------------

    private static final String BOP_CLIMATES = "biomesoplenty.api.enums.BOPClimates";
    static final java.util.Set<String> BOP_HOME = new java.util.HashSet<String>(java.util.Arrays.asList("HOT_DESERT", "TROPICAL", "HOT_SWAMP"));

    @SuppressWarnings("unchecked")
    static void bopPlacement() {
        Class<?> climates;
        try {
            climates = Class.forName(BOP_CLIMATES);
        } catch (ClassNotFoundException | LinkageError e) {
            return;
        }
        try {
            java.lang.reflect.Field land = climates.getDeclaredField("landBiomes");
            java.lang.reflect.Field total = climates.getDeclaredField("totalBiomesWeight");
            land.setAccessible(true);
            total.setAccessible(true);
            Class<?> entryClass = Class.forName(BOP_CLIMATES + "$WeightedBiomeEntry");
            java.lang.reflect.Field entryWeight = entryClass.getField("weight");
            java.lang.reflect.Field entryBiome = entryClass.getField("biome");
            int swampWeight = BOP_SWAMP_WEIGHT;
            for (Object climate : climates.getEnumConstants()) {
                List<Object> list = (List<Object>) land.get(climate);
                boolean isHotSwamp = "HOT_SWAMP".equals(((Enum<?>) climate).name());
                for (java.util.Iterator<Object> it = list.iterator(); it.hasNext(); ) {
                    Object e = it.next();
                    Object b = entryBiome.get(e);
                    if (b == biome) {
                        it.remove();
                        total.setInt(climate, total.getInt(climate) - entryWeight.getInt(e));
                    } else if (isHotSwamp && b == net.minecraft.init.Biomes.SWAMPLAND) {
                        swampWeight = entryWeight.getInt(e);
                    }
                }
            }
            int weight = enabled() ? scaled(swampWeight, weightFactor()) : 0;
            if (weight > 0) {
                Method add = climates.getMethod("addBiome", int.class, Biome.class);
                for (Object climate : climates.getEnumConstants()) {
                    if (BOP_HOME.contains(((Enum<?>) climate).name())) {
                        add.invoke(climate, weight, biome);
                    }
                }
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            RetroFutureWildUpdate.LOGGER.warn("Could not place the mangrove swamp in Biomes O' Plenty's climates", e);
        }
    }

    public static boolean placed() {
        return placed;
    }

    static int id() {
        return biome == null ? -1 : Biome.getIdForBiome(biome);
    }

    // --- water ----------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void waterColor(BiomeEvent.GetWaterColor event) {
        if (biome != null && event.getBiome() == biome && event.getNewColor() != BiomeMangroveSwamp.WATER_TINT) {
            event.setNewColor(BiomeMangroveSwamp.WATER_COLOR);
        }
    }

    // --- slimes ---------------------------------------------------------------------------------

    @SubscribeEvent
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (biome == null || event.isSpawner() || event.getResult() != Event.Result.DEFAULT) {
            return;
        }
        EntityLiving living = (EntityLiving) event.getEntityLiving();
        if (!(living instanceof EntitySlime) || living instanceof EntityMagmaCube) {
            return;
        }
        World world = event.getWorld();
        BlockPos column = new BlockPos(MathHelper.floor(living.posX), 0, MathHelper.floor(living.posZ));
        if (world.getBiome(column) != biome || world.getDifficulty() == EnumDifficulty.PEACEFUL) {
            return;
        }
        if (surfaceRule(world, living) && living.world.getBlockState(new BlockPos(living).down()).canEntitySpawn(living)
                && living.isNotColliding()) {
            event.setResult(Event.Result.ALLOW);
        }
    }

    static boolean surfaceRule(World world, EntityLiving slime) {
        if (world.getWorldInfo().getTerrainType().handleSlimeSpawnReduction(slime.getRNG(), world)) {
            return false;
        }
        return slime.posY > 50.0D && slime.posY < 70.0D && slime.getRNG().nextFloat() < 0.5F
                && slime.getRNG().nextFloat() < world.getCurrentMoonPhaseFactor()
                && world.getLightFromNeighbors(new BlockPos(slime)) <= slime.getRNG().nextInt(8);
    }

    // --- tropical fish --------------------------------------------------------------------------

    private static final String UA = "retrofutureupdateaquatic";
    private static final String WATER_AMBIENT = "UPDATEAQUATICBACKPORT_WATER_AMBIENT";
    private static Biome.SpawnListEntry fish;
    private static boolean fishLooked;
    private static Method fishSpawns;

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void potentialSpawns(WorldEvent.PotentialSpawns event) {
        if (biome == null || !WATER_AMBIENT.equals(event.getType().name())) {
            return;
        }
        if (event.getWorld().getBiome(event.getPos()) != biome) {
            return;
        }
        Biome.SpawnListEntry e = tropicalFish();
        if (e == null || !uaFishSpawn()) {
            return;
        }
        List<Biome.SpawnListEntry> list = event.getList();
        if (!list.contains(e)) {
            list.add(e);
        }
    }

    @Nullable
    @SuppressWarnings("unchecked")
    static Biome.SpawnListEntry tropicalFish() {
        if (!fishLooked) {
            fishLooked = true;
            EntityEntry ee = ForgeRegistries.ENTITIES.getValue(new ResourceLocation(UA, "tropical_fish"));
            if (ee != null && EntityLiving.class.isAssignableFrom(ee.getEntityClass())) {
                fish = new Biome.SpawnListEntry((Class<? extends EntityLiving>) ee.getEntityClass(), FISH_WEIGHT, FISH_GROUP, FISH_GROUP);
            }
            try {
                fishSpawns = Class.forName("com.canoestudio.retrofutureupdateaquatic.fish.FishSpawning").getMethod("spawns");
            } catch (ReflectiveOperationException | LinkageError ignored) {
                fishSpawns = null;
            }
        }
        return fish;
    }

    private static boolean uaFishSpawn() {
        if (fishSpawns == null) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(fishSpawns.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    // --- other generators ------------------------------------------------------------------------

    private static final String DECORATION_SOURCE = "com.canoestudio.retrofuturecore.terrain.DecorationSource";
    private static Class<?> sourceClass;
    private static Method sourcePlaces;
    private static boolean sourceLooked;

    public static boolean generatorPlaces(World world, String feature) {
        if (!(world instanceof WorldServer)) {
            return false;
        }
        if (!sourceLooked) {
            sourceLooked = true;
            try {
                sourceClass = Class.forName(DECORATION_SOURCE);
                sourcePlaces = sourceClass.getMethod("placesFeature", World.class, String.class);
            } catch (ReflectiveOperationException | LinkageError ignored) {
                sourceClass = null;
            }
        }
        if (sourceClass == null) {
            return false;
        }
        IChunkGenerator generator = ((WorldServer) world).getChunkProvider().chunkGenerator;
        if (!sourceClass.isInstance(generator)) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(sourcePlaces.invoke(generator, world, feature));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static void rtgTerrain(Biome biome, String template) {
        try {
            Class.forName("com.canoestudio.retrofuturecore.terrain.RtgBiomes").getMethod("register", Biome.class, String.class)
                    .invoke(null, biome, template);
        } catch (ReflectiveOperationException | LinkageError e) {
            // A Backport Core without RtgBiomes.
        }
    }
}

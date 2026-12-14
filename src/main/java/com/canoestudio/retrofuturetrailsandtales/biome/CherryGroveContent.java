package com.canoestudio.retrofuturetrailsandtales.biome;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.cherry.CherryContent;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.terraingen.BiomeEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.function.Predicate;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class CherryGroveContent {

    public static final float BEE_NEST_CHANCE = 0.05F;

    public static SoundEvent music;
    public static BiomeCherryGrove biome;

    private CherryGroveContent() {
    }

    public static boolean enabled() {
        return ModConfig.cherryGrove.enabled && CherryContent.enabled();
    }

    public static boolean generates() {
        return biome != null && ModConfig.cherryGrove.enabled;
    }

    public static void preInit() {
        if (enabled()) {
            CherryGroveLayer.register();
        }
    }

    public static void init() {
        if (biome != null && Loader.isModLoaded(Owners.BUZZY_BEES)) {
            bees();
        }
    }

    @SubscribeEvent
    public static void registerBiomes(RegistryEvent.Register<Biome> event) {
        if (!enabled()) {
            return;
        }
        biome = new BiomeCherryGrove();
        biome.setRegistryName(Content.id(BiomeCherryGrove.NAME));
        event.getRegistry().register(biome);
        // 1.20's tags: #is_mountain and #is_overworld (Forge 1.12.2 has no overworld type).
        BiomeDictionary.addTypes(biome, BiomeDictionary.Type.MOUNTAIN);
        // Today's cherry groves lie on mountain slopes: RTG's forest hills.
        rtgTerrain(biome, "FOREST_HILLS");
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        ResourceLocation id = Content.id("music.overworld.cherry_grove");
        music = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(music);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void waterColor(BiomeEvent.GetWaterColor event) {
        if (biome != null && event.getBiome() == biome && event.getNewColor() != BiomeCherryGrove.WATER_TINT) {
            event.setNewColor(BiomeCherryGrove.WATER_COLOR);
        }
    }

    // --- Buzzy Bees -------------------------------------------------------------------------------------------

    private static final String BEE_NESTS = "com.canoestudio.buzzybeesbackport.api.BeeNests";
    private static final String BEE_FLOWERS = "com.canoestudio.buzzybeesbackport.api.BeeFlowers";

    public static boolean bees() {
        final Block log = CherryContent.set == null ? null : CherryContent.set.log;
        final Block leaves = CherryContent.leaves;
        final Block petals = CherryContent.petals;
        if (log == null || leaves == null || petals == null) {
            return false;
        }
        try {
            Class<?> nests = Class.forName(BEE_NESTS);
            nests.getMethod("addTree", Predicate.class).invoke(null, (Predicate<IBlockState>) s -> s.getBlock() == log);
            nests.getMethod("setBiomeChance", Biome.class, float.class).invoke(null, biome, BEE_NEST_CHANCE);
            Class<?> flowers = Class.forName(BEE_FLOWERS);
            flowers.getMethod("addFlower", Predicate.class).invoke(null,
                    (Predicate<IBlockState>) s -> s.getBlock() == leaves || s.getBlock() == petals);
            final Item leavesItem = Item.getItemFromBlock(leaves);
            final Item petalsItem = Item.getItemFromBlock(petals);
            flowers.getMethod("addFlowerItem", Predicate.class).invoke(null,
                    (Predicate<ItemStack>) s -> !s.isEmpty() && (s.getItem() == leavesItem || s.getItem() == petalsItem));
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            RetroFutureTrailsAndTales.LOGGER.warn("Buzzy Bees Backport's nest and flower tables were not found; cherry groves get no bee nests", e);
            return false;
        }
    }

    // --- generators that place 1.20's features themselves -----------------------------------------------------

    private static final String DECORATION_SOURCE = "com.canoestudio.retrofuturecore.terrain.DecorationSource";
    private static boolean sourceLooked;
    private static Class<?> sourceClass;
    private static Method sourcePlaces;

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

package com.canoestudio.retrofuturetrailsandtales.structure;

import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturecore.structure.ModernProcessors;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.structure.TerrainAdaptation;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ArchaeologyContent;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import com.canoestudio.retrofuturetrailsandtales.common.Content;

import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class StructuresContent {

    public static final SoundEvent RELIC_SOUND = new SoundEvent(Content.id("music_disc.relic")).setRegistryName(Content.id("music_disc.relic"));
    public static Item relic;

    static final class ItemRelic extends ItemRecord {
        ItemRelic() {
            super("relic", RELIC_SOUND);
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (enabled()) {
            relic = Content.item(event.getRegistry(), "music_disc_relic", new ItemRelic());
            relic.setTranslationKey("record");
        }
    }

    @SubscribeEvent
    public static void onLootTableLoad(net.minecraftforge.event.LootTableLoadEvent event) {
        if (enabled() && ArchaeologyContent.enabled()) {
            FallbackLoot.onLoad(event);
        }
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (enabled()) {
            event.getRegistry().register(RELIC_SOUND);
        }
    }

    static final String[][] FALLBACKS = {
            {"minecraft:mud", "minecraft:dirt"},
            {"minecraft:packed_mud", "minecraft:brown_terracotta"},
            {"minecraft:mud_bricks", "minecraft:terracotta"},
            {"minecraft:mud_brick_slab", "minecraft:sandstone_slab"},
            {"minecraft:mud_brick_stairs", "minecraft:sandstone_stairs"},
            {"minecraft:mud_brick_wall", "minecraft:cobblestone_wall"},
            {"minecraft:brick_wall", "minecraft:cobblestone_wall"},
            {"minecraft:blast_furnace", "minecraft:furnace"},
            {"minecraft:cartography_table", "minecraft:crafting_table"},
            {"minecraft:smithing_table", "minecraft:crafting_table"},
            {"minecraft:loom", "minecraft:crafting_table"},
            {"minecraft:grindstone", "minecraft:air"},
            {"minecraft:composter", "minecraft:air"},
            {"minecraft:campfire", "minecraft:air"},
    };

    private StructuresContent() {
    }

    public static boolean enabled() {
        return ModConfig.structures.enabled;
    }

    public static boolean generates() {
        return enabled() && ArchaeologyContent.enabled();
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        JigsawPools.source(RetroFutureTrailsAndTales.MOD_ID);
        ModernPalette.source(RetroFutureTrailsAndTales.MOD_ID);
        for (String[] f : FALLBACKS) {
            ModernPalette.fallback(f[0], f[1]);
        }
        ModernProcessors.tag("minecraft:trail_ruins_replaceable", "minecraft:gravel");
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        MapGenStructureIO.registerStructure(TrailRuinsStructure.Start.class, TrailRuinsStructure.SAVE_NAME);
        MapGenStructureIO.registerStructureComponent(TrailRuinsPiece.class, TrailRuinsPiece.SAVE_NAME);
        ScatteredStructure.register(Structures.TRAIL_RUINS,
                world -> generates() && world.provider.getDimension() == 0 && FlatWorlds.structure(world, Structures.TRAIL_RUINS)
                        ? new TrailRuinsStructure() : null);
        StructureLocate.scattered("minecraft:trail_ruins", Structures.TRAIL_RUINS, null, "minecraft:trail_ruins");
        // 1.20's terrain_adaptation: bury. A terrain that adapts to structures does it in its own noise.
        TerrainAdaptation.register(Structures.TRAIL_RUINS, TerrainAdaptation.Kind.BURY, (world, cx, cz, out) -> {
            ScatteredStructure s = ScatteredStructure.of(world, Structures.TRAIL_RUINS);
            if (s instanceof TrailRuinsStructure) {
                ((TrailRuinsStructure) s).startsNear(world, cx, cz, out);
            }
        });
        // After Backport Core's scattered driver (weight 0), so Update Aquatic's ruins are built when this runs.
        GameRegistry.registerWorldGenerator(new Generator(), 1);
        MinecraftForge.TERRAIN_GEN_BUS.register(new Events());
    }

    static StructureBoundingBox populateBox(World world, int chunkX, int chunkZ) {
        int x = (chunkX << 4) + 8;
        int z = (chunkZ << 4) + 8;
        return new StructureBoundingBox(x, WorldHeights.minY(world), z, x + 15, WorldHeights.maxYExclusive(world) - 1, z + 15);
    }

    static final class Generator implements IWorldGenerator {
        @Override
        public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
            if (!(world instanceof WorldServer) || world.provider.getDimension() != 0 || !generates()) {
                return;
            }
            StructureBoundingBox box = populateBox(world, chunkX, chunkZ);
            try {
                for (StructureComponent pyramid : DesertPyramids.pyramidsIn((WorldServer) world, box)) {
                    Random r = new Random(world.getSeed() ^ ChunkPos.asLong(chunkX, chunkZ) * 341873128712L);
                    DesertPyramids.apply(world, pyramid, new DesertPyramids.BoundingBoxes(pyramid.getBoundingBox()), box, r);
                    // The pyramid's sand and the cellar under it (down to 1.20's floor, 15 under the piece's bottom).
                    StructureBoundingBox b = pyramid.getBoundingBox();
                    Archaeology.unscheduleFalling(world, Archaeology.clip(
                            new StructureBoundingBox(b.minX, b.minY - 15, b.minZ, b.maxX, b.maxY, b.maxZ), box));
                }
                OceanRuins.populate(world, box);
            } catch (RuntimeException e) {
                RetroFutureTrailsAndTales.LOGGER.error("Could not add 1.20's archaeology at chunk {}, {}.", chunkX, chunkZ, e);
            }
        }
    }

    public static final class Events {
        @SubscribeEvent(priority = EventPriority.LOW)
        public void decorate(DecorateBiomeEvent.Decorate event) {
            if (generates() && !event.getWorld().isRemote && event.getWorld().provider.getDimension() == 0) {
                DesertWells.decorate(event);
            }
        }
    }
}

package com.canoestudio.retrofuturegamedrops.camps;

import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.TerrainAdaptation;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.ModConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class CampsContent {

    public static final String KIND = "abandoned_camp";
    public static final String SET = "minecraft:abandoned_camp";

    static final String[][] FALLBACKS = {
            {"minecraft:barrel", "minecraft:chest"},
            {"minecraft:oxidized_copper_chest", "minecraft:chest"},
            {"minecraft:white_wool_stairs", "minecraft:white_wool"},
            {"minecraft:powder_snow", "minecraft:snow_block"},
            {"minecraft:water_cauldron", "minecraft:cauldron"},
    };

    private CampsContent() {
    }

    public static boolean enabled() {
        return ModConfig.camps.enabled;
    }

    public static boolean generates() {
        return enabled();
    }

    public static void preInit() {
        ExplorerMaps.preInit();
        if (!enabled()) {
            return;
        }
        JigsawPools.source(RetroFutureGameDrops.MOD_ID);
        ModernPalette.source(RetroFutureGameDrops.MOD_ID);
        for (String[] f : FALLBACKS) {
            ModernPalette.fallback(f[0], f[1]);
        }
        // The soft blocks stream's cushion (an entity in 26.3), by its registry name.
        ModernPalette.entity("minecraft:cushion", new ResourceLocation(RetroFutureGameDrops.MOD_ID, "cushion"));
        CampLoot.preInit();
        CampTrees.register();
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        MapGenStructureIO.registerStructure(AbandonedCampStructure.Start.class, AbandonedCampStructure.SAVE_NAME);
        MapGenStructureIO.registerStructureComponent(CampPiece.class, "GDB_AbandonedCampPiece");
        ScatteredStructure.register(KIND, world -> generates() && world.provider.getDimension() == 0 && FlatWorlds.structure(world, KIND)
                ? new AbandonedCampStructure() : null);
        List<String> ids = new ArrayList<String>();
        for (CampSettings.Variant v : CampSettings.get().variants) {
            ids.add(v.id);
        }
        StructureLocate.scattered(SET, KIND, (world, structure, x, z) -> {
            AbandonedCampStructure.Choice c = AbandonedCampStructure.choose(world, x, z);
            return c == null ? null : c.variant.id;
        }, ids.toArray(new String[0]));
        // 26.3's structure tags the explorer maps point at (#on_abandoned_camp_swamp, #on_mineshaft_maps, ...).
        for (String tag : STRUCTURE_TAGS) {
            JsonObject t = CampSettings.read("tags/worldgen/structure/" + tag + ".json");
            if (t != null) {
                List<String> members = new ArrayList<String>();
                for (JsonElement e : t.getAsJsonArray("values")) {
                    members.add(e.getAsString());
                }
                StructureLocate.tag("minecraft:" + tag, members.toArray(new String[0]));
            }
        }
        TerrainAdaptation.register(KIND, TerrainAdaptation.Kind.BEARD_THIN, (world, cx, cz, out) -> {
            ScatteredStructure s = ScatteredStructure.of(world, KIND);
            if (s instanceof AbandonedCampStructure) {
                ((AbandonedCampStructure) s).startsNear(world, cx, cz, out);
            }
        });
        MinecraftForge.EVENT_BUS.register(new CampLoot());
        MinecraftForge.EVENT_BUS.register(new ExplorerMaps.Events());
    }

    public static void postInit() {
        if (enabled()) {
            CampBees.postInit();
        }
    }

    static final String[] STRUCTURE_TAGS = {"on_abandoned_camp_bamboo_jungle", "on_abandoned_camp_birch_forest",
            "on_abandoned_camp_cherry_grove", "on_abandoned_camp_dappled_forest", "on_abandoned_camp_flower_forest",
            "on_abandoned_camp_pale_garden", "on_abandoned_camp_swamp", "on_abandoned_camp_windswept_forest",
            "on_ancient_city_maps", "on_buried_trial_chambers_maps", "on_desert_pyramid_maps", "on_desert_village_maps",
            "on_jungle_pyramid_maps", "on_mineshaft_maps", "on_ocean_monument_maps", "on_ocean_ruin_warm_maps",
            "on_plains_village_maps", "on_savanna_village_maps", "on_snowy_village_maps", "on_swamp_hut_maps",
            "on_taiga_village_maps", "on_treasure_maps", "on_woodland_mansion_maps"};

    @SubscribeEvent
    public static void recipes(RegistryEvent.Register<IRecipe> event) {
        if (enabled()) {
            event.getRegistry().register(new ExplorerMapCloning().setRegistryName(RetroFutureGameDrops.MOD_ID, "explorer_map_cloning"));
        }
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        if (enabled()) {
            for (Item item : ExplorerMaps.items()) {
                event.getRegistry().register(item);
            }
        }
    }
}

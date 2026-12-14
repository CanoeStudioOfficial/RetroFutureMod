package com.canoestudio.retrofutureupdateaquatic.structure;

import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;
import com.canoestudio.retrofutureupdateaquatic.common.Owners;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraft.world.storage.MapDecoration;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.LootFunctionManager;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class StructureContent {

    public static final ResourceLocation SHIPWRECK_MAP = Content.id("chests/shipwreck_map");
    public static final ResourceLocation SHIPWRECK_SUPPLY = Content.id("chests/shipwreck_supply");
    public static final ResourceLocation SHIPWRECK_TREASURE = Content.id("chests/shipwreck_treasure");
    public static final ResourceLocation UNDERWATER_RUIN_BIG = Content.id("chests/underwater_ruin_big");
    public static final ResourceLocation UNDERWATER_RUIN_SMALL = Content.id("chests/underwater_ruin_small");
    public static final ResourceLocation BURIED_TREASURE = Content.id("chests/buried_treasure");

    static final String SHIPWRECK_SAVE = "UAB_Shipwreck";
    static final String OCEAN_RUIN_SAVE = "UAB_OceanRuin";
    static final String BURIED_TREASURE_SAVE = "UAB_BuriedTreasure";

    private static final int RED_X_SLOT = 10;

    private static MapDecoration.Type redX;

    private StructureContent() {
    }

    public static boolean enabled() {
        return ModConfig.structures.enabled;
    }

    public static void preInit() {
        // Structure files naming minecraft:kelp, minecraft:seagrass and the like get ours.
        ModernPalette.source(RetroFutureUpdateAquatic.MOD_ID);
        if (!enabled()) {
            return;
        }
        redX = addRedX();
        LootFunctionManager.registerFunction(new LootExplorationMap.Serializer());
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        for (ResourceLocation table : new ResourceLocation[]{SHIPWRECK_MAP, SHIPWRECK_SUPPLY, SHIPWRECK_TREASURE,
                UNDERWATER_RUIN_BIG, UNDERWATER_RUIN_SMALL, BURIED_TREASURE}) {
            LootTableList.register(table);
        }
        MapGenStructureIO.registerStructure(MapGenShipwreck.Start.class, SHIPWRECK_SAVE);
        MapGenStructureIO.registerStructureComponent(ShipwreckPiece.class, "UAB_ShipwreckPiece");
        MapGenStructureIO.registerStructure(MapGenOceanRuin.Start.class, OCEAN_RUIN_SAVE);
        MapGenStructureIO.registerStructureComponent(OceanRuinPiece.class, "UAB_OceanRuinPiece");
        MapGenStructureIO.registerStructure(MapGenBuriedTreasure.Start.class, BURIED_TREASURE_SAVE);
        MapGenStructureIO.registerStructureComponent(BuriedTreasurePiece.class, "UAB_BuriedTreasurePiece");

        ScatteredStructure.register(Structures.SHIPWRECK, world -> generates(world, Structures.SHIPWRECK) ? new MapGenShipwreck() : null);
        ScatteredStructure.register(Structures.OCEAN_RUIN, world -> generates(world, Structures.OCEAN_RUIN) ? new MapGenOceanRuin() : null);
        ScatteredStructure.register(Structures.BURIED_TREASURE, world -> generates(world, Structures.BURIED_TREASURE) ? new MapGenBuriedTreasure() : null);
        registerLocate();
    }

    static void registerLocate() {
        StructureLocate.scattered("minecraft:shipwrecks", Structures.SHIPWRECK,
                (world, structure, x, z) -> Boolean.TRUE.equals(MapGenShipwreck.beached(world, x, z))
                        ? "minecraft:shipwreck_beached" : "minecraft:shipwreck",
                "minecraft:shipwreck", "minecraft:shipwreck_beached");
        StructureLocate.tag("minecraft:shipwreck", "minecraft:shipwreck", "minecraft:shipwreck_beached");
        StructureLocate.scattered("minecraft:ocean_ruins", Structures.OCEAN_RUIN, (world, structure, x, z) -> {
            String variant = structure.variantAt(world, x, z);
            return variant == null ? null : "minecraft:ocean_ruin_" + variant;
        }, "minecraft:ocean_ruin_cold", "minecraft:ocean_ruin_warm");
        StructureLocate.tag("minecraft:ocean_ruin", "minecraft:ocean_ruin_cold", "minecraft:ocean_ruin_warm");
        StructureLocate.scattered("minecraft:buried_treasures", Structures.BURIED_TREASURE, null, 9, 0, 9,
                "minecraft:buried_treasure");
    }

    public static boolean generates(World world, String kind) {
        return world.provider.getDimension() == 0 && world.getWorldInfo().isMapFeaturesEnabled()
                && FlatWorlds.structure(world, kind);
    }

    public static MapDecoration.Type redX() {
        return redX != null ? redX : MapDecoration.Type.TARGET_X;
    }

    private static MapDecoration.Type addRedX() {
        for (MapDecoration.Type type : MapDecoration.Type.values()) {
            if ("RED_X".equals(type.name())) {
                return type;
            }
        }
        MapDecoration.Type type = EnumHelper.addEnum(MapDecoration.Type.class, "RED_X",
                new Class<?>[]{boolean.class, int.class}, true, -1);
        if (type == null) {
            RetroFutureUpdateAquatic.LOGGER.warn("Could not add the red X map decoration; buried treasure maps use the white X.");
        } else if (type.getIcon() != RED_X_SLOT) {
            RetroFutureUpdateAquatic.LOGGER.warn("Another mod added map decorations first: the red X is number {}, not {}, "
                    + "so buried treasure maps may show the wrong icon.", type.getIcon(), RED_X_SLOT);
        }
        return type;
    }

    @SubscribeEvent
    public static void loot(LootTableLoadEvent event) {
        if (!enabled() || !BURIED_TREASURE.equals(event.getName())) {
            return;
        }
        Item heart = Owners.ours("heart_of_the_sea");
        if (heart == null) {
            return;
        }
        LootEntry entry = new LootEntryItem(heart, 1, 0, new LootFunction[0], new LootCondition[0],
                Content.id("heart_of_the_sea").toString());
        event.getTable().addPool(new LootPool(new LootEntry[]{entry}, new LootCondition[0], new RandomValueRange(1),
                new RandomValueRange(0), "heart_of_the_sea"));
    }
}

package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturecore.structure.NetherStructureSlots;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomeSource;
import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;

import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraft.world.gen.structure.MapGenStructureIO;

public final class StructureContent {

    private StructureContent() {
    }

    public static boolean enabled() {
        return ModConfig.structures.enabled;
    }

    public static boolean bastions() {
        return enabled() && ModConfig.structures.bastions;
    }

    public static boolean ruinedPortals() {
        return enabled() && ModConfig.structures.ruinedPortals;
    }

    public static boolean netherFossils() {
        return enabled() && ModConfig.structures.netherFossils;
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        // minecraft:bastion/... pools, processor lists and templates are read from this mod's assets.
        JigsawPools.source(RetroFutureNetherUpdate.MOD_ID);
        // This mod's blocks are named as 1.16 names them: retrofuturenetherupdate:blackstone serves minecraft:blackstone.
        ModernPalette.source(RetroFutureNetherUpdate.MOD_ID);
        if (bastions()) {
            // Bastions take fortress slots (1.16.5's shared grid); without bastions, 1.12.2's fortresses stay.
            NetherStructureSlots.install(StructureContent::allows);
        }
        StructurePalette.preInit();
        StructureLoot.preInit();
    }

    public static void init() {
        if (!enabled()) {
            return;
        }
        StructurePalette.init();
        StructureLoot.init();
        MapGenStructureIO.registerStructure(BastionStructure.Start.class, "NUB_Bastion");
        MapGenStructureIO.registerStructureComponent(BastionPiece.class, "NUB_BastionPiece");
        MapGenStructureIO.registerStructure(RuinedPortals.Start.class, "NUB_RuinedPortal");
        MapGenStructureIO.registerStructureComponent(RuinedPortalPiece.class, "NUB_RuinedPortalPiece");
        MapGenStructureIO.registerStructure(NetherFossils.Start.class, "NUB_NetherFossil");
        MapGenStructureIO.registerStructureComponent(NetherFossils.Piece.class, "NUB_NetherFossilPiece");
        ScatteredStructure.register(Structures.BASTION_REMNANT,
                world -> bastions() && world.provider.getDimension() == -1 ? new BastionStructure() : null);
        // None in a superflat Overworld: no preset lists them (Core's ScatteredStructure.of asks as well).
        ScatteredStructure.register(Structures.RUINED_PORTAL, world -> !ruinedPortals() ? null
                : world.provider.getDimension() == -1 ? new RuinedPortals(true)
                : world.provider.getDimension() == 0 && FlatWorlds.structure(world, Structures.RUINED_PORTAL) ? new RuinedPortals(false)
                : null);
        ScatteredStructure.register(Structures.NETHER_FOSSIL,
                world -> netherFossils() && world.provider.getDimension() == -1 ? new NetherFossils() : null);
        StructureEvents.init();
        registerLocate();
    }

    static final String[] RUINED_PORTAL_IDS = {"minecraft:ruined_portal", "minecraft:ruined_portal_desert",
            "minecraft:ruined_portal_jungle", "minecraft:ruined_portal_swamp", "minecraft:ruined_portal_mountain",
            "minecraft:ruined_portal_ocean", "minecraft:ruined_portal_nether"};

    static void registerLocate() {
        StructureLocate.scattered("minecraft:nether_complexes", Structures.BASTION_REMNANT, null, "minecraft:bastion_remnant");
        StructureLocate.scattered("minecraft:nether_fossils", Structures.NETHER_FOSSIL, null, "minecraft:nether_fossil");
        StructureLocate.scattered("minecraft:ruined_portals", Structures.RUINED_PORTAL,
                (world, structure, x, z) -> ruinedPortalId(structure.variantAt(world, x, z)), RUINED_PORTAL_IDS);
        StructureLocate.tag("minecraft:ruined_portal", RUINED_PORTAL_IDS);
    }

    static String ruinedPortalId(String type) {
        return type == null || RuinedPortals.Type.STANDARD.id().equals(type) ? RUINED_PORTAL_IDS[0] : "minecraft:ruined_portal_" + type;
    }

    static boolean allows(World world, int chunkX, int chunkZ, NetherStructureSlots.Slot slot) {
        if (slot != NetherStructureSlots.Slot.BASTION) {
            return true;
        }
        if (NetherBiomes.active(world)) {
            // Every nether biome but the basalt deltas lists bastions; other mods' nether biomes are in 1.16's
            // nether biome tag, as Biomes O' Plenty's are from 1.18 on.
            return noiseKind(world, chunkX, chunkZ) != NetherBiomes.Kind.BASALT_DELTAS;
        }
        return NetherStructureSlots.VANILLA_1_16_5.allows(world, chunkX, chunkZ, slot);
    }

    static NetherBiomes.Kind noiseKind(World world, int chunkX, int chunkZ) {
        BiomeProvider provider = world.getBiomeProvider();
        if (provider instanceof NetherBiomeSource) {
            return NetherBiomes.of(((NetherBiomeSource) provider).noiseBiome((chunkX << 2) + 2, (chunkZ << 2) + 2));
        }
        return null;
    }
}

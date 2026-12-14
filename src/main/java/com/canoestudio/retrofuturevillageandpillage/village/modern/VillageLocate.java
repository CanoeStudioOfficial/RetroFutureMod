package com.canoestudio.retrofuturevillageandpillage.village.modern;

import com.canoestudio.retrofuturecore.locate.StructureLocate;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkGeneratorOverworld;
import net.minecraft.world.gen.IChunkGenerator;

import java.util.Locale;

public final class VillageLocate {

    static final int VILLAGE_SALT = 10387312;
    static final int SEPARATION = 8;

    private VillageLocate() {
    }

    public static String id(ModernVillageStart.Type type) {
        return "minecraft:village_" + type.name().toLowerCase(Locale.ROOT);
    }

    public static void register() {
        ModernVillageStart.Type[] types = ModernVillageStart.Type.values();
        String[] ids = new String[types.length];
        for (int i = 0; i < types.length; i++) {
            ids[i] = id(types[i]);
        }
        StructureLocate.placement("minecraft:villages", world -> {
            MapGenModernVillage villages = MapGenModernVillage.of(world);
            if (villages == null) {
                if (world.provider.getDimension() != 0 || !world.getWorldInfo().isMapFeaturesEnabled()
                        || !com.canoestudio.retrofuturecore.worldgen.FlatWorlds.structure(world,
                        com.canoestudio.retrofuturecore.structure.Structures.VILLAGE)) {
                    return null;
                }
                throw whyNoModernVillages(world);
            }
            return new StructureLocate.Grid(villages.placement(world), (x, z) -> {
                ModernVillageStart.Type type = villages.startTypeAt(world, x, z);
                return type == null ? null : id(type);
            });
        }, ids);
        StructureLocate.tag("minecraft:village", ids);

        StructureLocate.placement("minecraft:pillager_outposts", world -> {
            MapGenOutpost outposts = MapGenOutpost.of(world);
            if (outposts == null) {
                if (world.provider.getDimension() != 0 || !world.getWorldInfo().isMapFeaturesEnabled()
                        || !com.canoestudio.retrofuturecore.worldgen.FlatWorlds.structure(world,
                        com.canoestudio.retrofuturecore.structure.Structures.PILLAGER_OUTPOST)) {
                    return null;
                }
                throw new StructureLocate.Unavailable("commands.retrofuturevillageandpillage.locate.nooutposts");
            }
            return new StructureLocate.Grid(outposts.placement(),
                    (x, z) -> outposts.startsAt(world, x, z) ? "minecraft:pillager_outpost" : null);
        }, "minecraft:pillager_outpost");
    }

    static StructureLocate.Unavailable whyNoModernVillages(WorldServer world) {
        if (ModConfig.villages.style != MapGenModernVillage.Style.MODERN) {
            return new StructureLocate.Unavailable("commands.retrofuturevillageandpillage.locate.legacy");
        }
        IChunkGenerator generator = world.getChunkProvider().chunkGenerator;
        if (generator != null && !(generator instanceof ChunkGeneratorOverworld)) {
            return new StructureLocate.Unavailable("commands.retrofuturevillageandpillage.locate.othergen", ownerOf(generator.getClass(), world));
        }
        return new StructureLocate.Unavailable("commands.retrofuturevillageandpillage.locate.nomodern");
    }

    private static String ownerOf(Class<?> type, World world) {
        try {
            java.io.File source = ModVillagePieces.jarOf(type);
            for (net.minecraftforge.fml.common.ModContainer mod : net.minecraftforge.fml.common.Loader.instance().getModList()) {
                if (mod.getSource() != null && source.equals(mod.getSource().getCanonicalFile())) {
                    return mod.getName();
                }
            }
        } catch (Exception | LinkageError e) {
            // Fall through to the world type's name.
        }
        return '"' + world.getWorldType().getName() + '"';
    }
}

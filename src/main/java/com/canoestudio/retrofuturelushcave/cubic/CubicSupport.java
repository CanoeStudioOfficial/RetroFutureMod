package com.canoestudio.retrofuturelushcave.cubic;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import net.minecraft.world.World;
import net.minecraft.world.WorldType;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;

public final class CubicSupport {

    public static final boolean PRESENT = CubicSupport.class.getClassLoader()
            .getResource("io/github/opencubicchunks/cubicchunks/api/world/ICubicWorld.class") != null;

    public static final int MIN_Y = -64;
    public static final int MAX_Y = 320;

    private static final String[][] CONFLICTS = {
            {"cavesnotcliffs", "Caves Not Cliffs"},
            {"cavebiomesapi", "Cave Biomes API (Caves Not Cliffs)"},
            {"farmers_future_delight", "Farmer's Future Delight"},
    };

    private static boolean on;

    private CubicSupport() {
    }

    @Nullable
    public static WorldType preInit() {
        for (String[] mod : CONFLICTS) {
            if (Loader.isModLoaded(mod[0])) {
                RetroFutureLushCave.LOGGER.warn("Cubic Chunks is installed, but so is {}: no Caves & Cliffs world type.",
                        mod[1]);
                return null;
            }
        }
        try {
            WorldType type = CubicWorlds.register();
            on = true;
            RetroFutureLushCave.LOGGER.info("Cubic Chunks is installed: the height coremod stays off, and Caves & Cliffs "
                    + "worlds ('{}') are cubic, with 1.18's terrain from y {} to {}.", type.getName(), MIN_Y, MAX_Y - 1);
            return type;
        } catch (LinkageError | RuntimeException e) {
            RetroFutureLushCave.LOGGER.error("Cubic Chunks is installed, but not a version this mod knows (built against "
                    + "1.12.2-0.0.1301): no Caves & Cliffs world type.", e);
            return null;
        }
    }

    public static boolean on() {
        return on;
    }

    public static boolean willBeCubic(World world) {
        return on && world != null && !world.isRemote && world.provider != null && world.provider.getDimension() == 0
                && world.getWorldType() instanceof CubicWorldType && CubicWorlds.dimensionCubic(world);
    }

    public static int minY(World world) {
        return on && world.getWorldType() instanceof CubicWorldType ? CubicWorlds.minY(world) : 0;
    }

    public static int maxY(World world) {
        return on && world.getWorldType() instanceof CubicWorldType ? CubicWorlds.maxY(world) : 256;
    }
}

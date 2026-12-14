package com.canoestudio.retrofuturelushcave.height;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import java.util.Random;

public final class Heights {

    private static final boolean WORLD_PATCHED = HeightWorld.class.isAssignableFrom(World.class);

    private Heights() {
    }

    private static final boolean CUBIC = !WORLD_PATCHED && Heights.class.getClassLoader()
            .getResource("io/github/opencubicchunks/cubicchunks/api/world/ICubicWorld.class") != null;

    public static int minY(World world) {
        if (world == null) {
            return 0;
        }
        if (WORLD_PATCHED) {
            return ((HeightWorld) world).retrofuturelushcave$minY();
        }
        return CUBIC ? com.canoestudio.retrofuturelushcave.cubic.CubicSupport.minY(world) : 0;
    }

    public static int maxY(World world) {
        if (world == null) {
            return 256;
        }
        if (WORLD_PATCHED) {
            return ((HeightWorld) world).retrofuturelushcave$maxY();
        }
        return CUBIC ? com.canoestudio.retrofuturelushcave.cubic.CubicSupport.maxY(world) : 256;
    }

    public static int topY(World world) {
        return maxY(world) - 1;
    }

    public static boolean isExtended(World world) {
        return WORLD_PATCHED && world != null && (minY(world) != 0 || maxY(world) != 256);
    }

    public static boolean isTall(World world) {
        return minY(world) != 0 || maxY(world) != 256;
    }

    public static int sections(World world) {
        return isExtended(world) ? HeightLayout.EXTENDED_SECTIONS : HeightLayout.VANILLA_SECTIONS;
    }

    public static int slot(World world, int y) {
        int slot = HeightLayout.slot(y);
        return slot < sections(world) ? slot : -1;
    }

    public static int storageIndex(World world, int sectionY) {
        int slot = HeightLayout.sectionSlot(sectionY);
        return slot < sections(world) ? slot : -1;
    }

    public static boolean inside(World world, int y) {
        return y >= minY(world) && y < maxY(world);
    }

    // ---------------------------------------------------------------------------------------------
    // Called from patched sites only (see asm/*Patch). Each keeps vanilla's result in a vanilla world.
    // ---------------------------------------------------------------------------------------------

    public static int maskHeight(int height, World world) {
        return isExtended(world) ? height : height & 255;
    }

    public static int minSection(World world) {
        return minY(world) >> 4;
    }

    public static int maxSection(World world) {
        return maxY(world) >> 4;
    }

    public static int topSectionMiddle(World world) {
        return maxY(world) - 8;
    }

    public static int bottomSectionMiddle(World world) {
        return minY(world) + 8;
    }

    public static double voidY(World world) {
        return minY(world) - 64.0D;
    }

    public static int belowBottom(World world) {
        return minY(world) - 1;
    }

    public static int aboveBottom(World world) {
        return minY(world) + 1;
    }

    public static int minYOf(net.minecraft.world.IBlockAccess access) {
        if (access instanceof World) {
            return minY((World) access);
        }
        if (access instanceof net.minecraft.world.ChunkCache) {
            return minY(cacheWorld((net.minecraft.world.ChunkCache) access));
        }
        return 0;
    }

    public static int aboveBottomOf(net.minecraft.world.IBlockAccess access) {
        return minYOf(access) + 1;
    }

    private static volatile java.lang.invoke.MethodHandle cacheWorld;

    private static World cacheWorld(net.minecraft.world.ChunkCache cache) {
        try {
            java.lang.invoke.MethodHandle h = cacheWorld;
            if (h == null) {
                java.lang.reflect.Field f = net.minecraftforge.fml.relauncher.ReflectionHelper.findField(
                        net.minecraft.world.ChunkCache.class, "world", "field_72815_e");
                h = java.lang.invoke.MethodHandles.lookup().unreflectGetter(f);
                cacheWorld = h;
            }
            return (World) h.invoke(cache);
        } catch (Throwable e) {
            return null;
        }
    }

    public static int relightChecks(Chunk chunk) {
        return chunk.getBlockStorageArray().length << 8;
    }

    public static int chunkSections(Chunk chunk) {
        return chunk.getBlockStorageArray().length;
    }

    public static int chunkSectionsTimes16(Chunk chunk) {
        return chunk.getBlockStorageArray().length << 4;
    }

    public static int spawnY(Random random, int bound, World world) {
        int min = minY(world);
        return min == 0 ? random.nextInt(bound) : min + random.nextInt(bound - min);
    }

    public static int buildLimit(MinecraftServer server, EntityPlayerMP player) {
        int limit = server.getBuildLimit();
        World world = player.world;
        return limit >= 256 && isExtended(world) ? maxY(world) : limit;
    }
}

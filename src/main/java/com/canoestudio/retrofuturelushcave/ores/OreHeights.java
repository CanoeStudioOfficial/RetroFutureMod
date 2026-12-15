package com.canoestudio.retrofuturelushcave.ores;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.common.Owners;
import com.canoestudio.retrofuturelushcave.height.Heights;
import com.canoestudio.retrofuturelushcave.terrain.ModernGenerator;
import com.google.common.base.Predicate;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

import javax.annotation.Nullable;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class OreHeights {

    public static final int SEAM = 64;
    private static final long SECOND_RUN_SALT = 0x5DEECE66DL * 0x9E3779B97F4A7C15L;
    private static final BlockPos DROP = new BlockPos(0, -1 << 20, 0);

    private static final class Run {
        @Nullable
        World active;
        int pass;
        int minX, minZ;
        @Nullable
        IWorldGenerator running;
        boolean moved;
        long checkedPos;
        boolean checked, checkedHere, checkedThere;
        LongOpenHashSet onlyThere = new LongOpenHashSet();
        boolean placing;
    }

    private static final ThreadLocal<Run> RUN = new ThreadLocal<Run>() {
        @Override
        protected Run initialValue() {
            return new Run();
        }
    };
    private static final java.util.concurrent.atomic.AtomicInteger RUNS = new java.util.concurrent.atomic.AtomicInteger();

    private static final Set<IWorldGenerator> ORE_GENERATORS = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<IWorldGenerator, Boolean>()));
    private static final Set<IWorldGenerator> BROKEN = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<IWorldGenerator, Boolean>()));
    private static final Map<IWorldGenerator, Boolean> FAMILY = Collections.synchronizedMap(new IdentityHashMap<IWorldGenerator, Boolean>());

    @Nullable
    private static MethodHandle sortedList;
    @Nullable
    private static Method computeSorted;
    private static boolean reflectionFailed, registered;
    @Nullable
    private static Block deepslate, tuff;
    private static boolean stonesLooked;

    public static long movedOres, secondRunOres, droppedOres;

    private OreHeights() {
    }

    // ---------------------------------------------------------------------------------------------
    // Running the generators

    public static void generateWorld(int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        List<IWorldGenerator> generators = applies(world, chunkGenerator) ? generators() : null;
        if (generators == null) {
            GameRegistry.generateWorld(chunkX, chunkZ, world, chunkGenerator, chunkProvider);
            return;
        }
        if (!registered) {
            synchronized (OreHeights.class) {
                if (!registered) {
                    MinecraftForge.EVENT_BUS.register(new Entities());
                    registered = true;
                }
            }
        }
        Run r = RUN.get();
        RUNS.incrementAndGet();
        // Forge 14.23.5.2847's GameRegistry.generateWorld, line for line.
        long worldSeed = world.getSeed();
        Random fmlRandom = new Random(worldSeed);
        long xSeed = fmlRandom.nextLong() >> 2 + 1L;
        long zSeed = fmlRandom.nextLong() >> 2 + 1L;
        long chunkSeed = (xSeed * chunkX + zSeed * chunkZ) ^ worldSeed;
        World before = r.active;
        int passBefore = r.pass;
        IWorldGenerator runningBefore = r.running;
        int minXBefore = r.minX, minZBefore = r.minZ;
        boolean movedBefore = r.moved;
        // A generator may populate another chunk (a nested run): that run gets a set of its own.
        LongOpenHashSet onlyThereBefore = r.onlyThere;
        r.onlyThere = new LongOpenHashSet();
        try {
            for (IWorldGenerator generator : generators) {
                fmlRandom.setSeed(chunkSeed);
                if (family(generator)) {
                    r.active = null;
                    generator.generate(fmlRandom, chunkX, chunkZ, world, chunkGenerator, chunkProvider);
                    continue;
                }
                begin(r, world, 1, generator, chunkX, chunkZ);
                generator.generate(fmlRandom, chunkX, chunkZ, world, chunkGenerator, chunkProvider);
                if (r.moved) {
                    ORE_GENERATORS.add(generator);
                }
            }
            // The doubling: a second run of every ore generator, only its moved ores kept.
            for (IWorldGenerator generator : generators) {
                if (!ORE_GENERATORS.contains(generator) || BROKEN.contains(generator)) {
                    continue;
                }
                fmlRandom.setSeed(chunkSeed + SECOND_RUN_SALT);
                begin(r, world, 2, generator, chunkX, chunkZ);
                try {
                    generator.generate(fmlRandom, chunkX, chunkZ, world, chunkGenerator, chunkProvider);
                } catch (RuntimeException | LinkageError e) {
                    BROKEN.add(generator);
                    RetroFutureLushCave.LOGGER.warn("Modded ore heights: {} threw when run a second time for chunk {}, {}; "
                            + "its ores are no longer doubled.", generator.getClass().getName(), chunkX, chunkZ, e);
                }
            }
        } finally {
            r.active = before;
            r.pass = passBefore;
            r.running = runningBefore;
            r.minX = minXBefore;
            r.minZ = minZBefore;
            r.moved = movedBefore;
            r.onlyThere = onlyThereBefore;
            r.checked = false;
            r.placing = false;
            RUNS.decrementAndGet();
        }
    }

    private static void begin(Run r, World world, int which, IWorldGenerator generator, int chunkX, int chunkZ) {
        r.active = world;
        r.pass = which;
        r.running = generator;
        r.moved = false;
        r.checked = false;
        r.onlyThere.clear();
        r.minX = chunkX << 4;
        r.minZ = chunkZ << 4;
    }

    public static boolean applies(World world, @Nullable IChunkGenerator generator) {
        return ModConfig.height.moddedOreHeights && generator instanceof ModernGenerator && !world.isRemote
                && world.provider.getDimension() == 0 && Heights.minY(world) <= -SEAM;
    }

    private static boolean family(IWorldGenerator generator) {
        Boolean f = FAMILY.get(generator);
        if (f == null) {
            // The self-test's stand-in mods are "other mods".
            String name = generator.getClass().getName();
            f = name.startsWith("com.exiledradio.") && !name.contains(".selftest.");
            FAMILY.put(generator, f);
        }
        return f;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static List<IWorldGenerator> generators() {
        if (reflectionFailed) {
            return null;
        }
        try {
            if (sortedList == null) {
                Field f = GameRegistry.class.getDeclaredField("sortedGeneratorList");
                f.setAccessible(true);
                sortedList = MethodHandles.lookup().unreflectGetter(f);
                computeSorted = GameRegistry.class.getDeclaredMethod("computeSortedGeneratorList");
                computeSorted.setAccessible(true);
            }
            List<IWorldGenerator> list = (List<IWorldGenerator>) sortedList.invoke();
            if (list == null) {
                computeSorted.invoke(null);
                list = (List<IWorldGenerator>) sortedList.invoke();
            }
            return list;
        } catch (Throwable t) {
            reflectionFailed = true;
            RetroFutureLushCave.LOGGER.error("Modded ore heights are off: Forge's world generator list could not be read.", t);
            return null;
        }
    }

    // ---------------------------------------------------------------------------------------------
    // The patched sites

    public static BlockPos setBlockPos(World world, BlockPos pos, IBlockState state) {
        if (RUNS.get() == 0) {
            return pos;
        }
        Run r = RUN.get();
        if (r.active != world) {
            return pos;
        }
        boolean memo = r.checked && r.checkedPos == pos.toLong();
        r.checked = false;
        r.placing = false;
        int y = pos.getY();
        boolean inside = y >= 0 && y < SEAM && inside(r, pos);
        if (inside && ModdedOres.isOre(state)) {
            boolean there = memo ? r.checkedThere : stoneAt(r, world, target(pos), null);
            r.moved = true;
            if (!there) {
                droppedOres++;
                return DROP;
            }
            if (r.pass == 2) {
                secondRunOres++;
            } else {
                movedOres++;
            }
            r.placing = true;
            return target(pos);
        }
        if (r.pass == 2) {
            return DROP;
        }
        // A check said yes only for the target: a non-ore placement needs it to pass where it is. Never moved either.
        return inside && (memo && !r.checkedHere || r.onlyThere.contains(pos.toLong())) ? DROP : pos;
    }

    public static IBlockState placedState(World world, BlockPos at, IBlockState state) {
        if (RUNS.get() == 0) {
            return state;
        }
        Run r = RUN.get();
        if (!r.placing || r.active != world) {
            return state;
        }
        r.placing = false;
        World was = r.active;
        r.active = null;
        try {
            return placed(state, world.getBlockState(at));
        } finally {
            r.active = was;
        }
    }

    public static IBlockState placed(IBlockState ore, IBlockState replaced) {
        if (!stonesLooked) {
            stonesLooked = true;
            deepslate = com.canoestudio.retrofuturelushcave.deepslate.DeepslateContent.host();
            tuff = Owners.ourBlock("tuff");
        }
        Block block = replaced.getBlock();
        if (block == null || block != deepslate && block != tuff) {
            return ore;
        }
        IBlockState form = com.canoestudio.retrofuturelushcave.deepslate.ModdedOres.deepslateForm(ore);
        return form != null ? form : ore;
    }

    public static boolean isReplaceableOreGen(IBlockState state, IBlockAccess access, BlockPos pos, Predicate<IBlockState> target) {
        boolean here = target.apply(state);
        if (RUNS.get() == 0) {
            return here;
        }
        Run r = RUN.get();
        if (r.active == null || access != r.active) {
            return here;
        }
        int y = pos.getY();
        if (y < 0 || y >= SEAM || !inside(r, pos)) {
            return here;
        }
        boolean there = stoneAt(r, r.active, target(pos), target);
        r.checked = true;
        r.checkedPos = pos.toLong();
        r.checkedHere = here;
        r.checkedThere = there;
        if (there && !here) {
            r.onlyThere.add(r.checkedPos);
        } else if (here) {
            r.onlyThere.remove(r.checkedPos);
        }
        return r.pass == 2 ? there : here || there;
    }

    private static boolean stoneAt(Run r, World world, BlockPos at, @Nullable Predicate<IBlockState> test) {
        World was = r.active;
        r.active = null;
        try {
            IBlockState state = world.getBlockState(at);
            Block block = state.getBlock();
            if (test != null ? state.getBlock().isReplaceableOreGen(state, world, at, test) : block == Blocks.STONE) {
                return true;
            }
            if (!stonesLooked) {
                stonesLooked = true;
                deepslate = com.canoestudio.retrofuturelushcave.deepslate.DeepslateContent.host();
                tuff = Owners.ourBlock("tuff");
            }
            if (block != deepslate && block != tuff || block == null) {
                return false;
            }
            // A deep stone counts as stone where the generator's test takes stone.
            return test == null || test.apply(Blocks.STONE.getDefaultState());
        } finally {
            r.active = was;
        }
    }

    private static boolean inside(Run r, BlockPos pos) {
        int dx = pos.getX() - r.minX;
        int dz = pos.getZ() - r.minZ;
        return dx >= 0 && dx < 32 && dz >= 0 && dz < 32;
    }

    public static int targetY(int y) {
        return 2 * y - SEAM;
    }

    private static BlockPos target(BlockPos pos) {
        return new BlockPos(pos.getX(), targetY(pos.getY()), pos.getZ());
    }

    public static boolean running() {
        return RUNS.get() != 0 && RUN.get().active != null;
    }

    public static boolean secondRun(World world) {
        if (RUNS.get() == 0) {
            return false;
        }
        Run r = RUN.get();
        return r.pass == 2 && r.active != null && r.active == world;
    }

    public static final class Entities {
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void join(EntityJoinWorldEvent event) {
            if (secondRun(event.getWorld())) {
                event.setCanceled(true);
            }
        }
    }
}

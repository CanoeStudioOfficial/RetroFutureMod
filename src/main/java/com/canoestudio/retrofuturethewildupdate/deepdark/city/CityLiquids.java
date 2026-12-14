package com.canoestudio.retrofuturethewildupdate.deepdark.city;

import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDark;
import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDarkContent;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class CityLiquids {

    static final int LAVA_LEVEL = -56 + DeepDark.SHIFT;
    static final int LAVA_TOP_112 = 10;
    static final int BEARD = 12;
    static final int FLOW = 8;
    static final int LAVA_FLOW = 4;

    private CityLiquids() {
    }

    // ---- the city's pieces near a chunk

    private static final Map<World, Map<Long, int[][]>> BOXES = new WeakHashMap<World, Map<Long, int[][]>>();
    private static final int[][] NONE = new int[0][];
    private static final int CACHE = 512;

    static int[][] boxes(World world, int cx, int cz) {
        Map<Long, int[][]> known;
        synchronized (BOXES) {
            known = BOXES.get(world);
            if (known == null) {
                known = new LinkedHashMap<Long, int[][]>(CACHE, 0.75F, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<Long, int[][]> eldest) {
                        return size() > CACHE;
                    }
                };
                BOXES.put(world, known);
            }
            int[][] b = known.get(ChunkPos.asLong(cx, cz));
            if (b != null) {
                return b;
            }
        }
        int[][] b = NONE;
        if (world.provider.getDimension() == 0 && DeepDarkContent.cities()) {
            ScatteredStructure s = ScatteredStructure.of(world, Structures.ANCIENT_CITY);
            if (s instanceof AncientCityStructure) {
                List<StructureComponent> pieces = new ArrayList<StructureComponent>();
                ((AncientCityStructure) s).startsNear(world, cx, cz, start -> pieces.addAll(start.getComponents()));
                List<int[]> out = new ArrayList<int[]>();
                for (StructureComponent c : pieces) {
                    if (c instanceof CityPiece && !((CityPiece) c).isFeature()) {
                        StructureBoundingBox x = c.getBoundingBox();
                        out.add(new int[] {x.minX, x.minY, x.minZ, x.maxX, x.maxY, x.maxZ});
                    }
                }
                b = out.isEmpty() ? NONE : out.toArray(new int[0][]);
            }
        }
        synchronized (BOXES) {
            known.put(ChunkPos.asLong(cx, cz), b);
        }
        return b;
    }

    static boolean near(World world, int x0, int y0, int z0, int x1, int y1, int z1, int grow, int up) {
        for (int cx = (x0 - grow) >> 4; cx <= (x1 + grow) >> 4; cx++) {
            for (int cz = (z0 - grow) >> 4; cz <= (z1 + grow) >> 4; cz++) {
                for (int[] b : boxes(world, cx, cz)) {
                    if (x1 >= b[0] - grow && x0 <= b[3] + grow && z1 >= b[2] - grow && z0 <= b[5] + grow
                            && y1 >= b[1] - grow && y0 <= b[4] + up) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ---- P19 and P20

    public static IBlockState springBlock(World world, BlockPos above) {
        if (!world.isRemote && above.getY() < 128) {
            int x = above.getX(), y = above.getY() - 1, z = above.getZ();
            try {
                // Water runs 7 out and falls; lava runs 3.
                if (near(world, x, y, z, x, y, z, BEARD + FLOW, BEARD + FLOW)) {
                    return Blocks.AIR.getDefaultState();
                }
            } catch (RuntimeException e) {
                com.canoestudio.retrofuturethewildupdate.common.Guard.caught("ancient city check for springs", e);
            }
        }
        return world.getBlockState(above);
    }

    public static int lakeHeight(int y, BlockPos corner, World world) {
        if (!world.isRemote && y > 4 && y < 128) {
            try {
                int x = corner.getX(), z = corner.getZ();
                // The lake fills from y - 4 to y + 3, then its lava or water edge runs.
                if (near(world, x, y - 4, z, x + 15, y + 3, z + 15, BEARD + FLOW, BEARD + FLOW)) {
                    return 0;
                }
            } catch (RuntimeException e) {
                com.canoestudio.retrofuturethewildupdate.common.Guard.caught("ancient city check for lakes", e);
            }
        }
        return y;
    }

    // ---- the carvers' lava

    public static final class Carvers {
        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void initMapGen(InitMapGenEvent event) {
            if ((event.getType() == InitMapGenEvent.EventType.CAVE || event.getType() == InitMapGenEvent.EventType.RAVINE)
                    && event.getNewGen() != null && !(event.getNewGen() instanceof Carver)) {
                event.setNewGen(new Carver(event.getNewGen()));
            }
        }
    }

    static final class Carver extends MapGenBase {
        private final MapGenBase carver;

        Carver(MapGenBase carver) {
            this.carver = carver;
        }

        @Override
        public void generate(World world, int chunkX, int chunkZ, ChunkPrimer primer) {
            this.carver.generate(world, chunkX, chunkZ, primer);
            if (world != null && !world.isRemote && world.provider.getDimension() == 0 && DeepDarkContent.cities()
                    && DeepDark.shift(world) == DeepDark.SHIFT && !DeepDark.modern(world)) {
                try {
                    lavaLevel(primer, chunkX, chunkZ, boxes(world, chunkX, chunkZ));
                } catch (RuntimeException e) {
                    com.canoestudio.retrofuturethewildupdate.common.Guard.caught("ancient city lava level", e);
                }
            }
        }
    }

    static int lavaLevel(ChunkPrimer primer, int chunkX, int chunkZ, int[][] boxes) {
        if (boxes.length == 0) {
            return 0;
        }
        int changed = 0;
        int bx = chunkX << 4, bz = chunkZ << 4;
        int grow = BEARD + LAVA_FLOW;
        IBlockState air = Blocks.AIR.getDefaultState();
        for (int[] b : boxes) {
            if (b[1] - grow > LAVA_TOP_112 || b[4] + grow <= LAVA_LEVEL) {
                continue;
            }
            int x0 = Math.max(bx, b[0] - grow), x1 = Math.min(bx + 15, b[3] + grow);
            int z0 = Math.max(bz, b[2] - grow), z1 = Math.min(bz + 15, b[5] + grow);
            for (int x = x0; x <= x1; x++) {
                for (int z = z0; z <= z1; z++) {
                    for (int y = LAVA_LEVEL + 1; y <= LAVA_TOP_112; y++) {
                        IBlockState s = primer.getBlockState(x - bx, y, z - bz);
                        if (s.getMaterial() == Material.LAVA) {
                            primer.setBlockState(x - bx, y, z - bz, air);
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }
}

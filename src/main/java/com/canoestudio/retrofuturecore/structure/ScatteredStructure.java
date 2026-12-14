package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.GameRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.function.Function;

public abstract class ScatteredStructure extends MapGenStructure {

    private static final Map<String, Function<World, ? extends ScatteredStructure>> FACTORIES =
            new LinkedHashMap<String, Function<World, ? extends ScatteredStructure>>();
    private static final Map<World, Map<String, ScatteredStructure>> BY_WORLD = new WeakHashMap<World, Map<String, ScatteredStructure>>();
    private static final ScatteredStructure NONE = new ScatteredStructure("none", new ScatteredPlacement(2, 1, 0)) {
        @Override
        protected boolean canStartAt(World world, int chunkX, int chunkZ) {
            return false;
        }

        @Override
        protected StructureStart getStructureStart(int chunkX, int chunkZ) {
            throw new IllegalStateException();
        }
    };

    private static final int WEIGHT = 0;
    private static boolean driving;

    private final String saveName;
    private String kind;
    protected final ScatteredPlacement placement;

    protected ScatteredStructure(String saveName, ScatteredPlacement placement) {
        this.saveName = saveName;
        this.placement = placement;
    }

    @Override
    public String getStructureName() {
        return this.saveName;
    }

    public ScatteredPlacement placement() {
        StartRule rule = rule();
        return rule != null ? rule.grid() : this.placement;
    }

    @Nullable
    protected final StartRule rule() {
        if (this.world == null || this.kind == null) {
            return null;
        }
        // Asked for every candidate chunk around every populated chunk: StartRules' synchronized WeakHashMap lookup was
        // 0.8% of the server thread flying into new chunks (2026-12-01 Spark profile). Its answer for a world never
        // changes once it has one (StartRules.settled), so this instance keeps it.
        KnownRule known = this.knownRule;
        if (known != null && known.world == this.world) {
            return known.rule;
        }
        StartRule rule = StartRules.of(this.world, this.kind);
        if (StartRules.settled(this.world, this.kind)) {
            this.knownRule = new KnownRule(this.world, rule);
        }
        return rule;
    }

    private volatile KnownRule knownRule;

    private static final class KnownRule {
        final World world;
        @Nullable
        final StartRule rule;

        KnownRule(World world, @Nullable StartRule rule) {
            this.world = world;
            this.rule = rule;
        }
    }

    @Nullable
    public final String ruledStart(World world, int chunkX, int chunkZ) {
        this.world = world;
        StartRule rule = rule();
        return rule == null ? null : rule.startAt(chunkX, chunkZ);
    }

    public final boolean ruled(World world) {
        this.world = world;
        return rule() != null;
    }

    protected abstract boolean canStartAt(World world, int chunkX, int chunkZ);

    @Override
    protected boolean canSpawnStructureAtCoords(int chunkX, int chunkZ) {
        StartRule rule = rule();
        if (rule != null) {
            return rule.startAt(chunkX, chunkZ) != null;
        }
        return this.placement.isCandidate(this.world.getSeed(), chunkX, chunkZ) && canStartAt(this.world, chunkX, chunkZ);
    }

    public boolean startsAt(World world, int chunkX, int chunkZ) {
        this.world = world;
        return canSpawnStructureAtCoords(chunkX, chunkZ);
    }

    @Nullable
    public BlockPos nearest(World world, BlockPos from, int radiusChunks) {
        this.world = world;
        initializeStructureData(world);
        ChunkPos found = placement().nearest(world.getSeed(), from, radiusChunks, c -> locatableAt(world, c.x, c.z));
        if (found == null) {
            return null;
        }
        StructureStart known = this.structureMap.get(ChunkPos.asLong(found.x, found.z));
        if (known != null && known.getBoundingBox() != null) {
            net.minecraft.world.gen.structure.StructureBoundingBox box = known.getBoundingBox();
            return new BlockPos((box.minX + box.maxX) / 2, (box.minY + box.maxY) / 2, (box.minZ + box.maxZ) / 2);
        }
        return new BlockPos((found.x << 4) + 8, from.getY(), (found.z << 4) + 8);
    }

    public boolean locatableAt(World world, int chunkX, int chunkZ) {
        this.world = world;
        StartRule rule = rule();
        if (rule != null ? rule.startAt(chunkX, chunkZ) == null : !canStartAt(world, chunkX, chunkZ)) {
            return false;
        }
        initializeStructureData(world);
        StructureStart known = this.structureMap.get(ChunkPos.asLong(chunkX, chunkZ));
        return known == null || known.isSizeableStructure();
    }

    @Nullable
    @Override
    public BlockPos getNearestStructurePos(World world, BlockPos pos, boolean findUnexplored) {
        this.world = world;
        return nearest(world, pos, placement().spacing() * 100);
    }

    // ---- driving

    public static synchronized void register(String kind, Function<World, ? extends ScatteredStructure> factory) {
        FACTORIES.put(kind, factory);
        Structures.register(kind, (world, from, radius) -> {
            ScatteredStructure structure = of(world, kind);
            return structure == null ? null : structure.nearest(world, from, radius);
        });
        if (!driving) {
            driving = true;
            GameRegistry.registerWorldGenerator(new Driver(), WEIGHT);
        }
    }

    public static synchronized List<String> kinds() {
        return new ArrayList<String>(FACTORIES.keySet());
    }

    @Nullable
    public String variantAt(World world, int chunkX, int chunkZ) {
        return null;
    }

    @Nullable
    public static synchronized ScatteredStructure of(World world, String kind) {
        if (world.isRemote) {
            return null;
        }
        Map<String, ScatteredStructure> known = BY_WORLD.get(world);
        if (known == null) {
            known = new HashMap<String, ScatteredStructure>();
            BY_WORLD.put(world, known);
        }
        ScatteredStructure structure = known.get(kind);
        if (structure == null) {
            Function<World, ? extends ScatteredStructure> factory = FACTORIES.get(kind);
            // A superflat world has only what its preset lists, and no preset lists a structure newer than 1.12.
            structure = factory == null || !FlatWorlds.structure(world, kind) ? null : factory.apply(world);
            if (structure == null) {
                structure = NONE;
            } else {
                structure.world = world;
                structure.kind = kind;
            }
            known.put(kind, structure);
        }
        return structure == NONE ? null : structure;
    }

    public static boolean isInside(World world, String kind, BlockPos pos) {
        ScatteredStructure structure = of(world, kind);
        return structure != null && structure.isPositionInStructure(world, pos);
    }

    private static final class Driver implements IWorldGenerator {
        @Override
        public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator,
                             IChunkProvider provider) {
            if (!(world instanceof WorldServer)) {
                return;
            }
            List<String> kinds;
            synchronized (ScatteredStructure.class) {
                kinds = new ArrayList<String>(FACTORIES.keySet());
            }
            ChunkPos chunk = new ChunkPos(chunkX, chunkZ);
            // The columns the built pieces cover: 1.12 snowed the chunk before this ran, today's freeze_top_layer after.
            boolean[] built = new boolean[256];
            boolean any = false;
            for (String kind : kinds) {
                ScatteredStructure structure = of(world, kind);
                if (structure == null) {
                    continue;
                }
                try {
                    // Lays out every start within range; the primer is never touched by a structure.
                    structure.generate(world, chunkX, chunkZ, null);
                    if (structure.generateStructure(world, random, chunk)) {
                        // Built after the chunk's trees: the ones it cut lose their leaves, before the snow goes on.
                        CutTrees.afterBuilding(world, structure.structureMap.values(), chunkX, chunkZ);
                        any |= FreezeTopLayer.cover(built, structure.structureMap.values(), chunkX, chunkZ);
                    }
                } catch (RuntimeException e) {
                    RetroFutureCore.LOGGER.error("Could not build a {} at chunk {}, {}.", kind, chunkX, chunkZ, e);
                }
            }
            if (any) {
                try {
                    FreezeTopLayer.freeze(world, built, chunkX, chunkZ);
                } catch (RuntimeException e) {
                    RetroFutureCore.LOGGER.error("Could not snow over the structures at chunk {}, {}.", chunkX, chunkZ, e);
                }
            }
        }
    }
}

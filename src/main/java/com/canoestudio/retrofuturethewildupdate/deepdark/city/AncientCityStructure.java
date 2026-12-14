package com.canoestudio.retrofuturethewildupdate.deepdark.city;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.StructureRandoms;
import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDark;
import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDarkContent;
import com.canoestudio.retrofuturethewildupdate.deepdark.QuietGen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.event.terraingen.ChunkGeneratorEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;

import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

public final class AncientCityStructure extends ScatteredStructure {

    public static final String SAVE_NAME = "WUB_AncientCity";
    public static final ScatteredPlacement PLACEMENT = new ScatteredPlacement(24, 8, 20083232);

    public AncientCityStructure() {
        super(SAVE_NAME, PLACEMENT);
    }

    public static int startY(World world) {
        return CityLayout.START_Y_119 + DeepDark.shift(world);
    }

    public static CityLayout.Stub stub(World world, int chunkX, int chunkZ) {
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        return CityLayout.start(new BlockPos(chunkX << 4, startY(world), chunkZ << 4), random);
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        if (!DeepDarkContent.cities()) {
            return false;
        }
        CityLayout.Stub stub = stub(world, chunkX, chunkZ);
        return stub != null && DeepDark.noiseAt(world, quartPos(stub.position));
    }

    static BlockPos quartPos(BlockPos p) {
        return new BlockPos(p.getX() >> 2 << 2, p.getY() >> 2 << 2, p.getZ() >> 2 << 2);
    }

    private static final int REACH_CHUNKS = 10;

    private boolean building;

    @Override
    public synchronized boolean generateStructure(World world, Random random, ChunkPos chunk) {
        this.building = true;
        try {
            return super.generateStructure(world, random, chunk);
        } finally {
            this.building = false;
        }
    }

    public void startsNear(World world, int cx, int cz, Consumer<StructureStart> out) {
        this.world = world;
        if (!DeepDarkContent.cities()) {
            return;
        }
        ScatteredPlacement grid = placement();
        int s = grid.spacing();
        for (int gx = Math.floorDiv(cx - REACH_CHUNKS, s); gx <= Math.floorDiv(cx + REACH_CHUNKS, s); gx++) {
            for (int gz = Math.floorDiv(cz - REACH_CHUNKS, s); gz <= Math.floorDiv(cz + REACH_CHUNKS, s); gz++) {
                ChunkPos c = grid.candidate(world.getSeed(), gx * s, gz * s);
                if (Math.abs(c.x - cx) > REACH_CHUNKS || Math.abs(c.z - cz) > REACH_CHUNKS) {
                    continue;
                }
                long key = ChunkPos.asLong(c.x, c.z);
                StructureStart start = this.structureMap.get(key);
                if (start == null) {
                    if (!canSpawnStructureAtCoords(c.x, c.z)) {
                        continue;
                    }
                    if (this.building) {
                        // A chunk generated while starts are placed (another mod's populate): the same layout, not kept.
                        start = getStructureStart(c.x, c.z);
                    } else {
                        // Lays out every start within eight chunks, each from its own seed, as the populate step does.
                        generate(world, c.x, c.z, null);
                        start = this.structureMap.get(key);
                    }
                }
                if (start != null && start.isSizeableStructure() && reaches(start.getBoundingBox(), cx, cz)) {
                    out.accept(start);
                }
            }
        }
    }

    static boolean reaches(StructureBoundingBox b, int cx, int cz) {
        int x = cx << 4;
        int z = cz << 4;
        return b != null && b.maxX + 12 >= x && b.minX - 12 <= x + 15 && b.maxZ + 12 >= z && b.minZ - 12 <= z + 15;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new Start(this.world, chunkX, chunkZ);
    }

    public static final class Start extends StructureStart {
        public Start() {
        }

        Start(World world, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            this.components.addAll(layout(world, chunkX, chunkZ));
            updateBoundingBox();
        }

        @Override
        public void generateStructure(World world, Random random, StructureBoundingBox box) {
            // 1.12.2's MapGenStructure clips each chunk to y 1-255; a world that goes down to -64 builds the whole height.
            StructureBoundingBox chunk = new StructureBoundingBox(box.minX, Math.min(box.minY, DeepDark.minY(world)), box.minZ,
                    box.maxX, Math.max(box.maxY, DeepDark.maxYExclusive(world) - 1), box.maxZ);
            try (AutoCloseable full = WorldHeights.enterFullHeight()) {
                QuietGen.run(world, () -> {
                    // Where the chunk generator let the beard into its primer (PrimerBeard), this finds it there.
                    if (!DeepDark.terrainCarvesCities(world)) {
                        CityBeard.carve(world, this.components, chunk);
                    }
                    super.generateStructure(world, random, chunk);
                    updateVeinsAtEdges(world, this.components, chunk);
                });
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
    }

    static void updateVeinsAtEdges(World world, List<StructureComponent> components, StructureBoundingBox area) {
        int lowY = Integer.MAX_VALUE;
        int highY = Integer.MIN_VALUE;
        for (StructureComponent c : components) {
            StructureBoundingBox b = c.getBoundingBox();
            if (b.maxX + 13 >= area.minX && b.minX - 13 <= area.maxX && b.maxZ + 13 >= area.minZ && b.minZ - 13 <= area.maxZ) {
                // The beard reaches 12 past a piece.
                lowY = Math.min(lowY, b.minY - 13);
                highY = Math.max(highY, b.maxY + 13);
            }
        }
        lowY = Math.max(lowY, DeepDark.minY(world));
        highY = Math.min(highY, DeepDark.maxYExclusive(world) - 1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = area.minX - 1; x <= area.maxX + 1; x++) {
            for (int z = area.minZ - 1; z <= area.maxZ + 1; z++) {
                for (int y = lowY; y <= highY; y++) {
                    p.setPos(x, y, z);
                    net.minecraft.block.state.IBlockState s = world.getBlockState(p);
                    if (com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkVein.isVein(s)) {
                        com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkVein.dropUnsupported(world, p.toImmutable(), 2);
                    } else if (isLichen(s)) {
                        // Caves & Cliffs' glow lichen drops the faces it lost, as its neighbor update does.
                        BlockPos at = p.toImmutable();
                        s.neighborChanged(world, at, net.minecraft.init.Blocks.AIR, at);
                    }
                }
            }
        }
    }

    static boolean isLichen(net.minecraft.block.state.IBlockState s) {
        net.minecraft.util.ResourceLocation id = s.getBlock().getRegistryName();
        return id != null && com.canoestudio.retrofuturethewildupdate.common.Owners.CAVES_AND_CLIFFS.equals(id.getNamespace())
                && id.getPath().startsWith("glow_lichen");
    }

    public static final class PrimerBeard {
        @SubscribeEvent
        public void replaceBiomeBlocks(ChunkGeneratorEvent.ReplaceBiomeBlocks event) {
            try {
                carve(event);
            } catch (RuntimeException e) {
                com.canoestudio.retrofuturethewildupdate.common.Guard.caught("ancient city terrain carving", e);
            }
        }

        private static void carve(ChunkGeneratorEvent.ReplaceBiomeBlocks event) {
            World world = event.getWorld();
            if (world == null || world.isRemote || event.getPrimer() == null || world.provider.getDimension() != 0
                    || !DeepDarkContent.cities() || DeepDark.modern(world)) {
                return;
            }
            ScatteredStructure s = ScatteredStructure.of(world, com.canoestudio.retrofuturecore.structure.Structures.ANCIENT_CITY);
            if (!(s instanceof AncientCityStructure)) {
                return;
            }
            List<StructureComponent> pieces = new java.util.ArrayList<StructureComponent>();
            ((AncientCityStructure) s).startsNear(world, event.getX(), event.getZ(), start -> pieces.addAll(start.getComponents()));
            if (!pieces.isEmpty()) {
                CityBeard.carvePrimer(world, event.getPrimer(), event.getX(), event.getZ(), pieces);
            }
        }
    }

    public static List<CityPiece> layout(World world, int chunkX, int chunkZ) {
        Random random = StructureRandoms.start(world.getSeed(), chunkX, chunkZ);
        return CityLayout.assemble(new BlockPos(chunkX << 4, startY(world), chunkZ << 4), random);
    }
}

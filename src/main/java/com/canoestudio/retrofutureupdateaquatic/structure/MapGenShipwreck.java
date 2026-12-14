package com.canoestudio.retrofutureupdateaquatic.structure;

import com.canoestudio.retrofuturecore.structure.ScatteredPlacement;
import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.StartRule;
import com.canoestudio.retrofuturecore.structure.StartRules;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.worldgen.StructurePlacements;
import com.canoestudio.retrofuturecore.terrain.TerrainHeights;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureStart;

import javax.annotation.Nullable;
import java.util.Random;

public class MapGenShipwreck extends ScatteredStructure {

    public static final ResourceLocation[] BEACHED = names("with_mast", "sideways_full", "sideways_fronthalf",
            "sideways_backhalf", "rightsideup_full", "rightsideup_fronthalf", "rightsideup_backhalf",
            "with_mast_degraded", "rightsideup_full_degraded", "rightsideup_fronthalf_degraded",
            "rightsideup_backhalf_degraded");
    public static final ResourceLocation[] OCEAN = names("with_mast", "upsidedown_full", "upsidedown_fronthalf",
            "upsidedown_backhalf", "sideways_full", "sideways_fronthalf", "sideways_backhalf", "rightsideup_full",
            "rightsideup_fronthalf", "rightsideup_backhalf", "with_mast_degraded", "upsidedown_full_degraded",
            "upsidedown_fronthalf_degraded", "upsidedown_backhalf_degraded", "sideways_full_degraded",
            "sideways_fronthalf_degraded", "sideways_backhalf_degraded", "rightsideup_full_degraded",
            "rightsideup_fronthalf_degraded", "rightsideup_backhalf_degraded");

    public MapGenShipwreck() {
        // The newest installed version's grid: 1.13's 16/8 (Placement113), 1.16's 24/4 with the Nether backport.
        super(StructureContent.SHIPWRECK_SAVE, StructurePlacements.placement(Structures.SHIPWRECK, new ScatteredPlacement(16, 8, 165745295)));
    }

    private static ResourceLocation[] names(String... names) {
        ResourceLocation[] out = new ResourceLocation[names.length];
        for (int i = 0; i < names.length; i++) {
            out[i] = Content.id("shipwreck/" + names[i]);
        }
        return out;
    }

    @Nullable
    static Boolean beached(World world, int chunkX, int chunkZ) {
        StartRule rule = StartRules.of(world, Structures.SHIPWRECK);
        if (rule != null) {
            String id = rule.startAt(chunkX, chunkZ);
            return id == null ? null : id.equals("shipwreck_beached");
        }
        if (StructureBiomes.ocean(world, chunkX, chunkZ).isOcean()) {
            return Boolean.FALSE;
        }
        return StructureBiomes.isBeach(world, chunkX, chunkZ) ? Boolean.TRUE : null;
    }

    @Override
    protected boolean canStartAt(World world, int chunkX, int chunkZ) {
        return beached(world, chunkX, chunkZ) != null;
    }

    @Override
    protected StructureStart getStructureStart(int chunkX, int chunkZ) {
        return new Start(this.world, this.rand, chunkX, chunkZ);
    }

    public static class Start extends StructureStart {

        public Start() {
        }

        Start(World world, Random random, int chunkX, int chunkZ) {
            super(chunkX, chunkZ);
            Boolean beached = beached(world, chunkX, chunkZ);
            TerrainHeights heights = TerrainHeights.forWorld(world);
            if (beached != null && heights != null) {
                // Today's ShipwreckStructure.generatePieces: the chunk's corner at y 90, a random turn, then
                // a random file of the kind.
                Rotation rotation = Rotation.values()[random.nextInt(Rotation.values().length)];
                ResourceLocation[] files = beached ? BEACHED : OCEAN;
                ResourceLocation file = files[random.nextInt(files.length)];
                ShipwreckPiece piece = new ShipwreckPiece(file, new BlockPos(chunkX << 4, 90, chunkZ << 4), rotation,
                        beached, random);
                piece.settle(heights, random);
                this.components.add(piece);
            }
            updateBoundingBox();
        }

        @Override
        public boolean isSizeableStructure() {
            return !this.components.isEmpty();
        }
    }
}

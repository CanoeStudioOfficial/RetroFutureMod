package com.canoestudio.retrofuturelushcave.changes;

import com.canoestudio.retrofuturelushcave.ModConfig;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.structure.MapGenStronghold;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.InitMapGenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class StrongholdBurial {

    public static final int MARGIN = 1;

    private StrongholdBurial() {
    }

    public static void init() {
        MinecraftForge.TERRAIN_GEN_BUS.register(StrongholdBurial.class);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void initMapGen(InitMapGenEvent event) {
        if (event.getType() == InitMapGenEvent.EventType.STRONGHOLD && event.getNewGen() != null
                && event.getNewGen().getClass() == MapGenStronghold.class) {
            event.setNewGen(new Generator());
        }
    }

    public static final class Generator extends MapGenStronghold {
        @Override
        public void generate(World world, int chunkX, int chunkZ, ChunkPrimer primer) {
            super.generate(world, chunkX, chunkZ, primer);
            // A chunk loaded from the save asks again with no terrain (recreateStructures, vanilla's and RTG's): it was
            // buried when it was made.
            if (primer != null && ModConfig.changes.strongholdBurial) {
                for (StructureStart start : this.structureMap.values()) {
                    bury(start, chunkX, chunkZ, primer);
                }
            }
        }
    }

    public static int bury(StructureStart start, int chunkX, int chunkZ, ChunkPrimer primer) {
        int x0 = chunkX << 4;
        int z0 = chunkZ << 4;
        StructureBoundingBox chunk = new StructureBoundingBox(x0 - MARGIN, z0 - MARGIN, x0 + 15 + MARGIN, z0 + 15 + MARGIN);
        if (primer == null || start == null || !start.isSizeableStructure() || !start.getBoundingBox().intersectsWith(chunk)) {
            return 0;
        }
        IBlockState stone = Blocks.STONE.getDefaultState();
        int buried = 0;
        for (StructureComponent piece : start.getComponents()) {
            StructureBoundingBox b = piece.getBoundingBox();
            if (!b.intersectsWith(chunk)) {
                continue;
            }
            int minX = Math.max(b.minX - MARGIN, x0) - x0;
            int maxX = Math.min(b.maxX + MARGIN, x0 + 15) - x0;
            int minZ = Math.max(b.minZ - MARGIN, z0) - z0;
            int maxZ = Math.min(b.maxZ + MARGIN, z0 + 15) - z0;
            int minY = Math.max(b.minY - MARGIN, 1);
            int maxY = Math.min(b.maxY + MARGIN, 255);
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    for (int y = minY; y <= maxY; y++) {
                        if (primer.getBlockState(x, y, z).getMaterial() == Material.WATER) {
                            primer.setBlockState(x, y, z, stone);
                            buried++;
                        }
                    }
                }
            }
        }
        return buried;
    }
}

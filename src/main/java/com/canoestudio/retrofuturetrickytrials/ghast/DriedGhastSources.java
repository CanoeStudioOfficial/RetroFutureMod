package com.canoestudio.retrofuturetrickytrials.ghast;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.ArrayList;
import java.util.Random;

/**
 * Where a dried ghast is found (1.21.6). Both need Nether Update Backport, which owns the piglins and the soul sand
 * valley's nether fossils, and neither needs its classes:
 * <ul>
 * <li><b>Bartering</b>: one dried ghast at weight 10 in {@code retrofuturenetherupdate:gameplay/piglin_bartering}, as in
 * 1.21.6's {@code gameplay/piglin_bartering} (10 in 469 there).</li>
 * <li><b>Nether fossils</b>: 1.21.6's {@code NetherFossilPiece.placeDriedGhast}. Half of all fossils get one, on the
 * fossil's lowest layer at a random column of its box, facing a random way, where that spot is air once the fossil is
 * built. The fossils are Nether Update's structure through Core's {@link ScatteredStructure}; this generator runs
 * after Core's, so the bones are in place, and asks for the same chunk area Core builds.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class DriedGhastSources implements IWorldGenerator {

    public static final ResourceLocation BARTERING = new ResourceLocation(RetroFutureCore.MOD_ID, "gameplay/piglin_bartering");
    public static final int BARTER_WEIGHT = 10;
    /** After Core's structure driver (weight 0). */
    static final int GENERATOR_WEIGHT = 1000;

    /** The fossils that got one, for the self-test. */
    public static int placed;

    private DriedGhastSources() {
    }

    public static void init() {
        if (GhastContent.enabled()) {
            GameRegistry.registerWorldGenerator(new DriedGhastSources(), GENERATOR_WEIGHT);
        }
    }

    @SubscribeEvent
    public static void onLootLoad(LootTableLoadEvent event) {
        if (!GhastContent.enabled() || !BARTERING.equals(event.getName())) {
            return;
        }
        LootPool pool = event.getTable().getPool("barter");
        if (pool == null) {
            pool = event.getTable().getPool("main");
        }
        String id = RetroFutureTrickyTrials.MOD_ID + ":dried_ghast";
        if (pool == null) {
            RetroFutureTrickyTrials.LOGGER.warn("Dried ghast: {} has no barter pool.", BARTERING);
        } else if (pool.getEntry(id) == null) {
            pool.addEntry(new LootEntryItem(Item.getItemFromBlock(GhastContent.driedGhast), BARTER_WEIGHT, 0, new LootFunction[0],
                    new LootCondition[0], id));
        }
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!(world instanceof WorldServer) || world.provider.getDimension() != -1) {
            return;
        }
        ScatteredStructure fossils = ScatteredStructure.of(world, Structures.NETHER_FOSSIL);
        if (fossils == null) {
            return;
        }
        // The area 1.12.2's populate (and Core's driver) builds into: offset half a chunk.
        int x0 = (chunkX << 4) + 8;
        int z0 = (chunkZ << 4) + 8;
        StructureBoundingBox area = new StructureBoundingBox(x0, 0, z0, x0 + 15, 255, z0 + 15);
        for (StructureStart start : new ArrayList<StructureStart>(starts(fossils).values())) {
            if (!start.isSizeableStructure() || !start.getBoundingBox().intersectsWith(area)) {
                continue;
            }
            for (StructureComponent piece : start.getComponents()) {
                if (place(world, piece.getBoundingBox(), area)) {
                    placed++;
                }
            }
        }
    }

    /**
     * 1.21.6's {@code placeDriedGhast} for one fossil's box: the spot is the same whichever chunk asks, so only the one
     * holding it ({@code area}) places.
     *
     * @return true if it placed one
     */
    public static boolean place(World world, StructureBoundingBox box, StructureBoundingBox area) {
        BlockPos center = new BlockPos(box.minX + (box.maxX - box.minX + 1) / 2, box.minY + (box.maxY - box.minY + 1) / 2,
                box.minZ + (box.maxZ - box.minZ + 1) / 2);
        Random rand = new Random(world.getSeed() ^ center.toLong() * 0x9E3779B97F4A7C15L);
        if (rand.nextFloat() >= 0.5F) {
            return false;
        }
        BlockPos pos = new BlockPos(box.minX + rand.nextInt(box.getXSize()), box.minY, box.minZ + rand.nextInt(box.getZSize()));
        EnumFacing facing = EnumFacing.byHorizontalIndex(rand.nextInt(4));
        if (!area.isVecInside(pos) || !world.isAirBlock(pos)) {
            return false;
        }
        world.setBlockState(pos, GhastContent.driedGhast.getDefaultState().withProperty(BlockHorizontal.FACING, facing), 2);
        return true;
    }

    @SuppressWarnings("unchecked")
    private static Long2ObjectMap<StructureStart> starts(MapGenStructure structure) {
        return (Long2ObjectMap<StructureStart>) ReflectionHelper.getPrivateValue(MapGenStructure.class, structure,
                "structureMap", "field_75053_d"); // Forge's two-name form: deobfuscated name first, SRG second
    }
}

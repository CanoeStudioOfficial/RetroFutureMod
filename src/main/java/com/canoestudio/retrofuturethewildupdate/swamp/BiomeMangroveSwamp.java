package com.canoestudio.retrofuturethewildupdate.swamp;

import com.canoestudio.retrofuturethewildupdate.mud.MudContent;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeDecorator;
import net.minecraft.world.chunk.ChunkPrimer;
import net.minecraft.world.gen.feature.WorldGenFossils;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

public class BiomeMangroveSwamp extends Biome {

    public static final int WATER_COLOR = 0x3A7A6A;
    public static final int WATER_FOG_COLOR = 0x4D7A60;
    public static final int FOLIAGE_COLOR = 0x8DB127;
    public static final int GRASS_DARK = 0x4C763C;
    public static final int GRASS_LIGHT = 0x6A7039;

    static final int MODERN_DEFAULT_WATER = 0x3F76E4;

    public static final int WATER_TINT = tint(WATER_COLOR, MODERN_DEFAULT_WATER);

    private static final IBlockState WATER = Blocks.WATER.getDefaultState();

    public BiomeMangroveSwamp() {
        super(new BiomeProperties("Mangrove Swamp").setBaseHeight(-0.2F).setHeightVariation(0.1F)
                .setTemperature(0.8F).setRainfall(0.9F).setWaterColor(WATER_TINT));

        this.spawnableCreatureList.clear();
        this.spawnableWaterCreatureList.clear();
        // The common monsters are 1.12.2's defaults already; 1.19 adds one more slime entry.
        this.spawnableMonsterList.add(new SpawnListEntry(EntitySlime.class, 1, 1, 1));
    }

    static int tint(int color, int base) {
        int r = Math.min(255, ((color >> 16) & 0xFF) * 255 / ((base >> 16) & 0xFF));
        int g = Math.min(255, ((color >> 8) & 0xFF) * 255 / ((base >> 8) & 0xFF));
        int b = Math.min(255, (color & 0xFF) * 255 / (base & 0xFF));
        return r << 16 | g << 8 | b;
    }

    @Override
    public BiomeDecorator createBiomeDecorator() {
        return getModdedBiomeDecorator(new MangroveSwampDecorator());
    }

    private void surfaceBlocks() {
        Block mud = MudContent.mud();
        IBlockState state = mud != null ? mud.getDefaultState() : Blocks.DIRT.getDefaultState();
        this.topBlock = state;
        this.fillerBlock = state;
    }

    @Override
    public void genTerrainBlocks(World world, Random rand, ChunkPrimer primer, int x, int z, double noiseVal) {
        surfaceBlocks();
        double swamp = GRASS_COLOR_NOISE.getValue(x * 0.25D, z * 0.25D);
        if (swamp > 0.0D) {
            int lx = x & 15;
            int lz = z & 15;
            // The floor: the first block from the top that is neither air nor water.
            for (int y = 255; y >= 0; --y) {
                IBlockState s = primer.getBlockState(lz, y, lx);
                if (s.getMaterial() == Material.AIR || s.getMaterial() == Material.WATER) {
                    continue;
                }
                if (y >= 60 && y < 63) {
                    primer.setBlockState(lz, y, lx, WATER);
                }
                break;
            }
        }
        generateBiomeTerrain(world, rand, primer, x, z, noiseVal);
    }

    @Override
    public void decorate(World world, Random rand, BlockPos pos) {
        super.decorate(world, rand, pos);
        if (TerrainGen.decorate(world, rand, new net.minecraft.util.math.ChunkPos(pos), DecorateBiomeEvent.Decorate.EventType.FOSSIL)
                && rand.nextInt(64) == 0) {
            new WorldGenFossils().generate(world, rand, pos);
        }
    }

    public static int grassColor(BlockPos pos) {
        double d = GRASS_COLOR_NOISE.getValue(pos.getX() * 0.0225D, pos.getZ() * 0.0225D);
        return d < -0.1D ? GRASS_DARK : GRASS_LIGHT;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getGrassColorAtPos(BlockPos pos) {
        return getModdedBiomeGrassColor(grassColor(pos));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getFoliageColorAtPos(BlockPos pos) {
        return getModdedBiomeFoliageColor(FOLIAGE_COLOR);
    }

}

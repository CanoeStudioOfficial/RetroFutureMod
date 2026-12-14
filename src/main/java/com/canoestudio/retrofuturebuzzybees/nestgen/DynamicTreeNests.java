package com.canoestudio.retrofuturebuzzybees.nestgen;

import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofuturebuzzybees.ModConfig;
import com.canoestudio.retrofuturebuzzybees.api.BeeNests;
import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.GameRegistry;

import java.util.Random;

public final class DynamicTreeNests implements IWorldGenerator {

    static final int WEIGHT = 1000;
    private static final ResourceLocation OAK = new ResourceLocation("dynamictrees", "oakbranch");
    private static final ResourceLocation BIRCH = new ResourceLocation("dynamictrees", "birchbranch");

    private DynamicTreeNests() {
    }

    static void preInit() {
        if (!Loader.isModLoaded("dynamictrees")) {
            return;
        }
        BeeNests.addTree(state -> isTrunk(state.getBlock()));
        GameRegistry.registerWorldGenerator(new DynamicTreeNests(), WEIGHT);
    }

    private static Block oakBlock;
    private static Block birchBlock;

    static boolean isTrunk(Block block) {
        if (oakBlock == null) {
            oakBlock = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(OAK);
            birchBlock = net.minecraftforge.fml.common.registry.ForgeRegistries.BLOCKS.getValue(BIRCH);
        }
        return block != net.minecraft.init.Blocks.AIR && (block == oakBlock || block == birchBlock);
    }

    static boolean isRootySoil(Block block) {
        ResourceLocation id = block.getRegistryName();
        return id != null && id.getNamespace().startsWith("dynamictrees") && id.getPath().startsWith("rooty");
    }

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!ModConfig.nests.enabled || world.isRemote || !FlatWorlds.decoration(world)) {
            return;
        }
        Random rand = new Random(world.getSeed() ^ (chunkX * 341873128712L + chunkZ * 132897987541L) ^ 0x64796e54L);
        NestGenerator.scan(world, rand, chunkX * 16 + 8, chunkZ * 16 + 8, false, true);
    }
}

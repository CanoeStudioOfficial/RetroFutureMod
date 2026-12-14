package com.canoestudio.retrofuturegamedrops.iceblocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRotatedPillar;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

public class BlockIceStone extends Block {

    private final boolean toolRequired;

    public BlockIceStone(Material material, MapColor color, SoundType sound, float hardness, float resistance, boolean toolRequired) {
        super(material, color);
        setHardness(hardness);
        setResistance(resistance * 5.0F / 3.0F);
        setSoundType(sound);
        this.toolRequired = toolRequired;
    }

    @Override
    public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, EntityPlayer player) {
        return toolRequired(this, this.toolRequired, world, pos, player);
    }

    static boolean toolRequired(Block block, boolean required, IBlockAccess world, BlockPos pos, EntityPlayer player) {
        IBlockState state = world.getBlockState(pos);
        if (!required || !state.getMaterial().isToolNotRequired()) {
            return net.minecraftforge.common.ForgeHooks.canHarvestBlock(block, player, world, pos);
        }
        String tool = block.getHarvestTool(state);
        ItemStack stack = player.getHeldItemMainhand();
        if (tool == null) {
            return true;
        }
        int level = stack.isEmpty() ? -1 : stack.getItem().getHarvestLevel(stack, tool, player, state);
        return level >= block.getHarvestLevel(state);
    }

    public static class Pillar extends BlockRotatedPillar {
        public Pillar(Material material, MapColor color, SoundType sound, float hardness, float resistance) {
            super(material, color);
            setHardness(hardness);
            setResistance(resistance * 5.0F / 3.0F);
            setSoundType(sound);
        }
    }
}

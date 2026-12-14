package com.canoestudio.retrofuturenetherupdate.soul;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.common.Owners;
import com.canoestudio.retrofuturenetherupdate.common.shape.Shapes;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.IPlantable;

public class SoulSoil extends Shapes.Plain {

    private static final ResourceLocation WITHER_ROSE = new ResourceLocation(Owners.VILLAGE_AND_PILLAGE, "wither_rose");

    public SoulSoil(SoundType sound) {
        super(Material.GROUND, MapColor.BROWN, 0.5F, 0.5F, sound);
    }

    @Override
    public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction, IPlantable plantable) {
        if (direction == EnumFacing.UP && plantable instanceof Block && WITHER_ROSE.equals(((Block) plantable).getRegistryName())
                && ModConfig.changes.enabled && ModConfig.changes.witherRoseSoulSoil) {
            return true;
        }
        return super.canSustainPlant(state, world, pos, direction, plantable);
    }
}

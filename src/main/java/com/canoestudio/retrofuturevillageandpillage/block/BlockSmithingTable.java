package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;

import com.canoestudio.retrofuturevillageandpillage.GuiHandler;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockSmithingTable extends BlockWorkstation {

    public BlockSmithingTable(Material material, SoundType sound, float hardness) {
        super(material, sound, hardness);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!SmithingUpgrades.isActive()) {
            return false;
        }
        if (!world.isRemote) {
            player.openGui(RetroFutureVillageAndPillage.instance, GuiHandler.SMITHING, world,
                    pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }
}

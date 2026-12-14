package com.canoestudio.retrofuturenetherupdate.owned;

import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.GuiHandler;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class BlockSmithingTable extends Block {

    BlockSmithingTable() {
        super(Material.WOOD);
        setHardness(2.5F);
        setResistance(2.5F * 5.0F);
        setSoundType(SoundType.WOOD);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
                                    EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!SmithingUpgrades.isActive()) {
            return false;
        }
        if (!world.isRemote) {
            player.openGui(RetroFutureNetherUpdate.instance, GuiHandler.SMITHING, world, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }
}

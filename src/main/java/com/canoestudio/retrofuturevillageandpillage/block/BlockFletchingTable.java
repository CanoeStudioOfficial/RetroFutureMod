package com.canoestudio.retrofuturevillageandpillage.block;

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

public class BlockFletchingTable extends BlockWorkstation {

    public BlockFletchingTable(Material material, SoundType sound, float hardness) {
        super(material, sound, hardness);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        // The server decides: the tab settings are the server's, and a client's own copy may differ. With both tabs
        // off the table does nothing, as vanilla's, and the server goes on to use the held item.
        if (world.isRemote) {
            return true;
        }
        if (!com.canoestudio.retrofuturevillageandpillage.ModConfig.workstations.fletchingSawTab
                && !com.canoestudio.retrofuturevillageandpillage.ModConfig.workstations.fletchingArrowTab) {
            return false;
        }
        player.openGui(RetroFutureVillageAndPillage.instance, GuiHandler.FLETCHING, world,
                pos.getX(), pos.getY(), pos.getZ());
        return true;
    }
}

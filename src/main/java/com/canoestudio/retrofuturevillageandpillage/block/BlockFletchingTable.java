package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturecore.RetroFutureCore;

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

/**
 * A fletching table: the same saw as the stonecutter, working wood instead of rock.
 *
 * <h2>Why it does anything at all</h2>
 * 1.14 ships the fletching table as furniture. It gives a villager a job and has no use of its own -
 * right through to the versions after it, opening one does nothing. That leaves the one workstation
 * in the set that a player has no reason ever to touch.
 *
 * <p>So this one has two tabs, both this mod's own idea. The Saw tab is the stonecutter's machine with a
 * different question asked of each block - is this wood rather than is this rock - which means a log
 * becomes planks and planks become stairs, slabs and the rest in a single click; see {@link CutterKind}.
 * The Arrows tab makes arrows from a tip, a shaft and a feather; see {@link FletchingArrowRecipes} and
 * {@link ContainerFletchingTable}. Each tab can be turned off, and with both off the table does nothing.
 *
 * <p>Holds nothing between uses, so no tile entity - what is in it when the screen closes goes back
 * to the player, as with the grindstone, cartography table and stonecutter.
 */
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
        player.openGui(RetroFutureCore.instance, GuiHandler.FLETCHING, world,
                pos.getX(), pos.getY(), pos.getZ());
        return true;
    }
}

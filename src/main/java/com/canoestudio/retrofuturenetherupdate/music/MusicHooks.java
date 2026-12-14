package com.canoestudio.retrofuturenetherupdate.music;

import com.canoestudio.retrofuturenetherupdate.ModConfig;

import net.minecraft.block.BlockJukebox;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class MusicHooks {

    private MusicHooks() {
    }

    public static boolean active() {
        return ModConfig.music.enabled;
    }

    public static int jukeboxSignal(World world, BlockPos pos) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof BlockJukebox.TileEntityJukebox) {
            ItemStack record = ((BlockJukebox.TileEntityJukebox) tile).getRecord();
            if (record.getItem() instanceof ItemMusicDisc) {
                return ((ItemMusicDisc) record.getItem()).comparatorSignal();
            }
        }
        return -1;
    }
}

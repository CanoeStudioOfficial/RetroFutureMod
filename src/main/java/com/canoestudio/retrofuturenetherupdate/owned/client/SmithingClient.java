package com.canoestudio.retrofuturenetherupdate.owned.client;

import com.canoestudio.retrofuturenetherupdate.owned.ContainerSmithingTable;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class SmithingClient {

    private SmithingClient() {
    }

    public static Object screen(EntityPlayer player, World world, BlockPos pos) {
        return new GuiSmithingTable(player.inventory, new ContainerSmithingTable(player.inventory, world, pos));
    }
}

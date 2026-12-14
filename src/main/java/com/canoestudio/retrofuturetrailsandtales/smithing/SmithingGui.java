package com.canoestudio.retrofuturetrailsandtales.smithing;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

import javax.annotation.Nullable;

public final class SmithingGui implements IGuiHandler {

    public static final int SMITHING = 0;

    @Nullable
    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return id == SMITHING ? new ContainerSmithing(player.inventory, world, new BlockPos(x, y, z)) : null;
    }

    @Nullable
    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return id == SMITHING ? com.canoestudio.retrofuturetrailsandtales.smithing.client.SmithingClient.screen(
                new ContainerSmithing(player.inventory, world, new BlockPos(x, y, z))) : null;
    }
}

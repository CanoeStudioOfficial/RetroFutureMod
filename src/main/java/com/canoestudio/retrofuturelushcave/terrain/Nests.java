package com.canoestudio.retrofuturelushcave.terrain;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Random;

final class Nests {

    private Nests() {
    }

    @javax.annotation.Nullable
    static TileEntity create(World world, BlockPos pos, IBlockState state) {
        ResourceLocation block = state.getBlock().getRegistryName();
        if (block == null) {
            return null;
        }
        TileEntity te = state.getBlock().createTileEntity(world, state);
        if (te == null) {
            return null;
        }
        Random random = new Random(world.getSeed() ^ pos.toLong() * 0x9E3779B97F4A7C15L);
        String bee = new ResourceLocation(block.getNamespace(), "bee").toString();
        NBTTagList bees = new NBTTagList();
        int n = 2 + random.nextInt(2);
        for (int i = 0; i < n; i++) {
            NBTTagCompound data = new NBTTagCompound();
            data.setString("id", bee);
            NBTTagCompound entry = new NBTTagCompound();
            entry.setTag("EntityData", data);
            entry.setInteger("TicksInHive", random.nextInt(599));
            entry.setInteger("MinOccupationTicks", 600);
            bees.appendTag(entry);
        }
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("x", pos.getX());
        tag.setInteger("y", pos.getY());
        tag.setInteger("z", pos.getZ());
        tag.setTag("Bees", bees);
        te.readFromNBT(tag);
        return te;
    }
}

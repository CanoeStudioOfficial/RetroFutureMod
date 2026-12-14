package com.canoestudio.retrofuturecore.compat.client;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;

public final class ItemMyHoldHooks {

    private ItemMyHoldHooks() {
    }

    static boolean ours(Class<?> c) {
        return c.getName().startsWith("com.canoestudio.")
                || c.getName().startsWith("com.canoestudio.retrofuturecore.");
    }

    public static boolean heldStateWrong(ItemBlock item, ItemStack stack) {
        return item != null && stack != null && stack.getMetadata() != 0 && item.getHasSubtypes()
                && ours(item.getBlock().getClass());
    }

    public static IBlockState heldState(ItemBlock item, ItemStack stack) {
        try {
            Block block = item.getBlock();
            // The player only gives stairs a facing to place with, and every facing is put back to the default below.
            IBlockState placed = block.getStateForPlacement(null, BlockPos.ORIGIN, EnumFacing.UP, 0.5F, 0.0F, 0.5F,
                    item.getMetadata(stack.getMetadata()), Minecraft.getMinecraft().player, EnumHand.MAIN_HAND);
            IBlockState base = block.getDefaultState();
            for (IProperty<?> p : placed.getPropertyKeys()) {
                if (p instanceof PropertyDirection && base.getPropertyKeys().contains(p)) {
                    placed = placed.withProperty((PropertyDirection) p, base.getValue((PropertyDirection) p));
                }
            }
            return placed;
        } catch (Throwable t) {
            return item.getBlock().getDefaultState();
        }
    }
}

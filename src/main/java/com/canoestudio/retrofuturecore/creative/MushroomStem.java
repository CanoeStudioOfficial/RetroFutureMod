package com.canoestudio.retrofuturecore.creative;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.BlockHugeMushroom;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class MushroomStem {

    public static final int META = BlockHugeMushroom.EnumType.ALL_STEM.getMetadata();

    private MushroomStem() {
    }

    public static boolean isStem(ItemStack stack) {
        if (stack.isEmpty() || stack.getMetadata() != META) {
            return false;
        }
        Item item = stack.getItem();
        return item == Item.getItemFromBlock(Blocks.BROWN_MUSHROOM_BLOCK) || item == Item.getItemFromBlock(Blocks.RED_MUSHROOM_BLOCK);
    }

    @SubscribeEvent
    public static void placed(BlockEvent.PlaceEvent event) {
        IBlockState state = event.getPlacedBlock();
        if (!(state.getBlock() instanceof BlockHugeMushroom)) {
            return;
        }
        EntityPlayer player = event.getPlayer();
        if (player == null || !isStem(player.getHeldItem(event.getHand()))) {
            return;
        }
        event.getWorld().setBlockState(event.getPos(), state.withProperty(BlockHugeMushroom.VARIANT, BlockHugeMushroom.EnumType.ALL_STEM), 3);
    }
}

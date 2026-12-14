package com.canoestudio.retrofutureupdateaquatic.blocks;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCauldron;
import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockShulkerBox;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class BlocksEvents {

    public static final int WOOD_BURN_TIME = 300;

    private BlocksEvents() {
    }

    @SubscribeEvent
    public static void washShulkerBox(PlayerInteractEvent.RightClickBlock event) {
        BlockUndyedShulkerBox undyed = BlocksContent.shulkerBox();
        if (undyed == null || event.getUseBlock() == Event.Result.DENY) {
            return;
        }
        World world = event.getWorld();
        IBlockState state = world.getBlockState(event.getPos());
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        if (state.getBlock() != Blocks.CAULDRON || player.isSneaking() || !(held.getItem() instanceof ItemBlock)) {
            return;
        }
        Block box = ((ItemBlock) held.getItem()).getBlock();
        int level = state.getValue(BlockCauldron.LEVEL);
        if (!(box instanceof BlockShulkerBox) || box == undyed || level <= 0) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (world.isRemote) {
            return;
        }
        ItemStack washed = new ItemStack(undyed);
        if (held.hasTagCompound()) {
            washed.setTagCompound(held.getTagCompound().copy());
        }
        player.setHeldItem(event.getHand(), washed);
        Blocks.CAULDRON.setWaterLevel(world, event.getPos(), state, level - 1);
    }

    @SubscribeEvent
    public static void harvestDrops(BlockEvent.HarvestDropsEvent event) {
        if (!BlocksContent.enabled()) {
            return;
        }
        IBlockState state = event.getState();
        Block block = state.getBlock();
        if ((block != Blocks.LOG && block != Blocks.LOG2) || state.getValue(BlockLog.LOG_AXIS) != BlockLog.EnumAxis.NONE) {
            return;
        }
        BlockPlanks.EnumType type = block == Blocks.LOG ? state.getValue(BlockOldLog.VARIANT) : state.getValue(BlockNewLog.VARIANT);
        ItemWood wood = BlocksContent.wood(type);
        if (wood == null) {
            return;
        }
        Item log = Item.getItemFromBlock(block);
        List<ItemStack> drops = event.getDrops();
        for (int i = 0; i < drops.size(); i++) {
            ItemStack drop = drops.get(i);
            if (drop.getItem() == log) {
                drops.set(i, new ItemStack(wood, drop.getCount()));
            }
        }
    }

    @SubscribeEvent
    public static void fuel(FurnaceFuelBurnTimeEvent event) {
        if (event.getItemStack().getItem() instanceof ItemWood) {
            event.setBurnTime(WOOD_BURN_TIME);
        }
    }
}

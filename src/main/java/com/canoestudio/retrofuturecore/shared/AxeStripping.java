package com.canoestudio.retrofuturecore.shared;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.BlockLog;
import net.minecraft.block.BlockNewLog;
import net.minecraft.block.BlockOldLog;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemAxe;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class AxeStripping {

    private AxeStripping() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!SharedBlocks.strippingAllowed()
                || event.getUseItem() == Event.Result.DENY) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        if (!isAxe(held) || player.isSpectator()) {
            return;
        }
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        if (!player.canPlayerEdit(pos, event.getFace(), held)) {
            return;
        }
        IBlockState stripped = stripped(world.getBlockState(pos));
        if (stripped == null) {
            return;
        }

        // As 1.14: the server plays it to everyone but this player, whose client plays its own copy.
        world.playSound(player, pos, SharedBlocks.axeStrip, SoundCategory.BLOCKS, 1.0F, 1.0F);
        if (!world.isRemote) {
            world.setBlockState(pos, stripped, 11);
            held.damageItem(1, player);
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    public static boolean isAxe(ItemStack stack) {
        return !stack.isEmpty()
                && (stack.getItem() instanceof ItemAxe || stack.getItem().getToolClasses(stack).contains("axe"));
    }

    @Nullable
    public static IBlockState stripped(IBlockState state) {
        BlockPlanks.EnumType type;
        if (state.getBlock() == Blocks.LOG) {
            type = state.getValue(BlockOldLog.VARIANT);
        } else if (state.getBlock() == Blocks.LOG2) {
            type = state.getValue(BlockNewLog.VARIANT);
        } else {
            return null;
        }
        Wood wood = Wood.of(type);
        if (wood == null) {
            return null;
        }
        BlockLog.EnumAxis axis = state.getValue(BlockLog.LOG_AXIS);
        if (axis == BlockLog.EnumAxis.NONE) {
            BlockStrippedLog bark = SharedBlocks.strippedWood(wood);
            return bark == null ? null : bark.getDefaultState().withProperty(BlockLog.LOG_AXIS, BlockLog.EnumAxis.Y);
        }
        BlockStrippedLog log = SharedBlocks.strippedLog(wood);
        return log == null ? null : log.getDefaultState().withProperty(BlockLog.LOG_AXIS, axis);
    }
}

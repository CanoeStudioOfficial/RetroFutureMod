package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.BlockCauldron;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class DyeInteractions {

    private DyeInteractions() {
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!FloraContent.enabled() || !(event.getTarget() instanceof EntityWolf)) {
            return;
        }

        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof ItemModernDye)) {
            return;
        }

        EntityWolf wolf = (EntityWolf) event.getTarget();
        EntityPlayer player = event.getEntityPlayer();
        EnumDyeColor color = ((ItemModernDye) held.getItem()).getColor();
        // By id rather than isOwner, which looks the owner up in the world and fails for one not in it.
        if (!wolf.isTamed() || !player.getUniqueID().equals(wolf.getOwnerId()) || wolf.getCollarColor() == color) {
            return;
        }

        if (!wolf.world.isRemote) {
            wolf.setCollarColor(color);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!FloraContent.enabled() || !(held.getItem() instanceof ItemLeatherHorseArmor)
                || !ItemLeatherHorseArmor.hasColor(held)) {
            return;
        }

        World world = event.getWorld();
        IBlockState state = world.getBlockState(event.getPos());
        if (state.getBlock() != Blocks.CAULDRON || state.getValue(BlockCauldron.LEVEL) <= 0) {
            return;
        }

        if (!world.isRemote) {
            ItemLeatherHorseArmor.removeColor(held);
            Blocks.CAULDRON.setWaterLevel(world, event.getPos(), state, state.getValue(BlockCauldron.LEVEL) - 1);
            event.getEntityPlayer().addStat(net.minecraft.stats.StatList.ARMOR_CLEANED);
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }
}

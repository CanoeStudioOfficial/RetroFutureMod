package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.canoestudio.retrofuturevillageandpillage.GuiHandler;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.Block;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * Future MC's fletching table has no screen, as vanilla's. With both mods installed, right-clicking it opens this
 * mod's fletching table (both tabs), so the table works whichever of the two a pack keeps.
 */
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class FutureMcFletchingTable {

    private static final ResourceLocation THEIRS = new ResourceLocation(FutureMc.MOD_ID, "fletching_table");

    private FutureMcFletchingTable() {
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!FutureMc.isLoaded()) {
            return;
        }
        // The server decides, by its own tab settings; the client only stops Future MC's block doing anything else.
        if (!event.getWorld().isRemote
                && !ModConfig.workstations.fletchingSawTab && !ModConfig.workstations.fletchingArrowTab) {
            return;
        }
        BlockPos pos = event.getPos();
        Block block = event.getWorld().getBlockState(pos).getBlock();
        if (!THEIRS.equals(block.getRegistryName()) || block != ForgeRegistries.BLOCKS.getValue(THEIRS)) {
            return;
        }
        // Sneaking with an item in hand places it against the table, as for any block with a screen.
        if (event.getEntityPlayer().isSneaking() && !event.getItemStack().isEmpty()) {
            return;
        }
        if (!event.getWorld().isRemote) {
            event.getEntityPlayer().openGui(RetroFutureCore.instance, GuiHandler.FLETCHING, event.getWorld(),
                    pos.getX(), pos.getY(), pos.getZ());
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }
}

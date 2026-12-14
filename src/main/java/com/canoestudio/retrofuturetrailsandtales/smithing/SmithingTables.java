package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturecore.smithing.SmithingTemplates;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class SmithingTables {

    private static final ResourceLocation VP_TABLE = new ResourceLocation(Owners.VILLAGE_AND_PILLAGE, "smithing_table");
    private static final ResourceLocation NU_TABLE = new ResourceLocation(Owners.NETHER_UPDATE, "smithing_table");

    private SmithingTables() {
    }

    static void preInit() {
        if (Loader.isModLoaded(Owners.VILLAGE_AND_PILLAGE) || Loader.isModLoaded(Owners.NETHER_UPDATE)) {
            MinecraftForge.EVENT_BUS.register(new SmithingTables());
        }
    }

    public static boolean isTable(Block block) {
        ResourceLocation id = block.getRegistryName();
        if (id == null) {
            return false;
        }
        if (block instanceof BlockSmithingTable) {
            return true;
        }
        return VP_TABLE.equals(id) && !SmithingTemplates.tables().contains(Owners.VILLAGE_AND_PILLAGE)
                || NU_TABLE.equals(id) && !SmithingTemplates.tables().contains(Owners.NETHER_UPDATE);
    }

    static void open(EntityPlayer player, BlockPos pos) {
        player.openGui(RetroFutureTrailsAndTales.instance, SmithingGui.SMITHING, player.world, pos.getX(), pos.getY(), pos.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void rightClick(PlayerInteractEvent.RightClickBlock event) {
        Block block = event.getWorld().getBlockState(event.getPos()).getBlock();
        if (block instanceof BlockSmithingTable || !isTable(block)) {
            return;
        }
        EntityPlayer player = event.getEntityPlayer();
        if (player.isSneaking() && (!player.getHeldItemMainhand().isEmpty() || !player.getHeldItemOffhand().isEmpty())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
        if (!event.getWorld().isRemote) {
            open(player, event.getPos());
        }
    }
}

package com.canoestudio.retrofuturecore.boat.client;

import com.canoestudio.retrofuturecore.boat.BoatNetwork;
import com.canoestudio.retrofuturecore.boat.EntityWoodChestBoat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ChestBoatKey {

    private ChestBoatKey() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ChestBoatKey());
    }

    public static boolean opensVehicle(Minecraft mc) {
        return mc.player != null && mc.currentScreen == null && mc.player.getRidingEntity() instanceof EntityWoodChestBoat;
    }

    @SubscribeEvent
    public void onGuiOpen(GuiOpenEvent event) {
        if (!(event.getGui() instanceof GuiInventory || event.getGui() instanceof GuiContainerCreative)) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (!opensVehicle(mc) || !mc.gameSettings.keyBindInventory.isKeyDown()) {
            return;
        }
        event.setCanceled(true);
        BoatNetwork.openVehicleInventory();
    }
}

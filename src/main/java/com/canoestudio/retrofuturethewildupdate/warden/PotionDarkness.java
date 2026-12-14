package com.canoestudio.retrofuturethewildupdate.warden;

import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;

import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PotionDarkness extends Potion {

    public static final int COLOR = 2696993;
    private static final ResourceLocation ICON = new ResourceLocation(RetroFutureWildUpdate.MOD_ID, "textures/mob_effect/darkness.png");

    PotionDarkness() {
        super(true, COLOR);
        setPotionName("effect." + RetroFutureWildUpdate.MOD_ID + ".darkness");
        setRegistryName(WardenContent.DARKNESS_ID);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, Gui gui, int x, int y, float z) {
        com.canoestudio.retrofuturethewildupdate.warden.client.DarknessClient.drawIcon(ICON, x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, Gui gui, int x, int y, float z, float alpha) {
        com.canoestudio.retrofuturethewildupdate.warden.client.DarknessClient.drawIcon(ICON, x + 3, y + 3, alpha);
    }
}

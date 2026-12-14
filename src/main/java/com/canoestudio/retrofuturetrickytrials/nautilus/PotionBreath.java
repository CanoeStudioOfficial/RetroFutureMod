package com.canoestudio.retrofuturetrickytrials.nautilus;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PotionBreath extends Potion {

    public static final int COLOR = 0x00FFEE;

    public PotionBreath() {
        super(false, COLOR);
        this.setPotionName("effect." + RetroFutureTrickyTrials.MOD_ID + ".breath_of_the_nautilus");
        this.setBeneficial();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, Gui gui, int x, int y, float z) {
        com.canoestudio.retrofuturetrickytrials.nautilus.client.NautilusClient.drawIcon(x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, Gui gui, int x, int y, float z, float alpha) {
        com.canoestudio.retrofuturetrickytrials.nautilus.client.NautilusClient.drawIcon(x + 3, y + 3, alpha);
    }
}

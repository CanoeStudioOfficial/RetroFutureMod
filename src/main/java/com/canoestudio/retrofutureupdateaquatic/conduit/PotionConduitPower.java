package com.canoestudio.retrofutureupdateaquatic.conduit;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PotionConduitPower extends Potion {

    public PotionConduitPower() {
        super(false, 0x1DC2D1);
        this.setPotionName("effect." + RetroFutureUpdateAquatic.MOD_ID + ".conduit_power");
        this.setBeneficial();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, net.minecraft.client.gui.Gui gui, int x, int y, float z) {
        com.canoestudio.retrofutureupdateaquatic.conduit.client.ConduitClient.drawEffectIcon(x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, net.minecraft.client.gui.Gui gui, int x, int y, float z, float alpha) {
        com.canoestudio.retrofutureupdateaquatic.conduit.client.ConduitClient.drawEffectIcon(x + 3, y + 3, alpha);
    }
}

package com.canoestudio.retrofutureupdateaquatic.dolphin;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.client.Minecraft;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class PotionDolphinsGrace extends Potion {

    public static final int COLOR = 8954814;

    PotionDolphinsGrace() {
        super(false, COLOR);
        // effect.<modid>.<name>: the family's language tool matches it to effect.minecraft.dolphins_grace.
        this.setPotionName("effect." + RetroFutureUpdateAquatic.MOD_ID + ".dolphins_grace");
        this.setBeneficial();
    }

    @Override
    public boolean hasStatusIcon() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(int x, int y, PotionEffect effect, Minecraft mc) {
        com.canoestudio.retrofutureupdateaquatic.dolphin.client.DolphinClient.drawEffectIcon(x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(int x, int y, PotionEffect effect, Minecraft mc, float alpha) {
        com.canoestudio.retrofutureupdateaquatic.dolphin.client.DolphinClient.drawEffectIcon(x + 3, y + 3, alpha);
    }
}

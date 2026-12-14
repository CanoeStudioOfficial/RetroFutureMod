package com.canoestudio.retrofuturetrickytrials.effects;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.client.gui.Gui;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class EffectPotion extends Potion {

    private final String name;

    EffectPotion(String name, int color) {
        super(true, color);
        this.name = name;
        setPotionName("effect." + RetroFutureTrickyTrials.MOD_ID + "." + name);
    }

    public String shortName() {
        return this.name;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, Gui gui, int x, int y, float z) {
        com.canoestudio.retrofuturetrickytrials.effects.client.EffectsClient.drawIcon(this.name, x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, Gui gui, int x, int y, float z, float alpha) {
        com.canoestudio.retrofuturetrickytrials.effects.client.EffectsClient.drawIcon(this.name, x + 3, y + 3, alpha);
    }
}

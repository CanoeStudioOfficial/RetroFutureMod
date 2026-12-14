package com.canoestudio.retrofuturegamedrops.frostbite;

import com.canoestudio.retrofuturecore.freeze.FreezeTicks;

import net.minecraft.client.gui.Gui;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class PotionFreezing extends Potion {

    public static final int COLOR = 0x9EEEEE;
    public static final float DAMAGE_VALUE = 1.5F;

    public PotionFreezing() {
        super(true, COLOR);
        setPotionName("effect.retrofuturegamedrops.freezing");
    }

    @Override
    public boolean isReady(int duration, int amplifier) {
        return true;
    }

    @Override
    public void performEffect(EntityLivingBase entity, int amplifier) {
        if (!entity.world.isRemote) {
            FreezeTicks.freezeFor(entity, 1);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderInventoryEffect(PotionEffect effect, Gui gui, int x, int y, float z) {
        com.canoestudio.retrofuturegamedrops.frostbite.client.FrostbiteClient.drawIcon(x + 6, y + 7, 1.0F);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void renderHUDEffect(PotionEffect effect, Gui gui, int x, int y, float z, float alpha) {
        com.canoestudio.retrofuturegamedrops.frostbite.client.FrostbiteClient.drawIcon(x + 3, y + 3, alpha);
    }
}

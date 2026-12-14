package com.canoestudio.retrofuturethewildupdate.warden.client;

import com.canoestudio.retrofuturethewildupdate.warden.DarknessFactor;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;

public final class DarknessShaders {

    private DarknessShaders() {
    }

    public static float factor(float partialTicks) {
        return DarknessClient.factor(partialTicks) * DarknessClient.scale();
    }

    public static float lightFactor(float partialTicks) {
        EntityPlayer player = Minecraft.getMinecraft().player;
        if (player == null) {
            return 0.0F;
        }
        return DarknessFactor.pulse(player.ticksExisted, partialTicks, factor(partialTicks)) * DarknessClient.scale();
    }
}

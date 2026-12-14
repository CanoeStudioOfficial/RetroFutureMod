package com.canoestudio.retrofuturecore.pose.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.entity.player.EntityPlayer;

public interface PlayerModelHook {

    void apply(ModelBiped model, EntityPlayer player);
}

package com.canoestudio.retrofuturevillageandpillage.flora.client;

import com.canoestudio.retrofuturevillageandpillage.flora.PacketMooshroomType;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class MooshroomClient {

    private MooshroomClient() {
    }

    public static void accept(PacketMooshroomType message) {
        FloraClient.acceptMooshroom(message.getEntityId(), message.isBrown());
    }
}

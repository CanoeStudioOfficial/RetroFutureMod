package com.canoestudio.retrofuturelushcave.common;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

public final class Advancements {

    private Advancements() {
    }

    public static void grant(EntityPlayer player, String path) {
        if (!(player instanceof EntityPlayerMP) || player instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        EntityPlayerMP p = (EntityPlayerMP) player;
        MinecraftServer server = p.getServer();
        if (server == null) {
            return;
        }
        Advancement adv = server.getAdvancementManager().getAdvancement(Content.id(path));
        if (adv != null) {
            p.getAdvancements().grantCriterion(adv, "code");
        }
    }

    public static boolean has(EntityPlayerMP p, String path) {
        Advancement adv = p.getServer().getAdvancementManager().getAdvancement(Content.id(path));
        return adv != null && p.getAdvancements().getProgress(adv).isDone();
    }
}

package com.canoestudio.retrofuturebuzzybees.common;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.entity.player.EntityPlayerMP;

public final class Advancements {

    private Advancements() {
    }

    public static boolean grant(EntityPlayerMP player, String path) {
        Advancement advancement = player.server.getAdvancementManager().getAdvancement(Content.id(path));
        if (advancement == null) {
            return false;
        }
        AdvancementProgress progress = player.getAdvancements().getProgress(advancement);
        if (progress.isDone()) {
            return false;
        }
        // Copied first: granting changes the progress the iterable reads from.
        java.util.List<String> remaining = new java.util.ArrayList<String>();
        for (String criterion : progress.getRemaningCriteria()) {
            remaining.add(criterion);
        }
        for (String criterion : remaining) {
            player.getAdvancements().grantCriterion(advancement, criterion);
        }
        return true;
    }

    public static boolean has(EntityPlayerMP player, String path) {
        Advancement advancement = player.server.getAdvancementManager().getAdvancement(Content.id(path));
        return advancement != null && player.getAdvancements().getProgress(advancement).isDone();
    }
}

package com.canoestudio.retrofuturetrailsandtales.smithing;

import com.canoestudio.retrofuturetrailsandtales.common.Content;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;

import javax.annotation.Nullable;

final class SmithingAdvancements {

    private SmithingAdvancements() {
    }

    static void trimmed(EntityPlayerMP player, @Nullable Templates template) {
        grant(player, "adventure/trim_with_any_armor_pattern", "trimmed");
        if (template != null && Boolean.TRUE.equals(template.exclusive)) {
            grant(player, "adventure/trim_with_all_exclusive_armor_patterns", template.itemName());
        }
    }

    private static void grant(EntityPlayerMP player, String path, String criterion) {
        Advancement a = player.server.getAdvancementManager().getAdvancement(Content.id(path));
        if (a != null) {
            player.getAdvancements().grantCriterion(a, criterion);
        }
    }
}

package com.canoestudio.retrofuturevillageandpillage.cat;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ResourceLocation;

public final class CatAdvancements {

    public static final ResourceLocation COMPLETE_CATALOGUE = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "husbandry/complete_catalogue");

    private CatAdvancements() {
    }

    static void tamed(EntityPlayerMP player, EntityCat cat) {
        Advancement advancement = player.getServer().getAdvancementManager().getAdvancement(COMPLETE_CATALOGUE);
        if (advancement != null) {
            player.getAdvancements().grantCriterion(advancement, cat.getTypeName());
        }
    }
}

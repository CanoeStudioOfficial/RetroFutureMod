package com.canoestudio.retrofutureupdateaquatic.trident;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.advancements.Advancement;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class Channeling {

    public static final String VERY_VERY_FRIGHTENING = "adventure/very_very_frightening";
    public static final String CRITERION = "struck_villager";

    private static final Map<EntityLightningBolt, EntityPlayerMP> CASTERS =
            Collections.synchronizedMap(new WeakHashMap<EntityLightningBolt, EntityPlayerMP>());

    private Channeling() {
    }

    static void remember(EntityLightningBolt bolt, @Nullable EntityPlayerMP caster) {
        if (caster != null) {
            CASTERS.put(bolt, caster);
        }
    }

    @Nullable
    public static EntityPlayerMP caster(Entity bolt) {
        return bolt instanceof EntityLightningBolt ? CASTERS.get(bolt) : null;
    }

    @SubscribeEvent
    public static void onStruck(EntityStruckByLightningEvent event) {
        EntityPlayerMP caster = caster(event.getLightning());
        if (caster != null && event.getEntity() instanceof EntityVillager) {
            grant(caster, VERY_VERY_FRIGHTENING, CRITERION);
        }
    }

    public static void grant(EntityPlayerMP player, String advancement, String criterion) {
        if (player.getServer() == null) {
            return;
        }
        Advancement adv = player.getServer().getAdvancementManager().getAdvancement(Content.id(advancement));
        if (adv != null) {
            player.getAdvancements().grantCriterion(adv, criterion);
        }
    }
}

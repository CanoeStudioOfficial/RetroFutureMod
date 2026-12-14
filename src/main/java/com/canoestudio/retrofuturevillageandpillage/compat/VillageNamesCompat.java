package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.job.Employment;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeTables;

import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.WeakHashMap;

public final class VillageNamesCompat {

    public static final String MOD_ID = "villagenames";

    private final Map<EntityVillager, int[]> before = new WeakHashMap<EntityVillager, int[]>();

    public static void register() {
        if (Loader.isModLoaded(MOD_ID)) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new VillageNamesCompat());
            RetroFutureVillageAndPillage.LOGGER.info("Village Names found: jobless villagers keep 1.14's empty trade list.");
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void beforeOthers(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }
        EntityVillager villager = (EntityVillager) event.getEntity();
        if (!jobless(villager)) {
            return;
        }
        MerchantRecipeList list = VillagerAccess.getBuyingList(villager);
        if (list == null || list.isEmpty()) {
            this.before.put(villager, new int[]{VillagerAccess.getCareerId(villager), VillagerAccess.getCareerLevel(villager)});
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void afterOthers(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityVillager)) {
            return;
        }
        EntityVillager villager = (EntityVillager) event.getEntity();
        int[] was = this.before.remove(villager);
        if (was == null) {
            return;
        }
        MerchantRecipeList list = VillagerAccess.getBuyingList(villager);
        boolean filled = list != null && !list.isEmpty();
        if (filled || VillagerAccess.getCareerId(villager) != was[0]) {
            VillagerAccess.setBuyingList(villager, new MerchantRecipeList());
            VillagerAccess.setCareerId(villager, was[0]);
            VillagerAccess.setCareerLevel(villager, was[1]);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void beforeUpdate(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof EntityVillager && !event.getEntityLiving().world.isRemote) {
            markTradesModern((EntityVillager) event.getEntityLiving());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public void beforeInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof EntityVillager && !event.getWorld().isRemote) {
            markTradesModern((EntityVillager) event.getTarget());
        }
    }

    private Capability<?> skin;
    private Method getLevel;
    private Method setLevel;
    private boolean resolved;

    private void markTradesModern(EntityVillager villager) {
        if (!this.resolved) {
            this.resolved = true;
            try {
                this.skin = (Capability<?>) Class.forName("astrotibs.villagenames.capabilities.ModularSkinProvider").getField("MODULAR_SKIN").get(null);
                Class<?> type = Class.forName("astrotibs.villagenames.capabilities.IModularSkin");
                this.getLevel = type.getMethod("getProfessionLevel");
                this.setLevel = type.getMethod("setProfessionLevel", int.class);
            } catch (ReflectiveOperationException | ClassCastException e) {
                RetroFutureVillageAndPillage.LOGGER.warn("Village Names' villager capability not found; it may rewrite trade lists: {}", e.toString());
                this.skin = null;
            }
        }
        if (this.skin == null) {
            return;
        }
        Object data = villager.getCapability(this.skin, null);
        if (data == null) {
            return;
        }
        int careerLevel = VillagerAccess.getCareerLevel(villager);
        try {
            if ((Integer) this.getLevel.invoke(data) < careerLevel) {
                this.setLevel.invoke(data, careerLevel);
            }
        } catch (ReflectiveOperationException e) {
            RetroFutureVillageAndPillage.LOGGER.warn("Could not update Village Names' villager level: {}", e.toString());
            this.skin = null;
        }
    }

    private static boolean jobless(EntityVillager villager) {
        return villager.isChild() || Employment.isUnemployed(villager) || Employment.isNitwit(villager)
                || TradeTables.careerKey(villager) == null;
    }
}

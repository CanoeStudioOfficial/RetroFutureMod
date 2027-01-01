package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturecore.util.ModIds;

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

/**
 * Keeps Village Names from giving this mod's villagers 1.12.2 jobs and trades.
 *
 * <h2>What it did</h2>
 * Every time a villager joins the world (spawning, and every chunk load after), Village Names checks
 * its trade list and, if the list is empty, runs vanilla's {@code populateBuyingList}. In 1.14 a villager
 * without a job has no trades, so this mod keeps those lists empty on purpose. Vanilla's method then
 * gave such a villager a random 1.12.2 career (when it had none) and that career's trades: a jobless
 * villager selling arrows, or a nitwit selling beef, and one that could look employed to everything
 * after it.
 *
 * <p>So for a villager this mod keeps out of work, its career, level and empty list are noted before any
 * other mod sees it join, and put back after every other mod has. Villagers with jobs are left alone:
 * their lists are not empty, so Village Names does not touch them, and their trades are this mod's.
 * Only active when Village Names is installed.
 *
 * <h2>Its "Modern Villager Trades"</h2>
 * Village Names also rewrites a vanilla villager's trade list into its own take on 1.14's, one career level at a
 * time: on every villager update (and every right-click), when the level stored in its own
 * {@code ModularSkin} capability is below the villager's career level, it raises that stored level by one and
 * matches, inserts and erases entries by position. Run over this mod's 1.14 lists it duplicated trades or erased
 * them all, and a villager with an empty list ignores a right-click: no trade window. This mod already gives
 * villagers 1.14's trades, so before Village Names looks, its stored level is raised to the career level, which
 * tells it the trades are already modern. Its names, skins and everything else keep working.
 */
public final class VillageNamesCompat {

    public static final String MOD_ID = "villagenames";

    /** A jobless villager as it was before the other mods saw it join: career id and career level. */
    private final Map<EntityVillager, int[]> before = java.util.Collections.synchronizedMap(new WeakHashMap<EntityVillager, int[]>());

    public static void register() {
        if (ModIds.loaded(MOD_ID)) {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new VillageNamesCompat());
            RetroFutureVillageAndPillage.LOGGER.info("Village Names found: jobless villagers keep 1.14's empty trade list.");
        }
    }

    /**
     * HIGH, not HIGHEST: this mod's own HIGHEST handlers run first, so a cured villager already has its
     * old trades back (Zombification) and is not mistaken for a jobless one. Village Names acts at NORMAL.
     */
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

    /** Before Village Names' own villager update (NORMAL), which is where it reworks trade lists. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void beforeUpdate(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof EntityVillager && !event.getEntityLiving().world.isRemote) {
            markTradesModern((EntityVillager) event.getEntityLiving());
        }
    }

    /** Its right-click handler runs the same rework. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void beforeInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getTarget() instanceof EntityVillager && !event.getWorld().isRemote) {
            markTradesModern((EntityVillager) event.getTarget());
        }
    }

    /** Village Names' ModularSkin capability and its level accessors; resolved on first use, null if not found. */
    private Capability<?> skin;
    private Method getLevel;
    private Method setLevel;
    private boolean resolved;

    /** Raises Village Names' stored profession level to the villager's career level, so it leaves the trades alone. */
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

    /** @return true for a villager this mod keeps without trades: out of work, a nitwit, or a child */
    private static boolean jobless(EntityVillager villager) {
        return villager.isChild() || Employment.isUnemployed(villager) || Employment.isNitwit(villager)
                || TradeTables.careerKey(villager) == null;
    }
}

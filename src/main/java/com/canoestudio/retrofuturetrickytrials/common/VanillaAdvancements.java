package com.canoestudio.retrofuturetrickytrials.common;

import com.canoestudio.retrofuturecore.advancement.AllEffects;
import com.canoestudio.retrofuturecore.advancement.MonsterHunter;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.mounts.ZombieHorses;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonObject;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.ICriterionInstance;
import net.minecraft.advancements.critereon.EffectsChangedTrigger;
import net.minecraft.advancements.critereon.MobEffectsPredicate;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.21's additions to vanilla advancements, for this mod's mobs and effects:
 * <ul>
 * <li><i>Monster Hunter</i> and <i>Monsters Hunted</i>: the bogged and the breeze (1.21), the creaking (1.21.4), and
 * 1.21.11's camel husk, parched, zombie nautilus and zombie horse (with this mod's zombie horses spawning), through RetroFutureCore
 * 1.5.0's {@code MonsterHunter}.</li>
 * <li><i>How Did We Get Here?</i>: Wind Charged, Weaving, Oozing, Infested, Trial Omen and Breath of the Nautilus,
 * through Core 1.5.0's {@code AllEffects} (Raid Omen is Village &amp; Pillage's, with the raids).</li>
 * <li><i>A Furious Cocktail</i> ({@code nether/all_potions}): the four potions' effects of 1.21. Core has no list for
 * it, so this is Buzzy Bees Backport's way ({@code AdvancementTweaks}): the loaded advancement's effects criterion is
 * replaced by reflection, checked every server tick against the manager's current object (a reload makes a new one),
 * and the players' progress is read again after a change. Effects another mod added the same way are kept.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class VanillaAdvancements {

    public static final ResourceLocation ALL_POTIONS = new ResourceLocation("nether/all_potions");
    /** The mobs, as {@code MonsterHunter} gets them. */
    static final String[] MOBS = {"bogged", "breeze", "creaking", "camel_husk", "parched", "zombie_nautilus"};
    /** How Did We Get Here?'s, by today's id (also ours). */
    static final String[] ALL_EFFECTS = {"wind_charged", "weaving", "oozing", "infested", "trial_omen", "breath_of_the_nautilus"};
    /** A Furious Cocktail's: the 1.21 potions. */
    static final String[] ALL_POTION_EFFECTS = {"wind_charged", "weaving", "oozing", "infested"};

    private static final Field CRITERIA = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
    private static final Field EFFECTS = ReflectionHelper.findField(EffectsChangedTrigger.Instance.class, "effects", "field_193196_a");
    private static final Field EFFECT_MAP = ReflectionHelper.findField(MobEffectsPredicate.class, "effects", "field_193474_b");

    private static Advancement done;
    private static boolean failed;

    private VanillaAdvancements() {
    }

    /** Pre-init: this mod's effects for Core's How Did We Get Here? (read when the advancements load). */
    public static void preInit() {
        for (final String name : ALL_EFFECTS) {
            AllEffects.register(name, () -> ForgeRegistries.POTIONS.getValue(VanillaIds.id(name)));
        }
    }

    /** Init: this mod's mobs, as registered, for Core's Monster Hunter and Monsters Hunted. */
    public static void init() {
        for (ResourceLocation mob : mobs()) {
            MonsterHunter.add(mob);
        }
    }

    /** The mobs 1.21-1.21.11 added to both monster advancements that this mod has, in this game. */
    public static List<ResourceLocation> mobs() {
        List<ResourceLocation> out = new ArrayList<ResourceLocation>();
        for (String name : MOBS) {
            ResourceLocation id = Content.id(name);
            if (ForgeRegistries.ENTITIES.containsKey(id)) {
                out.add(id);
            }
        }
        if (ZombieHorses.spawnOn()) {
            out.add(new ResourceLocation("zombie_horse"));
        }
        return out;
    }

    /** This mod's effects for A Furious Cocktail, in this game. */
    public static List<ResourceLocation> potionEffects() {
        List<ResourceLocation> out = new ArrayList<ResourceLocation>();
        for (String name : ALL_POTION_EFFECTS) {
            ResourceLocation id = VanillaIds.id(name);
            if (ForgeRegistries.POTIONS.containsKey(id)) {
                out.add(id);
            }
        }
        return out;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null && event.phase == TickEvent.Phase.START) {
            check(server);
        }
    }

    /** Changes A Furious Cocktail if it is a newly loaded one; public for the self-test. */
    public static void check(MinecraftServer server) {
        if (failed || server.worlds.length == 0 || server.worlds[0] == null) {
            return;
        }
        Advancement now = server.getAdvancementManager().getAdvancement(ALL_POTIONS);
        if (now == null || now == done) {
            return;
        }
        Map<String, Criterion> before = AdvancementListeners.criteria(now);
        boolean changed;
        try {
            changed = addEffects(now, potionEffects());
        } catch (RuntimeException | IllegalAccessException e) {
            failed = true;
            RetroFutureTrickyTrials.LOGGER.warn("Could not add 1.21's potions to A Furious Cocktail; it keeps 1.12.2's.", e);
            return;
        }
        done = now;
        if (changed) {
            AdvancementListeners.changed(server, now, before);
        }
    }

    /** The effects go into the advancement's {@code effects_changed} criterion: all of them at once, as 1.21's. */
    @SuppressWarnings("unchecked")
    private static boolean addEffects(Advancement advancement, List<ResourceLocation> effects) throws IllegalAccessException {
        Map<String, Criterion> criteria = (Map<String, Criterion>) CRITERIA.get(advancement);
        for (Map.Entry<String, Criterion> e : criteria.entrySet()) {
            ICriterionInstance instance = e.getValue().getCriterionInstance();
            if (!(instance instanceof EffectsChangedTrigger.Instance)) {
                continue;
            }
            MobEffectsPredicate predicate = (MobEffectsPredicate) EFFECTS.get(instance);
            Map<Potion, ?> have = (Map<Potion, ?>) EFFECT_MAP.get(predicate);
            JsonObject list = new JsonObject();
            boolean any = false;
            for (Potion p : have.keySet()) {
                list.add(p.getRegistryName().toString(), new JsonObject());
            }
            for (ResourceLocation id : effects) {
                Potion p = ForgeRegistries.POTIONS.getValue(id);
                if (p != null && !have.containsKey(p)) {
                    list.add(id.toString(), new JsonObject());
                    any = true;
                }
            }
            if (!any) {
                return false;
            }
            // Only the effect lists of 1.12.2's files are kept: each entry there is {} (any amplifier, any duration).
            JsonObject conditions = new JsonObject();
            conditions.add("effects", list);
            Map<String, Criterion> more = new LinkedHashMap<String, Criterion>(criteria);
            more.put(e.getKey(), new Criterion(CriteriaTriggers.EFFECTS_CHANGED.deserializeInstance(conditions, null)));
            CRITERIA.set(advancement, ImmutableMap.copyOf(more));
            return true;
        }
        return false;
    }

    /** For the self-test: the effect ids the advancement's effects criterion asks for. */
    @SuppressWarnings("unchecked")
    public static List<ResourceLocation> effectsOf(Advancement advancement) throws IllegalAccessException {
        List<ResourceLocation> out = new ArrayList<ResourceLocation>();
        for (Criterion c : ((Map<String, Criterion>) CRITERIA.get(advancement)).values()) {
            if (c.getCriterionInstance() instanceof EffectsChangedTrigger.Instance) {
                MobEffectsPredicate predicate = (MobEffectsPredicate) EFFECTS.get(c.getCriterionInstance());
                for (Potion p : ((Map<Potion, ?>) EFFECT_MAP.get(predicate)).keySet()) {
                    out.add(p.getRegistryName());
                }
            }
        }
        return out;
    }
}

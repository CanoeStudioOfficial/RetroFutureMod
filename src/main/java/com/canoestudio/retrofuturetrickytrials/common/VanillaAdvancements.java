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

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class VanillaAdvancements {

    public static final ResourceLocation ALL_POTIONS = new ResourceLocation("nether/all_potions");
    static final String[] MOBS = {"bogged", "breeze", "creaking", "camel_husk", "parched", "zombie_nautilus"};
    static final String[] ALL_EFFECTS = {"wind_charged", "weaving", "oozing", "infested", "trial_omen", "breath_of_the_nautilus"};
    static final String[] ALL_POTION_EFFECTS = {"wind_charged", "weaving", "oozing", "infested"};

    private static final Field CRITERIA = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
    private static final Field EFFECTS = ReflectionHelper.findField(EffectsChangedTrigger.Instance.class, "effects", "field_193196_a");
    private static final Field EFFECT_MAP = ReflectionHelper.findField(MobEffectsPredicate.class, "effects", "field_193474_b");

    private static Advancement done;
    private static boolean failed;

    private VanillaAdvancements() {
    }

    public static void preInit() {
        for (final String name : ALL_EFFECTS) {
            AllEffects.register(name, () -> ForgeRegistries.POTIONS.getValue(VanillaIds.id(name)));
        }
    }

    public static void init() {
        for (ResourceLocation mob : mobs()) {
            MonsterHunter.add(mob);
        }
    }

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

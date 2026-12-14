package com.canoestudio.retrofuturecore.advancement;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.EffectsChangedTrigger;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.MobEffectsPredicate;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class AllEffects {

    public static final ResourceLocation ID = new ResourceLocation("nether/all_effects");
    public static final String CRITERION = "all_effects";

    static final List<String> BASE = Collections.unmodifiableList(Arrays.asList(
            "speed", "slowness", "strength", "jump_boost", "regeneration", "fire_resistance", "water_breathing", "invisibility",
            "night_vision", "weakness", "poison", "wither", "haste", "mining_fatigue", "levitation", "glowing", "absorption",
            "hunger", "nausea", "resistance"));

    static final String[][] ADDED = {
            {"1.13", "slow_falling", "conduit_power", "dolphins_grace"},
            {"1.14", "blindness", "bad_omen", "hero_of_the_village"},
            {"1.19", "darkness"},
            {"1.21", "infested", "oozing", "raid_omen", "trial_omen", "weaving", "wind_charged"},
            {"1.21.11", "breath_of_the_nautilus"},
            {"26.4", "freezing"},
    };

    private static final Map<String, Supplier<Potion>> REGISTERED = new ConcurrentHashMap<String, Supplier<Potion>>();

    public static volatile List<String> lastRequired = Collections.emptyList();
    public static volatile int applied;
    @Nullable
    public static volatile MobEffectsPredicate lastPredicate;

    @Nullable
    private static Advancement changed;

    private AllEffects() {
    }

    public static void register(String id, Supplier<Potion> effect) {
        String full = id.indexOf(':') < 0 ? "minecraft:" + id : id;
        if (since(full.substring(full.indexOf(':') + 1)) == null) {
            RetroFutureCore.LOGGER.warn("How Did We Get Here?: {} is not one of vanilla's later effects; ignored", full);
            return;
        }
        REGISTERED.put(full, effect);
        changed = null;
    }

    public static void unregister(String id) {
        REGISTERED.remove(id.indexOf(':') < 0 ? "minecraft:" + id : id);
        changed = null;
    }

    public static void register(final Potion effect) {
        ResourceLocation name = effect.getRegistryName();
        if (name != null) {
            register(name.getPath(), () -> effect);
        }
    }

    @Nullable
    public static String since(String id) {
        for (String[] row : ADDED) {
            if (Arrays.asList(row).subList(1, row.length).contains(id)) {
                return row[0];
            }
        }
        return null;
    }

    public static List<String> listAt(GameVersion version) {
        List<String> out = new ArrayList<String>(BASE);
        for (String[] row : ADDED) {
            if (version.isAtLeast(row[0])) {
                out.addAll(Arrays.asList(row).subList(1, row.length));
            }
        }
        return out;
    }

    @Nullable
    public static Potion effect(String id) {
        String full = "minecraft:" + id;
        Supplier<Potion> s = REGISTERED.get(full);
        Potion p = s == null ? null : s.get();
        if (p != null && p.getRegistryName() != null && ForgeRegistries.POTIONS.containsValue(p)) {
            return p;
        }
        // Vanilla's own (1.12.2's 20 and Blindness), or a backport's under minecraft: as current Java names it.
        return ForgeRegistries.POTIONS.getValue(new ResourceLocation(full));
    }

    public static Map<String, Potion> required(GameVersion version) {
        Map<String, Potion> out = new LinkedHashMap<String, Potion>();
        for (String id : listAt(version)) {
            Potion p = effect(id);
            if (p != null) {
                out.put("minecraft:" + id, p);
            }
        }
        return out;
    }

    static void update(MinecraftServer server) {
        Advancement advancement = server.getAdvancementManager().getAdvancement(ID);
        if (advancement == null || advancement == changed) {
            return;
        }
        changed = advancement;
        Map<String, Potion> required = required(Presentation.installedNewest());
        if (required.size() <= BASE.size()) {
            lastRequired = Collections.unmodifiableList(new ArrayList<String>(required.keySet()));
            return;
        }
        if (!change(server, advancement, required.values())) {
            return;
        }
        lastRequired = Collections.unmodifiableList(new ArrayList<String>(required.keySet()));
        applied++;
        RetroFutureCore.LOGGER.info("How Did We Get Here?: {} effects ({} added to 1.12.2's)", required.size(), required.size() - BASE.size());
    }

    public static boolean change(MinecraftServer server, Advancement advancement, Iterable<Potion> effects) {
        Map<Potion, MobEffectsPredicate.InstancePredicate> map = new LinkedHashMap<Potion, MobEffectsPredicate.InstancePredicate>();
        for (Potion p : effects) {
            map.put(p, new MobEffectsPredicate.InstancePredicate(MinMaxBounds.UNBOUNDED, MinMaxBounds.UNBOUNDED, null, null));
        }
        MobEffectsPredicate predicate = new MobEffectsPredicate(map);
        Map<String, Criterion> criteria = new LinkedHashMap<String, Criterion>();
        criteria.put(CRITERION, new Criterion(new EffectsChangedTrigger.Instance(predicate)));
        try {
            Field f = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
            f.set(advancement, criteria);
            Field r = ReflectionHelper.findField(Advancement.class, "requirements", "field_192081_f");
            r.set(advancement, new String[][] {{CRITERION}});
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("How Did We Get Here?: could not change the advancement; it keeps 1.12.2's effects", e);
            return false;
        }
        lastPredicate = predicate;
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            player.getAdvancements().reload();
        }
        return true;
    }

    public static final class Events {

        @SubscribeEvent
        public void onServerTick(TickEvent.ServerTickEvent event) {
            if (event.phase == TickEvent.Phase.START) {
                MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
                if (server != null) {
                    update(server);
                }
            }
        }
    }
}

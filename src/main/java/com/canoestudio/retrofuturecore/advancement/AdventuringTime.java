package com.canoestudio.retrofuturecore.advancement;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.locate.BiomeLocate;
import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.terrain.ModernGeneration;
import com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.ICriterionTrigger;
import net.minecraft.advancements.PlayerAdvancements;
import net.minecraft.advancements.critereon.AbstractCriterionInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public final class AdventuringTime {

    public static final ResourceLocation ID = new ResourceLocation("adventure/adventuring_time");

    static final List<String> LIST_118 = Collections.unmodifiableList(Arrays.asList(
            "badlands", "bamboo_jungle", "beach", "birch_forest", "cold_ocean", "dark_forest", "deep_cold_ocean",
            "deep_frozen_ocean", "deep_lukewarm_ocean", "deep_ocean", "desert", "dripstone_caves", "eroded_badlands",
            "flower_forest", "forest", "frozen_ocean", "frozen_peaks", "frozen_river", "grove", "ice_spikes", "jagged_peaks",
            "jungle", "lukewarm_ocean", "lush_caves", "meadow", "mushroom_fields", "ocean", "old_growth_birch_forest",
            "old_growth_pine_taiga", "old_growth_spruce_taiga", "plains", "river", "savanna", "savanna_plateau", "snowy_beach",
            "snowy_plains", "snowy_slopes", "snowy_taiga", "sparse_jungle", "stony_peaks", "stony_shore", "sunflower_plains",
            "swamp", "taiga", "warm_ocean", "windswept_forest", "windswept_gravelly_hills", "windswept_hills",
            "windswept_savanna", "wooded_badlands"));

    static final String[][] ADDED = {
            {"1.13", "warm_ocean", "lukewarm_ocean", "cold_ocean", "deep_lukewarm_ocean", "deep_cold_ocean", "deep_frozen_ocean"},
            {"1.14", "bamboo_jungle"},
            {"1.19", "deep_dark", "mangrove_swamp"},
            {"1.20", "cherry_grove"},
            {"1.21.4", "pale_garden"},
            {"26.2", "sulfur_caves"},
            {"26.3", "dappled_forest"},
            {"26.4", "ice_caves"},
    };

    public static final Trigger TRIGGER = new Trigger();

    public static volatile List<String> lastAdded = Collections.emptyList();
    public static volatile int applied;

    @Nullable
    private static Advancement changed;

    private AdventuringTime() {
    }

    public static void register() {
        try {
            Method register = ReflectionHelper.findMethod(CriteriaTriggers.class, "register", "func_192118_a", ICriterionTrigger.class);
            register.invoke(null, TRIGGER);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Adventuring Time: the retrofuturecore:biome trigger could not be registered; the backports' biomes will not count", e);
        }
    }

    public static List<String> listAt(GameVersion version) {
        Set<String> out = new TreeSet<String>();
        if (version.isAtLeast("1.18")) {
            out.addAll(LIST_118);
        }
        for (String[] row : ADDED) {
            if (version.isAtLeast(row[0])) {
                out.addAll(Arrays.asList(row).subList(1, row.length));
            }
        }
        return new ArrayList<String>(out);
    }

    @Nullable
    public static String since(String id) {
        for (String[] row : ADDED) {
            if (Arrays.asList(row).subList(1, row.length).contains(id)) {
                return row[0];
            }
        }
        return LIST_118.contains(id) ? "1.18" : null;
    }

    public static Set<String> backportBiomes() {
        Set<String> out = new HashSet<String>();
        for (Biome biome : ForgeRegistries.BIOMES) {
            ResourceLocation name = biome.getRegistryName();
            if (name != null && !"minecraft".equals(name.getNamespace())) {
                out.add(BiomeLocate.id(biome));
            }
        }
        return out;
    }

    public static List<String> additions(GameVersion newest, Set<String> registered, Set<String> base) {
        List<String> out = new ArrayList<String>();
        for (String id : listAt(newest)) {
            String full = "minecraft:" + id;
            if (registered.contains(full) && !base.contains(full)) {
                out.add(full);
            }
        }
        return out;
    }

    public static List<String> modernList(GameVersion newest, ModernGeneration generation, Set<String> registered) {
        GameVersion own = GameVersion.parse(generation.generationVersion());
        List<String> out = new ArrayList<String>();
        for (String id : listAt(newest.compareTo(own) > 0 ? newest : own)) {
            String full = "minecraft:" + id;
            String since = since(id);
            boolean inOwn = since == null || own.isAtLeast(since);
            if (inOwn || registered.contains(full) && generation.generates(full)) {
                out.add(full);
            }
        }
        return out;
    }

    static void update(MinecraftServer server) {
        if (server.worlds == null || server.worlds.length == 0 || server.worlds[0] == null) {
            return;
        }
        Advancement advancement = server.getAdvancementManager().getAdvancement(ID);
        if (advancement == null || advancement == changed) {
            return;
        }
        changed = advancement;
        if (!Presentation.installedNewest().isAtLeast("1.13")) {
            lastAdded = Collections.emptyList();
            return;
        }
        WorldServer overworld = server.worlds[0];
        ModernGeneration generation = ModernGeneration.of(overworld);
        Set<String> registered = backportBiomes();
        Map<String, Criterion> criteria = new LinkedHashMap<String, Criterion>();
        List<String> added;
        if (generation != null) {
            added = modernList(Presentation.installedNewest(), generation, registered);
        } else {
            criteria.putAll(advancement.getCriteria());
            Set<String> base = new HashSet<String>();
            for (String name : criteria.keySet()) {
                Biome biome = ForgeRegistries.BIOMES.getValue(new ResourceLocation(name));
                if (biome != null) {
                    base.add(BiomeLocate.id(biome));
                }
            }
            added = additions(Presentation.installedNewest(), registered, base);
            if (added.isEmpty()) {
                lastAdded = Collections.emptyList();
                return;
            }
        }
        if (!change(server, advancement, criteria, added)) {
            return;
        }
        lastAdded = Collections.unmodifiableList(new ArrayList<String>(added));
        applied++;
        RetroFutureCore.LOGGER.info("Adventuring Time: {} biomes ({} {}){}", criteria.size(), added.size(),
                generation != null ? "by today's ids, " + generation.generationVersion() + " generation" : "added to 1.12.2's",
                added.size() <= 8 ? ": " + added : "");
    }

    public static boolean extend(MinecraftServer server, String... ids) {
        Advancement advancement = server.getAdvancementManager().getAdvancement(ID);
        if (advancement == null) {
            return false;
        }
        Map<String, Criterion> criteria = new LinkedHashMap<String, Criterion>(advancement.getCriteria());
        return change(server, advancement, criteria, Arrays.asList(ids));
    }

    private static boolean change(MinecraftServer server, Advancement advancement, Map<String, Criterion> criteria, List<String> added) {
        for (String id : added) {
            criteria.put(id, new Criterion(new Instance(id)));
        }
        String[][] requirements = new String[criteria.size()][];
        int i = 0;
        for (String name : criteria.keySet()) {
            requirements[i++] = new String[] {name};
        }
        try {
            set(advancement, "criteria", "field_192080_e", criteria);
            set(advancement, "requirements", "field_192081_f", requirements);
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Adventuring Time: could not change the advancement; it keeps 1.12.2's biomes", e);
            return false;
        }
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            player.getAdvancements().reload();
        }
        return true;
    }

    private static void set(Advancement advancement, String mcp, String srg, Object value) throws Exception {
        Field f = ReflectionHelper.findField(Advancement.class, mcp, srg);
        f.set(advancement, value);
    }

    public static String biomeAt(World world, BlockPos pos) {
        String modern = ModernGeneration.biomeId(world, pos);
        return modern != null ? modern : BiomeLocate.id(world.getBiome(pos));
    }

    public static String standingIn(World world, BlockPos pos) {
        Biome under = UndergroundBiomes.at(world, pos);
        return under != null ? BiomeLocate.id(under) : biomeAt(world, pos);
    }

    public static final class Instance extends AbstractCriterionInstance {
        public final String biome;

        public Instance(String biome) {
            super(Trigger.ID);
            this.biome = biome;
        }
    }

    public static final class Trigger implements ICriterionTrigger<Instance> {
        static final ResourceLocation ID = new ResourceLocation("retrofuturecore", "biome");
        private final Map<PlayerAdvancements, Set<Listener<Instance>>> listeners = new HashMap<PlayerAdvancements, Set<Listener<Instance>>>();

        @Override
        public ResourceLocation getId() {
            return ID;
        }

        @Override
        public void addListener(PlayerAdvancements advancements, Listener<Instance> listener) {
            Set<Listener<Instance>> set = this.listeners.get(advancements);
            if (set == null) {
                set = new LinkedHashSet<Listener<Instance>>();
                this.listeners.put(advancements, set);
            }
            set.add(listener);
        }

        @Override
        public void removeListener(PlayerAdvancements advancements, Listener<Instance> listener) {
            Set<Listener<Instance>> set = this.listeners.get(advancements);
            if (set != null) {
                set.remove(listener);
                if (set.isEmpty()) {
                    this.listeners.remove(advancements);
                }
            }
        }

        @Override
        public void removeAllListeners(PlayerAdvancements advancements) {
            this.listeners.remove(advancements);
        }

        @Override
        public Instance deserializeInstance(JsonObject json, JsonDeserializationContext context) {
            String biome = JsonUtils.getString(json, "biome");
            return new Instance(biome.indexOf(':') < 0 ? "minecraft:" + biome : biome);
        }

        public void trigger(EntityPlayerMP player, String id) {
            Set<Listener<Instance>> set = this.listeners.get(player.getAdvancements());
            if (set == null) {
                return;
            }
            List<Listener<Instance>> met = new ArrayList<Listener<Instance>>();
            for (Listener<Instance> l : set) {
                if (l.getCriterionInstance().biome.equals(id)) {
                    met.add(l);
                }
            }
            for (Listener<Instance> l : met) {
                l.grantCriterion(player.getAdvancements());
            }
        }

        boolean listening(EntityPlayerMP player) {
            return this.listeners.containsKey(player.getAdvancements());
        }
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

        @SubscribeEvent
        public void onPlayerTick(TickEvent.PlayerTickEvent event) {
            if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP) || event.player.ticksExisted % 20 != 0) {
                return;
            }
            EntityPlayerMP player = (EntityPlayerMP) event.player;
            if (TRIGGER.listening(player)) {
                TRIGGER.trigger(player, standingIn(player.world, new BlockPos(player)));
            }
        }
    }
}

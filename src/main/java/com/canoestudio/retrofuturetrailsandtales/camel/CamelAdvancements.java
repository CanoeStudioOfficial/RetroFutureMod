package com.canoestudio.retrofuturetrailsandtales.camel;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.AdvancementListeners;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonObject;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CamelAdvancements {

    public static final ResourceLocation TWO_BY_TWO = new ResourceLocation("minecraft", "husbandry/bred_all_animals");
    public static final String CAMEL_CRITERION = "minecraft:camel";

    private static final Field CRITERIA = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
    private static final Field REQUIREMENTS = ReflectionHelper.findField(Advancement.class, "requirements", "field_192081_f");

    private Advancement changedTwoByTwo;
    private boolean failed;

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
            if (server != null) {
                check(server);
            }
        }
    }

    void check(MinecraftServer server) {
        if (this.failed || server.worlds.length == 0 || server.worlds[0] == null) {
            return;
        }
        Advancement two = server.getAdvancementManager().getAdvancement(TWO_BY_TWO);
        if (two == null || two == this.changedTwoByTwo) {
            return;
        }
        Map<String, Criterion> before = AdvancementListeners.criteria(two);
        try {
            if (addCamel(two)) {
                AdvancementListeners.changed(server, two, before);
            }
        } catch (RuntimeException | IllegalAccessException e) {
            this.failed = true;
            RetroFutureTrailsAndTales.LOGGER.warn("Could not add the camel to Two by Two; it keeps 1.12.2's criteria.", e);
            return;
        }
        this.changedTwoByTwo = two;
    }

    @SuppressWarnings("unchecked")
    static boolean addCamel(Advancement advancement) throws IllegalAccessException {
        Map<String, Criterion> criteria = (Map<String, Criterion>) CRITERIA.get(advancement);
        if (criteria.containsKey(CAMEL_CRITERION)) {
            return false;
        }
        JsonObject type = new JsonObject();
        type.addProperty("type", Content.id("camel").toString());
        JsonObject conditions = new JsonObject();
        conditions.add("parent", type);
        conditions.add("partner", type);
        Map<String, Criterion> more = new LinkedHashMap<String, Criterion>(criteria);
        more.put(CAMEL_CRITERION, new Criterion(CriteriaTriggers.BRED_ANIMALS.deserializeInstance(conditions, null)));
        String[][] requirements = (String[][]) REQUIREMENTS.get(advancement);
        String[][] changed = Arrays.copyOf(requirements, requirements.length + 1);
        changed[requirements.length] = new String[] {CAMEL_CRITERION};
        CRITERIA.set(advancement, ImmutableMap.copyOf(more));
        REQUIREMENTS.set(advancement, changed);
        return true;
    }
}

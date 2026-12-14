package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.common.Owners;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementList;
import net.minecraft.advancements.AdvancementManager;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.ICriterionInstance;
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

public final class VanillaAdvancements {

    public static final ResourceLocation TWO_BY_TWO = new ResourceLocation("minecraft", "husbandry/bred_all_animals");
    public static final ResourceLocation STONE_AGE = new ResourceLocation("minecraft", "story/mine_stone");
    public static final ResourceLocation DIAMOND_HOE = new ResourceLocation("minecraft", "husbandry/break_diamond_hoe");
    public static final String BLACKSTONE = Content.id("blackstone").toString();

    private static final Field CRITERIA = ReflectionHelper.findField(Advancement.class, "criteria", "field_192080_e");
    private static final Field REQUIREMENTS = ReflectionHelper.findField(Advancement.class, "requirements", "field_192081_f");
    private static final Field LIST = ReflectionHelper.findField(AdvancementManager.class, "ADVANCEMENT_LIST", "field_192784_c");
    private static final Field BY_ID = ReflectionHelper.findField(AdvancementList.class, "advancements", "field_192092_b");
    private static final Field ROOTS = ReflectionHelper.findField(AdvancementList.class, "roots", "field_192093_c");
    private static final Field NON_ROOTS = ReflectionHelper.findField(AdvancementList.class, "nonRoots", "field_192094_d");
    private static final Field CHILDREN = ReflectionHelper.findField(Advancement.class, "children", "field_192082_g");

    private Advancement twoByTwo;
    private Advancement stoneAge;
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
        if (this.failed || !ModConfig.changes.enabled || !ModConfig.changes.advancements || server.worlds.length == 0 || server.worlds[0] == null) {
            return;
        }
        try {
            Advancement two = server.getAdvancementManager().getAdvancement(TWO_BY_TWO);
            if (two != null && two != this.twoByTwo) {
                Map<String, Criterion> before = AdvancementListeners.criteria(two);
                if (twoByTwo(two)) {
                    AdvancementListeners.changed(server, two, before);
                }
                this.twoByTwo = two;
            }
            Advancement stone = server.getAdvancementManager().getAdvancement(STONE_AGE);
            if (stone != null && stone != this.stoneAge) {
                Map<String, Criterion> before = AdvancementListeners.criteria(stone);
                if (stoneAge(stone)) {
                    AdvancementListeners.changed(server, stone, before);
                }
                this.stoneAge = stone;
            }
            Advancement hoe = server.getAdvancementManager().getAdvancement(DIAMOND_HOE);
            if (hoe != null && server.getAdvancementManager().getAdvancement(Content.id("husbandry/obtain_netherite_hoe")) != null) {
                AdvancementListeners.removed(server, hoe);
                remove((AdvancementList) LIST.get(null), hoe);
            }
        } catch (RuntimeException | IllegalAccessException | LinkageError e) {
            this.failed = true;
            RetroFutureNetherUpdate.LOGGER.warn("Could not apply 1.16's advancement changes; they keep 1.12.2's criteria.", e);
        }
    }

    @SuppressWarnings("unchecked")
    static void remove(AdvancementList list, Advancement advancement) throws IllegalAccessException {
        for (Advancement child : new java.util.ArrayList<Advancement>((java.util.Set<Advancement>) CHILDREN.get(advancement))) {
            remove(list, child);
        }
        ((Map<ResourceLocation, Advancement>) BY_ID.get(list)).remove(advancement.getId());
        if (advancement.getParent() == null) {
            ((java.util.Set<Advancement>) ROOTS.get(list)).remove(advancement);
        } else {
            ((java.util.Set<Advancement>) NON_ROOTS.get(list)).remove(advancement);
            ((java.util.Set<Advancement>) CHILDREN.get(advancement.getParent())).remove(advancement);
        }
    }

    public static final String[] MONSTERS = {"hoglin", "piglin", "piglin_brute", "zoglin"};

    static void monsterHunter() {
        if (!ModConfig.changes.enabled || !ModConfig.changes.advancements) {
            return;
        }
        for (String mob : MONSTERS) {
            if (net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES.containsKey(Content.id(mob))) {
                com.canoestudio.retrofuturecore.advancement.MonsterHunter.add(Content.id(mob));
            }
        }
    }

    private static JsonObject type(String id) {
        JsonObject o = new JsonObject();
        o.addProperty("type", id);
        return o;
    }

    public static boolean twoByTwo(Advancement advancement) throws IllegalAccessException {
        Map<String, ICriterionInstance> more = new LinkedHashMap<String, ICriterionInstance>();
        JsonObject donkey = new JsonObject();
        donkey.add("parent", type("minecraft:donkey"));
        more.put("minecraft:donkey", CriteriaTriggers.BRED_ANIMALS.deserializeInstance(donkey, null));
        JsonObject mule = new JsonObject();
        mule.add("child", type("minecraft:mule"));
        more.put("minecraft:mule", CriteriaTriggers.BRED_ANIMALS.deserializeInstance(mule, null));
        for (String mob : new String[] {"hoglin", "strider"}) {
            if (net.minecraftforge.fml.common.registry.ForgeRegistries.ENTITIES.containsKey(Content.id(mob))) {
                JsonObject bred = new JsonObject();
                bred.add("parent", type(Content.id(mob).toString()));
                more.put("minecraft:" + mob, CriteriaTriggers.BRED_ANIMALS.deserializeInstance(bred, null));
            }
        }
        return add(advancement, more, null);
    }

    public static boolean stoneAge(Advancement advancement) throws IllegalAccessException {
        if (Owners.ourBlock("blackstone") == null) {
            return false;
        }
        JsonObject conditions = new JsonObject();
        JsonArray items = new JsonArray();
        JsonObject item = new JsonObject();
        item.addProperty("item", BLACKSTONE);
        items.add(item);
        conditions.add("items", items);
        Map<String, ICriterionInstance> more = new LinkedHashMap<String, ICriterionInstance>();
        more.put(BLACKSTONE, CriteriaTriggers.INVENTORY_CHANGED.deserializeInstance(conditions, null));
        return add(advancement, more, "get_stone");
    }

    @SuppressWarnings("unchecked")
    private static boolean add(Advancement advancement, Map<String, ICriterionInstance> more, String orWith) throws IllegalAccessException {
        Map<String, Criterion> criteria = (Map<String, Criterion>) CRITERIA.get(advancement);
        Map<String, Criterion> all = new LinkedHashMap<String, Criterion>(criteria);
        String[][] requirements = (String[][]) REQUIREMENTS.get(advancement);
        String[][] changed = requirements;
        for (Map.Entry<String, ICriterionInstance> e : more.entrySet()) {
            if (all.containsKey(e.getKey())) {
                continue;
            }
            all.put(e.getKey(), new Criterion(e.getValue()));
            if (orWith == null) {
                changed = Arrays.copyOf(changed, changed.length + 1);
                changed[changed.length - 1] = new String[] {e.getKey()};
            } else {
                changed = changed.clone();
                for (int i = 0; i < changed.length; i++) {
                    if (Arrays.asList(changed[i]).contains(orWith)) {
                        String[] group = Arrays.copyOf(changed[i], changed[i].length + 1);
                        group[group.length - 1] = e.getKey();
                        changed[i] = group;
                    }
                }
            }
        }
        if (all.size() == criteria.size()) {
            return false;
        }
        CRITERIA.set(advancement, ImmutableMap.copyOf(all));
        REQUIREMENTS.set(advancement, changed);
        return true;
    }
}

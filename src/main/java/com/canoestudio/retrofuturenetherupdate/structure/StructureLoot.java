package com.canoestudio.retrofuturenetherupdate.structure;

import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.common.LootFunctions;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.conditions.LootConditionManager;

import javax.annotation.Nullable;
import java.util.Random;

public final class StructureLoot {

    public static final String[] TABLES = {"bastion_bridge", "bastion_hoglin_stable", "bastion_other", "bastion_treasure", "ruined_portal"};

    private StructureLoot() {
    }

    static void preInit() {
        LootConditionManager.registerCondition(new ItemExists.Serializer());
        LootConditionManager.registerCondition(new AdvancementEvent.Serializer());
        LootFunctions.register();
    }

    static void init() {
        for (String t : TABLES) {
            ResourceLocation ours = LootTableList.register(Content.id("chests/" + t));
            ModernPalette.lootTable("minecraft:chests/" + t, ours);
        }
    }

    @Nullable
    static Item first(String[] names) {
        return LootFunctions.first(names);
    }

    static String[] strings(JsonObject json, String key) {
        return LootFunctions.strings(json, key);
    }

    static JsonArray array(String[] values) {
        return LootFunctions.array(values);
    }

    public static final class ItemExists implements LootCondition {
        final String[] items;

        ItemExists(String[] items) {
            this.items = items;
        }

        @Override
        public boolean testCondition(Random rand, LootContext context) {
            return first(this.items) != null;
        }

        public static final class Serializer extends LootCondition.Serializer<ItemExists> {
            public Serializer() {
                super(Content.id("item_exists"), ItemExists.class);
            }

            @Override
            public void serialize(JsonObject json, ItemExists value, JsonSerializationContext context) {
                json.add("items", array(value.items));
            }

            @Override
            public ItemExists deserialize(JsonObject json, JsonDeserializationContext context) {
                return new ItemExists(strings(json, "items"));
            }
        }
    }

    public static final class AdvancementEvent implements LootCondition {
        final String event;

        AdvancementEvent(String event) {
            this.event = event;
        }

        @Override
        public boolean testCondition(Random rand, LootContext context) {
            Entity player = context.getKillerPlayer();
            if (player instanceof EntityPlayer) {
                StructureEvents.fire((EntityPlayer) player, this.event);
            }
            return false;
        }

        public static final class Serializer extends LootCondition.Serializer<AdvancementEvent> {
            public Serializer() {
                super(Content.id("advancement_event"), AdvancementEvent.class);
            }

            @Override
            public void serialize(JsonObject json, AdvancementEvent value, JsonSerializationContext context) {
                json.addProperty("event", value.event);
            }

            @Override
            public AdvancementEvent deserialize(JsonObject json, JsonDeserializationContext context) {
                return new AdvancementEvent(JsonUtils.getString(json, "event"));
            }
        }
    }
}

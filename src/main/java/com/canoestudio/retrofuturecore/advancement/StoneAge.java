package com.canoestudio.retrofuturecore.advancement;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.supply.SuppliedTable;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.ICriterionInstance;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class StoneAge {

    public static final ResourceLocation ID = new ResourceLocation("story/mine_stone");
    public static final String GET_STONE = "get_stone";

    static final String[][] ADDED = {
            {"1.16", "blackstone", "retrofuturenetherupdate", RetroFutureCore.MOD_ID},
            {"1.17", "cobbled_deepslate", "retrofuturelushcave", "retrofuturethewildupdate", RetroFutureCore.MOD_ID},
    };

    public static volatile List<String> lastAdded = new ArrayList<String>();
    public static volatile int applied;

    @Nullable
    private static Advancement changed;

    private StoneAge() {
    }

    public static List<String> pathsAt(GameVersion version) {
        List<String> out = new ArrayList<String>();
        for (String[] row : ADDED) {
            if (version.isAtLeast(row[0])) {
                out.add(row[1]);
            }
        }
        return out;
    }

    @Nullable
    public static String since(String path) {
        for (String[] row : ADDED) {
            if (row[1].equals(path)) {
                return row[0];
            }
        }
        return null;
    }

    public static Map<String, Item> items(GameVersion version) {
        Map<String, Item> out = new LinkedHashMap<String, Item>();
        for (String[] row : ADDED) {
            if (!version.isAtLeast(row[0])) {
                continue;
            }
            String path = row[1];
            Set<String> mods = new LinkedHashSet<String>();
            String owner = BlockOwnership.owner(path);
            if (owner != null && owner.indexOf(':') < 0) {
                mods.add(owner);
            }
            SuppliedTable.Row supplied = SuppliedTable.rows().get(path);
            if (supplied != null && supplied.owner != null) {
                mods.add(supplied.owner);
            }
            mods.addAll(Arrays.asList(row).subList(2, row.length));
            for (String mod : mods) {
                String name = supplied != null && mod.equals(supplied.owner) ? supplied.ownerName : path;
                ResourceLocation id = new ResourceLocation(mod, name);
                Item item = ForgeRegistries.ITEMS.containsKey(id) ? ForgeRegistries.ITEMS.getValue(id) : null;
                if (item != null && item != Items.AIR) {
                    out.put(id.toString(), item);
                }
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
        Map<String, Item> items = items(Presentation.installedNewest());
        if (items.isEmpty() || !change(advancement, items.keySet())) {
            return;
        }
        for (EntityPlayerMP player : server.getPlayerList().getPlayers()) {
            player.getAdvancements().reload();
        }
    }

    public static boolean change(Advancement advancement, Iterable<String> items) {
        Map<String, Criterion> criteria = new LinkedHashMap<String, Criterion>(advancement.getCriteria());
        List<String[]> requirements = new ArrayList<String[]>(Arrays.asList(advancement.getRequirements()));
        List<String> added = new ArrayList<String>();
        for (String item : items) {
            if (criteria.containsKey(item)) {
                continue;
            }
            criteria.put(item, new Criterion(holding(item)));
            added.add(item);
        }
        if (added.isEmpty()) {
            return false;
        }
        int group = -1;
        for (int i = 0; i < requirements.size(); i++) {
            if (Arrays.asList(requirements.get(i)).contains(GET_STONE)) {
                group = i;
                break;
            }
        }
        if (group < 0) {
            // A data pack's Stone Age without vanilla's criterion: the items make one requirement of their own.
            requirements.add(added.toArray(new String[0]));
        } else {
            List<String> any = new ArrayList<String>(Arrays.asList(requirements.get(group)));
            any.addAll(added);
            requirements.set(group, any.toArray(new String[0]));
        }
        try {
            set(advancement, "criteria", "field_192080_e", criteria);
            set(advancement, "requirements", "field_192081_f", requirements.toArray(new String[0][]));
        } catch (Exception e) {
            RetroFutureCore.LOGGER.error("Stone Age: {} could not be changed", advancement.getId(), e);
            return false;
        }
        lastAdded = added;
        applied++;
        RetroFutureCore.LOGGER.info("Stone Age: {} also counts {}", advancement.getId(), added);
        return true;
    }

    static ICriterionInstance holding(String item) {
        JsonObject one = new JsonObject();
        one.addProperty("item", item);
        JsonArray items = new JsonArray();
        items.add(one);
        JsonObject conditions = new JsonObject();
        conditions.add("items", items);
        return CriteriaTriggers.INVENTORY_CHANGED.deserializeInstance(conditions, null);
    }

    private static void set(Advancement advancement, String mcp, String srg, Object value) throws Exception {
        Field f = ReflectionHelper.findField(Advancement.class, mcp, srg);
        f.set(advancement, value);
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

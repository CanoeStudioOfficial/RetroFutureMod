package com.canoestudio.retrofuturecore.migrate;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

public final class FutureMcTable {

    public static final String FUTURE_MC = "futuremc";

    private static final List<Contributor> CONTRIBUTORS = new ArrayList<Contributor>();

    private static Map<String, Map<Integer, Map<String, String>>> states;

    private FutureMcTable() {
    }

    public static synchronized Contributor contributor(String modId, BooleanSupplier convertRemoved) {
        Contributor contributor = new Contributor(modId, convertRemoved);
        CONTRIBUTORS.add(contributor);
        return contributor;
    }

    public static final class Contributor {
        final String modId;
        final BooleanSupplier convertRemoved;
        final Map<String, String> renames = new HashMap<String, String>();
        final Map<String, String> propertyRenames = new HashMap<String, String>();
        final Set<String> countedFlags = new HashSet<String>();
        final Set<String> ignored = new HashSet<String>();
        final List<ItemRule> itemRules = new ArrayList<ItemRule>();
        final List<ContentHandler> contentHandlers = new ArrayList<ContentHandler>();
        final List<ItemFixer> itemFixers = new ArrayList<ItemFixer>();

        Contributor(String modId, BooleanSupplier convertRemoved) {
            this.modId = modId;
            this.convertRemoved = convertRemoved;
        }

        public String modId() {
            return this.modId;
        }

        public Contributor rename(String futureMcPath, String target) {
            this.renames.put(futureMcPath, target);
            return this;
        }

        public Contributor renameProperty(String futureMcPath, String property, String to, boolean flagToCount) {
            String key = futureMcPath + " " + property;
            this.propertyRenames.put(key, to);
            if (flagToCount) {
                this.countedFlags.add(key);
            }
            return this;
        }

        public Contributor ignoreProperty(String futureMcPath, String property) {
            this.ignored.add(futureMcPath + " " + property);
            return this;
        }

        public Contributor items(ItemRule rule) {
            this.itemRules.add(rule);
            return this;
        }

        public Contributor recordedStates(String resource) {
            synchronized (FutureMcTable.class) {
                RESOURCES.add(resource);
                states = null;
            }
            return this;
        }

        public Contributor contents(ContentHandler handler) {
            this.contentHandlers.add(handler);
            return this;
        }

        public Contributor itemFixer(ItemFixer fixer) {
            this.itemFixers.add(fixer);
            return this;
        }
    }

    public interface ItemRule {
        @Nullable
        ItemTarget item(String futureMcPath, int damage);
    }

    public interface ContentHandler {
        @Nullable
        ItemStack put(TileEntity ours, ItemStack stack);
    }

    public interface ItemFixer {
        void fix(Item target, NBTTagCompound stack);
    }

    private static final List<String> RESOURCES = new ArrayList<String>();

    // ---------------------------------------------------------------------------------------------
    // Lookups
    // ---------------------------------------------------------------------------------------------

    public static final class Target {
        public final String path;
        public final Block block;
        public final Map<String, String> fixed;
        final Contributor contributor;

        Target(String path, Block block, Map<String, String> fixed, Contributor contributor) {
            this.path = path;
            this.block = block;
            this.fixed = fixed;
            this.contributor = contributor;
        }
    }

    @Nullable
    public static Target block(ResourceLocation name) {
        return block(name, false);
    }

    @Nullable
    static synchronized Target block(ResourceLocation name, boolean removedOnly) {
        if (!FUTURE_MC.equals(name.getNamespace())) {
            return null;
        }
        String path = name.getPath();
        for (Contributor contributor : CONTRIBUTORS) {
            String spec = contributor.renames.get(path);
            if (spec != null && (!removedOnly || contributor.convertRemoved.getAsBoolean())) {
                Target target = target(path, spec, contributor);
                if (target != null) {
                    return target;
                }
            }
        }
        for (Contributor contributor : CONTRIBUTORS) {
            if (!removedOnly || contributor.convertRemoved.getAsBoolean()) {
                Target target = target(path, contributor.modId + ":" + path, contributor);
                if (target != null) {
                    return target;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Target target(String path, String spec, Contributor contributor) {
        Map<String, String> fixed = Collections.emptyMap();
        int bar = spec.indexOf('|');
        if (bar >= 0) {
            fixed = new LinkedHashMap<String, String>();
            for (String pair : spec.substring(bar + 1).split(",")) {
                String[] kv = pair.split("=");
                fixed.put(kv[0], kv[1]);
            }
            spec = spec.substring(0, bar);
        }
        ResourceLocation target = new ResourceLocation(spec);
        if (!ForgeRegistries.BLOCKS.containsKey(target)) {
            return null;
        }
        Block block = ForgeRegistries.BLOCKS.getValue(target);
        return block == null || block == Blocks.AIR ? null : new Target(path, block, fixed, contributor);
    }

    @Nullable
    public static String[] property(Target target, String name, String value) {
        String key = target.path + " " + name;
        Contributor contributor = target.contributor;
        if (contributor.ignored.contains(key)) {
            return null;
        }
        String renamed = contributor.propertyRenames.get(key);
        if (renamed == null) {
            return new String[] {name, value};
        }
        if (contributor.countedFlags.contains(key)) {
            value = "true".equals(value) ? "1" : "0";
        }
        return new String[] {renamed, value};
    }

    @Nullable
    public static ItemTarget item(ResourceLocation name, int damage) {
        return item(name, damage, false);
    }

    @Nullable
    static synchronized ItemTarget item(ResourceLocation name, int damage, boolean removedOnly) {
        if (!FUTURE_MC.equals(name.getNamespace())) {
            return null;
        }
        String path = name.getPath();
        for (Contributor contributor : CONTRIBUTORS) {
            if (removedOnly && !contributor.convertRemoved.getAsBoolean()) {
                continue;
            }
            for (ItemRule rule : contributor.itemRules) {
                ItemTarget target = rule.item(path, damage);
                if (target != null) {
                    return target;
                }
            }
        }
        for (Contributor contributor : CONTRIBUTORS) {
            if (removedOnly && !contributor.convertRemoved.getAsBoolean()) {
                continue;
            }
            Item same = itemNamed(contributor.modId + ":" + path);
            if (same != null) {
                return new ItemTarget(same, damage);
            }
        }
        return null;
    }

    public static final class ItemTarget {
        public final Item item;
        public final int damage;

        public ItemTarget(Item item, int damage) {
            this.item = item;
            this.damage = damage;
        }
    }

    @Nullable
    public static Item itemNamed(String name) {
        ResourceLocation key = new ResourceLocation(name);
        if (!ForgeRegistries.ITEMS.containsKey(key)) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(key);
        return item == null || item == Items.AIR ? null : item;
    }

    static synchronized List<Contributor> contributors() {
        return new ArrayList<Contributor>(CONTRIBUTORS);
    }

    static synchronized boolean anyConvertsRemoved() {
        for (Contributor contributor : CONTRIBUTORS) {
            if (contributor.convertRemoved.getAsBoolean()) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------
    // Recorded states
    // ---------------------------------------------------------------------------------------------

    @Nullable
    public static Map<String, String> recordedState(String path, int meta) {
        Map<Integer, Map<String, String>> block = recorded().get(path);
        if (block == null) {
            return null;
        }
        Map<String, String> state = block.get(meta);
        // A metadata value Future MC never writes decodes to its default, as Minecraft's own does.
        return state != null ? state : block.get(0);
    }

    public static boolean recorded(String path) {
        return recorded().containsKey(path);
    }

    private static synchronized Map<String, Map<Integer, Map<String, String>>> recorded() {
        if (states != null) {
            return states;
        }
        Map<String, Map<Integer, Map<String, String>>> out = new HashMap<String, Map<Integer, Map<String, String>>>();
        for (String resource : RESOURCES) {
            InputStream in = FutureMcTable.class.getResourceAsStream(resource);
            if (in == null) {
                RetroFutureCore.LOGGER.warn("{} is missing; its Future MC blocks can only be converted while Future MC is installed.",
                        resource);
                continue;
            }
            try {
                JsonObject root = new JsonParser().parse(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (Map.Entry<String, JsonElement> block : root.entrySet()) {
                    if (out.containsKey(block.getKey())) {
                        continue;
                    }
                    Map<Integer, Map<String, String>> metas = new HashMap<Integer, Map<String, String>>();
                    for (Map.Entry<String, JsonElement> meta : block.getValue().getAsJsonObject().entrySet()) {
                        Map<String, String> props = new LinkedHashMap<String, String>();
                        for (Map.Entry<String, JsonElement> prop : meta.getValue().getAsJsonObject().entrySet()) {
                            props.put(prop.getKey(), prop.getValue().getAsString());
                        }
                        metas.put(Integer.parseInt(meta.getKey()), props);
                    }
                    out.put(block.getKey(), metas);
                }
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.error("Couldn't read {}.", resource, e);
            } finally {
                try {
                    in.close();
                } catch (IOException ignored) {
                    // nothing to do
                }
            }
        }
        states = out;
        return states;
    }
}

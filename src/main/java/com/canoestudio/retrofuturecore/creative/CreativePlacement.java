package com.canoestudio.retrofuturecore.creative;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CreativePlacement {

    public static final int ANY = -1;

    private static final List<Placement> PLACEMENTS = new ArrayList<Placement>();
    private static final List<String> EGG_MODS = new ArrayList<String>();
    private static int changes;

    private CreativePlacement() {
    }

    public static <B extends Block> B place(B block) {
        String id = vanillaName(block.getRegistryName());
        CreativeTabs tab = vanillaTab(id);
        return tab == null ? block : place(block, tab, id);
    }

    public static <B extends Block> B place(B block, CreativeTabs tab) {
        return place(block, tab, vanillaName(block.getRegistryName()));
    }

    public static <B extends Block> B place(B block, CreativeTabs tab, String modernId) {
        block.setCreativeTab(tab);
        add(new Placement(block, null, ANY, null, modernId, null, tab));
        return block;
    }

    public static <I extends Item> I place(I item) {
        String id = vanillaName(item.getRegistryName());
        CreativeTabs tab = vanillaTab(id);
        return tab == null ? item : place(item, tab, id);
    }

    public static <I extends Item> I place(I item, CreativeTabs tab) {
        return place(item, tab, vanillaName(item.getRegistryName()));
    }

    public static <I extends Item> I place(I item, CreativeTabs tab, String modernId) {
        item.setCreativeTab(tab);
        add(new Placement(null, item, ANY, null, modernId, null, tab));
        return item;
    }

    public static void variant(Item item, int meta, String modernId) {
        add(new Placement(null, item, meta, null, modernId, null, null));
    }

    public static void variant(Block block, int meta, String modernId) {
        add(new Placement(block, null, meta, null, modernId, null, null));
    }

    public static <I extends Item> I placeAfter(I item, int meta, CreativeTabs tab, String anchor) {
        item.setCreativeTab(tab);
        add(new Placement(null, item, meta, null, null, anchor, tab));
        return item;
    }

    public static <B extends Block> B placeAfter(B block, int meta, CreativeTabs tab, String anchor) {
        block.setCreativeTab(tab);
        add(new Placement(block, null, meta, null, null, anchor, tab));
        return block;
    }

    public static void placeSpawnEgg(ResourceLocation entity) {
        placeSpawnEgg(entity, "minecraft:" + entity.getPath() + "_spawn_egg");
    }

    public static synchronized void placeSpawnEggs(String modId) {
        if (!EGG_MODS.contains(modId)) {
            EGG_MODS.add(modId);
            changes++;
        }
    }

    public static Placement eggByName(ResourceLocation entity) {
        return new Placement(null, null, ANY, entity, "minecraft:" + entity.getPath() + "_spawn_egg", null,
                CreativeTabs.MISC);
    }

    public static synchronized List<String> spawnEggMods() {
        return Collections.unmodifiableList(new ArrayList<String>(EGG_MODS));
    }

    @Nullable
    public static synchronized String modernEggId(ResourceLocation entity) {
        if ("minecraft".equals(entity.getNamespace())) {
            return VanillaOrder.modernEggId(entity);
        }
        for (Placement p : PLACEMENTS) {
            if (entity.equals(p.eggEntity)) {
                return p.modernId;
            }
        }
        return EGG_MODS.contains(entity.getNamespace()) ? "minecraft:" + entity.getPath() + "_spawn_egg" : null;
    }

    public static void placeSpawnEgg(ResourceLocation entity, String modernId) {
        add(new Placement(null, null, ANY, entity, modernId, null, CreativeTabs.MISC));
    }

    public static void addEnchantmentType(CreativeTabs tab, EnumEnchantmentType type) {
        EnumEnchantmentType[] old = tab.getRelevantEnchantmentTypes();
        for (EnumEnchantmentType t : old) {
            if (t == type) {
                return;
            }
        }
        EnumEnchantmentType[] types = java.util.Arrays.copyOf(old, old.length + 1);
        types[old.length] = type;
        tab.setRelevantEnchantmentTypes(types);
    }

    public static String vanillaName(@Nullable ResourceLocation name) {
        if (name == null) {
            throw new IllegalStateException("Creative tabs: place a block or item after naming it");
        }
        return "minecraft:" + name.getPath();
    }

    @Nullable
    private static CreativeTabs vanillaTab(String modernId) {
        CreativeTabs tab = VanillaOrder.tab(modernId);
        if (tab == null && VanillaOrder.position(modernId) >= 0) {
            RetroFutureCore.LOGGER.info("Creative tabs: {} is in no creative tab, as in vanilla", modernId);
        } else if (tab == null) {
            RetroFutureCore.LOGGER.info("Creative tabs: vanilla has no {} item, so it is in no creative tab", modernId);
        }
        return tab;
    }

    private static synchronized void add(Placement p) {
        if (p.modernId != null && VanillaOrder.position(p.modernId) < 0) {
            RetroFutureCore.LOGGER.warn("Creative tabs: {} is not a vanilla item; it stays where its mod lists it",
                    p.modernId);
        } else if (p.modernId != null && p.tab != null) {
            CreativeTabs vanilla = VanillaOrder.tab(p.modernId);
            if (vanilla != null && vanilla != p.tab) {
                RetroFutureCore.LOGGER.warn("Creative tabs: {} is in {} in vanilla, placed in {}", p.modernId,
                        VanillaOrder.nameOf(vanilla), VanillaOrder.nameOf(p.tab));
            }
        }
        PLACEMENTS.add(p);
        changes++;
    }

    public static synchronized List<Placement> all() {
        return Collections.unmodifiableList(new ArrayList<Placement>(PLACEMENTS));
    }

    public static synchronized int changes() {
        return changes;
    }

    public static final class Placement {
        @Nullable public final Block block;
        @Nullable public final Item item;
        public final int meta;
        @Nullable public final ResourceLocation eggEntity;
        @Nullable public final String modernId;
        @Nullable public final String anchor;
        @Nullable public final CreativeTabs tab;

        Placement(@Nullable Block block, @Nullable Item item, int meta, @Nullable ResourceLocation eggEntity,
                  @Nullable String modernId, @Nullable String anchor, @Nullable CreativeTabs tab) {
            this.block = block;
            this.item = item;
            this.meta = meta;
            this.eggEntity = eggEntity;
            this.modernId = modernId;
            this.anchor = anchor;
            this.tab = tab;
        }

        @Nullable
        public Item item() {
            if (this.item != null) {
                return this.item;
            }
            if (this.block != null) {
                Item it = Item.getItemFromBlock(this.block);
                return it == net.minecraft.init.Items.AIR ? null : it;
            }
            return null;
        }
    }
}

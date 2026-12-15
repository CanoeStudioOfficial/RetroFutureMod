package com.canoestudio.retrofuturetrickytrials.decor;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class PaintingItems {

    public static final class Entry {
        public final String name;
        public final int width;
        public final int height;
        @Nullable
        public final EntityPainting.EnumArt art;
        @Nullable
        public final Paintings.Variant variant;

        Entry(String name, int width, int height, @Nullable EntityPainting.EnumArt art, @Nullable Paintings.Variant variant) {
            this.name = name;
            this.width = width;
            this.height = height;
            this.art = art;
            this.variant = variant;
        }

        public EntityHanging create(World world, BlockPos pos, EnumFacing facing) {
            if (this.variant != null) {
                return new EntityModernPainting(world, pos, facing, this.variant);
            }
            EntityPainting painting = new EntityPainting(world, pos, facing);
            painting.art = this.art;
            DecorEvents.setFacing(painting, facing);
            return painting;
        }

        public ItemStack stack() {
            ItemStack stack = new ItemStack(Items.PAINTING);
            NBTTagCompound entity = new NBTTagCompound();
            entity.setString("variant", this.name.indexOf(':') < 0 ? "minecraft:" + this.name : this.name);
            stack.setTagInfo("EntityTag", entity);
            return stack;
        }
    }

    private static List<Entry> all = Collections.emptyList();
    @Nullable
    private static List<Paintings.Variant> builtFrom;

    private static synchronized List<Entry> list() {
        List<Paintings.Variant> variants = Paintings.all();
        if (variants != builtFrom) {
            builtFrom = variants;
            List<Entry> out = new ArrayList<Entry>();
            for (EntityPainting.EnumArt art : EntityPainting.EnumArt.values()) {
                out.add(new Entry(artName(art), art.sizeX / 16, art.sizeY / 16, art, null));
            }
            for (Paintings.Variant v : variants) {
                out.add(new Entry(v.name, v.width, v.height, null, v));
            }
            // List.sort is stable: equal sizes keep the placeable tag's order, 1.12.2's paintings first.
            Collections.sort(out, Comparator.<Entry>comparingInt(e -> e.height).thenComparingInt(e -> e.width));
            all = Collections.unmodifiableList(out);
        }
        return all;
    }

    private PaintingItems() {
    }

    public static List<Entry> all() {
        return list();
    }

    public static String artName(EntityPainting.EnumArt art) {
        return art.title.replaceAll("(?<=.)([A-Z])", "_$1").toLowerCase(Locale.ROOT);
    }

    public static String bare(String id) {
        return id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
    }

    @Nullable
    public static Entry byName(String id) {
        String name = bare(id);
        for (Entry e : list()) {
            if (e.name.equals(name)) {
                return e;
            }
        }
        return null;
    }

    @Nullable
    public static Entry of(ItemStack stack) {
        if (stack.getItem() != Items.PAINTING) {
            return null;
        }
        NBTTagCompound entity = stack.getSubCompound("EntityTag");
        return entity == null || !entity.hasKey("variant", 8) ? null : byName(entity.getString("variant"));
    }

    public static void subItems(Item item, CreativeTabs tab, NonNullList<ItemStack> items) {
        if (item != Items.PAINTING || !DecorContent.enabled() || !inTab(item, tab)) {
            return;
        }
        for (Entry e : list()) {
            items.add(e.stack());
        }
    }

    private static boolean inTab(Item item, CreativeTabs tab) {
        for (CreativeTabs t : item.getCreativeTabs()) {
            if (t == tab) {
                return true;
            }
        }
        return item.getCreativeTab() != null && tab == CreativeTabs.SEARCH;
    }

    @Nullable
    public static ItemStack pickedResult(Entity entity) {
        if (!DecorContent.enabled() || !(entity instanceof EntityPainting) || ((EntityPainting) entity).art == null) {
            return null;
        }
        Entry e = byName(artName(((EntityPainting) entity).art));
        return e == null ? null : e.stack();
    }
}

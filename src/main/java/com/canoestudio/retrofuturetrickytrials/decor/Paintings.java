package com.canoestudio.retrofuturetrickytrials.decor;

import com.canoestudio.retrofuturecore.datapack.registry.PaintingVariants;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import com.google.gson.JsonElement;

import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The paintings 1.21 and 1.21.7 added, with 1.21.11's sizes in blocks ({@code data/minecraft/painting_variant}), in
 * the order of its {@code placeable} tag. All 21 are placeable. 1.12.2's own 26 are 1.21's too, unchanged, and stay
 * vanilla paintings.
 *
 * <p>Since 1.9.0 they are registered in RetroFutureCore's {@link PaintingVariants}, and this list is whatever that
 * registry holds besides 1.12.2's own: a data pack's {@code painting_variant} file can change one of ours (its size,
 * its picture) or add a painting, whose picture a resource pack gives ({@code <ns>:textures/painting/<path>.png}).
 * Ours save their bare name ({@code baroque}), as before; a pack's saves its id.
 */
public final class Paintings {

    /** One painting: its name (as saved), its size in blocks, and its picture. */
    public static final class Variant {
        /** Its id: {@code minecraft:baroque}. */
        public final String id;
        /** As saved: {@code baroque} for vanilla's namespace, else the id. */
        public final String name;
        public final int width;
        public final int height;
        public final int index;
        /** The picture's texture. */
        public final ResourceLocation texture;
        /** Its title and author as its file writes them (text components), or null where it writes none. */
        @Nullable
        public final JsonElement title;
        @Nullable
        public final JsonElement author;

        Variant(String id, int width, int height, int index, ResourceLocation texture, @Nullable JsonElement title, @Nullable JsonElement author) {
            this.id = id;
            this.name = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : id;
            this.width = width;
            this.height = height;
            this.index = index;
            this.texture = texture;
            this.title = title;
            this.author = author;
        }

        public int area() {
            return this.width * this.height;
        }

        /** @return true when a placed painting may pick this one ({@code #minecraft:placeable}) */
        public boolean placeable() {
            return PaintingVariants.placeable(this.id);
        }

        @Override
        public String toString() {
            return this.name;
        }
    }

    /** Ours, by name, with their 1.21.11 sizes. */
    private static final Object[] OWN = {
            "baroque", 2, 2, "humble", 2, 2, "meditative", 1, 1, "prairie_ride", 1, 2, "unpacked", 4, 4, "backyard", 3, 4,
            "bouquet", 3, 3, "cavebird", 3, 3, "changing", 4, 2, "cotan", 3, 3, "endboss", 3, 3, "fern", 3, 3,
            "finding", 4, 2, "lowmist", 4, 2, "orb", 4, 4, "owlemons", 3, 3, "passage", 4, 2, "pond", 3, 4,
            "sunflowers", 3, 3, "tides", 3, 3, "dennis", 3, 3};

    private static final Set<String> OWN_NAMES = new HashSet<String>();

    private static List<Variant> all = Collections.emptyList();
    private static int generation = -1;

    static {
        for (int i = 0; i < OWN.length; i += 3) {
            String name = (String) OWN[i];
            OWN_NAMES.add(name);
            PaintingVariants.REGISTRY.register(new ResourceLocation("minecraft", name), new PaintingVariants.Variant(
                    new ResourceLocation("minecraft", name), (Integer) OWN[i + 1], (Integer) OWN[i + 2], null, null));
        }
    }

    private Paintings() {
    }

    /** Registers ours with Core (class load). Call in pre-init. */
    public static void register() {
    }

    /** @return every painting of ours and the packs', in the registry's order; the list changes when Core reads packs */
    public static synchronized List<Variant> all() {
        int g = PaintingVariants.REGISTRY.generation();
        if (g != generation) {
            generation = g;
            List<Variant> out = new ArrayList<Variant>();
            for (Map.Entry<String, PaintingVariants.Variant> e : PaintingVariants.REGISTRY.entries().entrySet()) {
                if (PaintingVariants.legacy(e.getKey())) {
                    continue;
                }
                PaintingVariants.Variant v = e.getValue();
                out.add(new Variant(e.getKey(), v.width, v.height, out.size(), texture(v), v.title, v.author));
            }
            all = Collections.unmodifiableList(out);
        }
        return all;
    }

    /** Ours draw from this mod's textures unless a pack names another picture; a pack's from its asset id. */
    private static ResourceLocation texture(PaintingVariants.Variant v) {
        if ("minecraft".equals(v.assetId.getNamespace()) && OWN_NAMES.contains(v.assetId.getPath())) {
            return new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, "textures/painting/" + v.assetId.getPath() + ".png");
        }
        return v.texture();
    }

    /** @param name a saved name: {@code baroque}, {@code minecraft:baroque} or a pack's {@code mypack:sunset} */
    @Nullable
    public static Variant byName(String name) {
        String id = name.indexOf(':') < 0 ? "minecraft:" + name : name;
        for (Variant v : all()) {
            if (v.id.equals(id)) {
                return v;
            }
        }
        return null;
    }

    public static Variant byIndex(int index) {
        List<Variant> list = all();
        return index >= 0 && index < list.size() ? list.get(index) : list.get(0);
    }
}

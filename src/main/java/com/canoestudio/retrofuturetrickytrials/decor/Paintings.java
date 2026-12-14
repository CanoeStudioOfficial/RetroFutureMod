package com.canoestudio.retrofuturetrickytrials.decor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Paintings {

    public static final class Variant {
        public final String name;
        public final int width;
        public final int height;
        public final int index;

        Variant(String name, int width, int height, int index) {
            this.name = name;
            this.width = width;
            this.height = height;
            this.index = index;
        }

        public int area() {
            return this.width * this.height;
        }

        @Override
        public String toString() {
            return this.name;
        }
    }

    private static final List<Variant> ALL = new ArrayList<Variant>();

    static {
        add("baroque", 2, 2);
        add("humble", 2, 2);
        add("meditative", 1, 1);
        add("prairie_ride", 1, 2);
        add("unpacked", 4, 4);
        add("backyard", 3, 4);
        add("bouquet", 3, 3);
        add("cavebird", 3, 3);
        add("changing", 4, 2);
        add("cotan", 3, 3);
        add("endboss", 3, 3);
        add("fern", 3, 3);
        add("finding", 4, 2);
        add("lowmist", 4, 2);
        add("orb", 4, 4);
        add("owlemons", 3, 3);
        add("passage", 4, 2);
        add("pond", 3, 4);
        add("sunflowers", 3, 3);
        add("tides", 3, 3);
        add("dennis", 3, 3);
    }

    private Paintings() {
    }

    private static void add(String name, int width, int height) {
        ALL.add(new Variant(name, width, height, ALL.size()));
    }

    public static List<Variant> all() {
        return Collections.unmodifiableList(ALL);
    }

    @Nullable
    public static Variant byName(String name) {
        for (Variant v : ALL) {
            if (v.name.equals(name)) {
                return v;
            }
        }
        return null;
    }

    public static Variant byIndex(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : ALL.get(0);
    }
}

package com.canoestudio.retrofuturelushcave.terrain.core;

import java.util.ArrayList;
import java.util.List;

public final class RegionTree {

    private final Climate.Node root;

    private RegionTree(Climate.Node root) {
        this.root = root;
    }

    public int search(long[] target) {
        return Climate.search(root, target, null, false).biome; // 1.18.2's distance: these are 1.18.2 tables
    }

    public static final class Builder {
        private final List<Climate.Node> leaves = new ArrayList<>();

        public void add(long[] min, long[] max, int value) {
            Climate.Node n = new Climate.Node();
            System.arraycopy(min, 0, n.min, 0, 7);
            System.arraycopy(max, 0, n.max, 0, 7);
            n.biome = value;
            leaves.add(n);
        }

        public int size() {
            return leaves.size();
        }

        public RegionTree build() {
            return new RegionTree(Climate.build(new ArrayList<>(leaves), 10));
        }
    }
}

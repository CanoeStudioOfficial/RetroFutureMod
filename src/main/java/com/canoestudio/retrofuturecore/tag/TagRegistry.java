package com.canoestudio.retrofuturecore.tag;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public enum TagRegistry {
    BLOCK("blocks", "block"),
    ITEM("items", "item"),
    ENTITY_TYPE("entity_types", "entity_type"),
    FLUID("fluids", "fluid"),
    BIOME("worldgen/biome");

    private final List<String> folders;

    TagRegistry(String... folders) {
        this.folders = Collections.unmodifiableList(Arrays.asList(folders));
    }

    public List<String> folders() {
        return this.folders;
    }

    public String folder() {
        return this.folders.get(this.folders.size() - 1);
    }

    @Override
    public String toString() {
        return folder();
    }
}

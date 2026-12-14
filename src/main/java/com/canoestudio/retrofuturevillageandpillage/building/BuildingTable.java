package com.canoestudio.retrofuturevillageandpillage.building;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class BuildingTable {

    public enum Shape {
        SLAB, STAIRS, WALL
    }

    private static final Shape SLAB = Shape.SLAB;
    private static final Shape STAIRS = Shape.STAIRS;
    private static final Shape WALL = Shape.WALL;

    public enum MapTint {
        STONE, SAND, ADOBE, QUARTZ
    }

    public static final List<Full> FULL_BLOCKS = Collections.unmodifiableList(Arrays.asList(
            full("smooth_stone", "stone_slab_top", MapTint.STONE, "minecraft:stone", 0),
            full("smooth_sandstone", "sandstone_top", MapTint.SAND, "minecraft:sandstone", 0),
            full("smooth_red_sandstone", "red_sandstone_top", MapTint.ADOBE, "minecraft:red_sandstone", 0),
            full("smooth_quartz", "quartz_block_bottom", MapTint.QUARTZ, "minecraft:quartz_block", 0)
    ));

    public static final List<Row> ROWS = Collections.unmodifiableList(Arrays.asList(
            row("stone", "minecraft:stone", 0, "stone|stone|stone", SLAB, STAIRS),
            row("granite", "minecraft:stone", 1, "stone_granite|stone_granite|stone_granite", SLAB, STAIRS, WALL),
            row("polished_granite", "minecraft:stone", 2, "stone_granite_smooth|stone_granite_smooth|stone_granite_smooth", SLAB, STAIRS),
            row("diorite", "minecraft:stone", 3, "stone_diorite|stone_diorite|stone_diorite", SLAB, STAIRS, WALL),
            row("polished_diorite", "minecraft:stone", 4, "stone_diorite_smooth|stone_diorite_smooth|stone_diorite_smooth", SLAB, STAIRS),
            row("andesite", "minecraft:stone", 5, "stone_andesite|stone_andesite|stone_andesite", SLAB, STAIRS, WALL),
            row("polished_andesite", "minecraft:stone", 6, "stone_andesite_smooth|stone_andesite_smooth|stone_andesite_smooth", SLAB, STAIRS),
            row("mossy_cobblestone", "minecraft:mossy_cobblestone", 0, "cobblestone_mossy|cobblestone_mossy|cobblestone_mossy", SLAB, STAIRS),
            row("stone_brick", "minecraft:stonebrick", 0, "stonebrick|stonebrick|stonebrick", WALL),
            row("mossy_stone_brick", "minecraft:stonebrick", 1, "stonebrick_mossy|stonebrick_mossy|stonebrick_mossy", SLAB, STAIRS, WALL),
            row("brick", "minecraft:brick_block", 0, "brick|brick|brick", WALL),
            row("sandstone", "minecraft:sandstone", 0, "sandstone_normal|sandstone_top|sandstone_bottom", WALL),
            row("smooth_sandstone", "retrofuturevillageandpillage:smooth_sandstone", 0, "sandstone_top|sandstone_top|sandstone_top", SLAB, STAIRS),
            row("cut_sandstone", "minecraft:sandstone", 2, "sandstone_smooth|sandstone_top|sandstone_top", SLAB),
            row("red_sandstone", "minecraft:red_sandstone", 0, "red_sandstone_normal|red_sandstone_top|red_sandstone_bottom", WALL),
            row("smooth_red_sandstone", "retrofuturevillageandpillage:smooth_red_sandstone", 0, "red_sandstone_top|red_sandstone_top|red_sandstone_top", SLAB, STAIRS),
            row("cut_red_sandstone", "minecraft:red_sandstone", 2, "red_sandstone_smooth|red_sandstone_top|red_sandstone_top", SLAB),
            row("smooth_quartz", "retrofuturevillageandpillage:smooth_quartz", 0, "quartz_block_bottom|quartz_block_bottom|quartz_block_bottom", SLAB, STAIRS),
            row("prismarine", "minecraft:prismarine", 0, "prismarine_rough|prismarine_rough|prismarine_rough", WALL),
            row("nether_brick", "minecraft:nether_brick", 0, "nether_brick|nether_brick|nether_brick", WALL),
            row("red_nether_brick", "minecraft:red_nether_brick", 0, "red_nether_brick|red_nether_brick|red_nether_brick", SLAB, STAIRS, WALL),
            row("end_stone_brick", "minecraft:end_bricks", 0, "end_bricks|end_bricks|end_bricks", SLAB, STAIRS, WALL)
    ));

    private BuildingTable() {
    }

    private static Full full(String name, String texture, MapTint tint, String smeltedFrom, int smeltedMeta) {
        return new Full(name, texture, tint, smeltedFrom, smeltedMeta);
    }

    private static Row row(String name, String base, int meta, String textures, Shape... shapes) {
        String[] tex = textures.split("\\|");
        return new Row(name, base, meta, tex[0], tex[1], tex[2], EnumSet.copyOf(Arrays.asList(shapes)));
    }

    public static final class Full {
        public final String name;
        public final String texture;
        public final MapTint tint;
        public final String smeltedFrom;
        public final int smeltedMeta;

        Full(String name, String texture, MapTint tint, String smeltedFrom, int smeltedMeta) {
            this.name = name;
            this.texture = texture;
            this.tint = tint;
            this.smeltedFrom = smeltedFrom;
            this.smeltedMeta = smeltedMeta;
        }
    }

    public static final class Row {
        public final String name;
        public final String base;
        public final int baseMeta;
        public final String side;
        public final String top;
        public final String bottom;
        public final Set<Shape> shapes;

        Row(String name, String base, int baseMeta, String side, String top, String bottom, Set<Shape> shapes) {
            this.name = name;
            this.base = base;
            this.baseMeta = baseMeta;
            this.side = side;
            this.top = top;
            this.bottom = bottom;
            this.shapes = Collections.unmodifiableSet(shapes);
        }

        public boolean has(Shape shape) {
            return this.shapes.contains(shape);
        }
    }
}

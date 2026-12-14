package com.canoestudio.retrofuturethewildupdate.deepdark.city;

import com.canoestudio.retrofuturecore.structure.TemplateProcessor;
import com.canoestudio.retrofuturethewildupdate.deepdark.DeepDarkContent;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CityProcessors {

    public static final Set<String> REPLACEABLE = new HashSet<String>(Arrays.asList("minecraft:deepslate", "minecraft:deepslate_bricks",
            "minecraft:deepslate_tiles", "minecraft:deepslate_brick_slab", "minecraft:deepslate_tile_slab", "minecraft:deepslate_brick_stairs",
            "minecraft:deepslate_tile_wall", "minecraft:deepslate_brick_wall", "minecraft:cobbled_deepslate", "minecraft:cracked_deepslate_bricks",
            "minecraft:cracked_deepslate_tiles", "minecraft:gray_wool"));

    public static final float INTEGRITY = 0.95F;

    private CityProcessors() {
    }

    public static List<TemplateProcessor> forList(String name) {
        switch (name) {
            case "minecraft:ancient_city_start_degradation":
                return Arrays.asList(rule(false), PROTECTED);
            case "minecraft:ancient_city_generic_degradation":
                return Arrays.asList(ROT, rule(false), PROTECTED);
            case "minecraft:ancient_city_walls_degradation":
                return Arrays.asList(ROT, rule(true), PROTECTED);
            default:
                return Collections.emptyList();
        }
    }

    static final TemplateProcessor ROT = (world, pos, block, random) ->
            REPLACEABLE.contains(block.name()) && random.nextFloat() > INTEGRITY ? null : block;

    static TemplateProcessor rule(boolean walls) {
        return (world, pos, block, random) -> {
            String n = block.name();
            if ("minecraft:deepslate_bricks".equals(n) && random.nextFloat() < 0.3F) {
                return block.replacedBy("minecraft:cracked_deepslate_bricks");
            }
            if ("minecraft:deepslate_tiles".equals(n) && random.nextFloat() < 0.3F) {
                return block.replacedBy("minecraft:cracked_deepslate_tiles");
            }
            if (walls && "minecraft:deepslate_tile_slab".equals(n) && random.nextFloat() < 0.3F) {
                return block.replacedBy("minecraft:air");
            }
            if ("minecraft:soul_lantern".equals(n) && random.nextFloat() < 0.05F) {
                return block.replacedBy("minecraft:air");
            }
            return block;
        };
    }

    static final TemplateProcessor PROTECTED = (world, pos, block, random) -> {
        IBlockState there = world.getBlockState(pos);
        return cannotReplace(there.getBlock()) ? null : block;
    };

    public static boolean cannotReplace(Block b) {
        return b == Blocks.BEDROCK || b == Blocks.MOB_SPAWNER || b == Blocks.CHEST || b == Blocks.END_PORTAL_FRAME
                || (b != null && b == DeepDarkContent.reinforcedDeepslate());
    }

    static List<String> listNames() {
        return new ArrayList<String>(Arrays.asList("minecraft:ancient_city_start_degradation", "minecraft:ancient_city_generic_degradation",
                "minecraft:ancient_city_walls_degradation"));
    }
}

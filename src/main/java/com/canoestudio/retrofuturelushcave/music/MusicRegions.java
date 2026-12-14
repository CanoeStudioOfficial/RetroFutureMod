package com.canoestudio.retrofuturelushcave.music;

import com.canoestudio.retrofuturelushcave.common.CaveRegions;
import com.canoestudio.retrofuturelushcave.terrain.ClientBiomes;
import com.canoestudio.retrofuturelushcave.terrain.core.Biomes;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class MusicRegions {

    public enum Region {
        NONE(null),
        LUSH_CAVES("lush_caves"),
        DRIPSTONE_CAVES("dripstone_caves"),
        MEADOW("meadow"),
        GROVE("grove"),
        SNOWY_SLOPES("snowy_slopes"),
        JAGGED_PEAKS("jagged_peaks"),
        FROZEN_PEAKS("frozen_peaks"),
        STONY_PEAKS("stony_peaks");

        public final String id;

        Region(String id) {
            this.id = id;
        }
    }

    public interface Locator {
        Region at(World world, BlockPos pos);
    }

    private static final Locator NOWHERE = new Locator() {
        @Override
        public Region at(World world, BlockPos pos) {
            return Region.NONE;
        }
    };

    public static final Locator CAVES = new Locator() {
        @Override
        public Region at(World world, BlockPos pos) {
            if (CaveRegions.lush(world, pos.getX(), pos.getY(), pos.getZ())) {
                return CaveRegions.underground(world, pos) ? Region.LUSH_CAVES : Region.NONE;
            }
            if (CaveRegions.dripstone(world, pos.getX(), pos.getY(), pos.getZ())) {
                return CaveRegions.underground(world, pos) ? Region.DRIPSTONE_CAVES : Region.NONE;
            }
            return Region.NONE;
        }
    };

    public static final Locator BIOMES = new Locator() {
        @Override
        public Region at(World world, BlockPos pos) {
            if (ClientBiomes.active(world)) {
                return of(ClientBiomes.biome(world, pos.getX(), pos.getY(), pos.getZ()));
            }
            return CAVES.at(world, pos);
        }
    };

    public static Region of(int biome) {
        switch (biome) {
            case Biomes.LUSH_CAVES:
                return Region.LUSH_CAVES;
            case Biomes.DRIPSTONE_CAVES:
                return Region.DRIPSTONE_CAVES;
            case Biomes.MEADOW:
                return Region.MEADOW;
            case Biomes.GROVE:
                return Region.GROVE;
            case Biomes.SNOWY_SLOPES:
                return Region.SNOWY_SLOPES;
            case Biomes.JAGGED_PEAKS:
                return Region.JAGGED_PEAKS;
            case Biomes.FROZEN_PEAKS:
                return Region.FROZEN_PEAKS;
            case Biomes.STONY_PEAKS:
                return Region.STONY_PEAKS;
            default:
                return Region.NONE;
        }
    }

    private static volatile Locator locator = NOWHERE;

    private MusicRegions() {
    }

    public static void setLocator(Locator value) {
        locator = value == null ? NOWHERE : value;
    }

    public static Region at(World world, BlockPos pos) {
        try {
            Region region = locator.at(world, pos);
            return region == null ? Region.NONE : region;
        } catch (RuntimeException e) {
            return Region.NONE;
        }
    }
}

package com.canoestudio.retrofuturecore.structure;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class TemplateBlock {

    private final String name;
    private final Map<String, String> props;
    @Nullable
    private final IBlockState state;
    @Nullable
    private final NBTTagCompound tile;
    private final boolean water;

    TemplateBlock(String name, Map<String, String> props, @Nullable IBlockState state, @Nullable NBTTagCompound tile,
                  boolean water) {
        this.name = name;
        this.props = Collections.unmodifiableMap(props);
        this.state = state;
        this.tile = tile;
        this.water = water;
    }

    public String name() {
        return this.name;
    }

    public boolean is(String modernName) {
        return this.name.equals(ModernPalette.full(modernName));
    }

    public Map<String, String> props() {
        return this.props;
    }

    @Nullable
    public IBlockState state() {
        return this.state;
    }

    @Nullable
    public NBTTagCompound tile() {
        return this.tile == null ? null : this.tile.copy();
    }

    public boolean water() {
        return this.water;
    }

    public TemplateBlock withState(@Nullable IBlockState state) {
        return new TemplateBlock(this.name, this.props, state, this.tile, this.water);
    }

    public TemplateBlock withWater(boolean water) {
        return new TemplateBlock(this.name, this.props, this.state, this.tile, water);
    }

    public TemplateBlock withTile(@Nullable NBTTagCompound tile) {
        return new TemplateBlock(this.name, this.props, this.state, tile == null ? null : tile.copy(), this.water);
    }

    public TemplateBlock replacedBy(String modernState) {
        Map<String, String> p = new LinkedHashMap<String, String>();
        String n = ModernPalette.full(Flattening.parse(modernState.trim(), p));
        ModernPalette.Resolved r = ModernPalette.resolve(n, p, Integer.MAX_VALUE);
        return new TemplateBlock(n, p, r.state, r.tile, this.water || r.water);
    }

    @Override
    public String toString() {
        return this.name + this.props + " -> " + this.state;
    }
}

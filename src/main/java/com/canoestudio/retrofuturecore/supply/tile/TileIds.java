package com.canoestudio.retrofuturecore.supply.tile;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class TileIds {

    private static volatile Map<String, String> renames = Collections.emptyMap();
    private static volatile Map<String, java.util.function.Consumer<NBTTagCompound>> fixes = Collections.emptyMap();
    public static volatile int renamed;

    private TileIds() {
    }

    public static synchronized void put(ResourceLocation from, ResourceLocation to) {
        Map<String, String> next = new HashMap<String, String>(renames);
        next.put(from.toString(), to.toString());
        renames = Collections.unmodifiableMap(next);
    }

    public static synchronized void fix(ResourceLocation to, java.util.function.Consumer<NBTTagCompound> fix) {
        Map<String, java.util.function.Consumer<NBTTagCompound>> next = new HashMap<String, java.util.function.Consumer<NBTTagCompound>>(fixes);
        next.put(to.toString(), fix);
        fixes = Collections.unmodifiableMap(next);
    }

    public static Map<String, String> renames() {
        return renames;
    }

    public static void rename(NBTTagCompound nbt) {
        Map<String, String> map = renames;
        if (nbt == null || map.isEmpty()) {
            return;
        }
        String id = nbt.getString("id");
        if (id.isEmpty()) {
            return;
        }
        String to = map.get(id.indexOf(':') < 0 ? "minecraft:" + id : id);
        if (to != null) {
            nbt.setString("id", to);
            java.util.function.Consumer<NBTTagCompound> f = fixes.get(to);
            if (f != null) {
                f.accept(nbt);
            }
            if (renamed++ < 3) {
                RetroFutureCore.LOGGER.info("Supplied blocks: tile entity {} is now {}.", id, to);
            }
        }
    }
}

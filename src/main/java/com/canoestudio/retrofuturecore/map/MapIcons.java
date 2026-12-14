package com.canoestudio.retrofuturecore.map;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.MapDecoration;
import net.minecraftforge.common.util.EnumHelper;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class MapIcons {

    public static final int LIGHT_GRAY = 10066329;
    public static final int TRIAL_CHAMBERS_COLOR = 12741452;

    public interface Renderer {
        void draw(ResourceLocation sprite, MapDecoration decoration, int index);
    }

    private static final Map<String, MapDecoration.Type> BY_NAME = new LinkedHashMap<String, MapDecoration.Type>();
    private static final Map<MapDecoration.Type, ResourceLocation> SPRITES = new HashMap<MapDecoration.Type, ResourceLocation>();
    private static volatile Renderer renderer;

    private MapIcons() {
    }

    public static synchronized MapDecoration.Type get(String name, int mapColor) {
        MapDecoration.Type type = BY_NAME.get(name);
        if (type == null) {
            String constant = "BACKPORT_" + name.toUpperCase(Locale.ROOT);
            type = EnumHelper.addEnum(MapDecoration.Type.class, constant, new Class<?>[] {boolean.class, int.class},
                    true, mapColor);
            if (type == null) {
                throw new IllegalStateException("RetroFutureCore: cannot add map decoration " + constant);
            }
            BY_NAME.put(name, type);
            SPRITES.put(type, new ResourceLocation("retrofuturecore", "textures/map/decorations/" + name + ".png"));
        }
        return type;
    }

    public static synchronized MapDecoration.Type find(String name) {
        return BY_NAME.get(name);
    }

    public static synchronized ResourceLocation sprite(MapDecoration.Type type) {
        return SPRITES.get(type);
    }

    public static void setRenderer(Renderer r) {
        renderer = r;
    }

    public static boolean render(MapDecoration decoration, int index) {
        Renderer r = renderer;
        if (r == null) {
            return false;
        }
        ResourceLocation sprite = sprite(decoration.getType());
        if (sprite == null) {
            sprite = MapFacing.sprite(decoration.getType());
        }
        if (sprite == null) {
            return false;
        }
        r.draw(sprite, decoration, index);
        return true;
    }
}

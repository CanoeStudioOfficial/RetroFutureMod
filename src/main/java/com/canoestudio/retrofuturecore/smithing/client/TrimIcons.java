package com.canoestudio.retrofuturecore.smithing.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IResource;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class TrimIcons {

    static final ResourceLocation FILE = new ResourceLocation("retrofuturecore", "armor_trim_icons.json");
    static final String NONE = "none";
    static final String UNTRIMMABLE = "untrimmable";
    static final String AUTO = "auto";

    private static Map<ResourceLocation, String> byItem = new HashMap<ResourceLocation, String>();

    private TrimIcons() {
    }

    static void load() {
        Map<ResourceLocation, String> out = new HashMap<ResourceLocation, String>();
        try {
            for (IResource res : Minecraft.getMinecraft().getResourceManager().getAllResources(FILE)) {
                try (InputStreamReader in = new InputStreamReader(res.getInputStream(), StandardCharsets.UTF_8)) {
                    JsonObject root = new JsonParser().parse(in).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> e : root.entrySet()) {
                        if (!e.getKey().startsWith("_")) {
                            out.put(new ResourceLocation(e.getKey()), e.getValue().getAsString());
                        }
                    }
                } catch (Exception e) {
                    RetroFutureCore.LOGGER.warn("Armor trims: cannot read {} from {}", FILE, res.getResourcePackName(), e);
                }
            }
        } catch (java.io.IOException e) {
            // None anywhere.
        }
        byItem = out;
    }

    @Nullable
    public static String get(@Nullable ResourceLocation item) {
        String v = item == null ? null : byItem.get(item);
        return UNTRIMMABLE.equals(v) ? NONE : AUTO.equals(v) ? null : v;
    }

    public static boolean checked(@Nullable ResourceLocation item) {
        return item != null && byItem.containsKey(item);
    }

    static Collection<String> overlays() {
        LinkedHashSet<String> out = new LinkedHashSet<String>();
        for (String v : byItem.values()) {
            if (!NONE.equals(v) && !UNTRIMMABLE.equals(v) && !AUTO.equals(v)) {
                out.add(v);
            }
        }
        return out;
    }

    static ResourceLocation source(String name) {
        return new ResourceLocation(RetroFutureCore.MOD_ID, "textures/trims/items/fitted/" + name + ".png");
    }

    static ResourceLocation sprite(String name, ResourceLocation palette) {
        return new ResourceLocation(RetroFutureCore.MOD_ID, "trims/items/fitted/" + name + "_" + palette.getNamespace() + "_" + palette.getPath());
    }
}

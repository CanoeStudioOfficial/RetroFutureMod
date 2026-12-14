package com.canoestudio.retrofuturecore.client.modernpacks;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import net.minecraft.client.resources.data.PackMetadataSection;
import net.minecraft.client.resources.data.PackMetadataSectionSerializer;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class PackMeta {

    static final int OURS = 3;

    private PackMeta() {
    }

    static int format(JsonObject pack) {
        JsonElement f = pack.get("pack_format");
        if (f != null && f.isJsonPrimitive() && f.getAsJsonPrimitive().isNumber()) {
            return f.getAsInt();
        }
        int[] range = range(pack);
        return range == null ? -1 : range[0];
    }

    static int newest(JsonObject pack) {
        int newest = -1;
        JsonElement f = pack.get("pack_format");
        if (f != null && f.isJsonPrimitive() && f.getAsJsonPrimitive().isNumber()) {
            newest = f.getAsInt();
        }
        int[] range = range(pack);
        return range == null ? newest : Math.max(newest, range[1]);
    }

    @Nullable
    static int[] range(JsonObject o) {
        if (o.has("min_format") || o.has("max_format")) {
            int min = major(o.get("min_format"));
            int max = major(o.get("max_format"));
            if (min < 0) {
                min = max;
            }
            if (max < 0) {
                max = min;
            }
            return new int[] {min, max};
        }
        JsonElement s = o.has("supported_formats") ? o.get("supported_formats") : o.get("formats");
        return formats(s);
    }

    @Nullable
    private static int[] formats(@Nullable JsonElement s) {
        try {
            if (s == null) {
                return null;
            }
            if (s.isJsonPrimitive()) {
                return new int[] {s.getAsInt(), s.getAsInt()};
            }
            if (s.isJsonArray()) {
                JsonArray a = s.getAsJsonArray();
                if (a.size() == 0) {
                    return null;
                }
                return new int[] {a.get(0).getAsInt(), a.get(a.size() - 1).getAsInt()};
            }
            if (s.isJsonObject()) {
                JsonObject r = s.getAsJsonObject();
                return new int[] {r.get("min_inclusive").getAsInt(), r.get("max_inclusive").getAsInt()};
            }
        } catch (RuntimeException e) {
            // unreadable: no range
        }
        return null;
    }

    private static int major(@Nullable JsonElement e) {
        try {
            if (e == null) {
                return -1;
            }
            if (e.isJsonArray()) {
                return e.getAsJsonArray().size() == 0 ? -1 : e.getAsJsonArray().get(0).getAsInt();
            }
            return (int) e.getAsDouble();
        } catch (RuntimeException ex) {
            return -1;
        }
    }

    static List<String> overlays(JsonObject root, int format) {
        List<String> out = new ArrayList<>();
        try {
            JsonElement ov = root.get("overlays");
            if (ov == null || !ov.isJsonObject() || !ov.getAsJsonObject().has("entries")) {
                return out;
            }
            for (JsonElement e : ov.getAsJsonObject().getAsJsonArray("entries")) {
                if (!e.isJsonObject()) {
                    continue;
                }
                JsonObject entry = e.getAsJsonObject();
                int[] range = range(entry);
                JsonElement dir = entry.get("directory");
                if (range != null && dir != null && range[0] <= format && format <= range[1]) {
                    out.add(dir.getAsString());
                }
            }
        } catch (RuntimeException e) {
            // a broken overlays section applies none
        }
        return out;
    }

    static final class Serializer extends PackMetadataSectionSerializer {

        @Override
        public PackMetadataSection deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
            JsonObject o = json.getAsJsonObject();
            ITextComponent description = null;
            try {
                description = context.deserialize(o.get("description"), ITextComponent.class);
            } catch (RuntimeException e) {
                // a component 1.12.2 can't read: its text, if it has any
            }
            if (description == null) {
                JsonElement d = o.get("description");
                description = new TextComponentString(d != null && d.isJsonPrimitive() ? d.getAsString() : "");
            }
            int format = format(o);
            if (format < 0) {
                throw new JsonParseException("pack.mcmeta has no pack_format or min_format");
            }
            if (format > OURS && ModernPacks.enabled()) {
                format = OURS;
            }
            return new PackMetadataSection(description, format);
        }
    }
}

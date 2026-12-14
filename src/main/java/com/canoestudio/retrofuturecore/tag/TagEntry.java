package com.canoestudio.retrofuturecore.tag;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.util.Locale;

public final class TagEntry {

    public static final int ANY = -1;

    public final String id;
    public final boolean tag;
    public final boolean required;
    public final int meta;
    @Nullable
    public final String properties;
    public final String source;

    private TagEntry(String id, boolean tag, boolean required, int meta, @Nullable String properties, String source) {
        this.id = id;
        this.tag = tag;
        this.required = required;
        this.meta = meta;
        this.properties = properties;
        this.source = source;
    }

    public static TagEntry parse(String text, boolean required, String source) {
        String s = text.trim();
        boolean tag = s.startsWith("#");
        if (tag) {
            s = s.substring(1);
        }
        int meta = ANY;
        String props = null;
        int bracket = s.indexOf('[');
        int at = s.indexOf('@');
        if (bracket >= 0) {
            if (!s.endsWith("]")) {
                throw new IllegalArgumentException("unclosed [ in " + text);
            }
            props = s.substring(bracket + 1, s.length() - 1).trim();
            s = s.substring(0, bracket);
        } else if (at >= 0) {
            String m = s.substring(at + 1).trim();
            meta = "*".equals(m) ? ANY : Integer.parseInt(m);
            if (meta < ANY) {
                throw new IllegalArgumentException("negative metadata in " + text);
            }
            s = s.substring(0, at);
        }
        if (tag && (meta != ANY || props != null)) {
            throw new IllegalArgumentException("a tag reference takes no metadata: " + text);
        }
        s = s.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) {
            throw new IllegalArgumentException("empty id");
        }
        String id = s.indexOf(':') < 0 ? "minecraft:" + s : s;
        return new TagEntry(id, tag, required, meta, props == null || props.isEmpty() ? null : props, source);
    }

    public static TagEntry read(JsonElement e, String source) {
        if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            boolean required = !o.has("required") || o.get("required").getAsBoolean();
            return parse(o.get("id").getAsString(), required, source);
        }
        return parse(e.getAsString(), true, source);
    }

    @Override
    public String toString() {
        return (this.tag ? "#" : "") + this.id + (this.meta != ANY ? "@" + this.meta : "")
                + (this.properties != null ? "[" + this.properties + "]" : "");
    }
}

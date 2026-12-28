package com.canoestudio.retrofuturecore.compat.crafttweaker;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import crafttweaker.api.data.DataBool;
import crafttweaker.api.data.DataByte;
import crafttweaker.api.data.DataByteArray;
import crafttweaker.api.data.DataDouble;
import crafttweaker.api.data.DataFloat;
import crafttweaker.api.data.DataInt;
import crafttweaker.api.data.DataIntArray;
import crafttweaker.api.data.DataList;
import crafttweaker.api.data.DataLong;
import crafttweaker.api.data.DataLongArray;
import crafttweaker.api.data.DataMap;
import crafttweaker.api.data.DataShort;
import crafttweaker.api.data.DataString;
import crafttweaker.api.data.IData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Converts between CraftTweaker's {@link IData} (what a script writes as {@code {"key": value}}) and Gson JSON. */
final class CtJson {

    private CtJson() {
    }

    static JsonElement fromData(@Nullable IData data) {
        if (data == null) {
            return JsonNull.INSTANCE;
        }
        if (data instanceof DataMap) {
            JsonObject o = new JsonObject();
            Map<String, IData> map = data.asMap();
            if (map != null) {
                for (Map.Entry<String, IData> e : map.entrySet()) {
                    o.add(e.getKey(), fromData(e.getValue()));
                }
            }
            return o;
        }
        if (data instanceof DataList) {
            JsonArray a = new JsonArray();
            List<IData> list = data.asList();
            if (list != null) {
                for (IData v : list) {
                    a.add(fromData(v));
                }
            }
            return a;
        }
        if (data instanceof DataString) {
            return new JsonPrimitive(data.asString());
        }
        if (data instanceof DataBool) {
            return new JsonPrimitive(data.asBool());
        }
        if (data instanceof DataByte || data instanceof DataShort || data instanceof DataInt) {
            return new JsonPrimitive(data.asInt());
        }
        if (data instanceof DataLong) {
            return new JsonPrimitive(data.asLong());
        }
        if (data instanceof DataFloat || data instanceof DataDouble) {
            return new JsonPrimitive(data.asDouble());
        }
        if (data instanceof DataIntArray) {
            JsonArray a = new JsonArray();
            for (int i : data.asIntArray()) {
                a.add(i);
            }
            return a;
        }
        if (data instanceof DataByteArray) {
            JsonArray a = new JsonArray();
            for (byte b : data.asByteArray()) {
                a.add(b);
            }
            return a;
        }
        if (data instanceof DataLongArray) {
            JsonArray a = new JsonArray();
            for (long l : data.asLongArray()) {
                a.add(l);
            }
            return a;
        }
        return new JsonPrimitive(data.asString());
    }

    static IData toData(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return DataMap.EMPTY;
        }
        if (json.isJsonObject()) {
            Map<String, IData> map = new LinkedHashMap<String, IData>();
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject().entrySet()) {
                map.put(e.getKey(), toData(e.getValue()));
            }
            return new DataMap(map, false);
        }
        if (json.isJsonArray()) {
            List<IData> list = new ArrayList<IData>();
            for (JsonElement e : json.getAsJsonArray()) {
                list.add(toData(e));
            }
            return new DataList(list, false);
        }
        JsonPrimitive p = json.getAsJsonPrimitive();
        if (p.isBoolean()) {
            return new DataBool(p.getAsBoolean());
        }
        if (p.isString()) {
            return new DataString(p.getAsString());
        }
        double d = p.getAsDouble();
        if (d == Math.rint(d) && Math.abs(d) <= Integer.MAX_VALUE) {
            return new DataInt((int) d);
        }
        return new DataFloat((float) d);
    }

    /** @return a list of conditions/functions as a JSON array; entries that are not JSON objects are left out */
    static JsonArray array(@Nullable IData[] list) {
        JsonArray out = new JsonArray();
        if (list == null) {
            return out;
        }
        for (IData data : list) {
            if (data == null) {
                continue;
            }
            JsonElement el = fromData(data);
            if (el.isJsonObject()) {
                out.add(el);
            }
        }
        return out;
    }

    /** @return JSON text as an element, or null when it does not parse */
    @Nullable
    static JsonElement parse(String json) {
        try {
            return new JsonParser().parse(json);
        } catch (RuntimeException e) {
            return null;
        }
    }

    /** A JSON-like map for the condition and function factories: alternating keys and values (String, Number, Boolean, IData, IData[]). */
    static IData map(Object... pairs) {
        Map<String, IData> map = new LinkedHashMap<String, IData>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            map.put((String) pairs[i], value(pairs[i + 1]));
        }
        return new DataMap(map, false);
    }

    private static IData value(@Nullable Object v) {
        if (v == null) {
            return DataMap.EMPTY;
        }
        if (v instanceof IData) {
            return (IData) v;
        }
        if (v instanceof String) {
            return new DataString((String) v);
        }
        if (v instanceof Boolean) {
            return new DataBool((Boolean) v);
        }
        if (v instanceof Integer) {
            return new DataInt((Integer) v);
        }
        if (v instanceof Long) {
            return new DataLong((Long) v);
        }
        if (v instanceof Float) {
            return new DataFloat((Float) v);
        }
        if (v instanceof Double) {
            return new DataDouble((Double) v);
        }
        if (v instanceof IData[]) {
            List<IData> list = new ArrayList<IData>();
            for (IData d : (IData[]) v) {
                list.add(d);
            }
            return new DataList(list, false);
        }
        if (v instanceof String[]) {
            List<IData> list = new ArrayList<IData>();
            for (String s : (String[]) v) {
                list.add(new DataString(s));
            }
            return new DataList(list, false);
        }
        return new DataString(String.valueOf(v));
    }

    /** A number, or a {@code {min, max}} range when the ends differ. */
    static IData range(float min, float max) {
        if (min == max) {
            return min == Math.rint(min) ? new DataInt((int) min) : new DataFloat(min);
        }
        return map("min", min, "max", max);
    }
}

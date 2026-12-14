package com.canoestudio.retrofuturecore.supply.tile;

import com.canoestudio.retrofuturecore.structure.ModernItems;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTPrimitive;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class ModernTileData {

    public static final int COMPONENTS_AS_NBT = 4325;

    private ModernTileData() {
    }

    public static void upgrade(NBTTagCompound tile, @Nullable TileEntity te, int dataVersion) {
        items(tile);
        if (te instanceof TileEntitySign || tile.hasKey("front_text", Constants.NBT.TAG_COMPOUND)) {
            sign(tile, dataVersion);
        }
        bees(tile);
        sherds(tile);
    }

    public static void sherds(NBTTagCompound tile) {
        if (!tile.hasKey("sherds", Constants.NBT.TAG_LIST)) {
            return;
        }
        NBTTagList list = tile.getTagList("sherds", Constants.NBT.TAG_STRING);
        NBTTagList out = new NBTTagList();
        for (int i = 0; i < list.tagCount(); i++) {
            out.appendTag(new NBTTagString(sherd(list.getStringTagAt(i))));
        }
        tile.setTag("sherds", out);
    }

    public static String sherd(String id) {
        ResourceLocation rl = new ResourceLocation(id);
        if (ForgeRegistries.ITEMS.containsKey(rl)) {
            return rl.toString();
        }
        ResourceLocation tnt = new ResourceLocation("retrofuturetrailsandtales", rl.getPath());
        if (ForgeRegistries.ITEMS.containsKey(tnt)) {
            return tnt.toString();
        }
        ItemStack s = ModernItems.stack(rl.toString());
        return !s.isEmpty() && s.getItem().getRegistryName() != null ? s.getItem().getRegistryName().toString() : id;
    }

    public static void beeIds(NBTTagCompound tile) {
        NBTTagList bees = tile.getTagList("Bees", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < bees.tagCount(); i++) {
            NBTTagCompound e = bees.getCompoundTagAt(i).getCompoundTag("EntityData");
            if (e.hasKey("id", Constants.NBT.TAG_STRING)) {
                e.setString("id", com.canoestudio.retrofuturecore.structure.ModernPalette.entity(e.getString("id")));
            }
        }
    }

    private static void bees(NBTTagCompound tile) {
        if (tile.hasKey("bees", Constants.NBT.TAG_LIST) && !tile.hasKey("Bees")) {
            NBTTagList in = tile.getTagList("bees", Constants.NBT.TAG_COMPOUND);
            NBTTagList out = new NBTTagList();
            for (int i = 0; i < in.tagCount(); i++) {
                NBTTagCompound b = in.getCompoundTagAt(i);
                NBTTagCompound o = new NBTTagCompound();
                NBTTagCompound entity = b.getCompoundTag("entity_data").copy();
                if (entity.hasKey("id", Constants.NBT.TAG_STRING)) {
                    entity.setString("id", com.canoestudio.retrofuturecore.structure.ModernPalette.entity(entity.getString("id")));
                }
                o.setTag("EntityData", entity);
                o.setInteger("TicksInHive", b.getInteger("ticks_in_hive"));
                o.setInteger("MinOccupationTicks", b.getInteger("min_ticks_in_hive"));
                out.appendTag(o);
            }
            tile.setTag("Bees", out);
        }
        if (tile.hasKey("flower_pos", Constants.NBT.TAG_INT_ARRAY) && !tile.hasKey("FlowerPos")) {
            int[] p = tile.getIntArray("flower_pos");
            if (p.length == 3) {
                NBTTagCompound pos = new NBTTagCompound();
                pos.setInteger("X", p[0]);
                pos.setInteger("Y", p[1]);
                pos.setInteger("Z", p[2]);
                tile.setTag("FlowerPos", pos);
            }
        }
    }

    // ---- items

    private static void items(NBTTagCompound tag) {
        if (tag.hasKey("Items", Constants.NBT.TAG_LIST)) {
            NBTTagList items = tag.getTagList("Items", Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < items.tagCount(); i++) {
                stack(items.getCompoundTagAt(i));
            }
        }
        for (String key : new String[] {"Item", "item", "Book", "RecordItem"}) {
            if (tag.hasKey(key, Constants.NBT.TAG_COMPOUND)) {
                stack(tag.getCompoundTag(key));
            }
        }
    }

    public static void stack(NBTTagCompound stack) {
        if (!stack.hasKey("Count") && stack.hasKey("count")) {
            stack.setByte("Count", (byte) stack.getInteger("count"));
        }
        if (!stack.hasKey("Count") && stack.hasKey("id")) {
            // 1.20.5 leaves a count of one out.
            stack.setByte("Count", (byte) 1);
        }
        if (!stack.hasKey("Slot") && stack.hasKey("slot")) {
            stack.setByte("Slot", (byte) stack.getInteger("slot"));
        }
        String id = stack.getString("id");
        if (id.isEmpty()) {
            return;
        }
        ResourceLocation rl = new ResourceLocation(id);
        Item item = ForgeRegistries.ITEMS.containsKey(rl) ? ForgeRegistries.ITEMS.getValue(rl) : null;
        if (item != null && item != net.minecraft.init.Items.AIR) {
            return;
        }
        ItemStack legacy = ModernItems.stack(rl.toString());
        if (!legacy.isEmpty() && legacy.getItem().getRegistryName() != null) {
            stack.setString("id", legacy.getItem().getRegistryName().toString());
            if (!stack.hasKey("Damage")) {
                stack.setShort("Damage", (short) legacy.getMetadata());
            }
        }
    }

    // ---- signs

    private static void sign(NBTTagCompound tile, int dataVersion) {
        NBTTagCompound data = tile.getCompoundTag("ForgeData");
        if (tile.hasKey("front_text", Constants.NBT.TAG_COMPOUND)) {
            NBTTagCompound front = tile.getCompoundTag("front_text");
            NBTTagCompound back = tile.getCompoundTag("back_text");
            if (!tile.hasKey("Text1", Constants.NBT.TAG_STRING)) {
                String[] lines = messages(front, dataVersion);
                for (int i = 0; i < 4; i++) {
                    tile.setString("Text" + (i + 1), lines[i]);
                }
            }
            color(data, front.getString("color"));
            NBTTagCompound sides = new NBTTagCompound();
            NBTTagCompound f = new NBTTagCompound();
            f.setBoolean("has_glowing_text", front.getBoolean("has_glowing_text"));
            sides.setTag("front_text", f);
            NBTTagCompound b = new NBTTagCompound();
            NBTTagList msgs = new NBTTagList();
            for (String line : messages(back, dataVersion)) {
                msgs.appendTag(new NBTTagString(line));
            }
            b.setTag("messages", msgs);
            b.setString("color", back.getString("color").isEmpty() ? "black" : back.getString("color"));
            b.setBoolean("has_glowing_text", back.getBoolean("has_glowing_text"));
            sides.setTag("back_text", b);
            sides.setBoolean("is_waxed", tile.getBoolean("is_waxed"));
            NBTTagCompound caps = tile.getCompoundTag("ForgeCaps");
            if (!caps.hasKey(SuppliedSigns.SIDES_KEY)) {
                caps.setTag(SuppliedSigns.SIDES_KEY, sides);
                tile.setTag("ForgeCaps", caps);
            }
        } else if (tile.hasKey("Color", Constants.NBT.TAG_STRING)) {
            color(data, tile.getString("Color"));
        }
        if (!data.isEmpty()) {
            tile.setTag("ForgeData", data);
        }
    }

    private static void color(NBTTagCompound forgeData, String dye) {
        if (!dye.isEmpty() && !"black".equals(dye) && !forgeData.hasKey(SuppliedSigns.COLOR_KEY)) {
            forgeData.setString(SuppliedSigns.COLOR_KEY, dye);
        }
    }

    public static String[] messages(NBTTagCompound side, int dataVersion) {
        String[] out = {"\"\"", "\"\"", "\"\"", "\"\""};
        NBTBase raw = side.getTag("messages");
        if (!(raw instanceof NBTTagList)) {
            return out;
        }
        NBTTagList list = (NBTTagList) raw;
        for (int i = 0; i < 4 && i < list.tagCount(); i++) {
            out[i] = json(list.get(i), dataVersion);
        }
        return out;
    }

    static String json(NBTBase message, int dataVersion) {
        if (message instanceof NBTTagString) {
            String s = ((NBTTagString) message).getString();
            if (dataVersion > 0 && dataVersion < COMPONENTS_AS_NBT) {
                return readable(s) ? s : ITextComponent.Serializer.componentToJson(new TextComponentString(s));
            }
            return ITextComponent.Serializer.componentToJson(new TextComponentString(s));
        }
        if (message instanceof NBTTagCompound && ((NBTTagCompound) message).getSize() == 1 && ((NBTTagCompound) message).hasKey("")) {
            // 1.21.5 wraps each entry of a list of mixed types as {"": entry}.
            return json(((NBTTagCompound) message).getTag(""), dataVersion);
        }
        JsonElement e = toJson(message);
        String s = e.toString();
        return readable(s) ? s : "\"\"";
    }

    private static boolean readable(String json) {
        try {
            return ITextComponent.Serializer.jsonToComponent(json) != null;
        } catch (RuntimeException e) {
            return false;
        }
    }

    static JsonElement toJson(NBTBase tag) {
        if (tag instanceof NBTTagCompound) {
            NBTTagCompound c = (NBTTagCompound) tag;
            JsonObject o = new JsonObject();
            for (String k : c.getKeySet()) {
                NBTBase v = c.getTag(k);
                if (v.getId() == Constants.NBT.TAG_BYTE && isFlag(k)) {
                    o.addProperty(k, ((NBTPrimitive) v).getByte() != 0);
                } else {
                    o.add(k, toJson(v));
                }
            }
            return o;
        }
        if (tag instanceof NBTTagList) {
            NBTTagList l = (NBTTagList) tag;
            JsonArray a = new JsonArray();
            for (int i = 0; i < l.tagCount(); i++) {
                a.add(toJson(l.get(i)));
            }
            return a;
        }
        if (tag instanceof NBTTagString) {
            return new JsonPrimitive(((NBTTagString) tag).getString());
        }
        if (tag instanceof NBTPrimitive) {
            return new JsonPrimitive(((NBTPrimitive) tag).getDouble());
        }
        return new JsonParser().parse("\"\"");
    }

    private static boolean isFlag(String key) {
        return "bold".equals(key) || "italic".equals(key) || "underlined".equals(key) || "strikethrough".equals(key)
                || "obfuscated".equals(key) || "interpret".equals(key);
    }
}

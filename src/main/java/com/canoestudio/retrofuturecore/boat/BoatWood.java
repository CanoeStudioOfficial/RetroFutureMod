package com.canoestudio.retrofuturecore.boat;

import net.minecraft.entity.item.EntityBoat;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class BoatWood {

    private static final Map<String, BoatWood> BY_ID = new LinkedHashMap<String, BoatWood>();

    static {
        for (final EntityBoat.Type type : EntityBoat.Type.values()) {
            String n = type.getName();
            BoatWood w = new BoatWood("minecraft:" + n, type, n, () -> new ItemStack(Blocks.PLANKS, 1, type.getMetadata()), false);
            w.boatTexture = new ResourceLocation("textures/entity/boat/boat_" + n + ".png");
            BY_ID.put(w.id, w);
        }
    }

    public final String id;
    @Nullable
    public final EntityBoat.Type vanilla;
    public final String name;
    public final boolean raft;
    private final Supplier<ItemStack> planks;

    @Nullable
    private ResourceLocation boatTexture;
    @Nullable
    private ResourceLocation chestBoatTexture;
    @Nullable
    private Item boatItem;
    @Nullable
    private Item chestBoatItem;

    private BoatWood(String id, @Nullable EntityBoat.Type vanilla, String name, Supplier<ItemStack> planks, boolean raft) {
        this.id = id;
        this.vanilla = vanilla;
        this.name = name;
        this.planks = planks;
        this.raft = raft;
    }

    public static synchronized BoatWood register(ResourceLocation id, Supplier<ItemStack> planks, boolean raft) {
        BoatWood wood = BY_ID.get(id.toString());
        if (wood == null) {
            wood = new BoatWood(id.toString(), null, id.getPath(), planks, raft);
            BY_ID.put(wood.id, wood);
        }
        return wood;
    }

    public static BoatWood get(String id) {
        BoatWood wood = find(id);
        return wood != null ? wood : BY_ID.get("minecraft:oak");
    }

    @Nullable
    public static synchronized BoatWood find(String id) {
        BoatWood wood = BY_ID.get(id);
        if (wood != null || id.isEmpty() || id.indexOf(':') >= 0) {
            return wood;
        }
        for (BoatWood w : BY_ID.values()) {
            if (w.vanilla == null && w.name.equals(id)) {
                if (wood != null) {
                    return null;
                }
                wood = w;
            }
        }
        return wood;
    }

    public static BoatWood of(EntityBoat.Type type) {
        return BY_ID.get("minecraft:" + type.getName());
    }

    public static synchronized List<BoatWood> all() {
        return Collections.unmodifiableList(new ArrayList<BoatWood>(BY_ID.values()));
    }

    public BoatWood setTextures(@Nullable ResourceLocation boat, @Nullable ResourceLocation chestBoat) {
        if (boat != null) {
            this.boatTexture = boat;
        }
        if (chestBoat != null) {
            this.chestBoatTexture = chestBoat;
        }
        return this;
    }

    public BoatWood setBoatItem(Item item) {
        this.boatItem = item;
        return this;
    }

    public BoatWood setChestBoatItem(Item item) {
        this.chestBoatItem = item;
        return this;
    }

    @Nullable
    public Item boatItem() {
        // Vanilla's items are read late: this class may load while items are being registered, before Items has.
        return this.boatItem == null && this.vanilla != null ? vanillaBoat(this.vanilla) : this.boatItem;
    }

    @Nullable
    public Item chestBoatItem() {
        return this.chestBoatItem;
    }

    @Nullable
    public ResourceLocation boatTexture() {
        return this.boatTexture;
    }

    @Nullable
    public ResourceLocation chestBoatTexture() {
        return this.chestBoatTexture;
    }

    public ItemStack planks() {
        ItemStack s = this.planks.get();
        return s == null ? ItemStack.EMPTY : s;
    }

    @Override
    public String toString() {
        return this.id;
    }

    static Item vanillaBoat(EntityBoat.Type type) {
        switch (type) {
            case SPRUCE:
                return Items.SPRUCE_BOAT;
            case BIRCH:
                return Items.BIRCH_BOAT;
            case JUNGLE:
                return Items.JUNGLE_BOAT;
            case ACACIA:
                return Items.ACACIA_BOAT;
            case DARK_OAK:
                return Items.DARK_OAK_BOAT;
            default:
                return Items.BOAT;
        }
    }
}

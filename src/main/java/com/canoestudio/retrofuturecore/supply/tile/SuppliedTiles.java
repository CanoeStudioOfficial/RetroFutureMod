package com.canoestudio.retrofuturecore.supply.tile;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.supply.SuppliedBlocks;
import com.canoestudio.retrofuturecore.supply.SuppliedTable;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.registry.RegistryNamespaced;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.registry.GameRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public final class SuppliedTiles {

    public static final class Kind {
        public final ResourceLocation core;
        public final ResourceLocation owner;
        public final Class<? extends TileEntity> tile;

        Kind(String owner, String ownerId, Class<? extends TileEntity> tile) {
            this.core = new ResourceLocation(RetroFutureCore.MOD_ID, RetroFutureCore.MOD_ID.equals(owner) ? "supplied/" + ownerId
                    : "supplied/" + owner + "/" + ownerId);
            this.owner = new ResourceLocation(owner, ownerId);
            this.tile = tile;
        }
    }

    private static final Map<String, Kind> KINDS = new LinkedHashMap<String, Kind>();

    static {
        kind("retrofuturevillageandpillage", "wood_sign", SuppliedSigns.TileVillage.class);
        kind("retrofuturenetherupdate", "nether_sign", SuppliedSigns.TileNether.class);
        kind("retrofuturethewildupdate", "mangrove_sign", SuppliedSigns.TileMangrove.class);
        kind("retrofuturetrailsandtales", "sign", SuppliedSigns.TileTrails.class);
        kind("retrofuturetrickytrials", "sign", SuppliedSigns.TileTricky.class);
        kind("retrofuturegamedrops", "sign", SuppliedSigns.TileDrops.class);
        kind("retrofuturetrailsandtales", "hanging_sign", SuppliedSigns.TileHanging.class);
        // Hanging signs no backport has (pale oak): Core's alone, never renamed.
        kind(RetroFutureCore.MOD_ID, "hanging_sign", SuppliedSigns.TileHangingCore.class);
        kind("retrofuturevillageandpillage", "barrel", SuppliedContainers.BarrelTile.class);
        kind("retrofuturevillageandpillage", "smoker", SuppliedContainers.SmokerTile.class);
        kind("retrofuturevillageandpillage", "blast_furnace", SuppliedContainers.BlastFurnaceTile.class);
        kind("retrofuturevillageandpillage", "lectern", SuppliedFurniture.LecternTile.class);
        kind("retrofuturevillageandpillage", "bell", SuppliedFurniture.BellTile.class);
        kind("retrofuturebuzzybees", "beehive", SuppliedFurniture.HiveTile.class);
        kind("retrofuturetrailsandtales", "chiseled_bookshelf", SuppliedFurniture.BookshelfTile.class);
        kind("retrofuturetrickytrials", "shelf", SuppliedFurniture.ShelfTile.class);
        kind("retrofuturetrailsandtales", "decorated_pot", SuppliedArchaeology.PotTile.class);
        kind("retrofuturetrailsandtales", "brushable_block", SuppliedArchaeology.BrushableTile.class);
        kind("retrofuturetrickytrials", "copper_chest", SuppliedContainers.CopperChestTile.class);
        kind("retrofuturenetherupdate", "soul_campfire", SuppliedLights.SoulCampfireTile.class);
    }

    private static boolean registered;

    private SuppliedTiles() {
    }

    private static void kind(String owner, String ownerId, Class<? extends TileEntity> tile) {
        Kind k = new Kind(owner, ownerId, tile);
        KINDS.put(k.owner.toString(), k);
    }

    public static Map<String, Kind> kinds() {
        return Collections.unmodifiableMap(KINDS);
    }

    public static boolean handles(String shape) {
        switch (shape) {
            case "sign":
            case "wall_sign":
            case "hanging_sign":
            case "wall_hanging_sign":
            case "barrel":
            case "furnace":
            case "lectern":
            case "bell":
            case "beehive":
            case "chiseled_bookshelf":
            case "shelf":
            case "decorated_pot":
            case "brushable":
            case "copper_chest":
            case "campfire":
            case "torch":
                return true;
            default:
                return false;
        }
    }

    @Nullable
    public static Kind kindOf(SuppliedTable.Row row) {
        String owner;
        String id;
        switch (row.shape) {
            case "sign":
            case "wall_sign":
                owner = row.owner == null ? "retrofuturetrailsandtales" : row.owner;
                id = "retrofuturevillageandpillage".equals(owner) ? "wood_sign" : "retrofuturenetherupdate".equals(owner) ? "nether_sign"
                        : "retrofuturethewildupdate".equals(owner) ? "mangrove_sign" : "sign";
                break;
            case "hanging_sign":
            case "wall_hanging_sign":
                owner = row.owner == null ? RetroFutureCore.MOD_ID : "retrofuturetrailsandtales";
                id = "hanging_sign";
                break;
            case "furnace":
                owner = "retrofuturevillageandpillage";
                id = row.name;
                break;
            case "beehive":
                owner = "retrofuturebuzzybees";
                id = "beehive";
                break;
            case "brushable":
                owner = "retrofuturetrailsandtales";
                id = "brushable_block";
                break;
            case "campfire":
                owner = "retrofuturenetherupdate";
                id = "soul_campfire";
                break;
            case "torch":
                return null;
            default:
                owner = row.owner;
                id = row.shape;
        }
        return owner == null ? null : KINDS.get(owner + ":" + id);
    }

    // ---- blocks

    @Nullable
    public static Block create(SuppliedTable.Row row, SoundType sound) {
        Kind kind = kindOf(row);
        Block b;
        switch (row.shape) {
            case "sign":
                b = "retrofuturetrickytrials".equals(row.owner) ? new SuppliedSigns.Standing(supplier(kind))
                        : new SuppliedSigns.WetStanding(supplier(kind));
                break;
            case "wall_sign":
                b = "retrofuturetrickytrials".equals(row.owner) ? new SuppliedSigns.Wall(supplier(kind)) : new SuppliedSigns.WetWall(supplier(kind));
                break;
            case "hanging_sign":
                b = new SuppliedSigns.Ceiling(sound, row.owner != null);
                break;
            case "wall_hanging_sign":
                b = new SuppliedSigns.WallHanging(sound, row.owner != null);
                break;
            case "barrel":
                b = new SuppliedContainers.Barrel();
                break;
            case "furnace":
                b = new SuppliedContainers.Furnace("smoker".equals(row.name));
                break;
            case "copper_chest":
                b = new SuppliedContainers.CopperChest(SuppliedContainers.stage(row.name), color(row.mapColor));
                break;
            case "lectern":
                b = new SuppliedFurniture.Lectern();
                break;
            case "bell":
                b = new SuppliedFurniture.Bell();
                break;
            case "beehive":
                b = new SuppliedFurniture.Hive();
                break;
            case "chiseled_bookshelf":
                b = new SuppliedFurniture.Bookshelf();
                break;
            case "shelf":
                b = new SuppliedFurniture.Shelf();
                break;
            case "decorated_pot":
                b = new SuppliedArchaeology.Pot();
                break;
            case "brushable":
                b = new SuppliedArchaeology.Brushable(row.name.contains("gravel") ? Material.GROUND : Material.SAND, color(row.mapColor));
                break;
            case "campfire":
                b = new SuppliedLights.SoulCampfire();
                break;
            case "torch":
                b = new SuppliedLights.Torch(row.name.startsWith("soul"));
                break;
            default:
                return null;
        }
        // Block.setSoundType is protected; the field is what it sets.
        ObfuscationReflectionHelper.setPrivateValue(Block.class, b, sound, "field_149762_H");
        return b;
    }

    private static MapColor color(int id) {
        MapColor c = id >= 0 && id < MapColor.COLORS.length ? MapColor.COLORS[id] : null;
        return c == null ? MapColor.STONE : c;
    }

    private static java.util.function.Supplier<SuppliedSigns.Tile> supplier(@Nullable Kind kind) {
        Class<? extends TileEntity> c = kind == null ? SuppliedSigns.TileTrails.class : kind.tile;
        return () -> {
            try {
                return (SuppliedSigns.Tile) c.newInstance();
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        };
    }

    @Nullable
    public static Item item(SuppliedTable.Row row, Block block, Function<String, Block> blocks) {
        switch (row.shape) {
            case "sign": {
                Block wall = blocks.apply(row.name.substring(0, row.name.length() - "_sign".length()) + "_wall_sign");
                return wall instanceof SuppliedSigns.Wall ? new SuppliedSigns.SignItem((SuppliedSigns.Standing) block, (SuppliedSigns.Wall) wall) : NO_ITEM;
            }
            case "hanging_sign": {
                Block wall = blocks.apply(row.name.substring(0, row.name.length() - "_hanging_sign".length()) + "_wall_hanging_sign");
                return wall instanceof SuppliedSigns.WallHanging
                        ? new SuppliedSigns.HangingItem((SuppliedSigns.Ceiling) block, (SuppliedSigns.WallHanging) wall) : NO_ITEM;
            }
            case "wall_sign":
            case "wall_hanging_sign":
                return NO_ITEM;
            case "decorated_pot":
                return new SuppliedArchaeology.PotItem((SuppliedArchaeology.Pot) block);
            default:
                return null;
        }
    }

    public static final Item NO_ITEM = new Item();

    @Nullable
    public static String floorOf(SuppliedTable.Row row) {
        return "wall_sign".equals(row.shape) || "wall_hanging_sign".equals(row.shape) ? row.drop : null;
    }

    @Nullable
    public static NBTTagCompound tileFromProps(Block block, Map<String, String> props) {
        if (block instanceof SuppliedSigns.Ceiling && props.containsKey("attached")) {
            NBTTagCompound t = new NBTTagCompound();
            t.setBoolean("Attached", "true".equals(props.get("attached")));
            return t;
        }
        if (block instanceof SuppliedFurniture.Hive && props.containsKey("honey_level")) {
            NBTTagCompound t = new NBTTagCompound();
            try {
                t.setInteger("HoneyLevel", Integer.parseInt(props.get("honey_level")));
            } catch (NumberFormatException e) {
                return null;
            }
            return t;
        }
        return null;
    }

    // ---- tile ids

    public static synchronized void registerTiles() {
        if (registered) {
            return;
        }
        registered = true;
        for (Kind k : KINDS.values()) {
            GameRegistry.registerTileEntity(k.tile, k.core);
        }
    }

    public static void renames() {
        RegistryNamespaced<ResourceLocation, Class<? extends TileEntity>> reg = registry();
        Map<Kind, Boolean> supplies = new LinkedHashMap<Kind, Boolean>();
        for (Map.Entry<String, Block> e : SuppliedBlocks.blocks().entrySet()) {
            SuppliedTable.Row row = SuppliedTable.rows().get(e.getKey());
            Kind k = row == null ? null : kindOf(row);
            if (k != null) {
                supplies.put(k, Boolean.TRUE);
            }
        }
        List<String> log = new ArrayList<String>();
        for (Kind k : KINDS.values()) {
            if (RetroFutureCore.MOD_ID.equals(k.owner.getNamespace())) {
                continue;
            }
            boolean ownerTile = Loader.isModLoaded(k.owner.getNamespace()) && reg != null && reg.getObject(k.owner) != null
                    && reg.getObject(k.owner) != k.tile;
            if (!ownerTile) {
                TileIds.put(k.owner, k.core);
                log.add(k.owner + " > Core's");
            } else if (!supplies.containsKey(k)) {
                TileIds.put(k.core, k.owner);
                log.add("Core's > " + k.owner);
                if (k.tile == SuppliedArchaeology.PotTile.class) {
                    TileIds.fix(k.owner, ModernTileData::sherds);
                } else if (k.tile == SuppliedFurniture.HiveTile.class) {
                    TileIds.fix(k.owner, ModernTileData::beeIds);
                }
            }
        }
        RetroFutureCore.LOGGER.debug("Supplied tiles: {}", log);
    }

    @Nullable
    private static RegistryNamespaced<ResourceLocation, Class<? extends TileEntity>> registry() {
        try {
            return ObfuscationReflectionHelper.getPrivateValue(TileEntity.class, null, "field_190562_f");
        } catch (RuntimeException e) {
            return null;
        }
    }
}

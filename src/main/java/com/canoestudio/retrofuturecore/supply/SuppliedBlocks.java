package com.canoestudio.retrofuturecore.supply;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.ModernBlockScan;
import com.canoestudio.retrofuturecore.structure.ModernPalette;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class SuppliedBlocks {

    private static final Map<String, Block> BLOCKS = new LinkedHashMap<String, Block>();
    private static final Map<Block, Item> ITEMS = new java.util.HashMap<Block, Item>();
    public static volatile int remapped;

    private SuppliedBlocks() {
    }

    @Nullable
    public static synchronized Block block(String path) {
        return BLOCKS.get(path);
    }

    public static synchronized Map<String, Block> blocks() {
        return Collections.unmodifiableMap(new LinkedHashMap<String, Block>(BLOCKS));
    }

    public static File listFile() {
        return new File(Loader.instance().getConfigDir(), "retrofuturecore/supplied_blocks.txt");
    }

    // ---- registering

    public static final class Late {
        private Late() {
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void registerBlocks(RegistryEvent.Register<Block> event) {
            SuppliedBlocks.registerBlocks(event);
        }
    }

    public static void subscribeLate() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(Late.class);
    }

    static synchronized void registerBlocks(RegistryEvent.Register<Block> event) {
        long start = System.nanoTime();
        BLOCKS.clear();
        // Since 1.6.0: every supplied tile's id, in every game (supply/tile/SuppliedTiles).
        com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles.registerTiles();
        Set<String> listed = readList();
        Map<String, ModernBlockScan.Use> used = ModernBlockScan.uses();
        Set<String> kept = new LinkedHashSet<String>(listed);
        int owned = 0;
        for (SuppliedTable.Row row : SuppliedTable.rows().values()) {
            boolean wanted = listed.contains(row.name) || used.containsKey("minecraft:" + row.name) || wantedWith(row, listed, used);
            if (!wanted) {
                continue;
            }
            if (com.canoestudio.retrofuturecore.shared.SharedBlocks.registers(row.name)) {
                // Core has the real block under this very name (shared/SharedBlocks): no copy.
                owned++;
                continue;
            }
            if (ownerHas(row)) {
                owned++;
                continue;
            }
            if (!listed.contains(row.name) && providedElsewhere(row)) {
                continue;
            }
            Block block = SuppliedShapes.create(row);
            name(block, row.name);
            event.getRegistry().register(block);
            BLOCKS.put(row.name, block);
            if (block instanceof SuppliedShapes.Slab) {
                Block full = SuppliedShapes.doubleSlab(row, (SuppliedShapes.Slab) block);
                name(full, row.doubleSlab());
                event.getRegistry().register(full);
                BLOCKS.put(row.doubleSlab(), full);
            }
            kept.add(row.name);
        }
        if (!kept.equals(listed)) {
            writeList(kept);
        }
        if (!BLOCKS.isEmpty() || owned > 0) {
            RetroFutureCore.LOGGER.info("Supplied blocks: {} registered, {} left to their installed backports ({} ms).", BLOCKS.size(), owned,
                    (System.nanoTime() - start) / 1000000);
        }
    }

    private static boolean wantedWith(SuppliedTable.Row row, Set<String> listed, Map<String, ModernBlockScan.Use> used) {
        String other;
        switch (row.shape) {
            case "sign":
                other = row.name.substring(0, row.name.length() - "_sign".length()) + "_wall_sign";
                break;
            case "hanging_sign":
                other = row.name.substring(0, row.name.length() - "_hanging_sign".length()) + "_wall_hanging_sign";
                break;
            case "wall_sign":
            case "wall_hanging_sign":
                other = row.drop;
                break;
            case "torch":
                other = row.name.substring(0, row.name.length() - "_torch".length()) + "_wall_torch";
                break;
            default:
                return false;
        }
        return listed.contains(other) || used.containsKey("minecraft:" + other);
    }

    @SubscribeEvent
    public static synchronized void registerItems(RegistryEvent.Register<Item> event) {
        java.util.List<Block[]> walls = new java.util.ArrayList<Block[]>();
        for (Map.Entry<String, Block> e : BLOCKS.entrySet()) {
            Block block = e.getValue();
            Item item;
            SuppliedTable.Row tileRow = row(block);
            Item tileItem = tileRow == null || !com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles.handles(tileRow.shape) ? null
                    : com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles.item(tileRow, block, BLOCKS::get);
            if (tileItem == com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles.NO_ITEM) {
                // A wall sign: its floor sign's item, once that is registered.
                String floor = com.canoestudio.retrofuturecore.supply.tile.SuppliedTiles.floorOf(tileRow);
                if (floor != null && BLOCKS.get(floor) != null) {
                    walls.add(new Block[] {block, BLOCKS.get(floor)});
                }
                continue;
            }
            if (tileItem != null) {
                item = tileItem;
                item.setTranslationKey(block.getTranslationKey().substring("tile.".length()));
            } else if (block instanceof SuppliedShapes.DoubleSlab) {
                continue;
            } else if (block instanceof SuppliedShapes.HalfSlab) {
                SuppliedTable.Row row = ((SuppliedShapes.Slab) block).row;
                item = new ItemSlab(block, (SuppliedShapes.Slab) block, (SuppliedShapes.Slab) BLOCKS.get(row.doubleSlab()));
            } else if (block instanceof SuppliedShapes.Door) {
                item = new net.minecraft.item.ItemDoor(block);
                item.setTranslationKey(block.getTranslationKey().substring("tile.".length()));
                item.setCreativeTab(block.getCreativeTab());
            } else {
                item = new ItemBlock(block);
            }
            item.setRegistryName(block.getRegistryName());
            event.getRegistry().register(item);
            ITEMS.put(block, item);
        }
        for (Block[] wall : walls) {
            Item floor = ITEMS.get(wall[1]);
            if (floor != null) {
                ITEMS.put(wall[0], floor);
            }
        }
    }

    @Nullable
    public static SuppliedTable.Row row(Block block) {
        ResourceLocation id = block.getRegistryName();
        return id == null || !RetroFutureCore.MOD_ID.equals(id.getNamespace()) ? null : SuppliedTable.rows().get(id.getPath());
    }

    public static Item itemOf(Block block) {
        Item item = ITEMS.get(block);
        return item != null ? item : Item.getItemFromBlock(block);
    }

    public static Map<String, String> props(Block block, Map<String, String> props) {
        if (!(block instanceof SuppliedShapes.Button)) {
            return props;
        }
        Map<String, String> out = new LinkedHashMap<String, String>(props);
        String face = out.remove("face");
        if ("floor".equals(face)) {
            out.put("facing", "up");
        } else if ("ceiling".equals(face)) {
            out.put("facing", "down");
        }
        return out;
    }

    public static int checkLayouts() {
        int rows = 0;
        int states = 0;
        int bad = 0;
        for (SuppliedTable.Row row : SuppliedTable.rows().values()) {
            // Core's own block for a name it shares (shared/SharedBlocks) is what a copy of that name becomes.
            Block owner = com.canoestudio.retrofuturecore.shared.SharedBlocks.registers(row.name)
                    ? registered(new ResourceLocation(RetroFutureCore.MOD_ID, row.name))
                    : row.owner == null ? null : registered(new ResourceLocation(row.owner, row.ownerName));
            if (owner == null) {
                continue;
            }
            rows++;
            int[] r = checkLayout(row, owner);
            states += r[0];
            bad += r[1];
        }
        RetroFutureCore.LOGGER.info("Supplied block layouts: {} rows with their owner installed, {} states, {} differ.", rows, states, bad);
        return bad;
    }

    public static int[] checkLayout(SuppliedTable.Row row, Block owner) {
        int states = 0;
        int bad = 0;
        Block copy = SuppliedShapes.create(row);
        for (net.minecraft.block.state.IBlockState state : copy.getBlockState().getValidStates()) {
            net.minecraft.block.state.IBlockState mine = copy.getStateFromMeta(copy.getMetaFromState(state));
            if (!mine.equals(state)) {
                // Not stored (a fence's connections): only the stored states are compared.
                continue;
            }
            net.minecraft.block.state.IBlockState theirs = owner.getDefaultState();
            for (Map.Entry<net.minecraft.block.properties.IProperty<?>, Comparable<?>> e : state.getProperties().entrySet()) {
                theirs = com.canoestudio.retrofuturecore.util.BlockStates.withOrSame(theirs, e.getKey().getName(), name(e.getKey(), e.getValue()));
            }
            states++;
            int a = copy.getMetaFromState(state);
            int b = owner.getMetaFromState(theirs);
            if (a != b && !(row.shape.equals("leaves"))) {
                bad++;
                RetroFutureCore.LOGGER.warn("Supplied block layout: {} {} is meta {}, {} has {} ({}).", row.name, state, a, owner.getRegistryName(), b, theirs);
            }
        }
        return new int[] {states, bad};
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static String name(net.minecraft.block.properties.IProperty p, Comparable v) {
        return p.getName(v);
    }

    private static void name(Block block, String path) {
        block.setRegistryName(new ResourceLocation(RetroFutureCore.MOD_ID, path));
        block.setTranslationKey(RetroFutureCore.MOD_ID + "." + path);
    }

    static boolean ownerHas(SuppliedTable.Row row) {
        return row.owner != null && Loader.isModLoaded(row.owner) && registered(new ResourceLocation(row.owner, row.ownerName)) != null;
    }

    private static boolean providedElsewhere(SuppliedTable.Row row) {
        try {
            ModernPalette.Resolved r = ModernPalette.resolveUpToDate("minecraft:" + row.name, Collections.<String, String>emptyMap());
            return r.via != null && !r.via.startsWith("stand-in") && !"supplied".equals(r.via);
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Nullable
    static Block registered(ResourceLocation id) {
        if (!ForgeRegistries.BLOCKS.containsKey(id)) {
            return null;
        }
        Block b = ForgeRegistries.BLOCKS.getValue(id);
        return b == Blocks.AIR ? null : b;
    }

    // ---- supplied_blocks.txt

    private static Set<String> readList() {
        Set<String> out = new LinkedHashSet<String>();
        File f = listFile();
        if (f.isFile()) {
            try {
                for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                    String n = line.trim();
                    if (!n.isEmpty() && !n.startsWith("#")) {
                        out.add(n.startsWith("minecraft:") ? n.substring("minecraft:".length()) : n);
                    }
                }
            } catch (IOException e) {
                RetroFutureCore.LOGGER.error("Could not read {}.", f, e);
            }
        }
        return out;
    }

    private static void writeList(Set<String> names) {
        File f = listFile();
        f.getParentFile().mkdirs();
        try (PrintWriter w = new PrintWriter(f, "UTF-8")) {
            w.println("# Modern blocks RetroFutureCore has supplied in this instance (retrofuturecore:<name>). Core keeps registering");
            w.println("# each of them, so worlds that hold them keep them. Removing a line can remove that block from your worlds.");
            for (String n : names) {
                w.println(n);
            }
        } catch (IOException e) {
            RetroFutureCore.LOGGER.error("Could not write {}.", f, e);
        }
    }

    // ---- renames between Core's copies and their owners'

    @SubscribeEvent
    public static void missingBlocks(RegistryEvent.MissingMappings<Block> event) {
        for (RegistryEvent.MissingMappings.Mapping<Block> m : event.getAllMappings()) {
            ResourceLocation to = target(m.key);
            Block block = to == null ? null : registered(to);
            if (block != null) {
                m.remap(block);
                log(m.key, to);
            }
        }
    }

    @SubscribeEvent
    public static void missingItems(RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> m : event.getAllMappings()) {
            ResourceLocation to = target(m.key);
            Item item = to == null || !ForgeRegistries.ITEMS.containsKey(to) ? null : ForgeRegistries.ITEMS.getValue(to);
            if (item != null) {
                m.remap(item);
                log(m.key, to);
            }
        }
    }

    @Nullable
    static ResourceLocation target(ResourceLocation missing) {
        String ns = missing.getNamespace();
        String path = missing.getPath();
        for (SuppliedTable.Row row : SuppliedTable.rows().values()) {
            if (row.owner == null || com.canoestudio.retrofuturecore.shared.SharedBlocks.registers(row.name)) {
                continue;
            }
            boolean slab = "slab".equals(row.shape);
            if (RetroFutureCore.MOD_ID.equals(ns)) {
                if (path.equals(row.name)) {
                    return new ResourceLocation(row.owner, row.ownerName);
                }
                if (slab && path.equals(row.doubleSlab())) {
                    return new ResourceLocation(row.owner, row.ownerDoubleSlab());
                }
            } else if (row.owner.equals(ns) && block(row.name) != null) {
                if (path.equals(row.ownerName)) {
                    return new ResourceLocation(RetroFutureCore.MOD_ID, row.name);
                }
                if (slab && path.equals(row.ownerDoubleSlab())) {
                    return new ResourceLocation(RetroFutureCore.MOD_ID, row.doubleSlab());
                }
            }
        }
        return null;
    }

    private static void log(ResourceLocation from, ResourceLocation to) {
        remapped++;
        RetroFutureCore.LOGGER.info("Supplied blocks: {} is now {}.", from, to);
    }
}

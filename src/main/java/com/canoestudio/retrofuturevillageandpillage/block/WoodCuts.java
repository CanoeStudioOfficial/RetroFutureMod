package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The fletching table's fixed list: every shape of a wood it can cut, from every part of that wood.
 *
 * <h2>Why a list on top of the crafting recipes</h2>
 * Reading recipes backwards only finds cuts that break even in a crafting grid, from whole blocks: a log to planks,
 * planks to stairs and slabs. A door (six planks for three), a fence (planks and sticks) or a sign never qualify,
 * and nothing that is not a full block is ever taken as an input. The stonecutter data pack MasterCutter shows what
 * players expect a wood saw to do instead: a log goes straight to any of its wood's shapes, and the smaller shapes cut
 * down into smaller ones still. This is that coverage, worked out here from rules rather than copied from its files.
 *
 * <h2>Counts</h2>
 * Everything is valued in planks, from what one log yields: 4 planks (bamboo's block, 2), so stairs, fences,
 * trapdoors and buttons are 1, slabs half, doors and signs 2, pressure plates half a log, fence gates and shelves a
 * whole log. A log cuts into a log's worth of each shape. A smaller part cuts into the shapes MasterCutter gives it,
 * but never into more planks than it holds: that guard drops MasterCutter's trapdoor to pressure plate (a plank into
 * two planks' worth, which with sign to two planks is a loop that makes wood from nothing) and bamboo's pressure plate
 * to sign, and makes a hanging sign give back one stripped log, as many as it took to craft, not two.
 *
 * <h2>Which blocks</h2>
 * Each wood's parts are named by today's ids, found in whichever installed mod registers them: 1.12.2's own (with its
 * old names, such as {@code minecraft:log:1} or {@code minecraft:wooden_door}), RetroFutureCore's shared stripped logs,
 * trapdoors, buttons and pressure plates, and the backports' woods, signs, hanging signs and shelves. A cut appears
 * only when both ends are installed. Core's decorative stand-ins for an absent backport's blocks (which have no
 * recipes) are left out, so a wood's cuts come with the mod that adds the wood.
 */
public final class WoodCuts {

    /** The parts of one wood. */
    public enum Part {
        LOG, WOOD, STRIPPED_LOG, STRIPPED_WOOD, PLANKS, STAIRS, SLAB, FENCE, FENCE_GATE, DOOR, TRAPDOOR, SIGN,
        PRESSURE_PLATE, BUTTON, SHELF, HANGING_SIGN, MOSAIC, MOSAIC_STAIRS, MOSAIC_SLAB
    }

    /** The parts a whole log (or its wood, stripped or not) cuts straight into. */
    private static final Part[] FROM_LOG = {Part.PLANKS, Part.STAIRS, Part.SLAB, Part.FENCE, Part.FENCE_GATE, Part.DOOR,
            Part.TRAPDOOR, Part.SIGN, Part.PRESSURE_PLATE, Part.BUTTON, Part.SHELF, Part.MOSAIC, Part.MOSAIC_STAIRS,
            Part.MOSAIC_SLAB};

    /**
     * The smaller parts' cuts, as {input, output, count}: MasterCutter's list, before {@link #value} caps it. A log's
     * bark and stripping cuts are here too.
     */
    private static final Object[][] DOWN = {
            {Part.LOG, Part.STRIPPED_LOG, 1},
            {Part.WOOD, Part.LOG, 1},
            {Part.WOOD, Part.STRIPPED_LOG, 1},
            {Part.WOOD, Part.STRIPPED_WOOD, 1},
            {Part.STRIPPED_WOOD, Part.STRIPPED_LOG, 1},

            {Part.PLANKS, Part.STAIRS, 1},
            {Part.PLANKS, Part.SLAB, 2},
            {Part.PLANKS, Part.FENCE, 1},
            {Part.PLANKS, Part.TRAPDOOR, 1},
            {Part.PLANKS, Part.BUTTON, 1},
            {Part.PLANKS, Part.MOSAIC, 1},
            {Part.PLANKS, Part.MOSAIC_STAIRS, 1},
            {Part.PLANKS, Part.MOSAIC_SLAB, 2},

            {Part.STAIRS, Part.PLANKS, 1},
            {Part.STAIRS, Part.SLAB, 1},
            {Part.STAIRS, Part.FENCE, 1},
            {Part.STAIRS, Part.TRAPDOOR, 1},
            {Part.STAIRS, Part.BUTTON, 1},
            {Part.STAIRS, Part.MOSAIC, 1},
            {Part.STAIRS, Part.MOSAIC_SLAB, 1},

            {Part.DOOR, Part.SLAB, 1},
            {Part.DOOR, Part.FENCE, 2},
            {Part.DOOR, Part.TRAPDOOR, 2},
            {Part.DOOR, Part.SIGN, 1},
            {Part.DOOR, Part.PRESSURE_PLATE, 1},
            {Part.DOOR, Part.BUTTON, 2},

            {Part.FENCE, Part.BUTTON, 1},
            {Part.FENCE_GATE, Part.BUTTON, 2},
            {Part.TRAPDOOR, Part.PRESSURE_PLATE, 1},
            {Part.PRESSURE_PLATE, Part.SIGN, 1},
            {Part.PRESSURE_PLATE, Part.BUTTON, 1},
            {Part.SIGN, Part.PLANKS, 2},
            {Part.SIGN, Part.PRESSURE_PLATE, 1},
            {Part.SIGN, Part.BUTTON, 1},
            {Part.HANGING_SIGN, Part.STRIPPED_LOG, 2},

            {Part.MOSAIC, Part.PLANKS, 1},
            {Part.MOSAIC, Part.STAIRS, 1},
            {Part.MOSAIC, Part.SLAB, 2},
            {Part.MOSAIC, Part.FENCE, 1},
            {Part.MOSAIC, Part.BUTTON, 1},
            {Part.MOSAIC, Part.TRAPDOOR, 1},
            {Part.MOSAIC, Part.MOSAIC_STAIRS, 1},
            {Part.MOSAIC, Part.MOSAIC_SLAB, 2},

            {Part.MOSAIC_STAIRS, Part.PLANKS, 1},
            {Part.MOSAIC_STAIRS, Part.SLAB, 1},
            {Part.MOSAIC_STAIRS, Part.FENCE, 1},
            {Part.MOSAIC_STAIRS, Part.BUTTON, 1},
            {Part.MOSAIC_STAIRS, Part.TRAPDOOR, 1},
            {Part.MOSAIC_STAIRS, Part.MOSAIC, 1},
            {Part.MOSAIC_STAIRS, Part.MOSAIC_SLAB, 1},
    };

    /** The namespaces a {@code *:} name is looked for in, in order: 1.12.2, the family, then Core's shared blocks. */
    private static final String[] NAMESPACES = {"minecraft", RetroFutureVillageAndPillage.MOD_ID, "retrofuturenetherupdate",
            "retrofuturelushcave", "retrofuturetrickytrials", "retrofuturetrailsandtales", "retrofuturethewildupdate",
            "retrofuturegamedrops", "retrofuturebuzzybees", "retrofutureupdateaquatic", "retrofuturecore"};

    /** One wood: its name, planks per log, and each part's candidate names, first installed wins. */
    public static final class Wood {
        public final String name;
        public final int planksPerLog;
        final Map<Part, List<String>> names = new EnumMap<Part, List<String>>(Part.class);

        Wood(String name, int planksPerLog) {
            this.name = name;
            this.planksPerLog = planksPerLog;
        }

        Wood with(Part part, String... candidates) {
            List<String> list = this.names.get(part);
            if (list == null) {
                list = new ArrayList<String>();
                this.names.put(part, list);
            }
            Collections.addAll(list, candidates);
            return this;
        }
    }

    private static final List<Wood> WOODS = woods();

    private WoodCuts() {
    }

    private static List<Wood> woods() {
        List<Wood> woods = new ArrayList<Wood>();
        // 1.12.2's six, with its old names first: log/log2 and planks/wooden_slab by metadata, oak's unprefixed ones.
        String[] six = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};
        for (int i = 0; i < six.length; i++) {
            String w = six[i];
            Wood wood = new Wood(w, 4)
                    .with(Part.LOG, i < 4 ? "minecraft:log:" + i : "minecraft:log2:" + (i - 4))
                    .with(Part.PLANKS, "minecraft:planks:" + i)
                    .with(Part.SLAB, "minecraft:wooden_slab:" + i);
            if (i == 0) {
                wood.with(Part.FENCE, "minecraft:fence")
                        .with(Part.FENCE_GATE, "minecraft:fence_gate")
                        .with(Part.DOOR, "minecraft:wooden_door")
                        .with(Part.TRAPDOOR, "minecraft:trapdoor")
                        .with(Part.SIGN, "minecraft:sign")
                        .with(Part.PRESSURE_PLATE, "minecraft:wooden_pressure_plate")
                        .with(Part.BUTTON, "minecraft:wooden_button");
            }
            woods.add(modern(wood, "log", "wood"));
        }
        woods.add(modern(new Wood("crimson", 4), "stem", "hyphae"));
        woods.add(modern(new Wood("warped", 4), "stem", "hyphae"));
        woods.add(modern(new Wood("mangrove", 4), "log", "wood"));
        woods.add(modern(new Wood("cherry", 4), "log", "wood"));
        woods.add(modern(new Wood("pale_oak", 4), "log", "wood"));
        woods.add(modern(new Wood("poplar", 4), "log", "wood"));
        woods.add(modern(new Wood("bamboo", 2)
                .with(Part.LOG, "*:bamboo_block")
                .with(Part.STRIPPED_LOG, "*:stripped_bamboo_block")
                .with(Part.MOSAIC, "*:bamboo_mosaic")
                .with(Part.MOSAIC_STAIRS, "*:bamboo_mosaic_stairs")
                .with(Part.MOSAIC_SLAB, "*:bamboo_mosaic_slab"), null, null));
        return Collections.unmodifiableList(woods);
    }

    /** Adds today's names after any older ones; {@code log} and {@code wood} are the trunk's words (stem, hyphae). */
    private static Wood modern(Wood wood, String log, String bark) {
        String w = wood.name;
        if (log != null) {
            wood.with(Part.LOG, "*:" + w + "_" + log).with(Part.STRIPPED_LOG, "*:stripped_" + w + "_" + log);
            wood.with(Part.WOOD, "*:" + w + "_" + bark).with(Part.STRIPPED_WOOD, "*:stripped_" + w + "_" + bark);
        }
        return wood.with(Part.PLANKS, "*:" + w + "_planks")
                .with(Part.STAIRS, "*:" + w + "_stairs")
                .with(Part.SLAB, "*:" + w + "_slab")
                .with(Part.FENCE, "*:" + w + "_fence")
                .with(Part.FENCE_GATE, "*:" + w + "_fence_gate")
                .with(Part.DOOR, "*:" + w + "_door")
                .with(Part.TRAPDOOR, "*:" + w + "_trapdoor")
                .with(Part.SIGN, "*:" + w + "_sign")
                .with(Part.PRESSURE_PLATE, "*:" + w + "_pressure_plate")
                .with(Part.BUTTON, "*:" + w + "_button")
                .with(Part.SHELF, "*:" + w + "_shelf")
                .with(Part.HANGING_SIGN, "*:" + w + "_hanging_sign");
    }

    /** @return the woods, for the self-test */
    public static List<Wood> all() {
        return WOODS;
    }

    /**
     * A part's worth in half planks, for a wood whose log is {@code p} planks; 0 for a part never cut down.
     */
    public static int value(Part part, int p) {
        switch (part) {
            case LOG:
            case WOOD:
            case STRIPPED_LOG:
            case STRIPPED_WOOD:
            case FENCE_GATE:
            case SHELF:
            case HANGING_SIGN:
                return 2 * p;
            case PRESSURE_PLATE:
                return p;
            case DOOR:
            case SIGN:
                return 4;
            case SLAB:
            case MOSAIC_SLAB:
                return 1;
            default:
                return 2;
        }
    }

    /** The parts a log does not cut straight into: a hanging sign takes chains, and no recipe makes a log from less. */
    private static boolean fromLog(Part part) {
        for (Part each : FROM_LOG) {
            if (each == part) {
                return true;
            }
        }
        return false;
    }

    /** @return each installed part of each wood */
    public static Map<Wood, Map<Part, ItemStack>> resolved() {
        Set<Item> standIns = standIns();
        Map<Wood, Map<Part, ItemStack>> out = new LinkedHashMap<Wood, Map<Part, ItemStack>>();
        for (Wood wood : WOODS) {
            Map<Part, ItemStack> parts = new EnumMap<Part, ItemStack>(Part.class);
            for (Map.Entry<Part, List<String>> entry : wood.names.entrySet()) {
                for (String spec : entry.getValue()) {
                    ItemStack stack = find(spec, standIns);
                    if (!stack.isEmpty()) {
                        parts.put(entry.getKey(), stack);
                        break;
                    }
                }
            }
            out.put(wood, parts);
        }
        return out;
    }

    /**
     * @return every cut as {input, output}, the output carrying its count
     */
    public static List<ItemStack[]> cuts() {
        List<ItemStack[]> cuts = new ArrayList<ItemStack[]>();
        for (Map.Entry<Wood, Map<Part, ItemStack>> entry : resolved().entrySet()) {
            int p = entry.getKey().planksPerLog;
            Map<Part, ItemStack> parts = entry.getValue();
            for (Part log : new Part[] {Part.LOG, Part.WOOD, Part.STRIPPED_LOG, Part.STRIPPED_WOOD}) {
                for (Part to : Part.values()) {
                    if (fromLog(to)) {
                        add(cuts, parts, log, to, value(log, p) / value(to, p), p);
                    }
                }
            }
            for (Object[] down : DOWN) {
                add(cuts, parts, (Part) down[0], (Part) down[1], (Integer) down[2], p);
            }
        }
        return cuts;
    }

    private static void add(List<ItemStack[]> cuts, Map<Part, ItemStack> parts, Part from, Part to, int count, int p) {
        ItemStack in = parts.get(from);
        ItemStack out = parts.get(to);
        if (in == null || out == null) {
            return;
        }
        // Never more planks out than in.
        int most = value(from, p) / value(to, p);
        int n = Math.min(count, most);
        if (n <= 0) {
            return;
        }
        ItemStack result = out.copy();
        result.setCount(n);
        cuts.add(new ItemStack[] {in.copy(), result});
    }

    /** Core's decorative copies of blocks whose backport is not installed: no recipes, not in creative. */
    private static Set<Item> standIns() {
        Set<Item> items = new HashSet<Item>();
        try {
            for (Block block : com.canoestudio.retrofuturecore.supply.SuppliedBlocks.blocks().values()) {
                items.add(com.canoestudio.retrofuturecore.supply.SuppliedBlocks.itemOf(block));
            }
        } catch (Throwable t) {
            // An older Core without supplied blocks: nothing to leave out.
        }
        return items;
    }

    private static ItemStack find(String spec, Set<Item> standIns) {
        if (spec.startsWith("*:")) {
            for (String ns : NAMESPACES) {
                ItemStack stack = find(ns + spec.substring(1), standIns);
                if (!stack.isEmpty()) {
                    return stack;
                }
            }
            return ItemStack.EMPTY;
        }
        String[] parts = spec.split(":");
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(parts[0], parts[1]));
        if (item == null || item == net.minecraft.init.Items.AIR || standIns.contains(item)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, 1, parts.length > 2 ? Integer.parseInt(parts[2]) : 0);
    }
}

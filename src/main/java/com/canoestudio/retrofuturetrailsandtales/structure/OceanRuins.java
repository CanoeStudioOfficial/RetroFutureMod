package com.canoestudio.retrofuturetrailsandtales.structure;

import com.canoestudio.retrofuturecore.structure.ScatteredStructure;
import com.canoestudio.retrofuturecore.structure.Structures;
import com.canoestudio.retrofuturecore.structure.TemplatePiece;
import com.canoestudio.retrofuturecore.structure.TemplatePlacement;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public final class OceanRuins {

    private OceanRuins() {
    }

    static final ResourceLocation WARM = new ResourceLocation("minecraft", "archaeology/ocean_ruin_warm");
    static final ResourceLocation COLD = new ResourceLocation("minecraft", "archaeology/ocean_ruin_cold");

    private static final Map<StructureComponent, List<Archaeology.Info>> KNOWN = new WeakHashMap<StructureComponent, List<Archaeology.Info>>();

    static void populate(World world, StructureBoundingBox box) {
        ScatteredStructure ruins = ScatteredStructure.of(world, Structures.OCEAN_RUIN);
        if (ruins == null) {
            return;
        }
        for (StructureStart start : DesertPyramids.starts(ruins)) {
            if (!start.isSizeableStructure() || !start.getBoundingBox().intersectsWith(box)) {
                continue;
            }
            for (StructureComponent c : start.getComponents()) {
                if (c instanceof TemplatePiece && c.getBoundingBox().intersectsWith(box)) {
                    for (Archaeology.Info i : suspicious(world.getSeed(), c)) {
                        if (!box.isVecInside(i.pos)) {
                            continue;
                        }
                        boolean gravel = i.name.equals("minecraft:suspicious_gravel");
                        Block there = world.getBlockState(i.pos).getBlock();
                        // Only where the ruin really put the sand or gravel (its own integrity, a block it left out).
                        if (there == (gravel ? Blocks.GRAVEL : Blocks.SAND)) {
                            Archaeology.set(world, i.pos, gravel, Archaeology.table(i.nbt.getString("LootTable")), i.nbt.getLong("LootTableSeed"));
                        }
                    }
                    // The ruin's plain sand and gravel too: in 1.20 they get no tick either, and one falling drags its
                    // suspicious neighbor along.
                    Archaeology.unscheduleFalling(world, Archaeology.clip(c.getBoundingBox(), box));
                }
            }
        }
    }

    public static List<Archaeology.Info> suspicious(long worldSeed, StructureComponent piece) {
        synchronized (KNOWN) {
            List<Archaeology.Info> known = KNOWN.get(piece);
            if (known != null) {
                return known;
            }
        }
        List<Archaeology.Info> out = work(worldSeed, piece.createStructureBaseNBT());
        synchronized (KNOWN) {
            KNOWN.put(piece, out);
        }
        return out;
    }

    public static List<Archaeology.Info> work(long worldSeed, NBTTagCompound tag) {
        if (!tag.hasKey("Template") || !tag.hasKey("BiomeType")) {
            return Collections.emptyList();
        }
        ResourceLocation template = new ResourceLocation(tag.getString("Template"));
        if (!template.getPath().startsWith("underwater_ruin/")) {
            return Collections.emptyList();
        }
        boolean warm = "WARM".equals(tag.getString("BiomeType"));
        BlockPos origin = new BlockPos(tag.getInteger("TPX"), tag.getInteger("TPY"), tag.getInteger("TPZ"));
        Rotation rotation = enumOr(Rotation.class, tag.getString("Rot"), Rotation.NONE);
        Mirror mirror = enumOr(Mirror.class, tag.getString("Mi"), Mirror.NONE);
        BlockPos pivot = new BlockPos(tag.getInteger("PvX"), tag.getInteger("PvY"), tag.getInteger("PvZ"));
        float integrity = tag.hasKey("Integrity") ? tag.getFloat("Integrity") : 1.0F;
        long seed = tag.getLong("Seed");
        TemplatePlacement placement = TemplatePlacement.of(rotation, mirror).pivot(pivot);
        // Backport Core's integrity roll (ModernTemplate.place): a random of the block's position and the piece's seed.
        Archaeology.Step integrityRoll = (original, current) -> integrity < 1.0F
                && new Random(VanillaRandom.seed(current.pos) ^ seed).nextFloat() > integrity ? null : current;
        List<Archaeology.Step> before = Arrays.asList(integrityRoll,
                Archaeology.ignore("minecraft:structure_block", "minecraft:air", "minecraft:jigsaw", "minecraft:structure_void"));
        Archaeology.Step capped = new Archaeology.CappedStep(warm
                ? Archaeology.blockToLoot("minecraft:sand", "minecraft:suspicious_sand", WARM.toString())
                : Archaeology.blockToLoot("minecraft:gravel", "minecraft:suspicious_gravel", COLD.toString()), 5, 5);
        List<Archaeology.Info> processed = Archaeology.process(VanillaTemplate.load(template), origin, placement, worldSeed, before,
                Collections.singletonList(capped));
        return new ArrayList<Archaeology.Info>(Archaeology.suspicious(processed));
    }

    private static <E extends Enum<E>> E enumOr(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }
}

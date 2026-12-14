package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.structure.JigsawElement;
import com.canoestudio.retrofuturecore.structure.JigsawPiece;
import com.canoestudio.retrofuturecore.structure.JigsawPools;
import com.canoestudio.retrofuturecore.structure.ModernJigsaw;
import com.canoestudio.retrofuturecore.structure.ModernTemplate;
import com.canoestudio.retrofuturecore.structure.TemplatePlacement;
import com.canoestudio.retrofuturecore.structure.TemplateBlock;
import com.canoestudio.retrofuturecore.structure.TemplateProcessor;
import com.canoestudio.retrofuturecore.structure.TerrainAdaptation;
import com.google.gson.JsonElement;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.Mirror;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.template.TemplateManager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class ChamberPiece extends JigsawPiece implements TerrainAdaptation.AdaptingPiece, ModernJigsaw.Joined {

    static final String[] CANNOT_REPLACE = {"minecraft:bedrock", "minecraft:mob_spawner", "minecraft:chest", "minecraft:end_portal_frame",
            "minecraft:reinforced_deepslate", "retrofuturetrickytrials:trial_spawner", "retrofuturetrickytrials:vault"};
    private static Set<Block> cannotReplace;
    static final String PROTECTING_LIST = "minecraft:trial_chambers_copper_bulb_degradation";

    private int[] junctions = new int[0];

    public ChamberPiece() {
    }

    public ChamberPiece(JigsawElement element, BlockPos position, int groundLevelDelta, Rotation rotation, StructureBoundingBox box) {
        super(element, position, groundLevelDelta, rotation, box);
    }

    @Override
    public void addJunction(int x, int groundY, int z) {
        int n = this.junctions.length;
        this.junctions = Arrays.copyOf(this.junctions, n + 3);
        this.junctions[n] = x;
        this.junctions[n + 1] = groundY;
        this.junctions[n + 2] = z;
    }

    @Override
    public boolean rigid() {
        return this.element == null || this.element.rigid();
    }

    @Override
    public int[] junctions() {
        return this.junctions.clone();
    }

    @Override
    public void offset(int x, int y, int z) {
        super.offset(x, y, z);
        this.pivot = this.pivot.add(x, y, z);
        for (int n = 0; n < this.junctions.length; n += 3) {
            this.junctions[n] += x;
            this.junctions[n + 1] += y;
            this.junctions[n + 2] += z;
        }
    }

    @Override
    protected void writeStructureToNBT(NBTTagCompound tag) {
        super.writeStructureToNBT(tag);
        tag.setIntArray("junctions", this.junctions);
    }

    @Override
    protected void readStructureFromNBT(NBTTagCompound tag, TemplateManager manager) {
        super.readStructureFromNBT(tag, manager);
        int[] j = tag.getIntArray("junctions");
        this.junctions = j.length % 3 == 0 ? j : new int[0];
    }

    public ResourceLocation template() {
        return this.element == null ? null : this.element.template();
    }

    @Override
    public boolean addComponentParts(World world, Random random, StructureBoundingBox chunk) {
        if (this.element == null || this.element.template() == null) {
            return true;
        }
        ModernTemplate template = ModernTemplate.load(JigsawPools.templateId(this.element.template()));
        TemplatePlacement placement = TemplatePlacement.of(this.pieceRotation, Mirror.NONE).clip(chunk).finalizeEntities(true)
                .keepWater(false);
        for (TemplateProcessor p : this.element.processors().build(this.pivot)) {
            placement.processor(p);
        }
        // A pack's or mod's trial spawner and vault rules (trials/chambers.json, TrialChambersApi).
        placement.processor(com.canoestudio.retrofuturetrickytrials.trial.ChamberRules::process);
        if (protects()) {
            placement.processor(ChamberPiece::protectedBlocks);
        }
        template.place(world, this.position, placement);
        return true;
    }

    static TemplateBlock protectedBlocks(World world, BlockPos pos, TemplateBlock block, Random random) {
        return world.isBlockLoaded(pos) && cannotReplace().contains(world.getBlockState(pos).getBlock()) ? null : block;
    }

    private boolean protects() {
        JsonElement p = this.element.json() == null ? null : this.element.json().get("processors");
        return p != null && p.isJsonPrimitive() && PROTECTING_LIST.equals(ChamberSettings.full(p.getAsString()));
    }

    static synchronized Set<Block> cannotReplace() {
        if (cannotReplace == null) {
            Set<Block> set = new HashSet<Block>();
            for (String name : CANNOT_REPLACE) {
                Block b = Block.getBlockFromName(name);
                if (b != null && b != Blocks.AIR) {
                    set.add(b);
                }
            }
            cannotReplace = set;
        }
        return cannotReplace;
    }
}

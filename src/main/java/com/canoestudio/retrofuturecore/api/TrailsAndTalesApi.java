package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturetrailsandtales.armadillo.ArmadilloSpawns;

import net.minecraft.world.World;

import net.minecraft.util.math.BlockPos;

import net.minecraft.util.SoundEvent;

import net.minecraft.entity.Entity;

import com.canoestudio.retrofuturetrailsandtales.archaeology.BlockDecoratedPot;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ItemBrush;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ItemDecoratedPot;
import com.canoestudio.retrofuturetrailsandtales.camel.CamelSpawns;
import com.canoestudio.retrofuturetrailsandtales.heads.BlockPiglinHead;
import com.canoestudio.retrofuturetrailsandtales.heads.ItemPiglinHead;
import com.canoestudio.retrofuturetrailsandtales.heads.NoteBlockHeads;
import com.canoestudio.retrofuturetrailsandtales.sign.SignSides;
import com.canoestudio.retrofuturetrailsandtales.wolf.ItemWolfArmor;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfSpawns;
import com.canoestudio.retrofuturetrickytrials.decor.ItemTrimTemplate;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;

/**
 * Trails &amp; Tales' features for other mods: the 1.20 sign sides (color, glowing, waxed), mob heads on note
 * blocks, wolf armor color, and adding wolves and camels to your biomes.
 */
public final class TrailsAndTalesApi {

    private TrailsAndTalesApi() {
    }

    /** Sets one side of a sign's dye color (1.20's front and back texts). */
    public static boolean setSignColor(TileEntitySign sign, boolean front, EnumDyeColor color) {
        return SignSides.setColor(sign, front, color);
    }

    /** Makes one side of a sign glow. */
    public static boolean setSignGlowing(TileEntitySign sign, boolean front, boolean glowing) {
        return SignSides.setGlowing(sign, front, glowing);
    }

    /** Waxes a sign so its text can no longer be edited. */
    public static boolean setSignWaxed(TileEntitySign sign, boolean waxed) {
        return SignSides.setWaxed(sign, waxed);
    }

    /** @return true if a block state is a mob head (piglin head included) a note block plays over */
    public static boolean isHeadBlock(IBlockState state) {
        return NoteBlockHeads.isHead(state);
    }

    /** @return true if a stack is a mob head item */
    public static boolean isHeadItem(ItemStack stack) {
        return NoteBlockHeads.isHeadItem(stack);
    }

    /** Dyes a wolf armor stack. */
    public static void setWolfArmorColor(ItemStack stack, int rgb) {
        ItemWolfArmor.setColor(stack, rgb);
    }

    /** Adds wolves to a biome's spawn list. */
    public static void addWolfSpawns(Biome biome) {
        WolfSpawns.addSpawns(biome);
    }

    /** Adds camels to a biome's spawn list. */
    public static void addCamelSpawns(Biome biome) {
        CamelSpawns.addSpawns(biome);
    }

    // ------------------------------------------------------------------------------------------
    // Brush (in BrushItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in brush, or null while the archaeology stream is off */
    @Nullable
    public static ItemBrush brush() {
        return BrushItem.builtIn();
    }

    /** Registers a brush of your own with the built-in brush's behaviour and client model (see {@link BrushItem}). */
    @Nullable
    public static ItemBrush registerBrush(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return BrushItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // Wolf armor (in AnimalArmorItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in wolf armor, or null while the wolves stream is off */
    @Nullable
    public static ItemWolfArmor wolfArmor() {
        return AnimalArmorItem.builtIn();
    }

    /** Registers a wolf armor of your own with the built-in wolf armor's behaviour and client model (see {@link AnimalArmorItem}). */
    @Nullable
    public static ItemWolfArmor registerWolfArmor(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return AnimalArmorItem.register(event, id);
    }

    // ------------------------------------------------------------------------------------------
    // Decorated pot (in DecoratedPotItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in decorated pot item, or null while the archaeology stream is off */
    @Nullable
    public static ItemDecoratedPot decoratedPot() {
        return DecoratedPotItem.builtIn();
    }

    /** Registers the item of a decorated pot block already registered under the same id (see {@link DecoratedPotItem}). */
    @Nullable
    public static ItemDecoratedPot registerDecoratedPot(RegistryEvent.Register<Item> event, ResourceLocation id, BlockDecoratedPot block) {
        return DecoratedPotItem.register(event, id, block);
    }

    // ------------------------------------------------------------------------------------------
    // Piglin head (in PiglinHeadItem)
    // ------------------------------------------------------------------------------------------

    /** @return the built-in piglin head item, or null while the heads stream is off */
    @Nullable
    public static ItemPiglinHead piglinHead() {
        return PiglinHeadItem.builtIn();
    }

    /** Registers the item of a piglin head block already registered under the same id (see {@link PiglinHeadItem}). */
    @Nullable
    public static ItemPiglinHead registerPiglinHead(RegistryEvent.Register<Item> event, ResourceLocation id, BlockPiglinHead block) {
        return PiglinHeadItem.register(event, id, block);
    }

    // ------------------------------------------------------------------------------------------
    // Pottery sherds and trim templates (in PotterySherdItem, SmithingTemplateItem)
    // ------------------------------------------------------------------------------------------

    /** Registers a pottery sherd, uncommon by default (see {@link PotterySherdItem}). */
    public static Item registerPotterySherd(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return PotterySherdItem.register(event, id);
    }

    /** Registers an armor trim template and its pattern (see {@link SmithingTemplateItem}). */
    public static ItemTrimTemplate registerTrimTemplate(RegistryEvent.Register<Item> event, ResourceLocation patternId) {
        return SmithingTemplateItem.register(event, patternId);
    }

    /** Registers an armor trim template and its pattern, with 1.20's decal flag. */
    public static ItemTrimTemplate registerTrimTemplate(RegistryEvent.Register<Item> event, ResourceLocation patternId, boolean decal) {
        return SmithingTemplateItem.register(event, patternId, decal);
    }

    // ---- Armadillos and note block heads ----

    public static int[] armadilloSpawnPath(String path) {
        return ArmadilloSpawns.forBiomePath(path);
    }

    public static void addAllArmadilloSpawns() {
        ArmadilloSpawns.addAll();
    }

    public static void addArmadilloSpawns(Biome biome) {
        ArmadilloSpawns.addSpawns(biome);
    }

    public static boolean isNoteBlockHead(IBlockState state) {
        return NoteBlockHeads.isHead(state);
    }

    public static boolean isNoteBlockHeadItem(ItemStack stack) {
        return NoteBlockHeads.isHeadItem(stack);
    }

    public static SoundEvent noteBlockHeadSound(World world, BlockPos notePos) {
        return NoteBlockHeads.soundFor(world, notePos);
    }

    public static boolean noteBlockHasHead(World world, BlockPos notePos) {
        return NoteBlockHeads.hasHead(world, notePos);
    }

    public static boolean playNoteBlockHead(World world, BlockPos notePos) {
        return NoteBlockHeads.play(world, notePos);
    }

    public static boolean playNoteBlockHead(World world, BlockPos notePos, @Nullable Entity player) {
        return NoteBlockHeads.play(world, notePos, player);
    }

    public static Boolean trackedNoteBlockPower(World world, BlockPos pos) {
        return NoteBlockHeads.trackedPower(world, pos);
    }
}

package com.canoestudio.retrofuturevillageandpillage.flora;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFlower;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class StewEffects {

    public static final class Entry {
        public final ItemStack flower;
        public final Potion effect;
        public final int ticks;

        Entry(ItemStack flower, Potion effect, int ticks) {
            this.flower = flower;
            this.effect = effect;
            this.ticks = ticks;
        }
    }

    private static List<Entry> table;
    private static final List<Entry> ADDED = new ArrayList<Entry>();

    private StewEffects() {
    }

    public static synchronized List<Entry> table() {
        if (table != null) {
            return table;
        }

        List<Entry> entries = new ArrayList<Entry>();
        red(entries, BlockFlower.EnumFlowerType.ALLIUM, MobEffects.FIRE_RESISTANCE, 60);
        red(entries, BlockFlower.EnumFlowerType.HOUSTONIA, MobEffects.BLINDNESS, 220);
        red(entries, BlockFlower.EnumFlowerType.BLUE_ORCHID, MobEffects.SATURATION, 7);
        entries.add(new Entry(new ItemStack(Blocks.YELLOW_FLOWER, 1, 0), MobEffects.SATURATION, 7));
        red(entries, BlockFlower.EnumFlowerType.OXEYE_DAISY, MobEffects.REGENERATION, 140);
        red(entries, BlockFlower.EnumFlowerType.POPPY, MobEffects.NIGHT_VISION, 100);
        red(entries, BlockFlower.EnumFlowerType.RED_TULIP, MobEffects.WEAKNESS, 140);
        red(entries, BlockFlower.EnumFlowerType.ORANGE_TULIP, MobEffects.WEAKNESS, 140);
        red(entries, BlockFlower.EnumFlowerType.WHITE_TULIP, MobEffects.WEAKNESS, 140);
        red(entries, BlockFlower.EnumFlowerType.PINK_TULIP, MobEffects.WEAKNESS, 140);

        ours(entries, FloraContent.cornflower, "cornflower", MobEffects.JUMP_BOOST, 100);
        ours(entries, FloraContent.lilyOfTheValley, "lily_of_the_valley", MobEffects.POISON, 220);
        ours(entries, FloraContent.witherRose, "wither_rose", MobEffects.WITHER, 140);

        entries.addAll(ADDED);
        table = Collections.unmodifiableList(entries);
        return table;
    }

    public static synchronized void add(ItemStack flower, Potion effect, int ticks) {
        if (flower.isEmpty() || effect == null) {
            return;
        }
        ADDED.add(new Entry(flower.copy(), effect, ticks));
        table = null;
    }

    private static void red(List<Entry> entries, BlockFlower.EnumFlowerType type, Potion effect, int ticks) {
        entries.add(new Entry(new ItemStack(Blocks.RED_FLOWER, 1, type.getMeta()), effect, ticks));
    }

    private static void ours(List<Entry> entries, @Nullable Block block, String name, Potion effect, int ticks) {
        if (block != null) {
            entries.add(new Entry(new ItemStack(block), effect, ticks));
        }
        Block theirs = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("futuremc", name));
        if (theirs != null && theirs != Blocks.AIR) {
            entries.add(new Entry(new ItemStack(theirs), effect, ticks));
        }
    }

    @Nullable
    public static Entry forStack(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemBlock)) {
            return null;
        }
        for (Entry entry : table()) {
            if (entry.flower.getItem() == stack.getItem()
                    && (!entry.flower.getHasSubtypes() || entry.flower.getMetadata() == stack.getMetadata())) {
                return entry;
            }
        }
        return null;
    }
}

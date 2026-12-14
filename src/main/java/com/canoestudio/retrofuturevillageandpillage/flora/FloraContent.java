package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.item.ItemBannerPattern;

import net.minecraft.block.Block;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class FloraContent {

    public static BlockFloraFlower cornflower;
    public static BlockFloraFlower lilyOfTheValley;
    public static BlockWitherRose witherRose;

    public static BlockFloraPot pottedCornflower;
    public static BlockFloraPot pottedLilyOfTheValley;
    public static BlockFloraPot pottedWitherRose;

    public static ItemModernDye whiteDye;
    public static ItemModernDye blackDye;
    public static ItemModernDye brownDye;
    public static ItemModernDye blueDye;

    public static ItemSuspiciousStew suspiciousStew;
    public static ItemLeatherHorseArmor leatherHorseArmor;
    public static ItemBannerPattern globeBannerPattern;

    public static SoundEvent mooshroomConvert;
    public static SoundEvent mooshroomEat;
    public static SoundEvent mooshroomMilk;
    public static SoundEvent mooshroomSuspiciousMilk;

    private static final List<Item> ITEMS = new ArrayList<Item>();

    private static final List<Block> BLOCKS = new ArrayList<Block>();

    private FloraContent() {
    }

    public static boolean enabled() {
        return ModConfig.flora.enabled;
    }

    public static List<Item> items() {
        return Collections.unmodifiableList(ITEMS);
    }

    public static List<Block> blocks() {
        return Collections.unmodifiableList(BLOCKS);
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        if (!enabled()) {
            return;
        }

        cornflower = block(event, "cornflower", new BlockFloraFlower());
        lilyOfTheValley = block(event, "lily_of_the_valley", new BlockFloraFlower());
        witherRose = block(event, "wither_rose", new BlockWitherRose());

        pottedCornflower = block(event, "potted_cornflower", new BlockFloraPot(cornflower));
        pottedLilyOfTheValley = block(event, "potted_lily_of_the_valley", new BlockFloraPot(lilyOfTheValley));
        pottedWitherRose = block(event, "potted_wither_rose", new BlockFloraPot(witherRose));

        FloraWorldGen.register();
    }

    private static <T extends Block> T block(RegistryEvent.Register<Block> event, String name, T block) {
        block.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name));
        block.setTranslationKey(RetroFutureVillageAndPillage.MOD_ID + "." + name);
        event.getRegistry().register(block);
        BLOCKS.add(block);
        return block;
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        // Asked for whether or not stream F is on: the loom's pattern list is built from the enum,
        // and it must be the same list on both sides of a connection. See GlobePattern.
        GlobePattern.globe();

        if (!enabled()) {
            return;
        }

        // The flowers' items, in 1.14's creative order: cornflower, lily of the valley, wither rose.
        item(event, "cornflower", new ItemBlock(cornflower));
        item(event, "lily_of_the_valley", new ItemBlock(lilyOfTheValley));
        item(event, "wither_rose", new ItemBlock(witherRose));

        // 1.14 composts every small flower at 65%.
        for (Block flower : new Block[]{cornflower, lilyOfTheValley, witherRose}) {
            com.canoestudio.retrofuturevillageandpillage.block.Compostables.register(0.65F, Item.getItemFromBlock(flower));
        }

        whiteDye = item(event, "white_dye", new ItemModernDye(EnumDyeColor.WHITE));
        blackDye = item(event, "black_dye", new ItemModernDye(EnumDyeColor.BLACK));
        brownDye = item(event, "brown_dye", new ItemModernDye(EnumDyeColor.BROWN));
        blueDye = item(event, "blue_dye", new ItemModernDye(EnumDyeColor.BLUE));

        suspiciousStew = item(event, "suspicious_stew", new ItemSuspiciousStew());
        leatherHorseArmor = item(event, "leather_horse_armor", new ItemLeatherHorseArmor());

        if (GlobePattern.globe() != null) {
            globeBannerPattern = item(event, "globe_banner_pattern",
                    new ItemBannerPattern(GlobePattern.globe(), "Globe"));
        }

        for (ItemModernDye dye : new ItemModernDye[]{whiteDye, blackDye, brownDye, blueDye}) {
            OreDictionary.registerOre(dye.oreName(), dye);
            OreDictionary.registerOre("dye", dye);
        }
    }

    private static <T extends Item> T item(RegistryEvent.Register<Item> event, String name, T item) {
        item.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name));
        item.setTranslationKey(RetroFutureVillageAndPillage.MOD_ID + "." + name);
        // Vanilla's tab, next to the vanilla item of the same name (Backport Core's creative placement).
        CreativePlacement.place(item);
        event.getRegistry().register(item);
        ITEMS.add(item);
        return item;
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }

        mooshroomConvert = sound(event, "entity.mooshroom.convert");
        mooshroomEat = sound(event, "entity.mooshroom.eat");
        mooshroomMilk = sound(event, "entity.mooshroom.milk");
        mooshroomSuspiciousMilk = sound(event, "entity.mooshroom.suspicious_milk");
    }

    private static SoundEvent sound(RegistryEvent.Register<SoundEvent> event, String name) {
        ResourceLocation id = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name);
        SoundEvent sound = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(sound);
        return sound;
    }

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (enabled()) {
            FloraRecipes.register(event.getRegistry());
        }
    }
}

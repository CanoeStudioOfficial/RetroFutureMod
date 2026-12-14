package com.canoestudio.retrofuturecore.creative;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class MushroomBlocks {

    public static final String VERSION = "1.13";

    static final String BROWN_KEY = "tile.brownMushroomBlock";
    static final String RED_KEY = "tile.redMushroomBlock";
    static final String STEM_KEY = "tile.mushroomStem";

    private MushroomBlocks() {
    }

    public static boolean listed() {
        return FMLCommonHandler.instance().getSide().isClient() && Presentation.isAtLeast(LookArea.INVENTORY, VERSION);
    }

    public static boolean subItems(ItemBlock item, CreativeTabs tab, NonNullList<ItemStack> items) {
        Block block = item.getBlock();
        if (block != Blocks.BROWN_MUSHROOM_BLOCK && block != Blocks.RED_MUSHROOM_BLOCK && block != Blocks.FARMLAND
                && block != Blocks.GRASS_PATH) {
            return false;
        }
        if ((tab != CreativeTabs.DECORATIONS && tab != CreativeTabs.SEARCH) || !listed()) {
            return false;
        }
        items.add(new ItemStack(item));
        if (block == Blocks.BROWN_MUSHROOM_BLOCK) {
            items.add(new ItemStack(item, 1, MushroomStem.META));
        }
        return true;
    }

    @SuppressWarnings("deprecation")
    public static String translationKey(ItemBlock item, ItemStack stack) {
        Block block = item.getBlock();
        String key;
        if (block == Blocks.BROWN_MUSHROOM_BLOCK) {
            key = stack.getMetadata() == MushroomStem.META ? STEM_KEY : BROWN_KEY;
        } else if (block == Blocks.RED_MUSHROOM_BLOCK) {
            key = stack.getMetadata() == MushroomStem.META ? STEM_KEY : RED_KEY;
        } else {
            return null;
        }
        return net.minecraft.util.text.translation.I18n.canTranslate(key + ".name") ? key : null;
    }

    public static boolean isMushroomBlock(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == Item.getItemFromBlock(Blocks.BROWN_MUSHROOM_BLOCK) || item == Item.getItemFromBlock(Blocks.RED_MUSHROOM_BLOCK);
    }

    @SubscribeEvent
    public static void fuel(FurnaceFuelBurnTimeEvent event) {
        if (isMushroomBlock(event.getItemStack())) {
            event.setBurnTime(0);
        }
    }
}

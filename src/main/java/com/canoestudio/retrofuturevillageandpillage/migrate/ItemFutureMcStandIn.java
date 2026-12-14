package com.canoestudio.retrofuturevillageandpillage.migrate;

import com.canoestudio.retrofuturecore.migrate.StandInItem;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.flora.FloraContent;
import com.canoestudio.retrofuturevillageandpillage.flora.ItemModernDye;

import net.minecraft.block.BlockPlanks;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public class ItemFutureMcStandIn extends StandInItem {

    private static final String[] WOODS = {"oak", "spruce", "birch", "jungle", "acacia", "dark_oak"};

    ItemFutureMcStandIn(String futureMcName) {
        super("futuremc", futureMcName);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void register(RegistryEvent.Register<Item> event) {
        if (FloraContent.whiteDye != null) {
            ItemFutureMcStandIn dye = add(event, "dye");
            for (int meta = 0; meta < 4; meta++) {
                ItemModernDye real = dye(meta);
                OreDictionary.registerOre(real.oreName(), new ItemStack(dye, 1, meta));
                OreDictionary.registerOre("dye", new ItemStack(dye, 1, meta));
            }
        }
        for (String wood : WOODS) {
            OreDictionary.registerOre("logWood", add(event, wood + "_wood"));
        }
    }

    private static ItemFutureMcStandIn add(RegistryEvent.Register<Item> event, String futureMcName) {
        ItemFutureMcStandIn item = new ItemFutureMcStandIn(futureMcName);
        item.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "future_mc_" + futureMcName));
        event.getRegistry().register(item);
        return item;
    }

    @Nullable
    private static ItemModernDye dye(int meta) {
        switch (meta) {
            case 0:
                return FloraContent.whiteDye;
            case 1:
                return FloraContent.blueDye;
            case 2:
                return FloraContent.brownDye;
            case 3:
                return FloraContent.blackDye;
            default:
                return null;
        }
    }

    public static ItemStack real(String futureMcName, int meta, int count) {
        if ("dye".equals(futureMcName)) {
            ItemModernDye dye = dye(meta);
            return dye == null ? ItemStack.EMPTY : new ItemStack(dye, count);
        }
        if (futureMcName.endsWith("_wood")) {
            String wood = futureMcName.substring(0, futureMcName.length() - "_wood".length());
            for (BlockPlanks.EnumType type : BlockPlanks.EnumType.values()) {
                if (type.getName().equals(wood)) {
                    // 1.12.2's logs: the first four in "log", acacia and dark oak in "log2".
                    return type.getMetadata() < 4
                            ? new ItemStack(Blocks.LOG, count, type.getMetadata())
                            : new ItemStack(Blocks.LOG2, count, type.getMetadata() - 4);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public ItemStack real(int damage, int count) {
        return real(oldName(), damage, count);
    }

    public String futureMcName() {
        return oldName();
    }
}

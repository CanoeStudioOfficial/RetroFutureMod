package com.canoestudio.retrofuturevillageandpillage.migrate;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class OminousBottles {

    public static final ResourceLocation OLD_BOTTLE = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "ominous_bottle");
    public static final ResourceLocation TRICKY_TRIALS_BOTTLE = new ResourceLocation("retrofuturetrickytrials", "ominous_bottle");
    public static final ResourceLocation DEEPER_DEPTHS_BOTTLE = new ResourceLocation("deeperdepths", "ominous_bottle");

    public static final int LEVELS = 5;

    private static Item standIn;

    private OminousBottles() {
    }

    @Nullable
    public static Item standIn() {
        return standIn;
    }

    @Nullable
    public static Item bottle() {
        Item item = item(TRICKY_TRIALS_BOTTLE);
        return item != null ? item : item(DEEPER_DEPTHS_BOTTLE);
    }

    public static boolean captainsDropBottles() {
        return bottle() != null;
    }

    public static ItemStack bottle(int level) {
        Item item = bottle();
        return item == null ? ItemStack.EMPTY : new ItemStack(item, 1, Math.max(0, Math.min(LEVELS - 1, level)));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (event.getRegistry().containsKey(TRICKY_TRIALS_BOTTLE) || event.getRegistry().containsKey(DEEPER_DEPTHS_BOTTLE)) {
            return;
        }
        standIn = new ItemOminousBottleStandIn();
        standIn.setRegistryName(OLD_BOTTLE);
        event.getRegistry().register(standIn);
    }

    @SubscribeEvent
    public static void missingItems(RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> mapping : event.getAllMappings()) {
            if (OLD_BOTTLE.equals(mapping.key)) {
                Item target = bottle();
                if (target != null) {
                    RetroFutureVillageAndPillage.LOGGER.info("{} from an older world is now {}.", mapping.key, target.getRegistryName());
                    mapping.remap(target);
                }
            }
        }
    }

    @Nullable
    private static Item item(ResourceLocation name) {
        Item item = ForgeRegistries.ITEMS.containsKey(name) ? ForgeRegistries.ITEMS.getValue(name) : null;
        return item == null || item == Items.AIR || !name.equals(item.getRegistryName()) ? null : item;
    }
}

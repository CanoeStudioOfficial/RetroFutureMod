package com.canoestudio.retrofuturecore.item;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class DebugStick {

    public static final ResourceLocation ID = new ResourceLocation(RetroFutureCore.MOD_ID, "debug_stick");
    public static final ResourceLocation LEGACY_ID = new ResourceLocation("retrofutureupdateaquatic", "debug_stick");

    @Nullable
    private static ItemDebugStick item;

    public static volatile int remapped;

    private DebugStick() {
    }

    @Nullable
    public static ItemDebugStick coreItem() {
        return item;
    }

    @Nullable
    public static Item item() {
        if (item != null) {
            return item;
        }
        Item legacy = ForgeRegistries.ITEMS.getValue(LEGACY_ID);
        return legacy != null && LEGACY_ID.equals(legacy.getRegistryName()) ? legacy : null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (event.getRegistry().containsKey(LEGACY_ID)) {
            item = null;
            RetroFutureCore.LOGGER.info("Debug stick: {} is registered (RetroFuture Update Aquatic before 1.3.1), so Core registers none.", LEGACY_ID);
            return;
        }
        item = new ItemDebugStick();
        item.setRegistryName(ID);
        item.setTranslationKey(RetroFutureCore.MOD_ID + ".debug_stick");
        item.setCreativeTab(null);
        event.getRegistry().register(item);
    }

    @SubscribeEvent
    public static void leftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        ItemStack held = event.getEntityPlayer().getHeldItemMainhand();
        if (event.getHand() != EnumHand.MAIN_HAND || !(held.getItem() instanceof ItemDebugStick)) {
            return;
        }
        event.setCanceled(true);
        if (!event.getWorld().isRemote) {
            ((ItemDebugStick) held.getItem()).handleClick(event.getEntityPlayer(), event.getWorld().getBlockState(event.getPos()),
                    event.getWorld(), event.getPos(), false, held);
        }
    }

    @SubscribeEvent
    public static void missingItems(RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> m : event.getAllMappings()) {
            ResourceLocation to = ID.equals(m.key) ? LEGACY_ID : LEGACY_ID.equals(m.key) ? ID : null;
            Item target = to == null ? null : ForgeRegistries.ITEMS.getValue(to);
            if (target != null && to.equals(target.getRegistryName())) {
                m.remap(target);
                remapped++;
                RetroFutureCore.LOGGER.info("Debug stick: saved {} stacks now load as {}.", m.key, to);
            }
        }
    }
}

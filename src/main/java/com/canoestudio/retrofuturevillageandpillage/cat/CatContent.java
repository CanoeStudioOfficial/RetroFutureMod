package com.canoestudio.retrofuturevillageandpillage.cat;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class CatContent {

    private static final int CAT_ID = 107;

    private static final int EGG_PRIMARY = 15714446;
    private static final int EGG_SECONDARY = 9794134;

    public static SoundEvent begForFood;
    public static SoundEvent eat;
    public static SoundEvent strayAmbient;
    public static SoundEvent ocelotAmbient;
    public static SoundEvent ocelotHurt;
    public static SoundEvent ocelotDeath;

    private CatContent() {
    }

    public static boolean enabled() {
        return ModConfig.cats.enabled;
    }

    public static boolean isFish(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() == Items.FISH) {
            int meta = stack.getMetadata();
            return meta == 0 || meta == 1;
        }
        // Mods that add 1.13's separate fish items (raw only - a cooked one is not cat food).
        ResourceLocation id = stack.getItem().getRegistryName();
        return id != null && ("cod".equals(id.getPath()) || "salmon".equals(id.getPath()));
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            RetroFutureVillageAndPillage.LOGGER.info("Cats are off (cats.enabled); ocelots stay as 1.12.2 has them.");
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityCat.class)
                .id(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "cat"), CAT_ID)
                .name(RetroFutureVillageAndPillage.MOD_ID + ".cat").egg(EGG_PRIMARY, EGG_SECONDARY)
                .tracker(80, 3, true).build());

        // Registered here rather than from a static block: the entity registry event is the first
        // point where the config is known to be loaded and the bus is ready.
        MinecraftForge.EVENT_BUS.register(new OcelotTrust());
        MinecraftForge.EVENT_BUS.register(new CatSpawner());
        MinecraftForge.EVENT_BUS.register(new CatFear());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (!enabled()) {
            return;
        }
        begForFood = sound(event, "entity.cat.beg_for_food");
        eat = sound(event, "entity.cat.eat");
        strayAmbient = sound(event, "entity.cat.stray_ambient");
        ocelotAmbient = sound(event, "entity.ocelot.ambient");
        ocelotHurt = sound(event, "entity.ocelot.hurt");
        ocelotDeath = sound(event, "entity.ocelot.death");
    }

    private static SoundEvent sound(RegistryEvent.Register<SoundEvent> event, String name) {
        ResourceLocation id = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name);
        SoundEvent sound = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(sound);
        return sound;
    }
}

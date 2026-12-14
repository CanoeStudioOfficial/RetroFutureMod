package com.canoestudio.retrofuturenetherupdate.strider;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.common.Owners;
import com.canoestudio.retrofuturenetherupdate.common.Sounds;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.Item;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraft.entity.EntitySpawnPlacementRegistry;

import java.util.HashSet;
import java.util.Set;

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class StriderContent {

    static final SoundEvent AMBIENT = Sounds.event("entity.strider.ambient");
    static final SoundEvent DEATH = Sounds.event("entity.strider.death");
    static final SoundEvent EAT = Sounds.event("entity.strider.eat");
    static final SoundEvent HAPPY = Sounds.event("entity.strider.happy");
    static final SoundEvent HURT = Sounds.event("entity.strider.hurt");
    static final SoundEvent RETREAT = Sounds.event("entity.strider.retreat");
    static final SoundEvent SADDLE = Sounds.event("entity.strider.saddle");
    static final SoundEvent STEP = Sounds.event("entity.strider.step");
    static final SoundEvent STEP_LAVA = Sounds.event("entity.strider.step_lava");

    public static Item stick;

    private StriderContent() {
    }

    public static boolean enabled() {
        return ModConfig.striders.enabled;
    }

    static Set<Item> temptItems() {
        Set<Item> items = new HashSet<Item>();
        if (stick != null) {
            items.add(stick);
        }
        Item fungus = Owners.ours("warped_fungus");
        if (fungus != null) {
            items.add(fungus);
        }
        return items;
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (enabled()) {
            stick = Content.item(event.getRegistry(), "warped_fungus_on_a_stick", new ItemWarpedFungusOnAStick());
        }
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityStrider.class).id(Content.id("strider"), 20)
                .name(RetroFutureNetherUpdate.MOD_ID + ".strider").tracker(80, 3, true).egg(0x9C3436, 0x4D494D).build());
        LootTableList.register(EntityStrider.LOOT);
    }

    public static void postInit() {
        if (!enabled() || !ModConfig.striders.spawn) {
            return;
        }
        EntityLiving.SpawnPlacementType inLava = EnumHelper.addSpawnPlacementType("RETROFUTURENETHERUPDATE_IN_LAVA",
                (world, pos) -> world.getBlockState(pos).getMaterial() == Material.LAVA);
        EntitySpawnPlacementRegistry.setPlacementType(EntityStrider.class, inLava);
        EntityRegistry.addSpawn(EntityStrider.class, 60, 1, 2, EnumCreatureType.CREATURE, net.minecraft.init.Biomes.HELL);
    }
}

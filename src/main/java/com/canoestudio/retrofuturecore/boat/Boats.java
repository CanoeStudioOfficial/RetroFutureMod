package com.canoestudio.retrofuturecore.boat;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.datafix.FixTypes;
import net.minecraft.util.datafix.IFixableData;
import net.minecraftforge.common.util.ModFixs;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class Boats {

    public static final ResourceLocation BOAT = new ResourceLocation(RetroFutureCore.MOD_ID, "boat");
    public static final ResourceLocation CHEST_BOAT = new ResourceLocation(RetroFutureCore.MOD_ID, "chest_boat");

    private static final Map<ResourceLocation, ResourceLocation> RENAMED = new ConcurrentHashMap<ResourceLocation, ResourceLocation>();

    public static volatile int remapped;

    private Boats() {
    }

    public static final int DATA_VERSION = 1;

    public static void registerFixes() {
        ModFixs fixes = FMLCommonHandler.instance().getDataFixer().init(RetroFutureCore.MOD_ID, DATA_VERSION);
        fixes.registerFix(FixTypes.ENTITY, new IFixableData() {
            @Override
            public int getFixVersion() {
                return 1;
            }

            @Override
            public NBTTagCompound fixTagCompound(NBTTagCompound tag) {
                rename(tag);
                return tag;
            }
        });
        // A player who logged out riding a boat: vanilla walks no fixes into RootVehicle.
        fixes.registerFix(FixTypes.PLAYER, new IFixableData() {
            @Override
            public int getFixVersion() {
                return 1;
            }

            @Override
            public NBTTagCompound fixTagCompound(NBTTagCompound tag) {
                if (tag.hasKey("RootVehicle", 10) && tag.getCompoundTag("RootVehicle").hasKey("Entity", 10)) {
                    renameAll(tag.getCompoundTag("RootVehicle").getCompoundTag("Entity"));
                }
                return tag;
            }
        });
    }

    public static boolean rename(NBTTagCompound entity) {
        if (!entity.hasKey("id", 8)) {
            return false;
        }
        ResourceLocation to = RENAMED.get(new ResourceLocation(entity.getString("id")));
        if (to == null) {
            return false;
        }
        entity.setString("id", to.toString());
        return true;
    }

    public static void renameAll(NBTTagCompound entity) {
        rename(entity);
        NBTTagList riders = entity.getTagList("Passengers", 10);
        for (int i = 0; i < riders.tagCount(); i++) {
            renameAll(riders.getCompoundTagAt(i));
        }
    }

    public static void renamed(ResourceLocation oldName, boolean chest) {
        RENAMED.put(oldName, chest ? CHEST_BOAT : BOAT);
    }

    public static ResourceLocation renamedTo(ResourceLocation oldName) {
        return RENAMED.get(oldName);
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityWoodBoat.class).id(BOAT, 0)
                .name(RetroFutureCore.MOD_ID + ".boat").tracker(80, 3, true).build());
        event.getRegistry().register(EntityEntryBuilder.create().entity(EntityWoodChestBoat.class).id(CHEST_BOAT, 1)
                .name(RetroFutureCore.MOD_ID + ".chest_boat").tracker(80, 3, true).build());
    }

    @SubscribeEvent
    public static void missingEntities(RegistryEvent.MissingMappings<EntityEntry> event) {
        // Every mod's missing names: the old names are under the backports' ids, not Core's.
        for (RegistryEvent.MissingMappings.Mapping<EntityEntry> m : event.getAllMappings()) {
            ResourceLocation to = RENAMED.get(m.key);
            EntityEntry entry = to == null ? null : ForgeRegistries.ENTITIES.getValue(to);
            if (entry != null && to.equals(entry.getRegistryName())) {
                m.remap(entry);
                remapped++;
                RetroFutureCore.LOGGER.info("Saved {} entities now load as {}.", m.key, to);
            }
        }
    }
}

package com.canoestudio.retrofuturecore.client.modernpacks;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.water.WaterColors;

import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.BiomeColorHelper;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.event.terraingen.BiomeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID, value = Side.CLIENT)
public final class ModernWater {

    static final Set<String> TEXTURES = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            "blocks/water_still", "blocks/water_flow", "blocks/water_overlay")));

    private static volatile boolean active;

    private ModernWater() {
    }

    static boolean active() {
        return active;
    }

    static void reload(IResourceManager manager) {
        boolean was = active;
        try (IResource r = manager.getResource(new ResourceLocation("textures/blocks/water_still.png"))) {
            active = ModernPacks.viewNamed(r.getResourcePackName()) != null;
        } catch (Exception e) {
            active = false;
        }
        if (active != was) {
            RetroFutureCore.LOGGER.info("Modern resource packs: water {} by today's biome colors.", active ? "tinted" : "no longer tinted");
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void waterColor(BiomeEvent.GetWaterColor event) {
        if (!active || event.getNewColor() != event.getOriginalColor()) {
            return;
        }
        int[] c = WaterColors.of(event.getBiome());
        int tint = event.getOriginalColor() & 0xFFFFFF;
        if (c != null) {
            event.setNewColor(c[0]);
        } else if (tint == 0xFFFFFF || event.getBiome().getRegistryName() == null
                || "minecraft".equals(event.getBiome().getRegistryName().getNamespace())) {
            event.setNewColor(WaterColors.DEFAULT_WATER);
        } else {
            // Another mod's tint was a filter over the old blue water: over today's default blue.
            int d = WaterColors.DEFAULT_WATER;
            event.setNewColor((((tint >> 16) * (d >> 16 & 0xFF) / 255) << 16) | (((tint >> 8 & 0xFF) * (d >> 8 & 0xFF) / 255) << 8)
                    | ((tint & 0xFF) * (d & 0xFF) / 255));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void cauldronColor(ColorHandlerEvent.Block event) {
        event.getBlockColors().registerBlockColorHandler((state, world, pos, tint) -> {
            if (tint != 0 || !active) {
                return -1;
            }
            return world != null && pos != null ? BiomeColorHelper.getWaterColorAtPos(world, pos) : WaterColors.DEFAULT_WATER;
        }, Blocks.CAULDRON);
    }
}

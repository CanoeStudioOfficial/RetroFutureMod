package com.canoestudio.retrofuturetrailsandtales.smithing.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.smithing.ContainerSmithing;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class SmithingClient {

    static final String[] ICONS = {"smithing_template_armor_trim", "smithing_template_netherite_upgrade", "sword",
            "pickaxe", "axe", "hoe", "shovel", "ingot", "redstone_dust", "lapis_lazuli", "quartz", "diamond", "emerald",
            "amethyst_shard"};

    private SmithingClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new SmithingClient());
        // `runClient -Pselftest=trimrender`: the client check, reached by name (a release jar has no test classes).
        String selftest = System.getProperty(RetroFutureTrailsAndTales.MOD_ID + ".selftest");
        if (selftest != null && selftest.contains("trimrender")) {
            try {
                Class.forName("com.canoestudio.retrofuturetrailsandtales.selftest.ClientSmithingTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureTrailsAndTales.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build", e);
            }
        }
    }

    public static Object screen(ContainerSmithing container) {
        return new GuiSmithing(Minecraft.getMinecraft().player.inventory, container);
    }

    static ResourceLocation icon(String name) {
        return new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "items/empty_slot_" + name);
    }

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.getMap() == Minecraft.getMinecraft().getTextureMapBlocks()) {
            for (String name : ICONS) {
                event.getMap().registerSprite(icon(name));
            }
        }
    }
}

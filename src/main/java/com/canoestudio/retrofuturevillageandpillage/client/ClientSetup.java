package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.block.TileEntityBell;
import com.canoestudio.retrofuturevillageandpillage.block.TileEntityLectern;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    public static void init() {
        com.canoestudio.retrofuturevillageandpillage.mechanics.client.MechanicsClient.init();
        MinecraftForge.EVENT_BUS.register(new MerchantOverlay());
        MinecraftForge.EVENT_BUS.register(new MapLockTooltip());
        MinecraftForge.EVENT_BUS.register(new LayerInstaller());
        MinecraftForge.EVENT_BUS.register(new VillagerLevelCache());
        MinecraftForge.EVENT_BUS.register(new SleepCache());
        MinecraftForge.EVENT_BUS.register(new SleepPoseClient());
        MinecraftForge.EVENT_BUS.register(new SleepRenderer());
        MinecraftForge.EVENT_BUS.register(new VillageOutlineRenderer());
        MinecraftForge.EVENT_BUS.register(new CrossbowClient());
        CrossbowClient.registerRenderers();
        com.canoestudio.retrofuturevillageandpillage.bamboo.client.BambooClient.init();
        // `runClient -Pselftest=client`: the look-and-feel title-screen check, reached by name (a release jar has no test classes).
        String selftest = System.getProperty(com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage.MOD_ID + ".selftest");
        // `-Pselftest=clientbabies`: 26.1's babies photographed in a flat world instead.
        // `-Pselftest=clientfletching`: the fletching table screen photographed on both tabs.
        // `-Pselftest=clientstonecutterjei`: JEI's stonecutter tabs checked and photographed (JEI or HEI installed).
        // `-Pselftest=clientlegacyhouses`: the workstations in 1.12.2's own village houses checked and photographed.
        // `-Pselftest=clientvillagenames`: every job's trade screen opened by a click (Village Names installed).
        if (selftest != null && selftest.contains("client")) {
            try {
                Class.forName("com.canoestudio.retrofuturevillageandpillage.selftest."
                        + (selftest.equals("clientbabies") ? "ClientBabiesTest" : selftest.equals("clientfletching") ? "ClientFletchingTest"
                        : selftest.equals("clientstonecutterjei") ? "ClientStonecutterJeiTest"
                        : selftest.equals("clientlegacyhouses") ? "ClientLegacyHousesTest"
                        : selftest.equals("clientvillagenames") ? "ClientVillageNamesTest" : "ClientLookFeelTest")).getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build", e);
            }
        }

        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityBell.class, new TileEntityBellRenderer());
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.canoestudio.retrofuturevillageandpillage.illager.EntityPillager.class, RenderPillager::new);
        net.minecraftforge.fml.client.registry.RenderingRegistry.registerEntityRenderingHandler(
                com.canoestudio.retrofuturevillageandpillage.illager.EntityRavager.class, RenderRavager::new);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityLectern.class, new TileEntityLecternRenderer());
    }
}

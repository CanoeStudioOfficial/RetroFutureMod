package com.canoestudio.retrofuturetrailsandtales.lookfeel.client;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.lookfeel.LookAndFeel;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class LookClient {

    private LookClient() {
    }

    public static void init() {
        if (!LookAndFeel.enabled()) {
            return;
        }
        if (ModConfig.lookAndFeel.gameMusic) {
            GameMusicPack.install();
        }
        // `runClient -Pselftest=client`: the client check, reached by name (a release jar has no test classes).
        String selftest = System.getProperty(RetroFutureTrailsAndTales.MOD_ID + ".selftest");
        if (selftest != null && selftest.contains("client")) {
            try {
                Class.forName("com.canoestudio.retrofuturetrailsandtales.selftest.ClientLookFeelTest").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureTrailsAndTales.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build", e);
            }
        }
    }
}

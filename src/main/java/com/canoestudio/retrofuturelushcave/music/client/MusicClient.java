package com.canoestudio.retrofuturelushcave.music.client;

import com.canoestudio.retrofuturecore.presentation.client.GameMusic;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.music.MusicChoice;
import com.canoestudio.retrofuturelushcave.music.MusicContent;
import com.canoestudio.retrofuturelushcave.music.MusicRegions;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.List;

public final class MusicClient {

    private MusicClient() {
    }

    public static void init() {
        if (!MusicContent.enabled()) {
            return;
        }
        if (ModConfig.music.gameMusic) {
            installGameMusic();
        }
        if (ModConfig.music.biomeMusic && fingerspitShipped()) {
            installFingerspit();
        }
        GameMusic.add("1.18", "biome music", new GameMusic.Step() {
            @Override
            public void choose(GameMusic.Situation s) {
                biomeMusic(s);
            }
        });
        if ("music".equals(System.getProperty(RetroFutureLushCave.MOD_ID + ".clienttest"))) {
            // A test build's client test (runClient -Pclienttest=music), reached by name: a release has no test classes.
            try {
                Class.forName("com.canoestudio.retrofuturelushcave.selftest.MusicClientSelfTest")
                        .getMethod("start", String.class).invoke(null, "music");
            } catch (ReflectiveOperationException e) {
                RetroFutureLushCave.LOGGER.error("CLIENT SELFTEST DONE pass=0 fail=1: the test classes are not in this build.", e);
            }
        }
    }

    static void biomeMusic(GameMusic.Situation s) {
        Minecraft mc = s.mc;
        if (!ModConfig.music.biomeMusic || mc.player == null || mc.world == null) {
            return;
        }
        boolean playing = false;
        for (MusicRegions.Region region : MusicRegions.Region.values()) {
            MusicChoice.Track track = MusicChoice.biome(region);
            if (track != null && s.isPlaying(track.event)) {
                playing = true;
                break;
            }
        }
        MusicChoice.Track track = MusicChoice.choose(s.choice().event, MusicRegions.at(mc.world, new BlockPos(mc.player)), playing);
        if (track != null) {
            s.choose(new GameMusic.Track(track.event, track.minDelay, track.maxDelay, track.replaceCurrent));
        }
    }

    public static volatile boolean fingerspitInstalled;

    public static boolean fingerspitShipped() {
        return MusicClient.class.getResource("/assets/retrofuturegamedrops/sounds/music/game/ebb.ogg") != null;
    }

    private static void installGameMusic() {
        if (addPack(new GameMusicPack())) {
            RetroFutureLushCave.LOGGER.info("Music: 1.18's tracks join the game music.");
        }
    }

    private static void installFingerspit() {
        fingerspitInstalled = addPack(new GameMusicPack(GameMusicPack.FINGERSPIT, RetroFutureLushCave.MOD_ID, "fingerspit"));
        if (fingerspitInstalled) {
            RetroFutureLushCave.LOGGER.info("Music: 26.2's tracks join the biome music.");
        }
    }

    private static boolean addPack(GameMusicPack pack) {
        if (!pack.complete()) {
            // Skip quietly when the pack's sounds.json is not in the jar.
            RetroFutureLushCave.LOGGER.info("Music: {} is missing its sounds.json; skipped.", pack.getPackName());
            return false;
        }
        try {
            Minecraft mc = Minecraft.getMinecraft();
            // Kept for every later reload (F3+T, a resource pack change), which rebuilds from this list...
            // The two-name overload is (MCP name, SRG name) and uses one by environment: SRG first failed in every game.
            List<IResourcePack> defaults = ReflectionHelper.getPrivateValue(Minecraft.class, mc, "defaultResourcePacks", "field_110449_ao");
            defaults.add(pack);
            // ...and added to the live manager now: the startup reload has happened, the sound handler's has not.
            IReloadableResourceManager manager = (IReloadableResourceManager) mc.getResourceManager();
            if (manager instanceof SimpleReloadableResourceManager) {
                ((SimpleReloadableResourceManager) manager).reloadResourcePack(pack);
            }
            return true;
        } catch (Exception e) {
            RetroFutureLushCave.LOGGER.warn("Music: could not add the built-in pack {}.", pack.getPackName(), e);
            return false;
        }
    }
}

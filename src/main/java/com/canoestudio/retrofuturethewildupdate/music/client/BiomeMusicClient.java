package com.canoestudio.retrofuturethewildupdate.music.client;

import com.canoestudio.retrofuturecore.presentation.client.GameMusic;
import com.canoestudio.retrofuturethewildupdate.music.BiomeMusic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MusicTicker;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;

/**
 * 1.19's biome music as RetroFutureCore's music step "1.19 biome music", after 1.13's underwater music, 1.16's
 * nether and 1.18's biomes (Caves &amp; Cliffs). The rule is {@link BiomeMusic#choose}.
 */
public final class BiomeMusicClient {

    private BiomeMusicClient() {
    }

    public static void init() {
        GameMusic.add("1.19", "biome music", BiomeMusicClient::choose);
    }

    static void choose(GameMusic.Situation s) {
        Minecraft mc = s.mc;
        EntityPlayer player = mc.player;
        if (player == null || mc.world == null) {
            return;
        }
        GameMusic.Track chosen = s.choice();
        BiomeMusic.Region region = BiomeMusic.at(mc.world, new BlockPos(player));
        boolean ourPlaying = s.isPlaying(BiomeMusic.SWAMP) || s.isPlaying(BiomeMusic.DEEP_DARK);
        BiomeMusic.Choice c = BiomeMusic.choose(s.vanilla == MusicTicker.MusicType.GAME, chosen.event, chosen.replaceCurrent,
                GameMusic.underWater(), region, ourPlaying);
        if (c != null) {
            s.choose(new GameMusic.Track(c.event, c.minDelay, c.maxDelay, c.replaceCurrent));
        }
    }
}
